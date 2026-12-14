package com.android.bilix.app.core.util

import kotlin.test.Test
import kotlin.test.assertEquals

class FormatUtilsDurationPolicyTest {
    @Test
    fun compactDurationOmitsOnlyTheLeadingHourZero() {
        assertEquals("00:00", FormatUtils.formatCompactDuration(-1_500L))
        assertEquals("59:59", FormatUtils.formatCompactDuration(3_599_999L))
        assertEquals("1:00:00", FormatUtils.formatCompactDuration(3_600_000L))
        assertEquals("01:00:00", FormatUtils.formatDuration(3_600_000L))
        assertEquals("10:00:00", FormatUtils.formatCompactDuration(36_000_000L))
    }

    @Test
    fun formatDuration_seconds_usesAdaptiveLayout() {
        assertEquals("01:53", FormatUtils.formatDuration(113))
        assertEquals("09:42:32", FormatUtils.formatDuration(34_952))
    }

    @Test
    fun formatDuration_milliseconds_usesAdaptiveLayout() {
        assertEquals("00:04", FormatUtils.formatDuration(4_000L))
        assertEquals("10:05", FormatUtils.formatDuration(605_000L))
        assertEquals("01:02:03", FormatUtils.formatDuration(3_723_000L))
    }
}
