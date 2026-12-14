/*
 * Copyright (C) 2022 ByteDance Inc
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.bytedance.danmaku.render.engine.render.layer

import android.graphics.Canvas
import android.view.MotionEvent
import com.bytedance.danmaku.render.engine.control.ConfigChangeListener
import com.bytedance.danmaku.render.engine.control.DanmakuConfig
import com.bytedance.danmaku.render.engine.control.DanmakuController
import com.bytedance.danmaku.render.engine.control.Events
import com.bytedance.danmaku.render.engine.data.DanmakuData
import com.bytedance.danmaku.render.engine.render.IRenderLayer
import com.bytedance.danmaku.render.engine.render.cache.IDrawCachePool
import com.bytedance.danmaku.render.engine.render.cache.LayerBuffer
import com.bytedance.danmaku.render.engine.render.draw.DrawItem
import com.bytedance.danmaku.render.engine.render.layer.line.BaseRenderLine
import com.bytedance.danmaku.render.engine.touch.ITouchDelegate
import com.bytedance.danmaku.render.engine.touch.ITouchTarget
import com.bytedance.danmaku.render.engine.utils.EVENT_DANMAKU_DISMISS
import com.bytedance.danmaku.render.engine.utils.EVENT_DANMAKU_SHOW

abstract class LineRenderLayer<L : BaseRenderLine> internal constructor(
    private val type: Int,
    private val zIndex: Int,
    private val bottomUp: Boolean = false,
) : IRenderLayer, ITouchDelegate, ConfigChangeListener {
    protected lateinit var controller: DanmakuController
        private set
    protected val config: DanmakuConfig get() = controller.config
    protected val lines = ArrayList<L>()
    protected abstract val bufferSize: Int
    protected abstract val bufferMaxTime: Long
    private lateinit var cachePool: IDrawCachePool
    private lateinit var buffer: LayerBuffer
    private val preDrawItems = ArrayList<DrawItem<DanmakuData>>()
    private var width = 0
    private var height = 0

    override fun init(controller: DanmakuController, cachePool: IDrawCachePool) {
        this.controller = controller
        this.cachePool = cachePool
        buffer = LayerBuffer(config, cachePool, bufferSize, bufferMaxTime)
        config.addListener(this)
    }

    override fun getLayerType(): Int = type

    override fun getLayerZIndex(): Int = zIndex

    protected abstract fun createLine(): L

    protected abstract fun configureLines()

    protected abstract fun place(playTime: Long, item: DrawItem<DanmakuData>): Boolean

    protected fun updateBuffer() = buffer.onBufferChanged(bufferSize, bufferMaxTime)

    override fun onLayoutSizeChanged(width: Int, height: Int) {
        this.width = width
        this.height = height
        configureLines()
    }

    protected fun layoutLines(count: Int, lineHeight: Float, spacing: Float, margin: Float) {
        while (lines.size < count) {
            val line = createLine()
            controller.registerCmdMonitor(line)
            lines.add(if (bottomUp) 0 else lines.size, line)
        }
        while (lines.size > count) {
            val line = lines.removeAt(if (bottomUp) 0 else lines.lastIndex)
            line.clearRender()
            controller.unRegisterCmdMonitor(line)
        }
        lines.forEachIndexed { index, line ->
            val y = if (bottomUp) {
                height - margin - (lines.lastIndex - index) * (spacing + lineHeight) - lineHeight
            } else {
                margin + index * (spacing + lineHeight)
            }
            line.onLayoutChanged(width.toFloat(), lineHeight, 0f, y)
        }
    }

    override fun addItems(playTime: Long, list: List<DrawItem<DanmakuData>>) {
        buffer.addItems(list)
        buffer.trimBuffer(playTime)
    }

    override fun addData(
        playTime: Long,
        list: List<DanmakuData>,
        createItem: (DanmakuData) -> DrawItem<DanmakuData>,
    ) = buffer.addData(playTime, list, createItem)

    override fun releaseItem(item: DrawItem<DanmakuData>) {
        controller.notifyEvent(Events.obtainEvent(EVENT_DANMAKU_DISMISS, item.data))
        cachePool.release(item)
    }

    override fun typesetting(playTime: Long, isPlaying: Boolean, configChanged: Boolean): Int {
        if (!buffer.isEmpty()) {
            buffer.forEach { item ->
                val placed = place(playTime, item)
                if (placed) controller.notifyEvent(Events.obtainEvent(EVENT_DANMAKU_SHOW, item.data))
                placed
            }
        }
        var count = 0
        for (i in lines.indices) count += lines[i].typesetting(playTime, isPlaying, configChanged)
        if (configChanged) buffer.measureItems()
        return count
    }

    override fun drawBounds(canvas: Canvas) = lines.forEach { it.drawBounds(canvas) }

    internal fun appendDrawItems(destination: ArrayList<DrawItem<DanmakuData>>) {
        for (i in lines.indices) {
            val items = lines[i].getPreDrawItems()
            when (items.size) {
                0 -> continue
                1 -> destination.add(items[0])
                else -> for (item in items) destination.add(item)
            }
        }
    }

    override fun getPreDrawItems(): List<DrawItem<DanmakuData>> {
        preDrawItems.clear()
        appendDrawItems(preDrawItems)
        return preDrawItems
    }

    override fun forEachActiveData(action: (DanmakuData) -> Unit) {
        buffer.forEachItem { it.data?.let(action) }
        lines.forEach { line ->
            line.getPreDrawItems().forEach { it.data?.let(action) }
        }
    }

    override fun clear() {
        lines.forEach { it.clearRender() }
        buffer.clear()
    }

    override fun findTouchTarget(event: MotionEvent): ITouchTarget? {
        for (line in lines) {
            if (event.y > line.y + line.height) continue
            return if (event.y >= line.y && line.onTouchEvent(event)) line else null
        }
        return null
    }
}
