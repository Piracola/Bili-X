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
package com.bytedance.danmaku.render.engine.render.layer.top

import com.bytedance.danmaku.render.engine.control.DanmakuConfig
import com.bytedance.danmaku.render.engine.data.DanmakuData
import com.bytedance.danmaku.render.engine.render.draw.DrawItem
import com.bytedance.danmaku.render.engine.render.layer.LineRenderLayer
import com.bytedance.danmaku.render.engine.utils.LAYER_TYPE_TOP_CENTER
import com.bytedance.danmaku.render.engine.utils.LAYER_Z_INDEX_TOP_CENTER

class TopCenterLayer : LineRenderLayer<TopCenterLine>(
    LAYER_TYPE_TOP_CENTER,
    LAYER_Z_INDEX_TOP_CENTER,
) {
    override val bufferSize get() = config.top.bufferSize
    override val bufferMaxTime get() = config.top.bufferMaxTime

    override fun createLine() = TopCenterLine(controller, this)

    override fun configureLines() {
        val settings = config.top
        layoutLines(settings.lineCount, settings.lineHeight, settings.lineMargin, settings.marginTop)
    }

    override fun place(playTime: Long, item: DrawItem<DanmakuData>): Boolean =
        lines.maxByOrNull { it.getCurrentItemShowDuration() }?.addItem(playTime, item) == true

    override fun onConfigChanged(type: Int) {
        when (type) {
            DanmakuConfig.TYPE_TOP_CENTER_LINE_HEIGHT,
            DanmakuConfig.TYPE_TOP_CENTER_LINE_COUNT,
            DanmakuConfig.TYPE_TOP_CENTER_LINE_MARGIN,
            DanmakuConfig.TYPE_TOP_CENTER_MARGIN_TOP -> configureLines()
            DanmakuConfig.TYPE_TOP_CENTER_BUFFER_MAX_TIME,
            DanmakuConfig.TYPE_TOP_CENTER_BUFFER_SIZE -> updateBuffer()
        }
    }
}
