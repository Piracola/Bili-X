package com.android.bilix.app.feature.home.components.cards

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.isSp
import androidx.compose.ui.unit.sp
import com.android.bilix.app.core.ui.feedContentTypography

/*
 * 封面叠字（播放量 / 弹幕 / 时长 / 角标）的统一来源。
 *
 * 首页、动态页、空间页此前各写一套：首页走 feedContentTypography().coverBadge，
 * 动态页手拼 labelSmall.fontSize + Bold，空间页 labelSmall.merge(shadow)。
 * 三处都没有字号封顶，系统大字号下封面上的小字会被撑到吃掉省略号。
 *
 * 这里把「角色 + 轻阴影 + 字号封顶」收敛成一处，字形规则（tabular 数字、字重）
 * 仍由 design-tokens 的 FeedContentTextRoles.coverBadge 唯一维护。
 */

/** 封面叠字字号封顶阈值，与底栏 / 顶栏的 1.15 策略一致。 */
internal const val COVER_OVERLAY_FONT_SCALE_CAP = 1.15f

/** 角标宽度估算的参考字号（labelSmall 基线），用于把宽度预算换算到当前字号。 */
internal const val COVER_OVERLAY_REFERENCE_FONT_SP = 11f

/**
 * 封面叠字实际下发的 sp 值：fontScale 超过 [COVER_OVERLAY_FONT_SCALE_CAP] 后按反比抵消放大，
 * 于是真正渲染的字号停在 cap 倍。
 */
internal fun resolveCoverOverlayFontSizeSp(baseSp: Float, fontScale: Float): Float {
    val safeFontScale = fontScale.coerceAtLeast(0.01f)
    return baseSp * safeFontScale.coerceAtMost(COVER_OVERLAY_FONT_SCALE_CAP) / safeFontScale
}

/** 封顶后真正渲染的字号（sp × 生效 fontScale），用于按字号换算角标宽度预算。 */
internal fun resolveCoverOverlayRenderedFontSp(baseSp: Float, fontScale: Float): Float {
    val safeFontScale = fontScale.coerceAtLeast(0.01f)
    return baseSp * safeFontScale.coerceAtMost(COVER_OVERLAY_FONT_SCALE_CAP)
}

/** 宽度换算系数：与参考字号相比实际放大了多少倍（fontScale 超过 cap 后不再增长）。 */
internal fun resolveCoverOverlayWidthScale(fontScale: Float): Float =
    resolveCoverOverlayRenderedFontSp(COVER_OVERLAY_REFERENCE_FONT_SP, fontScale) /
        COVER_OVERLAY_REFERENCE_FONT_SP

/** 按封顶后的字号重算样式；字号未指定的角色原样返回。 */
internal fun resolveCoverOverlayTextStyle(base: TextStyle, fontScale: Float): TextStyle {
    // 只处理 sp 字号；em / 未指定原样返回，避免把相对单位静默当成 sp。
    if (!base.fontSize.isSp) return base
    return base.copy(
        fontSize = resolveCoverOverlayFontSizeSp(base.fontSize.value, fontScale).sp,
        lineHeight = if (base.lineHeight.isSp) {
            resolveCoverOverlayFontSizeSp(base.lineHeight.value, fontScale).sp
        } else {
            base.lineHeight
        },
    )
}

/** 封面上的统计 / 时长文字：coverBadge 角色 + 封顶 + 轻阴影。 */
@Composable
internal fun rememberCoverOverlayTextStyle(withShadow: Boolean = true): TextStyle {
    val fontScale = LocalDensity.current.fontScale
    val base = feedContentTypography().coverBadge
    return remember(base, fontScale, withShadow) {
        val capped = resolveCoverOverlayTextStyle(base, fontScale)
        if (withShadow) capped.copy(shadow = resolveVideoCardCoverOverlayTextShadow()) else capped
    }
}

/** 封面统计行（播放 / 弹幕）：statistic 角色 + 封顶，可选轻阴影。 */
@Composable
internal fun rememberCoverStatisticTextStyle(withShadow: Boolean = true): TextStyle {
    val fontScale = LocalDensity.current.fontScale
    val base = feedContentTypography().statistic
    return remember(base, fontScale, withShadow) {
        val capped = resolveCoverOverlayTextStyle(base, fontScale)
        if (withShadow) capped.copy(shadow = resolveVideoCardCoverOverlayTextShadow()) else capped
    }
}
