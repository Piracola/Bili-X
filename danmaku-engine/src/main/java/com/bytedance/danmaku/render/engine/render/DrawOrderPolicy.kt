package com.bytedance.danmaku.render.engine.render

import com.bytedance.danmaku.render.engine.data.DanmakuData
import com.bytedance.danmaku.render.engine.render.draw.DrawItem

internal val frameDrawOrder = Comparator<DrawItem<DanmakuData>> { left, right ->
    val a = left.data
    val b = right.data
    val order = when {
        a === b -> 0
        a == null -> -1
        b == null -> 1
        else -> a.drawOrder.compareTo(b.drawOrder)
    }
    if (order != 0) return@Comparator order
    val layer = left.layerZIndex.compareTo(right.layerZIndex)
    if (layer != 0) layer else left.showTime.compareTo(right.showTime)
}

/** Skip sorting an already ordered frame; equal keys preserve their collection order. */
internal fun <T> sortOnlyIfOutOfOrder(items: MutableList<T>, comparator: Comparator<in T>) {
    val iterator = items.iterator()
    if (!iterator.hasNext()) return
    var previous = iterator.next()
    while (iterator.hasNext()) {
        val current = iterator.next()
        if (comparator.compare(previous, current) > 0) {
            items.sortWith(comparator)
            return
        }
        previous = current
    }
}
