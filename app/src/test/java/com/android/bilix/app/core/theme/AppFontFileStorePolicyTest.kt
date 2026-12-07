package com.android.bilix.app.core.theme

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppFontFileStorePolicyTest {

    @Test
    fun `font import keeps supported local file extensions`() {
        assertEquals("custom_app_font.ttf", buildStoredAppFontFileName("霞鹜文楷.ttf"))
        assertEquals("custom_app_font.otf", buildStoredAppFontFileName("MiSans.otf"))
        assertEquals("custom_app_font.ttc", buildStoredAppFontFileName("PingFang.ttc"))
    }

    @Test
    fun `font import falls back to ttf extension for unknown picker names`() {
        assertEquals("custom_app_font.ttf", buildStoredAppFontFileName("download.bin"))
        assertEquals("custom_app_font.ttf", buildStoredAppFontFileName(null))
    }

    @Test
    fun `font display name falls back to local font label`() {
        assertEquals("本地字体", sanitizeAppFontDisplayName(" "))
        assertEquals("MiSans.ttf", sanitizeAppFontDisplayName(" MiSans.ttf "))
    }

    @Test
    fun `imported font defaults to full coverage and keeps cjk flag`() {
        val covered = ImportedAppFontFile(fileName = "custom_app_font.ttf", displayName = "MiSans.ttf")
        assertEquals(true, covered.coversCjk)

        val partial = covered.copy(coversCjk = false)
        assertEquals(false, partial.coversCjk)
    }

    @Test
    fun `coverage notice only warns when cjk glyphs are missing`() {
        assertEquals(null, resolveAppFontCoverageNotice(coversCjk = true))
        assertEquals("该字体缺少中文字形，中文将回退系统字体", resolveAppFontCoverageNotice(coversCjk = false))
    }
}
