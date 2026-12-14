package com.android.bilix.app.feature.download

import com.android.bilix.app.data.model.response.BangumiEpisode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class BatchDownloadQueuePolicyTest {

    @Test
    fun episodeQueueKeepsFirstMatchAndCountsBothKindsOfDuplicate() = runTest {
        val first = BangumiEpisode(id = 1L, bvid = "BV1", cid = 3L)
        val episodes = listOf(
            first, first.copy(id = 2L), first.copy(id = 3L, cid = 4L),
            BangumiEpisode(id = 4L, cid = 5L), first.copy(id = 5L, bvid = "BV2"),
        )
        fun part(bvid: String, cid: Long) = BatchDownloadCandidate(
            id = "$bvid#$cid", bvid = bvid, cid = cid, title = "测试", label = "$bvid-$cid",
            cover = "", ownerName = "", selected = true,
        )
        val resolved = mutableListOf<Long>()
        val report = enqueueEpisodeDownloads(
            selected = listOf(
                part("ep4", 5L), part("missing", 3L), part("BV1", 4L), part("BV1", 3L), part("BV2", 3L),
            ),
            episodes = episodes,
            unavailableReason = "无法下载",
            alreadyQueued = { _, cid -> cid == 4L },
            addTasks = { tasks ->
                assertEquals(listOf("ep4", "BV1"), tasks.map { it.bvid })
                1 to 1
            },
        ) { part, episode ->
            resolved += episode.id
            if (episode.id == 5L) null else DownloadTask(
                bvid = part.bvid, cid = part.cid, title = part.title,
                cover = "", ownerName = "", ownerFace = "", duration = 0,
                quality = 80, qualityDesc = "高清", videoUrl = "", audioUrl = "",
            )
        }
        assertEquals(listOf(4L, 1L, 5L), resolved)
        assertEquals(BatchDownloadQueueResult(1, 2, 2), report.result)
        assertEquals(listOf(
            FeedDownloadFailure("missing-3", "未匹配到剧集信息"),
            FeedDownloadFailure("BV2-3", "无法下载"),
        ), report.failures)
    }

    @Test
    fun summarizeBatchDownloadQueueResult_formatsAddedSkippedAndFailedCounts() {
        assertEquals(
            "已加入 3 个任务，1 个已存在，2 个失败",
            summarizeBatchDownloadQueueResult(
                BatchDownloadQueueResult(
                    addedCount = 3,
                    skippedExistingCount = 1,
                    failedCount = 2
                )
            )
        )
    }

    @Test
    fun summarizeBatchDownloadQueueResult_hidesZeroCountSegments() {
        assertEquals(
            "已加入 2 个任务",
            summarizeBatchDownloadQueueResult(
                BatchDownloadQueueResult(
                    addedCount = 2,
                    skippedExistingCount = 0,
                    failedCount = 0
                )
            )
        )
    }
}
