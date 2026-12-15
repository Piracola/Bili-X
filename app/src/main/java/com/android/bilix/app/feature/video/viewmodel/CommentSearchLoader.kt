package com.android.bilix.app.feature.video.viewmodel

import com.android.bilix.app.data.model.response.CommentMainListContinuation
import com.android.bilix.app.data.model.response.ReplyData
import com.android.bilix.app.data.model.response.ReplyItem
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal data class CommentSearchLoadResult(
    val replies: List<ReplyItem>,
    val totalCount: Int,
    val loadedCount: Int,
    val isComplete: Boolean,
    val error: String? = null,
)

/** 有界、顺序拉取根评论及每楼回复；上限和异常都保留部分结果，不冒充完整结果。 */
internal suspend fun loadCommentSearchReplies(
    maxRequests: Int = 300,
    loadMain: suspend (Int, CommentMainListContinuation?) -> Result<ReplyData>,
    loadThread: suspend (Long, String?) -> Result<ReplyData>,
    onProgress: (CommentSearchLoadResult) -> Unit = {},
): CommentSearchLoadResult {
    val roots = persistentListOf<ReplyItem>().builder()
    val rootIndex = HashMap<Long, Int>()
    var totalCount = 0
    var loadedCount = 0
    var requests = 0
    fun snapshot(complete: Boolean = false, error: String? = null) =
        CommentSearchLoadResult(roots.build(), totalCount, loadedCount, complete, error)

    // 重复 rpid 保留首次出现的位置，值取最后一次。
    fun put(
        list: PersistentList.Builder<ReplyItem>,
        index: MutableMap<Long, Int>,
        item: ReplyItem,
    ): ReplyItem? {
        val at = index[item.rpid]
        if (at != null) return list.set(at, item)
        index[item.rpid] = list.size
        list.add(item)
        return null
    }

    fun putRoot(item: ReplyItem) {
        val previous = put(roots, rootIndex, item)
        loadedCount += if (previous == null) 1 + item.replies.orEmpty().size
        else item.replies.orEmpty().size - previous.replies.orEmpty().size
    }

    try {
        var page = 1
        var continuation: CommentMainListContinuation? = null
        while (true) {
            currentCoroutineContext().ensureActive()
            if (requests >= maxRequests) return snapshot()
            requests++
            val data = loadMain(page, continuation).getOrThrow()
            currentCoroutineContext().ensureActive()
            totalCount = maxOf(totalCount, data.getAllCount())
            if (page == 1) {
                data.collectTopReplies().forEach(::putRoot)
                data.hots.orEmpty().forEach(::putRoot)
            }
            data.replies.orEmpty().forEach(::putRoot)
            onProgress(snapshot())
            if (data.cursor.isEnd) break
            val next = requireNotNull(data.mainListContinuation) { "主评论缺少后续游标" }
            require(next != continuation) { "主评论分页游标未前进" }
            continuation = next
            page++
        }
        for (position in 0 until roots.size) {
            val root = roots[position]
            if (maxOf(root.count, root.rcount, root.replies.orEmpty().size) <= 0) continue
            val children = persistentListOf<ReplyItem>().builder()
            val childIndex = HashMap<Long, Int>()
            root.replies.orEmpty().forEach { put(children, childIndex, it) }
            var counted = root.replies.orEmpty().size
            var offset: String? = null
            while (true) {
                currentCoroutineContext().ensureActive()
                if (requests >= maxRequests) return snapshot()
                requests++
                val data = loadThread(root.rpid, offset).getOrThrow()
                currentCoroutineContext().ensureActive()
                data.replies.orEmpty().forEach { put(children, childIndex, it) }
                val merged = children.build()
                loadedCount += merged.size - counted
                counted = merged.size
                roots[position] = root.copy(replies = merged)
                onProgress(snapshot())
                if (data.cursor.isEnd) break
                val next = data.grpcNextOffset.takeIf { it.isNotBlank() }
                require(next != null && next != offset) { "楼中楼缺少有效的后续游标" }
                offset = next
            }
        }
        return snapshot(complete = true)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        return snapshot(error = e.message ?: "评论加载失败，请稍后重试")
    }
}
