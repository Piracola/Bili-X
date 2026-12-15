package com.android.bilix.app.feature.space

import androidx.paging.PagingSource
import com.android.bilix.app.core.paging.ForwardPage
import com.android.bilix.app.core.paging.ForwardPagingSource
import com.android.bilix.app.data.model.response.FavoriteInfo
import com.android.bilix.app.data.model.response.VideoItem
import kotlin.random.Random

internal const val FAVORITE_RANDOM_BATCH_PAGE_COUNT = 2

internal data class FavoriteRandomPageSlot(val mediaId: Long, val pageNumber: Int)
internal data class CollectionDetailPageKey(val serverPage: Int? = null)
internal data class CollectionDetailServerPage(
    val items: List<VideoItem>,
    val hasMore: Boolean,
    val info: FavoriteInfo? = null,
    val invalidCount: Int = 0,
)
internal data class CollectionDetailPageChunk(val number: Int, val page: CollectionDetailServerPage)

private class RandomBatch<T>(val page: CollectionDetailServerPage, val cursor: Int, val lastSlot: T?)

/** 按已洗牌页序串行读取一批分页：空页不占批额，跨页去重后整批打乱；读取失败时已读集合保持不变。 */
private suspend fun <T> loadRandomBatch(
    order: List<T>,
    cursor: Int,
    batchPages: Int,
    seen: MutableSet<String>,
    random: Random,
    load: suspend (T) -> CollectionDetailServerPage,
): RandomBatch<T> {
    val batchSeen = mutableSetOf<String>()
    val items = mutableListOf<VideoItem>()
    var invalidCount = 0
    var collectedPages = 0
    var lastSlot: T? = null
    var next = cursor
    while (next < order.size && collectedPages < batchPages) {
        val slot = order[next++]
        val response = load(slot)
        lastSlot = slot
        invalidCount += response.invalidCount
        val collectedBefore = items.size
        response.items.forEach { item ->
            val itemKey = item.bvid.ifBlank { item.id.toString() }
            if (itemKey !in seen && batchSeen.add(itemKey)) items += item
        }
        if (items.size > collectedBefore) collectedPages += 1
    }
    items.shuffle(random)
    seen += batchSeen
    return RandomBatch(
        CollectionDetailServerPage(items = items, hasMore = next < order.size, invalidCount = invalidCount),
        next,
        lastSlot,
    )
}

/** 最早优先先读取收藏夹总数，再从末页向前翻页；随机漫游将全部分页洗牌后按批预加载并页内打乱。 */
internal fun collectionDetailPagingSource(
    ordinaryFavorite: Boolean,
    oldestFirst: Boolean,
    randomBrowse: Boolean = false,
    randomBatchPageCount: Int = FAVORITE_RANDOM_BATCH_PAGE_COUNT,
    random: Random = Random.Default,
    loadPage: suspend (Int) -> CollectionDetailServerPage,
): PagingSource<CollectionDetailPageKey, CollectionDetailPageChunk> {
    val seen = mutableSetOf<String>()
    var randomPageOrder: List<Int>? = null
    var cachedFirstPage: CollectionDetailServerPage? = null
    val effectiveBatchPages = randomBatchPageCount.coerceAtLeast(1)
    return ForwardPagingSource(CollectionDetailPageKey()) { key ->
        if (ordinaryFavorite && randomBrowse) {
            val initial = key.serverPage == null
            val firstPage = if (initial) loadPage(1) else cachedFirstPage
            val header = if (initial) requireNotNull(firstPage?.info) { "无法获取收藏夹信息" } else null
            val order = if (initial) {
                (1..favoriteLastServerPage(requireNotNull(header).media_count)).toList().shuffled(random)
            } else {
                checkNotNull(randomPageOrder) { "随机漫游页序未初始化" }
            }
            val batch = loadRandomBatch(order, key.serverPage ?: 0, effectiveBatchPages, seen, random) { pageNumber ->
                if (pageNumber == 1 && firstPage != null) firstPage else loadPage(pageNumber)
            }
            if (initial) {
                randomPageOrder = order
                cachedFirstPage = firstPage
            }
            val chunk = CollectionDetailPageChunk(batch.lastSlot ?: 1, batch.page.copy(info = header))
            return@ForwardPagingSource ForwardPage(
                items = listOf(chunk),
                nextKey = CollectionDetailPageKey(batch.cursor).takeIf { batch.page.hasMore },
            )
        }
        val initial = key.serverPage == null
        var number = key.serverPage ?: 1
        val first = loadPage(number)
        val header = if (initial && ordinaryFavorite) requireNotNull(first.info) { "无法获取收藏夹信息" } else null
        if (initial && oldestFirst) number = favoriteLastServerPage(requireNotNull(header).media_count)
        val response = if (number == (key.serverPage ?: 1)) first else loadPage(number)
        val items = (if (oldestFirst) response.items.asReversed() else response.items)
            .filter { seen.add(it.bvid.ifBlank { it.id.toString() }) }
        val more = items.isNotEmpty() && if (oldestFirst) number > 1 else response.hasMore
        val chunk = CollectionDetailPageChunk(number, response.copy(items = items, info = header ?: response.info, hasMore = more))
        ForwardPage(listOf(chunk), if (more) CollectionDetailPageKey(number + if (oldestFirst) -1 else 1) else null)
    }
}

/** 跨收藏夹随机漫游：将所有非空收藏夹的 (mediaId, pn) 统一洗牌，按批串行预加载并跨夹去重。 */
internal fun favoriteRandomAllPagingSource(
    randomBatchPageCount: Int = FAVORITE_RANDOM_BATCH_PAGE_COUNT,
    random: Random = Random.Default,
    loadFolders: suspend () -> List<Pair<Long, Int>>,
    loadSlot: suspend (FavoriteRandomPageSlot) -> CollectionDetailServerPage,
): PagingSource<CollectionDetailPageKey, CollectionDetailPageChunk> {
    val seen = mutableSetOf<String>()
    var randomSlots: List<FavoriteRandomPageSlot>? = null
    val effectiveBatchPages = randomBatchPageCount.coerceAtLeast(1)
    return ForwardPagingSource(CollectionDetailPageKey()) { key ->
        val initial = key.serverPage == null
        var expectedCount: Int? = null
        val slots = if (initial) {
            val folders = loadFolders().filter { (mediaId, count) -> mediaId > 0L && count > 0 }
            expectedCount = folders.sumOf { it.second }
            folders.flatMap { (mediaId, count) ->
                (1..favoriteLastServerPage(count)).map { pn -> FavoriteRandomPageSlot(mediaId, pn) }
            }.shuffled(random)
        } else {
            checkNotNull(randomSlots) { "跨收藏夹随机队列未初始化" }
        }
        val batch = loadRandomBatch(slots, key.serverPage ?: 0, effectiveBatchPages, seen, random, loadSlot)
        if (initial) randomSlots = slots
        val chunk = CollectionDetailPageChunk(
            number = batch.cursor.coerceAtLeast(1),
            page = batch.page.copy(info = expectedCount?.let { FavoriteInfo(media_count = it) }),
        )
        ForwardPage(
            items = listOf(chunk),
            nextKey = CollectionDetailPageKey(batch.cursor).takeIf { batch.page.hasMore },
        )
    }
}
