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
package com.bytedance.danmaku.render.engine.render.layer.scroll

import com.bytedance.danmaku.render.engine.control.DanmakuConfig
import com.bytedance.danmaku.render.engine.data.DanmakuData
import com.bytedance.danmaku.render.engine.render.draw.DrawItem
import com.bytedance.danmaku.render.engine.render.layer.LineRenderLayer
import com.bytedance.danmaku.render.engine.utils.LAYER_TYPE_SCROLL
import com.bytedance.danmaku.render.engine.utils.LAYER_Z_INDEX_SCROLL

class ScrollLayer : LineRenderLayer<ScrollLine>(
    LAYER_TYPE_SCROLL,
    LAYER_Z_INDEX_SCROLL,
) {
    override val bufferSize get() = config.scroll.bufferSize
    override val bufferMaxTime get() = config.scroll.bufferMaxTime

    override fun createLine() = ScrollLine(controller, this)

    override fun configureLines() {
        val settings = config.scroll
        layoutLines(settings.lineCount, settings.lineHeight, settings.lineMargin, settings.marginTop)
    }

    override fun place(playTime: Long, item: DrawItem<DanmakuData>): Boolean =
        lines.any { it.addItem(playTime, item) }

    override fun onConfigChanged(type: Int) {
        when (type) {
            DanmakuConfig.TYPE_SCROLL_LINE_HEIGHT,
            DanmakuConfig.TYPE_SCROLL_LINE_COUNT,
            DanmakuConfig.TYPE_SCROLL_LINE_MARGIN,
            DanmakuConfig.TYPE_SCROLL_MARGIN_TOP -> configureLines()
            DanmakuConfig.TYPE_SCROLL_BUFFER_MAX_TIME,
            DanmakuConfig.TYPE_SCROLL_BUFFER_SIZE -> updateBuffer()
        }
    }
}
