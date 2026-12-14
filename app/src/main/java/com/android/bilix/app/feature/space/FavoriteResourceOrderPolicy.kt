package com.android.bilix.app.feature.space

import com.android.bilix.app.data.model.response.FavoriteData

internal val FavoriteData.orderKey: String get() = "$id:$type"

internal fun moveFavoriteResource(items: List<FavoriteData>, from: String, to: String): List<FavoriteData> {
    val source = items.indexOfFirst { it.orderKey == from }
    val target = items.indexOfFirst { it.orderKey == to }
    if (source < 0 || target < 0 || source == target) return items
    return items.toMutableList().apply { add(target, removeAt(source)) }
}

/** 每个操作为“前一项ID:类型:移动项ID:类型”；0:0 表示移到开头，保留未加载内容。 */
internal fun favoriteResourceOrderPayload(original: List<FavoriteData>, draft: List<FavoriteData>): String {
    val remaining = original.mapTo(LinkedHashSet()) { it.orderKey }
    val target = draft.mapTo(LinkedHashSet()) { it.orderKey }
    require(original.size == remaining.size && draft.size == target.size)
    require(remaining == target) { "收藏内容已变化，请重新读取" }
    require(draft.all { it.id > 0L && it.type > 0 }) { "收藏内容身份无效" }
    // 目标前缀已就位，其余项仍按原序排列。只需判断下一项是否在剩余队首。
    return buildList {
        var previous = "0:0"
        for (key in target) {
            if (remaining.first() != key) add("$previous:$key")
            remaining.remove(key)
            previous = key
        }
    }.joinToString(",")
}
