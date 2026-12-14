package com.android.bilix.app.feature.video.danmaku

import com.android.bilix.app.danmaku.parser.*

import com.android.bilix.app.danmaku.engine.DanmakuItem
import android.util.Log

/**
 * 弹幕合并工具
 *
 * 用于合并短时间内出现的重复弹幕，减少屏幕遮挡
 */
object DanmakuMerger {
    private const val TAG = "DanmakuMerger"

    /**
     * 合并重复弹幕
     *
     * @param list 原始弹幕列表 (必须已按时间排序)
     * @param intervalMs 以每批首条为起点的固定时间窗口 (毫秒)，默认 15000ms
     * @param countThreshold 显示 xN 计数的最小重复数，默认 2
     * @return Pair(标准弹幕列表, 高级合并弹幕列表)
     *         标准弹幕继续在原层渲染；不再将重复弹幕转换为黄色高级弹幕。
     */
    fun merge(
        list: List<DanmakuItem>,
        intervalMs: Long = 15_000,
        countThreshold: Int = 2,
        suppressThreshold: Int = 0,
        mergeIntoSingle: Boolean = true,
    ): Pair<List<DanmakuItem>, List<AdvancedDanmakuData>> {
        if (list.isEmpty()) return Pair(list, emptyList())
        val normalizedCountThreshold = countThreshold.coerceAtLeast(2)
        val normalizedSuppressThreshold = suppressThreshold.coerceAtLeast(0)

        val standardList = mutableListOf<DanmakuItem>()
        var mergedCount = 0
        for (items in list.groupBy { it.text }.values) {
            // 只出现一次的文本不参与抑制。
            if (items.size == 1) {
                standardList.add(items.first())
                continue
            }

            var start = 0
            while (start < items.size) {
                val first = items[start]
                var end = start + 1
                while (end < items.size && items[end].showAtTime - first.showAtTime <= intervalMs) {
                    end++
                }
                val count = end - start
                mergedCount += count - 1
                if (normalizedSuppressThreshold == 0 || count < normalizedSuppressThreshold) {
                    if (mergeIntoSingle && count > 1) {
                        val likes = (start until end).sumOf { items[it].likeCount }
                        standardList.add(combineBatch(first, count, likes, normalizedCountThreshold))
                    } else {
                        for (index in start until end) standardList.add(items[index])
                    }
                }
                start = end
            }
        }

        // 同时弹幕保持按文本首次出现的组序。
        standardList.sortBy { it.showAtTime }

        Log.d(TAG, "Merged result: ${standardList.size} standard. Reduced $mergedCount items.")

        return Pair(standardList, emptyList())
    }
    
    private fun combineBatch(
        base: DanmakuItem,
        count: Int,
        likes: Long,
        countThreshold: Int,
    ): DanmakuItem {
        val mergedText = base.copy().also { it.duplicateCount = count }
        mergedText.mergedOriginalText = base.mergedOriginalText ?: base.text
        mergedText.likeCount = likes
        mergedText.text = if (count >= countThreshold) {
            "${base.text} x$count"
        } else {
            base.text
        }
        mergedText.showAtTime = base.showAtTime
        mergedText.textColor = base.textColor
        mergedText.textSizeScale = base.textSizeScale
        mergedText.textSize = base.textSize
        mergedText.layerType = base.layerType
        mergedText.typeface = base.typeface
            
        return mergedText
    }
}
