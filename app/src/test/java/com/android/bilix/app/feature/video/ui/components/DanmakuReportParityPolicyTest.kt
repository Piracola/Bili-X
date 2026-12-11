package com.android.bilix.app.feature.video.ui.components

import org.junit.Assert.*
import org.junit.Test

class DanmakuReportParityPolicyTest {
    @Test fun reportReasonCodesMatchServerAndOtherRequiresExplanation() {
        assertEquals(listOf(1,2,3,4,5,6,7,8,9,10,12,13,11), DanmakuReportReasons.map { it.second })
        assertFalse(canSubmitDanmakuReport(null, ""))
        assertFalse(canSubmitDanmakuReport(99, "details"))
        assertTrue(canSubmitDanmakuReport(1, ""))
        assertFalse(canSubmitDanmakuReport(11, " \n "))
        assertTrue(canSubmitDanmakuReport(11, "真实原因"))
        assertTrue(canSubmitDanmakuReport(2, ""))
    }

    @Test fun timestampMustBeInsideActualDuration() {
        assertNull(resolveValidDanmakuTimestampJumpMs("00:00", 120000))
        assertNull(resolveValidDanmakuTimestampJumpMs("02:00", 120000))
        assertNull(resolveValidDanmakuTimestampJumpMs("02:01", 120000))
        assertNull(resolveValidDanmakuTimestampJumpMs("01:00", 0))
        assertEquals(60000L, resolveValidDanmakuTimestampJumpMs("看 01:00", 120000))
        assertNull(resolveValidDanmakuTimestampJumpMs("01:99", 120000))
        assertNull(resolveValidDanmakuTimestampJumpMs("100:00", 99999999))
    }

    @Test fun gradientSentinelIsPassedThroughAndOutOfRgbDraftUsesWhite() {
        val colors = danmakuSendColorOptions().map { it.value }
        assertEquals(listOf(0xFFFFFF,0xFE0302,0xFF7204,0xFFAA02,0xFFD302,0xFFFF00,
            0xA0EE00,0x00CD00,0x019899,0x4266BE,0x89D5FF,0xCC0273,0x222222,0x9B9B9B), colors)
        // 会员渐变色哨兵（-1）只做透传：「不可用就转白」这步已上移到调用方
        // （生产 DanmakuSendDialog.kt:184 的 initialColor == VIP && !vipColorAvailable → 0xFFFFFF），
        // 策略函数本身不判可用性。
        val resolved = resolveDanmakuSendSelectionState(-1, 99, 36, colors, listOf(1,5,4), listOf(18,25))
        assertEquals(DanmakuSendSelectionState(-1,1,25), resolved)
        // 越界草稿色仍然回落到白色。
        assertEquals(0xFFFFFF, resolveDanmakuSendSelectionState(0x1000000,1,18,colors,listOf(1,5,4),listOf(18,25)).color)
        assertEquals(0x123456, resolveDanmakuSendSelectionState(0x123456,1,18,colors,listOf(1,5,4),listOf(18,25)).color)
    }
}
