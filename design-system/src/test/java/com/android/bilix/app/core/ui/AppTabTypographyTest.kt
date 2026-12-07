package com.android.bilix.app.core.ui

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.android.bilix.app.core.theme.AppUiStyle
import com.android.bilix.app.core.theme.BiliMiuixTypography
import com.android.bilix.app.core.theme.Md3Typography
import com.android.bilix.app.core.theme.resolveMiuixTextStyles
import kotlin.test.Test
import kotlin.test.assertEquals
import top.yukonga.miuix.kmp.theme.TextStyles

class AppTabTypographyTest {
    @Test
    fun `both materials preserve theme and explicit sizes`() {
        for (glass in listOf(false, true)) {
            for (size in listOf(12.sp, 13.sp, 15.sp, 17.sp, 1.em)) {
                assertEquals(size, resolveAppTabLabelFontSize(TextUnit.Unspecified, size, glass))
                assertEquals(size, resolveAppTabLabelFontSize(size, 12.sp, glass))
            }
        }
    }

    @Test
    fun `miuix typography shares the md3 default scale`() {
        // 2026-12-07 字号对齐：MIUI X 主题与 Android 原生主题共用同一套字号、行高、字距与字重。
        val md3Slots = listOf(
            Md3Typography.displayLarge, Md3Typography.displayMedium, Md3Typography.displaySmall,
            Md3Typography.headlineLarge, Md3Typography.headlineMedium, Md3Typography.headlineSmall,
            Md3Typography.titleLarge, Md3Typography.titleMedium, Md3Typography.titleSmall,
            Md3Typography.bodyLarge, Md3Typography.bodyMedium, Md3Typography.bodySmall,
            Md3Typography.labelLarge, Md3Typography.labelMedium, Md3Typography.labelSmall,
        )
        val miuixSlots = listOf(
            BiliMiuixTypography.displayLarge, BiliMiuixTypography.displayMedium,
            BiliMiuixTypography.displaySmall,
            BiliMiuixTypography.headlineLarge, BiliMiuixTypography.headlineMedium,
            BiliMiuixTypography.headlineSmall,
            BiliMiuixTypography.titleLarge, BiliMiuixTypography.titleMedium,
            BiliMiuixTypography.titleSmall,
            BiliMiuixTypography.bodyLarge, BiliMiuixTypography.bodyMedium,
            BiliMiuixTypography.bodySmall,
            BiliMiuixTypography.labelLarge, BiliMiuixTypography.labelMedium,
            BiliMiuixTypography.labelSmall,
        )
        assertEquals(md3Slots.map { it.fontSize }, miuixSlots.map { it.fontSize })
        assertEquals(md3Slots.map { it.lineHeight }, miuixSlots.map { it.lineHeight })
        assertEquals(md3Slots.map { it.letterSpacing }, miuixSlots.map { it.letterSpacing })
        assertEquals(md3Slots.map { it.fontWeight }, miuixSlots.map { it.fontWeight })

        // Theme.kt 实际消费的入口：原生 Miuix 组件字阶同样必须一致。
        val md3Roles = resolveMiuixTextStyles(AppUiStyle.MATERIAL3).roles()
        val miuixRoles = resolveMiuixTextStyles(AppUiStyle.MIUIX).roles()
        assertEquals(md3Roles.map { it.fontSize }, miuixRoles.map { it.fontSize })
        assertEquals(md3Roles.map { it.lineHeight }, miuixRoles.map { it.lineHeight })

        // 紧凑芯片统一走 labelLarge（14sp）。
        assertEquals(14.sp, resolveCompactChipBaseTextStyle(BiliMiuixTypography).fontSize)
    }

    private fun TextStyles.roles(): List<TextStyle> = listOf(
        main, paragraph, body1, body2, button, footnote1, footnote2,
        headline1, headline2, subtitle, title1, title2, title3, title4,
    )
}
