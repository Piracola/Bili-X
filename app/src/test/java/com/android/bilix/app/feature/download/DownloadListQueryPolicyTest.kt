package com.android.bilix.app.feature.download

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class DownloadListQueryPolicyTest {

    @Test
    fun sortingKeepsTheSourceOrderAndReturnsAnIndependentSnapshot() {
        val older = sampleTask("BV1", title = "clip one", createdAt = 1L)
        val newer = sampleTask("BV2", title = "clip two", createdAt = 2L)
        val tasks = mutableListOf(older, newer)
        for (query in listOf("", "clip")) {
            val sorted = filterAndSortDownloadTasks(tasks, query, DownloadListSortOrder.RECENT_FIRST)
            assertEquals(listOf(older, newer), tasks)
            tasks.clear()
            assertEquals(listOf(newer, older), sorted)
            tasks.addAll(listOf(older, newer))
        }
    }

    private fun sampleTask(
        bvid: String,
        cid: Long = 1L,
        title: String,
        ownerName: String = "测试UP",
        duration: Int = 120,
        quality: Int = 80,
        qualityDesc: String = "1080P",
        status: DownloadStatus = DownloadStatus.COMPLETED,
        fileSize: Long = 10_000L,
        downloadedSize: Long = 0L,
        createdAt: Long = 1_000L,
        episodeLabel: String? = null,
        groupTitle: String? = null,
        episodeSortIndex: Int = 0,
        isAudioOnly: Boolean = false,
        assets: List<DownloadAssetState> = emptyList(),
    ) = DownloadTask(
        bvid = bvid,
        cid = cid,
        title = title,
        episodeLabel = episodeLabel,
        groupTitle = groupTitle,
        episodeSortIndex = episodeSortIndex,
        cover = "",
        ownerName = ownerName,
        ownerFace = "",
        duration = duration,
        quality = quality,
        qualityDesc = qualityDesc,
        videoUrl = "",
        audioUrl = "",
        status = status,
        fileSize = fileSize,
        downloadedSize = downloadedSize,
        createdAt = createdAt,
        isAudioOnly = isAudioOnly,
        assets = assets,
    )

    @Test
    fun searchMatchesTitlePinyinOwnerEpisodeBvidQualityAndAudio() {
        val videoTask = sampleTask(
            bvid = "BV1AbC23456",
            title = "深度学习入门指南",
            ownerName = "李沐老师",
            episodeLabel = "第3讲 卷积神经网络",
            groupTitle = "动手学AI合集",
            qualityDesc = "4K 超清",
        )
        val audioTask = sampleTask(
            bvid = "BV1Audio999",
            title = "雨声白噪音",
            ownerName = "助眠电台",
            qualityDesc = "Hi-Res",
            isAudioOnly = true,
        )

        assertTrue(matchesDownloadTaskQuery(videoTask, "   "))
        assertTrue(matchesDownloadTaskQuery(videoTask, "深度"))
        assertTrue(matchesDownloadTaskQuery(videoTask, "sdxx"))
        assertTrue(matchesDownloadTaskQuery(videoTask, "shenduxuexi"))
        assertTrue(matchesDownloadTaskQuery(videoTask, "limu"))
        assertTrue(matchesDownloadTaskQuery(videoTask, "卷积"))
        assertTrue(matchesDownloadTaskQuery(videoTask, "动手学"))
        assertTrue(matchesDownloadTaskQuery(videoTask, "bv1abc"))
        assertTrue(matchesDownloadTaskQuery(videoTask, "4k"))
        assertTrue(matchesDownloadTaskQuery(videoTask, "lm 4k"))
        assertFalse(matchesDownloadTaskQuery(videoTask, "lm 720p"))

        assertTrue(matchesDownloadTaskQuery(audioTask, "音频"))
        assertTrue(matchesDownloadTaskQuery(audioTask, "audio"))
        assertFalse(matchesDownloadTaskQuery(videoTask, "音频"))
    }

    @Test
    fun searchMatchesMultiWordQueryAcrossFields() {
        val matching = sampleTask(
            bvid = "BV1Kt9Coroutine",
            title = "Kotlin 协程实战",
            ownerName = "李沐老师",
            episodeLabel = "第3讲 结构化并发",
            groupTitle = "进阶课程合集",
            qualityDesc = "4K 超清",
        )
        val unrelated = sampleTask(
            bvid = "BV1Plain",
            title = "无关内容",
            ownerName = "其他UP",
            qualityDesc = "720P",
        )

        assertTrue(
            matchesDownloadTaskQuery(
                matching,
                "kotlin xcsz limu 第3讲 bv1kt 4k",
            )
        )
        assertTrue(matchesDownloadTaskQuery(matching, "  进阶课程   xcsz   4K  "))
        assertFalse(matchesDownloadTaskQuery(matching, "kotlin limu 720p"))
        assertEquals(
            listOf(matching.bvid),
            filterAndSortDownloadTasks(
                listOf(matching, unrelated),
                "kotlin limu 4k",
                DownloadListSortOrder.TITLE_ASC,
            ).map { it.bvid },
        )
    }

    @Test
    fun sortsByTimeSizeDurationTitleAndStatus() {
        val completedSmallOld = sampleTask(
            bvid = "BV1",
            title = "Beta 教程",
            duration = 600,
            status = DownloadStatus.COMPLETED,
            fileSize = 200L,
            createdAt = 100L,
        )
        val downloadingLarge = sampleTask(
            bvid = "BV2",
            title = "Alpha 概览",
            duration = 180,
            status = DownloadStatus.DOWNLOADING,
            fileSize = 0L,
            downloadedSize = 500L,
            createdAt = 200L,
            assets = listOf(
                DownloadAssetState(
                    kind = DownloadAssetKind.VIDEO,
                    status = DownloadAssetStatus.DOWNLOADING,
                    totalBytes = 1_000L,
                    downloadedBytes = 500L,
                )
            ),
        )
        val failedNewest = sampleTask(
            bvid = "BV3",
            title = "Gamma 实战",
            duration = 900,
            status = DownloadStatus.FAILED,
            fileSize = 0L,
            downloadedSize = 300L,
            createdAt = 300L,
        )
        val pausedMid = sampleTask(
            bvid = "BV4",
            title = "Alpha 概览",
            duration = 300,
            status = DownloadStatus.PAUSED,
            fileSize = 0L,
            downloadedSize = 50L,
            createdAt = 250L,
            episodeSortIndex = 2,
        )
        val all = listOf(completedSmallOld, downloadingLarge, failedNewest, pausedMid)

        assertEquals(
            listOf("BV3", "BV4", "BV2", "BV1"),
            filterAndSortDownloadTasks(all, "", DownloadListSortOrder.RECENT_FIRST).map { it.bvid },
        )
        assertEquals(
            listOf("BV1", "BV2", "BV4", "BV3"),
            filterAndSortDownloadTasks(all, "", DownloadListSortOrder.OLDEST_FIRST).map { it.bvid },
        )
        assertEquals(
            listOf("BV2", "BV3", "BV1", "BV4"),
            filterAndSortDownloadTasks(all, "", DownloadListSortOrder.SIZE_DESC).map { it.bvid },
        )
        assertEquals(
            listOf("BV3", "BV1", "BV4", "BV2"),
            filterAndSortDownloadTasks(all, "", DownloadListSortOrder.DURATION_DESC).map { it.bvid },
        )
        assertEquals(
            listOf("BV2", "BV4", "BV1", "BV3"),
            filterAndSortDownloadTasks(all, "", DownloadListSortOrder.TITLE_ASC).map { it.bvid },
        )
        assertEquals(
            listOf("BV2", "BV4", "BV3", "BV1"),
            filterAndSortDownloadTasks(all, "", DownloadListSortOrder.STATUS_FIRST).map { it.bvid },
        )
    }

    @Test
    fun sortOrderFromStorageKeyFallsBackToRecentFirst() {
        assertEquals(
            DownloadListSortOrder.SIZE_DESC,
            DownloadListSortOrder.fromStorageKey("size_desc"),
        )
        assertEquals(
            DownloadListSortOrder.RECENT_FIRST,
            DownloadListSortOrder.fromStorageKey("unknown_key"),
        )
        assertEquals(
            DownloadListSortOrder.RECENT_FIRST,
            DownloadListSortOrder.fromStorageKey(null),
        )
    }

    @Test
    fun selectionAllToggleOnlyAffectsVisibleCompletedItems() {
        val visible = setOf("a", "b")
        val initial = setOf("hidden", "a")

        val afterSelectAll = resolveDownloadSelectionAllToggle(visible, initial)
        assertEquals(setOf("hidden", "a", "b"), afterSelectAll)

        val afterClearVisible = resolveDownloadSelectionAllToggle(visible, afterSelectAll)
        assertEquals(setOf("hidden"), afterClearVisible)
    }

    @Test
    fun groupsMultiplePartsOfSameBvidInEpisodeOrderAndPreservesSingleItems() {
        val part2 = sampleTask(
            bvid = "BV_MULTI",
            cid = 202L,
            title = "周杰伦精选 - P2 以父之名",
            episodeLabel = "P2 以父之名",
            episodeSortIndex = 2,
            createdAt = 300L,
        )
        val solo = sampleTask(
            bvid = "BV_SOLO",
            cid = 301L,
            title = "独立视频",
            createdAt = 200L,
        )
        val part1 = sampleTask(
            bvid = "BV_MULTI",
            cid = 201L,
            title = "周杰伦精选 - P1 安静",
            episodeLabel = "P1 安静",
            episodeSortIndex = 1,
            createdAt = 100L,
        )

        val grouped = buildDownloadListEntries(listOf(part2, solo, part1), groupMultiPart = true)
        assertEquals(2, grouped.size)
        val firstGroup = grouped[0] as DownloadListEntry.MultiPartGroup
        assertEquals("BV_MULTI", firstGroup.bvid)
        assertEquals("周杰伦精选", firstGroup.groupTitle)
        assertEquals(listOf(201L, 202L), firstGroup.tasks.map { it.cid })
        assertEquals("BV_SOLO", (grouped[1] as DownloadListEntry.Single).task.bvid)

        val ungrouped = buildDownloadListEntries(listOf(part2, solo, part1), groupMultiPart = false)
        assertEquals(3, ungrouped.size)
        assertTrue(ungrouped.all { it is DownloadListEntry.Single })
    }

    @Test
    fun groupsCollectionEpisodesAcrossDifferentBvidsAndFiltersEntries() {
        val ep2 = sampleTask(
            bvid = "BV_EP2",
            cid = 2L,
            title = "第二章 实战",
            episodeLabel = "第二章 实战",
            groupTitle = "Kotlin 全套合集",
            episodeSortIndex = 2,
            status = DownloadStatus.DOWNLOADING,
            createdAt = 200L,
        ).copy(groupKey = "ugc:999")
        val ep1 = sampleTask(
            bvid = "BV_EP1",
            cid = 1L,
            title = "第一章 基础",
            episodeLabel = "第一章 基础",
            groupTitle = "Kotlin 全套合集",
            episodeSortIndex = 1,
            status = DownloadStatus.COMPLETED,
            createdAt = 100L,
        ).copy(groupKey = "ugc:999")
        val audioSolo = sampleTask(
            bvid = "BV_EP1",
            cid = 1L,
            title = "第一章 音频",
            isAudioOnly = true,
            status = DownloadStatus.COMPLETED,
            createdAt = 150L,
        ).copy(groupKey = "ugc:999:audio")

        val entries = buildDownloadListEntries(listOf(ep2, audioSolo, ep1), groupMultiPart = true)
        assertEquals(2, entries.size)
        val collectionGroup = entries[0] as DownloadListEntry.MultiPartGroup
        assertEquals("ugc:999", collectionGroup.groupKey)
        assertEquals("Kotlin 全套合集", collectionGroup.groupTitle)
        assertEquals("合集", collectionGroup.groupTypeBadge)
        assertTrue(collectionGroup.isCollectionGroup)
        assertEquals(listOf("BV_EP1", "BV_EP2"), collectionGroup.tasks.map { it.bvid })

        assertEquals(1, filterDownloadListEntries(entries, DownloadListFilterMode.GROUPS).size)
        assertEquals(1, filterDownloadListEntries(entries, DownloadListFilterMode.IN_PROGRESS).size)
        assertEquals(1, filterDownloadListEntries(entries, DownloadListFilterMode.AUDIO_ONLY).size)
    }

    @Test
    fun singleTaskStaysSingleWithGroupingEnabledOrDisabled() {
        val only = sampleTask(
            bvid = "BV_ONLY",
            cid = 42L,
            title = "只有一集 - P1 唯一",
            episodeLabel = "P1 唯一",
        )

        assertEquals(
            listOf(DownloadListEntry.Single(only)),
            buildDownloadListEntries(listOf(only), groupMultiPart = true),
        )
        assertEquals(
            listOf(DownloadListEntry.Single(only)),
            buildDownloadListEntries(listOf(only), groupMultiPart = false),
        )
    }

    @Test
    fun mixedGroupsKeepFirstOccurrencePositionAndSortInterleavedPartsByEpisodeLabel() {
        val leadingSingle = sampleTask("BV_LEAD", title = "置顶单集")
        val middleSingle = sampleTask("BV_MIDDLE", title = "中间单集")
        val trailingSingle = sampleTask("BV_TAIL", title = "尾部单集")
        fun part(group: String, cid: Long, label: String, created: Long) =
            sampleTask("BV_GROUP_$group", cid, "分组$group - $label", episodeLabel = label, createdAt = created)

        val entries = buildDownloadListEntries(
            listOf(
                leadingSingle,
                part("A", 103, "P3 收尾", 100),
                middleSingle,
                part("B", 202, "P2 下", 200),
                part("A", 101, "P1 开场", 500),
                trailingSingle,
                part("B", 201, "P1 上", 600),
                part("A", 102, "P2 中段", 300),
            ),
            groupMultiPart = true,
        )

        assertEquals(5, entries.size)
        assertEquals(DownloadListEntry.Single(leadingSingle), entries[0])
        val firstGroup = entries[1] as DownloadListEntry.MultiPartGroup
        assertEquals("BV_GROUP_A", firstGroup.bvid)
        assertEquals(listOf(101L, 102L, 103L), firstGroup.tasks.map { it.cid })
        assertEquals("分P", firstGroup.groupTypeBadge)
        assertFalse(firstGroup.isCollectionGroup)
        assertEquals(DownloadListEntry.Single(middleSingle), entries[2])
        val secondGroup = entries[3] as DownloadListEntry.MultiPartGroup
        assertEquals("BV_GROUP_B", secondGroup.bvid)
        assertEquals(listOf(201L, 202L), secondGroup.tasks.map { it.cid })
        assertEquals("分P", secondGroup.groupTypeBadge)
        assertEquals(DownloadListEntry.Single(trailingSingle), entries[4])
    }

    @Test
    fun sameGroupKeyAcrossDifferentBvidsMarksCollectionWithoutCollectionPrefix() {
        val second = sampleTask(
            bvid = "BV_TWO",
            cid = 22L,
            title = "跨BV合集 - 第2集",
            episodeLabel = "第2集",
            episodeSortIndex = 2,
            createdAt = 200L,
        ).copy(groupKey = "shared:7")
        val first = sampleTask(
            bvid = "BV_ONE",
            cid = 11L,
            title = "跨BV合集 - 第1集",
            episodeLabel = "第1集",
            episodeSortIndex = 1,
            createdAt = 100L,
        ).copy(groupKey = "shared:7")

        val entries = buildDownloadListEntries(listOf(second, first), groupMultiPart = true)

        assertEquals(1, entries.size)
        val group = entries.single() as DownloadListEntry.MultiPartGroup
        assertEquals("shared:7", group.groupKey)
        assertEquals("BV_ONE", group.bvid)
        assertEquals(listOf("BV_ONE", "BV_TWO"), group.tasks.map { it.bvid })
        assertEquals("合集", group.groupTypeBadge)
        assertTrue(group.isCollectionGroup)
    }

    @Test
    fun groupTypeBadgeChoosesAudioCourseAndEpisodeBeforeCollection() {
        fun parts(bvid: String) = (1..2).map { index ->
            sampleTask(bvid, index.toLong(), "第${index}集", episodeSortIndex = index)
        }
        val audio = parts("BV_AUDIO").map { it.copy(isAudioOnly = true) }
        val course = parts("BV_COURSE").map { it.copy(isCourse = it.cid == 1L, pgcSeasonId = 88L) }
        val episodes = parts("BV_PGC").map { it.copy(pgcSeasonId = 99L) }
        val groups = buildDownloadListEntries(audio + course + episodes, groupMultiPart = true)
            .filterIsInstance<DownloadListEntry.MultiPartGroup>()

        assertEquals(3, groups.size)
        assertEquals("音频", groups[0].groupTypeBadge)
        assertEquals("课程", groups[1].groupTypeBadge)
        assertEquals("剧集", groups[2].groupTypeBadge)
        assertTrue(groups[1].isCollectionGroup)
        assertTrue(groups[2].isCollectionGroup)
    }

    @Test
    fun groupFilterRetainsMatchingPartWhenGroupingIsDisabledAndSiblingIsOutsideSearch() {
        val first = sampleTask(bvid = "BVparts", cid = 1L, title = "导论")
        val second = sampleTask(bvid = first.bvid, cid = 2L, title = "进阶")
        val single = sampleTask(bvid = "BVsingle", title = "独立稿件")
        val entries = buildDownloadListEntries(listOf(first, single), groupMultiPart = false)

        val filtered = filterDownloadListEntries(
            entries,
            DownloadListFilterMode.GROUPS,
            allTasks = listOf(first, second, single),
        )

        assertEquals(listOf(DownloadListEntry.Single(first)), filtered)
    }

    @Test
    fun videoLookupPrefersCompletedThenActiveThenRecencyAndKeepsFirstTie() {
        val complete = sampleTask("BV1", title = "原任务")
        val active = complete.copy(status = DownloadStatus.MERGING, createdAt = 2000L)
        val failed = complete.copy(status = DownloadStatus.FAILED, createdAt = 3000L)
        val paused = complete.copy(status = DownloadStatus.PAUSED)
        val unrelated = listOf(complete.copy(isAudioOnly = true), complete.copy(cid = 2L), complete.copy(bvid = "BV2"))
        fun pick(vararg tasks: DownloadTask) = resolveVideoDownloadTask(unrelated + tasks, "BV1", 1L)
        assertEquals(null, pick())
        assertSame(complete, pick(failed, active, complete, complete.copy(quality = 64)))
        assertSame(active, pick(failed, active, active.copy(status = DownloadStatus.DOWNLOADING)))
        assertSame(failed, pick(paused, failed))
    }

    @Test
    fun resolveMostRecentOfflineResumeTask_prefersMostRecentlyPlayedPlayableTask() {
        val olderWatched = sampleTask(
            bvid = "BV_OLD",
            cid = 1L,
            title = "旧视频",
            status = DownloadStatus.COMPLETED,
        ).copy(lastPlaybackPositionMs = 90_000L, lastPlayedAt = 100L)
        val recentWatched = sampleTask(
            bvid = "BV_NEW",
            cid = 2L,
            title = "刚看一半",
            status = DownloadStatus.COMPLETED,
        ).copy(lastPlaybackPositionMs = 20_000L, lastPlayedAt = 500L)
        val barelyStarted = sampleTask(
            bvid = "BV_SHORT",
            cid = 3L,
            title = "刚点开",
            status = DownloadStatus.COMPLETED,
        ).copy(lastPlaybackPositionMs = 1_500L, lastPlayedAt = 999L)

        val picked = resolveMostRecentOfflineResumeTask(
            tasks = listOf(olderWatched, barelyStarted, recentWatched),
            isPlayable = { true },
        )

        assertEquals("BV_NEW", picked?.bvid)
    }
}
