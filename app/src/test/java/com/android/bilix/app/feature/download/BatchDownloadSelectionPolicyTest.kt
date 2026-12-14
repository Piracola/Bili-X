package com.android.bilix.app.feature.download

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class BatchDownloadSelectionPolicyTest {

    private val candidates = listOf(
        BatchDownloadCandidate(
            id = "a",
            bvid = "BV1",
            cid = 1L,
            title = "A",
            label = "A",
            cover = "cover",
            ownerName = "UP",
            selected = false
        ),
        BatchDownloadCandidate(
            id = "b",
            bvid = "BV2",
            cid = 2L,
            title = "B",
            label = "B",
            cover = "cover",
            ownerName = "UP",
            selected = true
        )
    )

    @Test
    fun applyingSelectionChangesOnlyCopiesEditedPartsAndKeepsNewDefaults() {
        assertSame(candidates, applyBatchDownloadSelections(candidates, emptyMap()))
        val changed = applyBatchDownloadSelections(candidates, mapOf("a" to true, "b" to true, "old" to false))
        assertTrue(changed[0].selected)
        assertFalse(candidates[0].selected)
        assertSame(candidates[1], changed[1])

        val extra = candidates[0].copy(id = "new", selected = true)
        val expanded = applyBatchDownloadSelections(candidates + extra, mapOf("b" to false))
        assertSame(candidates[0], expanded[0])
        assertFalse(expanded[1].selected)
        assertSame(extra, expanded[2])
    }

    @Test
    fun selectAllBatchDownloadCandidates_marksEveryCandidateSelected() {
        assertTrue(selectAllBatchDownloadCandidates(candidates).all { it.selected })
    }

    @Test
    fun invertBatchDownloadCandidateSelection_flipsEverySelectionBit() {
        val inverted = invertBatchDownloadCandidateSelection(candidates)

        assertTrue(inverted[0].selected)
        assertFalse(inverted[1].selected)
    }

    @Test
    fun selectOnlyUndownloadedBatchCandidates_clearsDownloadedItems() {
        val selected = selectOnlyUndownloadedBatchCandidates(
            candidates = candidates,
            downloadedIds = setOf("b")
        )

        assertTrue(selected[0].selected)
        assertFalse(selected[1].selected)
    }

    @Test
    fun canConfirmBatchDownload_requiresAtLeastOneSelection() {
        assertTrue(canConfirmBatchDownload(candidates))
        assertFalse(canConfirmBatchDownload(candidates.map { it.copy(selected = false) }))
    }
}
