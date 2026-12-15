package com.android.bilix.app.feature.download

import com.android.bilix.app.core.util.PinyinUtils
import java.text.Collator
import java.util.Locale

internal enum class DownloadListFilterMode(
    val label: String,
) {
    ALL("全部"),
    IN_PROGRESS("进行中"),
    COMPLETED("已完成"),
    GROUPS("合集/分P"),
    AUDIO_ONLY("纯音频"),
}

internal enum class DownloadListSortOrder(
    val storageKey: String,
    val label: String,
) {
    RECENT_FIRST("recent_first", "最近缓存"),
    OLDEST_FIRST("oldest_first", "最早缓存"),
    SIZE_DESC("size_desc", "文件从大到小"),
    DURATION_DESC("duration_desc", "时长从长到短"),
    TITLE_ASC("title_asc", "标题 A-Z"),
    STATUS_FIRST("status_first", "下载中优先"),
    ;

    companion object {
        fun fromStorageKey(raw: String?): DownloadListSortOrder {
            return entries.firstOrNull { it.storageKey == raw } ?: RECENT_FIRST
        }
    }
}

internal fun resolveDownloadTaskSortSizeBytes(task: DownloadTask): Long {
    if (task.fileSize > 0L) return task.fileSize
    val assetBytes = task.assets.sumOf { asset ->
        maxOf(asset.totalBytes, asset.downloadedBytes, 0L)
    }
    return maxOf(task.downloadedSize.coerceAtLeast(0L), assetBytes)
}

internal fun resolveDownloadStatusSortRank(status: DownloadStatus): Int = when (status) {
    DownloadStatus.DOWNLOADING,
    DownloadStatus.MERGING -> 0
    DownloadStatus.QUEUED,
    DownloadStatus.PENDING -> 1
    DownloadStatus.PAUSED -> 2
    DownloadStatus.FAILED -> 3
    DownloadStatus.COMPLETED -> 4
}

private val downloadTaskQuerySeparator = Regex("\\s+")

private fun tokenizeDownloadTaskQuery(query: String): List<String> =
    query.trim().split(downloadTaskQuerySeparator).filter { it.isNotEmpty() }

internal fun matchesDownloadTaskQuery(
    task: DownloadTask,
    query: String,
): Boolean = matchesDownloadTaskTokens(task, tokenizeDownloadTaskQuery(query))

private fun matchesDownloadTaskTokens(
    task: DownloadTask,
    tokens: List<String>,
): Boolean {
    if (tokens.isEmpty()) return true
    return tokens.all { token -> matchesDownloadTaskToken(task, token) }
}

private fun matchesDownloadTaskToken(
    task: DownloadTask,
    token: String,
): Boolean {
    if (PinyinUtils.matches(task.title, token)) return true
    if (task.ownerName.isNotBlank() && PinyinUtils.matches(task.ownerName, token)) return true
    val episodeLabel = task.episodeLabel
    if (!episodeLabel.isNullOrBlank() && PinyinUtils.matches(episodeLabel, token)) return true
    val groupTitle = task.groupTitle
    if (!groupTitle.isNullOrBlank() && PinyinUtils.matches(groupTitle, token)) return true
    if (task.bvid.contains(token, ignoreCase = true)) return true
    if (task.qualityDesc.contains(token, ignoreCase = true)) return true
    if (task.isAudioOnly && (PinyinUtils.matches("音频", token) || "audio".contains(token, ignoreCase = true))) {
        return true
    }
    return false
}

internal fun filterAndSortDownloadTasks(
    tasks: Collection<DownloadTask>,
    query: String,
    sortOrder: DownloadListSortOrder,
): List<DownloadTask> {
    val filtered = if (query.isBlank()) {
        tasks.toMutableList()
    } else {
        val tokens = tokenizeDownloadTaskQuery(query)
        tasks.filterTo(mutableListOf<DownloadTask>()) { task -> matchesDownloadTaskTokens(task, tokens) }
    }
    if (filtered.size <= 1) return filtered
    filtered.sortWith(resolveDownloadTaskComparator(sortOrder))
    return filtered
}

private fun resolveDownloadTaskComparator(
    sortOrder: DownloadListSortOrder,
): Comparator<DownloadTask> {
    return when (sortOrder) {
        DownloadListSortOrder.RECENT_FIRST -> compareByDescending<DownloadTask> { it.createdAt }
            .thenBy { it.episodeSortIndex }
            .thenBy { it.id }

        DownloadListSortOrder.OLDEST_FIRST -> compareBy<DownloadTask> { it.createdAt }
            .thenBy { it.episodeSortIndex }
            .thenBy { it.id }

        DownloadListSortOrder.SIZE_DESC -> compareByDescending<DownloadTask> { resolveDownloadTaskSortSizeBytes(it) }
            .thenByDescending { it.createdAt }
            .thenBy { it.id }

        DownloadListSortOrder.DURATION_DESC -> compareByDescending<DownloadTask> { it.duration }
            .thenByDescending { it.createdAt }
            .thenBy { it.id }

        DownloadListSortOrder.TITLE_ASC -> {
            val collator = Collator.getInstance(Locale.CHINA)
            Comparator<DownloadTask> { a, b ->
                val titleCompare = collator.compare(a.title.trim(), b.title.trim())
                if (titleCompare != 0) return@Comparator titleCompare
                val episodeCompare = a.episodeSortIndex.compareTo(b.episodeSortIndex)
                if (episodeCompare != 0) return@Comparator episodeCompare
                val timeCompare = b.createdAt.compareTo(a.createdAt)
                if (timeCompare != 0) return@Comparator timeCompare
                a.id.compareTo(b.id)
            }
        }

        DownloadListSortOrder.STATUS_FIRST -> compareBy<DownloadTask> { resolveDownloadStatusSortRank(it.status) }
            .thenByDescending { it.createdAt }
            .thenBy { it.episodeSortIndex }
            .thenBy { it.id }
    }
}

internal sealed interface DownloadListEntry {
    val key: String
    val tasks: List<DownloadTask>

    data class Single(val task: DownloadTask) : DownloadListEntry {
        override val key: String get() = task.id
        override val tasks: List<DownloadTask> get() = listOf(task)
    }

    data class MultiPartGroup(
        val bvid: String,
        val groupTitle: String,
        override val tasks: List<DownloadTask>,
        val groupKey: String = bvid,
        val isCollectionGroup: Boolean = false,
        val groupTypeBadge: String = "分P",
    ) : DownloadListEntry {
        override val key: String get() = "group_$groupKey"
        val primaryTask: DownloadTask get() = tasks.first()
    }
}

internal fun resolveDownloadGroupBucketKey(task: DownloadTask): String? {
    val explicit = task.groupKey?.trim()?.takeIf { it.isNotEmpty() }
    val base = explicit ?: task.bvid.trim().takeIf { it.isNotEmpty() }?.let { "bvid:$it" } ?: return null
    return if (task.isAudioOnly && !base.endsWith(":audio") && !base.startsWith("bangumi-audio:")) {
        "$base:audio"
    } else {
        base
    }
}

internal fun resolveMultiPartGroupTitle(tasks: List<DownloadTask>): String {
    val explicit = tasks.firstNotNullOfOrNull { it.groupTitle?.trim()?.takeIf(String::isNotEmpty) }
    if (explicit != null) return explicit
    val first = tasks.firstOrNull() ?: return ""
    val rawTitle = first.title.trim()
    val label = first.episodeLabel?.trim().orEmpty()
    if (label.isNotEmpty()) {
        for (separator in listOf(" - ", " · ")) {
            val suffix = "$separator$label"
            if (rawTitle.endsWith(suffix) && rawTitle.length > suffix.length) {
                return rawTitle.removeSuffix(suffix).trim()
            }
        }
    }
    return rawTitle
}

/**
 * 将同一合集、课程或同一 BV 号下的多个分P任务合并为单个分组条目；单集单P视频保持独立卡片。
 * 分组在列表中的位置保持其首个任务在当前排序下的位置，组内按集数/分P序号升序排列。
 */
internal fun buildDownloadListEntries(
    tasks: List<DownloadTask>,
    groupMultiPart: Boolean,
): List<DownloadListEntry> {
    if (!groupMultiPart || tasks.size <= 1) {
        return tasks.map(DownloadListEntry::Single)
    }
    val bucketKeys = ArrayList<String?>(tasks.size)
    val groupedByBucket = LinkedHashMap<String, MutableList<DownloadTask>>()
    tasks.forEach { task ->
        val bucketKey = resolveDownloadGroupBucketKey(task)
        bucketKeys.add(bucketKey)
        if (bucketKey != null) {
            groupedByBucket.getOrPut(bucketKey) { mutableListOf() }.add(task)
        }
    }
    val entries = ArrayList<DownloadListEntry>(tasks.size)
    tasks.forEachIndexed { index, task ->
        val bucketKey = bucketKeys[index]
        if (bucketKey == null) {
            entries.add(DownloadListEntry.Single(task))
            return@forEachIndexed
        }
        val bucket = groupedByBucket.remove(bucketKey) ?: return@forEachIndexed
        if (bucket.size <= 1) {
            entries.add(DownloadListEntry.Single(task))
        } else {
            val orderedParts = bucket.sortedWith(
                compareBy<DownloadTask>(
                    { resolveOfflineEpisodeSortIndex(it) },
                    { it.createdAt },
                    { it.cid },
                    { it.id },
                )
            )
            val firstBvid = orderedParts.firstNotNullOfOrNull { it.bvid.trim().takeIf(String::isNotEmpty) }
            val isCollectionGroup = orderedParts.any { part ->
                val bvid = part.bvid.trim()
                bvid.isNotEmpty() && bvid != firstBvid
            } ||
                bucketKey.startsWith("ugc:") ||
                bucketKey.startsWith("course:") ||
                bucketKey.startsWith("bangumi-audio:") ||
                orderedParts.any { it.isCourse || it.pgcSeasonId > 0L }
            val groupTypeBadge = when {
                orderedParts.all { it.isAudioOnly } -> "音频"
                orderedParts.any { it.isCourse } -> "课程"
                orderedParts.any { it.pgcSeasonId > 0L } -> "剧集"
                isCollectionGroup -> "合集"
                else -> "分P"
            }
            entries.add(
                DownloadListEntry.MultiPartGroup(
                    bvid = orderedParts.first().bvid.trim(),
                    groupTitle = resolveMultiPartGroupTitle(orderedParts),
                    tasks = orderedParts,
                    groupKey = bucketKey,
                    isCollectionGroup = isCollectionGroup,
                    groupTypeBadge = groupTypeBadge,
                )
            )
        }
    }
    return entries
}

internal fun filterDownloadListEntries(
    entries: List<DownloadListEntry>,
    filterMode: DownloadListFilterMode,
    allTasks: Collection<DownloadTask>? = null,
): List<DownloadListEntry> = when (filterMode) {
    DownloadListFilterMode.ALL -> entries
    DownloadListFilterMode.IN_PROGRESS -> entries.filter { entry ->
        entry.tasks.any { !it.isComplete }
    }
    DownloadListFilterMode.COMPLETED -> entries.filter { entry ->
        entry.tasks.any { it.isComplete }
    }
    DownloadListFilterMode.GROUPS -> {
        val groupTasks = allTasks?.asSequence()
            ?: entries.asSequence().flatMap { entry -> entry.tasks.asSequence() }
        val countsByGroup = groupTasks.groupingBy(::resolveDownloadGroupBucketKey).eachCount()
        entries.filter { entry ->
            entry is DownloadListEntry.MultiPartGroup || entry.tasks.any { task ->
                val key = resolveDownloadGroupBucketKey(task)
                val hasCollectionKey = !task.isAudioOnly && key != null &&
                    (key.startsWith("ugc:") || key.startsWith("season:") || key.startsWith("collection:"))
                task.episodeCount > 1 || task.pgcSeasonId > 0L || task.episodeSortIndex > 1 ||
                    (countsByGroup[key] ?: 0) > 1 || hasCollectionKey
            }
        }
    }
    DownloadListFilterMode.AUDIO_ONLY -> entries.filter { entry ->
        entry.tasks.any { it.isAudioOnly }
    }
}

internal fun resolveDownloadSelectionAllToggle(
    visibleCompletedIds: Set<String>,
    currentSelected: Set<String>,
): Set<String> {
    if (visibleCompletedIds.isEmpty()) return currentSelected
    val allVisibleSelected = visibleCompletedIds.all { it in currentSelected }
    return if (allVisibleSelected) {
        currentSelected - visibleCompletedIds
    } else {
        currentSelected + visibleCompletedIds
    }
}

private val videoTaskOrder = compareByDescending<DownloadTask> { it.isComplete }
    .thenByDescending { it.isDownloading }
    .thenByDescending { it.createdAt }

internal fun resolveVideoDownloadTask(tasks: Collection<DownloadTask>, bvid: String, cid: Long): DownloadTask? =
    tasks.asSequence()
        .filter { !it.isAudioOnly && it.bvid == bvid && it.cid == cid }
        .minWithOrNull(videoTaskOrder)

internal fun resolveMostRecentOfflineResumeTask(
    tasks: Collection<DownloadTask>,
    minResumePositionMs: Long = 5_000L,
    isPlayable: (DownloadTask) -> Boolean,
): DownloadTask? {
    return tasks
        .asSequence()
        .filter { task ->
            task.isComplete &&
                task.lastPlaybackPositionMs > minResumePositionMs &&
                isPlayable(task)
        }
        .minWithOrNull(
            compareByDescending<DownloadTask> { it.lastPlayedAt }
                .thenByDescending { it.lastPlaybackPositionMs }
                .thenByDescending { it.createdAt }
        )
}
