package com.android.bilix.app.feature.login

import com.android.bilix.app.core.network.FORCE_COOKIE_HEADER
import com.android.bilix.app.core.network.PassportApi
import com.android.bilix.app.core.network.applyForcedCookieHeader
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.http.FieldMap
import retrofit2.http.Header
import retrofit2.http.Headers

class TvQrConfirmationPolicyTest {
    @Test
    fun usesCurrentAccountAndPreservesEncodedSession() {
        assertEquals(
            "SESSDATA=session%2Cvalue; bili_jct=csrf; DedeUserID=42",
            buildTvQrConfirmationCookie("session%2Cvalue", "csrf", 42L)
        )
    }

    @Test
    fun missingMidIsOmittedUntilServerValidation() {
        assertEquals("SESSDATA=session; bili_jct=csrf", buildTvQrConfirmationCookie("session", "csrf", null))
    }

    @Test
    fun buvid3CookieIsAppendedWhenAvailable() {
        assertEquals(
            "SESSDATA=session; bili_jct=csrf; DedeUserID=42; buvid3=buvid-value",
            buildTvQrConfirmationCookie("session", "csrf", 42L, "buvid-value")
        )
        assertEquals(
            "SESSDATA=session; bili_jct=csrf",
            buildTvQrConfirmationCookie("session", "csrf", null, "")
        )
    }

    @Test
    fun missingOrInjectedCredentialsAreRejected() {
        listOf("", " ", "session; DedeUserID=7", "session\r\nX-Test: value", "v1:bad token").forEach {
            assertThrows(IllegalArgumentException::class.java) { buildTvQrConfirmationCookie(it, "csrf", 42L) }
        }
        assertThrows(IllegalArgumentException::class.java) { buildTvQrConfirmationCookie("session", "", 42L) }
    }

    @Test
    fun confirmationOverridesStaleJarAccountAndRemovesInternalHeader() {
        val cookie = buildTvQrConfirmationCookie("current-session", "current-csrf", 42L)
        val applied = applyForcedCookieHeader(
            Request.Builder()
                .url("https://passport.bilibili.com/x/passport-tv-login/h5/qrcode/confirm")
                .header("Cookie", "DedeUserID=7; SESSDATA=old-session")
                .header(FORCE_COOKIE_HEADER, cookie)
                .build()
        )
        assertEquals(cookie, applied.header("Cookie"))
        assertNull(applied.header(FORCE_COOKIE_HEADER))
    }

    @Test
    fun confirmationApiAuthenticatesBySignedParamsInsteadOfCookieOverride() {
        // 确认接口改成 access_key + appkey/appsec 签名，不再走 SESSDATA Cookie。
        val method = PassportApi::class.java.methods.single { it.name == "confirmTvQrCode" }
        val annotations = method.parameterAnnotations.flatten()
        val headerValues = annotations.filterIsInstance<Header>().map { it.value }
        assertFalse(headerValues.contains(FORCE_COOKIE_HEADER))
        assertTrue(headerValues.contains("Buvid"))
        assertTrue(annotations.filterIsInstance<FieldMap>().isNotEmpty())
        // 方法级静态头（app-key / env / User-Agent）是签名认证的一部分，参数注解看不到它。
        val methodHeaders = method.getAnnotation(Headers::class.java)?.value.orEmpty()
        assertTrue(methodHeaders.any { it.startsWith("app-key:") })
    }
}
