package com.android.bilix.app.feature.download

import com.android.bilix.app.data.repository.DanmakuContentRepository
import com.android.bilix.app.data.repository.DanmakuRepository
import com.android.bilix.app.data.repository.resolveDanmakuSegmentCount
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentLinkedQueue

@Serializable
internal data class LocalDanmakuManifest(
    val bvid: String,
    val cid: Long,
    val aid: Long,
    val durationMs: Long,
    val segmentPaths: List<String>,
    val standardSegmentCount: Int = 0,
    val savedAt: Long,
    val missingStandardSegments: List<Int> = emptyList(),
)

internal data class LocalDanmakuSource(
    val standardSegmentPaths: List<String> = emptyList(),
    val specialSegmentPaths: List<String> = emptyList()
) {
    val totalFileCount: Int
        get() = standardSegmentPaths.count { it.isNotEmpty() } + specialSegmentPaths.size
}

internal data class DownloadDanmakuAssetResult(
    val segmentPaths: List<String>,
    val metadataPath: String?,
    val completed: DownloadAssetState? = null,
)

internal object DownloadDanmakuAssetService {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    suspend fun download(
        task: DownloadTask,
        taskDir: File,
        forceDownload: Boolean = false,
        updateState: (DownloadAssetState) -> Unit
    ): DownloadDanmakuAssetResult {
        val created = ConcurrentLinkedQueue<File>()
        val prefix = "${task.id}_${UUID.randomUUID()}"
        val directory = File(taskDir, "danmaku")
        return try {
            withContext(Dispatchers.IO) {
                if (forceDownload || task.options.includeDanmaku) directory.mkdirs()
                downloadSegments(task, forceDownload, updateState) { suffix ->
                    File(directory, "${prefix}_$suffix").also { created.add(it) }
                }
            }
        } catch (failure: Throwable) {
            created.forEach { file -> runCatching { file.delete() } }
            throw failure
        }
    }

    private suspend fun downloadSegments(
        task: DownloadTask,
        forceDownload: Boolean,
        updateState: (DownloadAssetState) -> Unit,
        destination: (String) -> File,
    ): DownloadDanmakuAssetResult {
        if (!forceDownload && !task.options.includeDanmaku) {
            updateState(
                DownloadAssetState(
                    kind = DownloadAssetKind.DANMAKU,
                    status = DownloadAssetStatus.SKIPPED
                )
            )
            return DownloadDanmakuAssetResult(emptyList(), null)
        }

        updateState(
            DownloadAssetState(
                kind = DownloadAssetKind.DANMAKU,
                status = DownloadAssetStatus.DOWNLOADING
            )
        )

        val durationMs = task.duration.coerceAtLeast(0) * 1000L
        val viewReply = if (task.aid > 0L) {
            DanmakuRepository.getDanmakuView(task.cid, task.aid)
        } else {
            null
        }
        val metadataCount = viewReply?.dmSge?.total?.toInt()
        val expected = resolveDanmakuSegmentCount(durationMs, metadataCount)
        val received = BooleanArray(expected)
        val standardSegmentPaths = DanmakuContentRepository.mapDanmakuSegments(
            cid = task.cid,
            durationMs = durationMs,
            metadataSegmentCount = metadataCount
        ) { index, bytes ->
            val file = destination("seg_$index.pb")
            file.writeBytes(bytes)
            received[index - 1] = true
            file.absolutePath
        }
        val specialSegmentPaths = viewReply?.specialDms.orEmpty().mapIndexedNotNull { index, url ->
            val file = destination("special_${index + 1}.pb")
            if ((DanmakuRepository.downloadSpecialDanmaku(url, file) ?: 0L) > 0L) {
                file.absolutePath
            } else {
                file.delete()
                null
            }
        }
        val missing = (1..expected).filterNot { received[it - 1] }
        val segmentPaths = standardSegmentPaths + specialSegmentPaths
        if (forceDownload && task.localDanmakuSegmentPaths.isNotEmpty() &&
            (missing.isNotEmpty() || specialSegmentPaths.size < viewReply?.specialDms.orEmpty().size)
        ) {
            throw java.io.IOException("弹幕分段下载不完整，已保留原缓存")
        }
        if (segmentPaths.isEmpty()) {
            updateState(
                DownloadAssetState(
                    kind = DownloadAssetKind.DANMAKU,
                    status = DownloadAssetStatus.FAILED,
                    errorMessage = "未获取到弹幕"
                )
            )
            return DownloadDanmakuAssetResult(emptyList(), null)
        }
        val totalBytes = segmentPaths.sumOf { File(it).length() }
        val manifestFile = destination("manifest.json")
        manifestFile.writeText(
            json.encodeToString(
                LocalDanmakuManifest(
                    bvid = task.bvid,
                    cid = task.cid,
                    aid = task.aid,
                    durationMs = durationMs,
                    segmentPaths = segmentPaths,
                    standardSegmentCount = standardSegmentPaths.size,
                    missingStandardSegments = missing,
                    savedAt = System.currentTimeMillis()
                )
            )
        )

        return DownloadDanmakuAssetResult(
            segmentPaths = segmentPaths,
            metadataPath = manifestFile.absolutePath,
            completed = DownloadAssetState(
                kind = DownloadAssetKind.DANMAKU,
                status = DownloadAssetStatus.COMPLETED,
                totalBytes = totalBytes,
                downloadedBytes = totalBytes,
                filePath = manifestFile.absolutePath,
                segmentCount = segmentPaths.size
            )
        )
    }

    /** Resolve file ownership without loading segment payloads into Compose state. */
    fun readLocalSource(task: DownloadTask): LocalDanmakuSource {
        val manifest = task.localDanmakuMetadataPath
            ?.let(::File)
            ?.takeIf(File::isFile)
            ?.let { file -> runCatching { json.decodeFromString<LocalDanmakuManifest>(file.readText()) }.getOrNull() }
        val paths = task.localDanmakuSegmentPaths
        val namedSpecialStart = paths.indexOfFirst { File(it).name.contains("_special_") }
        val standardCount = when {
            namedSpecialStart >= 0 -> namedSpecialStart
            manifest != null && manifest.standardSegmentCount > 0 -> manifest.standardSegmentCount
            else -> resolveDanmakuSegmentCount(
                durationMs = manifest?.durationMs ?: task.duration.coerceAtLeast(0) * 1_000L,
                metadataSegmentCount = null
            )
        }
            .coerceIn(0, paths.size)
        // The player indexes this list by time. Keep holes so later segments stay in their own windows.
        val missing = manifest?.missingStandardSegments.orEmpty().toSet()
        var next = 0
        val standard = List(standardCount + missing.size) { index ->
            if (index + 1 in missing || next >= standardCount) ""
            else paths[next++].takeIf(::isReadableDanmakuFile).orEmpty()
        }
        return LocalDanmakuSource(
            standardSegmentPaths = standard,
            specialSegmentPaths = paths.drop(standardCount).filter(::isReadableDanmakuFile)
        )
    }

    private fun isReadableDanmakuFile(path: String): Boolean =
        File(path).let { it.isFile && it.length() > 0L }
}
