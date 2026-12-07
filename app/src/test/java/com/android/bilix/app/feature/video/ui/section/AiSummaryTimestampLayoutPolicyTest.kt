package com.android.bilix.app.feature.video.ui.section

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AiSummaryTimestampLayoutPolicyTest {

    @Test
    fun `format pads mm ss`() {
        assertEquals("00:01", formatAiSummaryTimestamp(1))
        assertEquals("00:09", formatAiSummaryTimestamp(9))
        assertEquals("00:19", formatAiSummaryTimestamp(19))
        assertEquals("01:28", formatAiSummaryTimestamp(88))
        assertEquals("00:00", formatAiSummaryTimestamp(-3))
    }
}
