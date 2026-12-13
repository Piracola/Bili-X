package com.android.bilix.app.feature.video.danmaku

import android.app.Application
import android.graphics.Canvas
import android.view.View
import com.bytedance.danmaku.render.engine.control.DanmakuConfig
import com.bytedance.danmaku.render.engine.control.DanmakuController
import com.bytedance.danmaku.render.engine.data.DanmakuData
import com.bytedance.danmaku.render.engine.render.RenderEngine
import com.bytedance.danmaku.render.engine.render.draw.DrawItem
import com.bytedance.danmaku.render.engine.render.draw.IDrawItemFactory
import com.bytedance.danmaku.render.engine.utils.LAYER_TYPE_BOTTOM_CENTER
import com.bytedance.danmaku.render.engine.utils.LAYER_TYPE_SCROLL
import com.bytedance.danmaku.render.engine.utils.LAYER_TYPE_TOP_CENTER
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], manifest = Config.NONE, application = Application::class)
class DanmakuLineRenderTest {
    private class Entry(val name: String, layer: Int, order: Int = 0) : DanmakuData() {
        init {
            layerType = layer
            drawType = 2001
            drawOrder = order
        }
    }

    private val drawn = mutableListOf<Pair<String, Float>>()
    private val controller = DanmakuController(View(RuntimeEnvironment.getApplication()))
    private val engine = RenderEngine(controller).apply {
        registerDrawItemFactory(object : IDrawItemFactory {
            override fun getDrawType() = 2001
            override fun generateDrawItem() = object : DrawItem<DanmakuData>() {
                override fun getDrawType() = 2001
                override fun onBindData(data: DanmakuData) {}
                override fun onMeasure(config: DanmakuConfig) {
                    width = 40f
                    height = 20f
                }
                override fun onDraw(canvas: Canvas, config: DanmakuConfig) {
                    drawn.add((data as Entry).name to y)
                }
            }
        })
        onLayoutSizeChanged(800, 600)
    }

    private fun frame(): List<Pair<String, Float>> {
        drawn.clear()
        engine.typesetting(0, isPlaying = false)
        engine.draw(Canvas())
        return drawn.toList()
    }

    @Test
    fun shrinkingKeepsTheOuterLinesAndDrawsEachItemOnce() {
        controller.config.top.apply {
            lineCount = 2
            marginTop = 10f
            lineHeight = 20f
            lineMargin = 5f
        }
        controller.config.bottom.apply {
            lineCount = 2
            marginBottom = 10f
            lineHeight = 20f
            lineMargin = 5f
        }
        engine.addItems(0, listOf(
            Entry("top", LAYER_TYPE_TOP_CENTER),
            Entry("top-inner", LAYER_TYPE_TOP_CENTER),
            Entry("bottom-inner", LAYER_TYPE_BOTTOM_CENTER),
            Entry("bottom", LAYER_TYPE_BOTTOM_CENTER),
        ))
        val all = listOf("top" to 10f, "top-inner" to 35f, "bottom-inner" to 545f, "bottom" to 570f)
        assertEquals(all, frame())
        assertEquals(all, frame())
        controller.config.top.lineCount = 1
        controller.config.bottom.lineCount = 1
        assertEquals(listOf("top" to 10f, "bottom" to 570f), frame())
        engine.clear()
        assertEquals(emptyList<Pair<String, Float>>(), frame())
    }

    @Test
    fun changedPriorityReordersAcrossLayersWithoutChangingLineOwnership() {
        val bottom = Entry("bottom", LAYER_TYPE_BOTTOM_CENTER, -1)
        val moving = Entry("moving", LAYER_TYPE_SCROLL)
        val top = Entry("top", LAYER_TYPE_TOP_CENTER)
        engine.addItems(0, listOf(top, bottom, moving))
        assertEquals(listOf("bottom", "moving", "top"), frame().map { it.first })
        bottom.drawOrder = 0
        assertEquals(listOf("moving", "top", "bottom"), frame().map { it.first })
        engine.clear(LAYER_TYPE_TOP_CENTER)
        assertEquals(listOf("moving", "bottom"), frame().map { it.first })
    }
}
