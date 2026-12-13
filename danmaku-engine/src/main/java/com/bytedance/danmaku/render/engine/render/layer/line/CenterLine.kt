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
package com.bytedance.danmaku.render.engine.render.layer.line

import com.bytedance.danmaku.render.engine.control.DanmakuController
import com.bytedance.danmaku.render.engine.data.DanmakuData
import com.bytedance.danmaku.render.engine.render.IRenderLayer
import com.bytedance.danmaku.render.engine.render.draw.DrawItem

abstract class CenterLine internal constructor(
    controller: DanmakuController,
    private val layer: IRenderLayer,
    private val bottom: Boolean,
) : BaseRenderLine(controller, layer) {
    override fun onLayoutChanged(width: Float, height: Float, x: Float, y: Float) {
        super.onLayoutChanged(width, height, x, y)
        measureAndLayout()
    }

    override fun addItem(playTime: Long, item: DrawItem<DanmakuData>): Boolean {
        mDrawingItems.peekFirst()?.let { current ->
            if (current.isPaused) return false
            val minTime = if (bottom) mConfig.bottom.showTimeMin else mConfig.top.showTimeMin
            if (current.showDuration < minTime) return false
            mDrawingItems.clear()
            layer.releaseItem(current)
        }
        item.x = (width - item.width) / 2
        item.y = y
        item.showTime = playTime
        beginItemTiming(item)
        mDrawingItems.clear()
        mDrawingItems.add(item)
        return true
    }

    /** Empty lines win before occupied lines, then the longest visible item wins. */
    fun getCurrentItemShowDuration(): Long = mDrawingItems.peekFirst()?.showDuration ?: Long.MAX_VALUE

    override fun typesetting(playTime: Long, isPlaying: Boolean, configChanged: Boolean): Int {
        if (isPlaying) {
            val item = mDrawingItems.peekFirst() ?: return 0
            item.showDuration += itemElapsedTimeMs(item)
            val maxTime = if (bottom) mConfig.bottom.showTimeMax else mConfig.top.showTimeMax
            if (item.showDuration >= maxTime) {
                layer.releaseItem(item)
                mDrawingItems.clear()
            }
        }
        if (configChanged) measureAndLayout()
        return mDrawingItems.size
    }

    private fun measureAndLayout() {
        mDrawingItems.forEach { item ->
            item.measure(mConfig)
            item.y = y
            item.x = (width - item.width) / 2
        }
    }
}
