package com.android.bilix.app.feature.login

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LoginEntryPolicyTest {

    @Test
    fun `login methods expose authorization and device transfer`() {
        // Release 0.2.4 起设备间传输入口已开放（ENABLE_BILIPAI_TRANSFER = true）。
        assertEquals(
            listOf(
                LoginMethod.TV_QR,
                LoginMethod.OFFICIAL_TV_SCAN,
                LoginMethod.PASSWORD,
                LoginMethod.SMS,
                LoginMethod.COOKIE_IMPORT,
                LoginMethod.BILIPAI_TRANSFER
            ),
            resolveAvailableLoginMethods()
        )
    }

    @Test
    fun `qr login reason should explain its high quality benefit`() {
        val reason = resolveQrLoginReason()

        assertTrue(reason.contains("推荐使用 TV 扫码登录"))
        assertTrue(reason.contains("高画质"))
    }
}
