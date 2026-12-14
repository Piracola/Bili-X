package com.android.bilix.app.feature.download

import java.io.File
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class DownloadDanmakuAssetServiceTest {

    @TempDir
    lateinit var tempDir: File

    @Test
    fun missingStandardSegmentsAreReturnedAsEmptyPlaceholdersAndSpecialsStaySeparate() {
        val standardOne = readableSegment("1_seg_1.pb")
        val standardThree = readableSegment("1_seg_3.pb")
        val standardFour = readableSegment("1_seg_4.pb")
        val special = readableSegment("1_special_1.pb")
        val paths = listOf(standardOne, standardThree, standardFour, special).map { it.absolutePath }
        val manifest = writeManifest(
            segmentPaths = paths,
            standardSegmentCount = 3,
            missingStandardSegments = listOf(2, 5),
        )

        val source = DownloadDanmakuAssetService.readLocalSource(task(paths, manifest))

        assertEquals(
            listOf(
                standardOne.absolutePath,
                "",
                standardThree.absolutePath,
                standardFour.absolutePath,
                "",
            ),
            source.standardSegmentPaths,
        )
        assertEquals(listOf(special.absolutePath), source.specialSegmentPaths)
        assertEquals(4, source.totalFileCount)
    }

    @Test
    fun zeroByteOrDeletedFilesKeepTheirStandardSlotsEmpty() {
        val standardOne = readableSegment("1_seg_1.pb")
        val zeroByteStandard = zeroByteSegment("1_seg_2.pb")
        val deletedStandard = File(tempDir, "1_seg_3.pb")
        val special = readableSegment("1_special_1.pb")
        val zeroByteSpecial = zeroByteSegment("1_special_2.pb")
        val paths = listOf(
            standardOne,
            zeroByteStandard,
            deletedStandard,
            special,
            zeroByteSpecial,
        ).map { it.absolutePath }
        val manifest = writeManifest(
            segmentPaths = paths,
            standardSegmentCount = 3,
        )

        val source = DownloadDanmakuAssetService.readLocalSource(task(paths, manifest))

        assertEquals(
            listOf(standardOne.absolutePath, "", ""),
            source.standardSegmentPaths,
        )
        assertEquals(listOf(special.absolutePath), source.specialSegmentPaths)
        assertEquals(2, source.totalFileCount)
    }

    @Test
    fun legacyManifestWithoutMissingFieldStillReadsReadableStandardAndSpecialFiles() {
        val standardOne = readableSegment("1_seg_1.pb")
        val standardTwo = readableSegment("1_seg_2.pb")
        val special = readableSegment("1_special_1.pb")
        val paths = listOf(standardOne, standardTwo, special).map { it.absolutePath }
        val manifest = writeManifest(
            segmentPaths = paths,
            standardSegmentCount = 2,
        )

        val source = DownloadDanmakuAssetService.readLocalSource(task(paths, manifest))

        assertEquals(
            listOf(standardOne.absolutePath, standardTwo.absolutePath),
            source.standardSegmentPaths,
        )
        assertEquals(listOf(special.absolutePath), source.specialSegmentPaths)
        assertEquals(3, source.totalFileCount)
    }

    private fun readableSegment(name: String): File =
        File(tempDir, name).apply { writeText("segment") }

    private fun zeroByteSegment(name: String): File =
        File(tempDir, name).apply { createNewFile() }

    private fun writeManifest(
        segmentPaths: List<String>,
        standardSegmentCount: Int,
        missingStandardSegments: List<Int>? = null,
    ): File {
        val fields = linkedMapOf<String, JsonElement>(
            "bvid" to JsonPrimitive(TASK_BVID),
            "cid" to JsonPrimitive(TASK_CID),
            "aid" to JsonPrimitive(TASK_AID),
            "durationMs" to JsonPrimitive(TASK_DURATION_MS),
            "segmentPaths" to JsonArray(segmentPaths.map { JsonPrimitive(it) }),
            "standardSegmentCount" to JsonPrimitive(standardSegmentCount),
            "savedAt" to JsonPrimitive(0L),
        )
        if (missingStandardSegments != null) {
            fields["missingStandardSegments"] =
                JsonArray(missingStandardSegments.map { JsonPrimitive(it) })
        }
        return File(tempDir, "manifest.json").apply {
            writeText(JsonObject(fields).toString())
        }
    }

    private fun task(paths: List<String>, manifest: File): DownloadTask = DownloadTask(
        bvid = TASK_BVID,
        cid = TASK_CID,
        title = "弹幕测试",
        cover = "",
        ownerName = "",
        ownerFace = "",
        duration = 120,
        quality = 80,
        qualityDesc = "1080P",
        videoUrl = "",
        audioUrl = "",
        localDanmakuSegmentPaths = paths,
        localDanmakuMetadataPath = manifest.absolutePath,
    )

    private companion object {
        const val TASK_BVID = "BV1danmaku"
        const val TASK_CID = 7L
        const val TASK_AID = 11L
        const val TASK_DURATION_MS = 120_000L
    }
}
