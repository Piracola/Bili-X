package com.android.bilix.app.feature.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class AppUpdateDownloadStateTest {

    @Test
    fun defaultState_isIdle() {
        val state = AppUpdateDownloadState()

        assertEquals(AppUpdateDownloadStatus.IDLE, state.status)
        assertEquals(0f, state.progress, 0f)
        assertEquals(0L, state.totalBytes)
    }

    @Test
    fun queuedDownload_isAnExplicitRecoverableState() {
        val state = AppUpdateDownloadState(status = AppUpdateDownloadStatus.QUEUED)

        assertEquals(AppUpdateDownloadStatus.QUEUED, state.status)
        assertEquals(0f, state.progress, 0f)
    }
}
