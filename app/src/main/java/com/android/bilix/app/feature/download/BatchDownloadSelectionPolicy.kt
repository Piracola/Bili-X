package com.android.bilix.app.feature.download

internal fun applyBatchDownloadSelections(
    candidates: List<BatchDownloadCandidate>,
    overrides: Map<String, Boolean>,
): List<BatchDownloadCandidate> {
    if (overrides.isEmpty()) return candidates
    return candidates.map { candidate ->
        val selected = overrides[candidate.id] ?: candidate.selected
        if (candidate.selected == selected) candidate else candidate.copy(selected = selected)
    }
}

internal fun selectAllBatchDownloadCandidates(
    candidates: List<BatchDownloadCandidate>
): List<BatchDownloadCandidate> = candidates.map { it.copy(selected = true) }

internal fun invertBatchDownloadCandidateSelection(
    candidates: List<BatchDownloadCandidate>
): List<BatchDownloadCandidate> = candidates.map { it.copy(selected = !it.selected) }

internal fun selectOnlyUndownloadedBatchCandidates(
    candidates: List<BatchDownloadCandidate>,
    downloadedIds: Set<String>
): List<BatchDownloadCandidate> {
    return candidates.map { candidate ->
        candidate.copy(selected = candidate.id !in downloadedIds)
    }
}

internal fun canConfirmBatchDownload(
    candidates: List<BatchDownloadCandidate>
): Boolean = candidates.any { it.selected }
