package com.android.bilix.app.feature.download

import com.android.bilix.app.data.model.response.BangumiEpisode

internal data class BatchDownloadQueueResult(
    val addedCount: Int,
    val skippedExistingCount: Int,
    val failedCount: Int
)

internal suspend fun enqueueEpisodeDownloads(
    selected: List<BatchDownloadCandidate>,
    episodes: List<BangumiEpisode>,
    unavailableReason: String = "未取得完整音视频流",
    alreadyQueued: (String, Long) -> Boolean = { bvid, cid ->
        DownloadManager.getVideoTask(bvid, cid)?.isFailed == false
    },
    addTasks: suspend (List<DownloadTask>) -> Pair<Int, Int> = DownloadManager::addTasks,
    buildTask: suspend (BatchDownloadCandidate, BangumiEpisode) -> DownloadTask?,
): FeedBatchDownloadReport {
    // 同一剧集可能出现在多个分节，保留原 firstOrNull 的首条匹配。
    val byMedia = HashMap<Pair<String, Long>, BangumiEpisode>()
    for (episode in episodes) {
        val bvid = episode.bvid.ifBlank { "ep${episode.id}" }
        byMedia.putIfAbsent(bvid to episode.cid, episode)
    }
    val tasks = mutableListOf<DownloadTask>()
    val failures = mutableListOf<FeedDownloadFailure>()
    var skipped = 0
    for (candidate in selected) {
        val episode = byMedia[candidate.bvid to candidate.cid]
        if (episode == null) {
            failures += FeedDownloadFailure(candidate.label, "未匹配到剧集信息")
        } else if (alreadyQueued(candidate.bvid, candidate.cid)) {
            skipped++
        } else {
            val task = buildTask(candidate, episode)
            if (task == null) failures += FeedDownloadFailure(candidate.label, unavailableReason)
            else tasks += task
        }
    }
    val (added, duplicates) = addTasks(tasks)
    return FeedBatchDownloadReport(BatchDownloadQueueResult(added, skipped + duplicates, failures.size), failures)
}

internal fun summarizeBatchDownloadQueueResult(
    result: BatchDownloadQueueResult
): String {
    val segments = buildList {
        if (result.addedCount > 0) add("已加入 ${result.addedCount} 个任务")
        if (result.skippedExistingCount > 0) add("${result.skippedExistingCount} 个已存在")
        if (result.failedCount > 0) add("${result.failedCount} 个失败")
    }
    return segments.joinToString("，").ifBlank { "未加入任何任务" }
}
