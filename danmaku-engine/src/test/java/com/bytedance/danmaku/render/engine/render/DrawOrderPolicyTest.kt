package com.bytedance.danmaku.render.engine.render

import android.graphics.Canvas
import com.bytedance.danmaku.render.engine.control.DanmakuConfig
import com.bytedance.danmaku.render.engine.data.DanmakuData
import com.bytedance.danmaku.render.engine.render.draw.DrawItem
import java.util.LinkedList
import kotlin.test.Test
import kotlin.test.assertEquals

class DrawOrderPolicyTest {
    private class Drawing(order: Int?, layer: Int, time: Long) : DrawItem<DanmakuData>() {
        init {
            if (order != null) data = object : DanmakuData() { init { drawOrder = order } }
            layerZIndex = layer
            showTime = time
        }

        override fun getDrawType() = 0
        override fun onBindData(data: DanmakuData) {}
        override fun onMeasure(config: DanmakuConfig) {}
        override fun onDraw(canvas: Canvas, config: DanmakuConfig) {}
    }

    @Test
    fun frameOrderMatchesStableNullableSelectorsAtNumericExtremes() {
        val items = mutableListOf(
            Drawing(Int.MAX_VALUE, 0, 0),
            Drawing(1, Int.MAX_VALUE, 0),
            Drawing(1, 0, Long.MAX_VALUE),
            Drawing(1, 0, 1),
            Drawing(1, 0, 1),
            Drawing(1, 0, Long.MIN_VALUE),
            Drawing(1, Int.MIN_VALUE, 0),
            Drawing(Int.MIN_VALUE, 0, 0),
            Drawing(null, 2, 0),
            Drawing(null, 1, 0),
        )
        val expected = items.sortedWith(compareBy({ it.data?.drawOrder }, { it.layerZIndex }, { it.showTime }))
        sortOnlyIfOutOfOrder(items, frameDrawOrder)
        assertEquals(expected, items)
    }

    private data class Item(val order: Int?, val layer: Int, var time: Long, val id: String)
    private val comparator = compareBy<Item>({ it.order }, { it.layer }, { it.time })

    @Test
    fun orderedFrame_preservesEqualKeyOrder() {
        val items = mutableListOf(Item(null, 0, 0, "null"), Item(0, 1, 1, "a"), Item(0, 1, 1, "b"))
        val expected = items.toList()
        sortOnlyIfOutOfOrder(items, comparator)
        assertEquals(expected, items)
    }

    @Test
    fun reversedFrame_matchesExistingStableSortAcrossAllKeys() {
        val items = mutableListOf(
            Item(2, 0, 0, "order"), Item(1, 2, 0, "layer"), Item(1, 1, 2, "late"),
            Item(1, 1, 1, "equal-a"), Item(1, 1, 1, "equal-b"), Item(null, 0, 0, "null")
        )
        val expected = items.sortedWith(comparator)
        sortOnlyIfOutOfOrder(items, comparator)
        assertEquals(expected, items)
    }

    @Test
    fun changedKey_isRecheckedOnNextFrame() {
        val items = mutableListOf(Item(0, 1, 1, "a"), Item(0, 1, 2, "b"))
        sortOnlyIfOutOfOrder(items, comparator)
        items[0].time = 3
        sortOnlyIfOutOfOrder(items, comparator)
        assertEquals(listOf("b", "a"), items.map { it.id })
    }

    @Test
    fun emptyAndSingleItemFrames_areAccepted() {
        val empty = mutableListOf<Item>()
        sortOnlyIfOutOfOrder(empty, comparator)
        assertEquals(emptyList(), empty)
        val single = mutableListOf(Item(0, 0, 0, "only"))
        sortOnlyIfOutOfOrder(single, comparator)
        assertEquals("only", single.single().id)
    }

    @Test
    fun linkedListUnsorted_matchesStableSort() {
        val items = LinkedList<Item>(
            listOf(
                Item(2, 0, 0, "order"),
                Item(1, 2, 0, "layer"),
                Item(1, 1, 2, "late"),
                Item(1, 1, 1, "equal-a"),
                Item(1, 1, 1, "equal-b"),
                Item(null, 0, 0, "null")
            )
        )
        val expected = items.sortedWith(comparator)
        sortOnlyIfOutOfOrder(items, comparator)
        assertEquals(expected, items)
    }

    @Test
    fun linkedListOrdered_preservesEqualKeyOrder() {
        val items = LinkedList<Item>(
            listOf(
                Item(null, 0, 0, "null"),
                Item(0, 1, 1, "a"),
                Item(0, 1, 1, "b"),
                Item(1, 0, 0, "last")
            )
        )
        val expected = items.toList()
        sortOnlyIfOutOfOrder(items, comparator)
        assertEquals(expected, items)
    }

    @Test
    fun nullableElementsOnLinkedList_matchStableSort() {
        val nullableComparator = Comparator<Item?> { left, right ->
            when {
                left === right -> 0
                left == null -> -1
                right == null -> 1
                else -> comparator.compare(left, right)
            }
        }
        val items = LinkedList<Item?>(
            listOf(
                null,
                Item(1, 0, 2, "order"),
                Item(1, 0, 1, "equal-a"),
                Item(1, 0, 1, "equal-b"),
                Item(null, 0, 0, "null-order"),
                null
            )
        )
        val expected = items.sortedWith(nullableComparator)
        sortOnlyIfOutOfOrder(items, nullableComparator)
        assertEquals(expected, items)
    }
}
