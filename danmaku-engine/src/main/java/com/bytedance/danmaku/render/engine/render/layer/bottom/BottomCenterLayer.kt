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
package com.bytedance.danmaku.render.engine.render.layer.bottom

import com.bytedance.danmaku.render.engine.control.DanmakuConfig
import com.bytedance.danmaku.render.engine.data.DanmakuData
import com.bytedance.danmaku.render.engine.render.draw.DrawItem
import com.bytedance.danmaku.render.engine.render.layer.LineRenderLayer
import com.bytedance.danmaku.render.engine.utils.LAYER_TYPE_BOTTOM_CENTER
import com.bytedance.danmaku.render.engine.utils.LAYER_Z_INDEX_BOTTOM_CENTER

class BottomCenterLayer : LineRenderLayer<BottomCenterLine>(
    LAYER_TYPE_BOTTOM_CENTER,
    LAYER_Z_INDEX_BOTTOM_CENTER,
    bottomUp = true,
) {
    override val bufferSize get() = config.bottom.bufferSize
    override val bufferMaxTime get() = config.bottom.bufferMaxTime

    override fun createLine() = BottomCenterLine(controller, this)

    override fun configureLines() {
        val settings = config.bottom
        layoutLines(settings.lineCount, settings.lineHeight, settings.lineMargin, settings.marginBottom)
    }

    override fun place(playTime: Long, item: DrawItem<DanmakuData>): Boolean =
        lines.asReversed().maxByOrNull { it.getCurrentItemShowDuration() }?.addItem(playTime, item) == true

    override fun onConfigChanged(type: Int) {
        when (type) {
            DanmakuConfig.TYPE_BOTTOM_CENTER_LINE_HEIGHT,
            DanmakuConfig.TYPE_BOTTOM_CENTER_LINE_COUNT,
            DanmakuConfig.TYPE_BOTTOM_CENTER_LINE_MARGIN,
            DanmakuConfig.TYPE_BOTTOM_CENTER_MARGIN_BOTTOM -> configureLines()
            DanmakuConfig.TYPE_BOTTOM_CENTER_BUFFER_MAX_TIME,
            DanmakuConfig.TYPE_BOTTOM_CENTER_BUFFER_SIZE -> updateBuffer()
        }
    }
}
