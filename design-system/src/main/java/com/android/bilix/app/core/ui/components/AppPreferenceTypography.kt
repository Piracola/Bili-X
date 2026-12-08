package com.android.bilix.app.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.bilix.app.core.ui.AppContentColors

/**
 * 设置页排版唯一来源：设置项标题、说明文案、分组标题与图标—文字间距都从这里取值。
 *
 * 行高取值依据：偏好行竖向居中，左侧图标容器最矮为 32dp（多彩图标），
 * 标题 18sp 行高 + 说明 14sp 行高 = 32dp，在「字体大小」档位为 1.0 时恰好不超过图标容器 32dp。
 * 图标容器与字形也按同一倍率放大（`appPreferenceScaledIconSize`，应用内档位 × 系统字体缩放），
 * 所以把字号调大时文字与图标一起变大，单行标题 + 单行说明的前提下“文字列不高于图标”成立。
 * 只有说明文案自身折成两行以上时行盒会更高——那是文案长度，这里不截断文案。
 */
internal const val APP_PREFERENCE_ITEM_TITLE_SIZE_SP = 16
internal const val APP_PREFERENCE_ITEM_TITLE_LINE_HEIGHT_SP = 18
internal const val APP_PREFERENCE_ITEM_SUBTITLE_SIZE_SP = 12
internal const val APP_PREFERENCE_ITEM_SUBTITLE_LINE_HEIGHT_SP = 14

/**
 * 分组标题：18sp。比设置项标题(16sp)大一档；页面顶栏标题取 theme 的 titleLarge(22sp)，
 * 18sp 仍在它之下，层级不破，也不会再出现“分组标题比设置项标题还小”。
 * 字重沿用主题字阶（受 AppFontWeightPreset 全局字重档位控制），不在这里写死。
 */
internal const val APP_PREFERENCE_SECTION_TITLE_SIZE_SP = 18
internal const val APP_PREFERENCE_SECTION_TITLE_LINE_HEIGHT_SP = 22

/** 左侧图标与文字列的固定间距；所有设置行共用，不再逐页写 10/12/16。 */
val AppPreferenceIconTextGap = 14.dp

/** 尾部箭头尺寸；MD3 原生、Miuix 原生与自定义行统一为 16dp。 */
val AppPreferenceChevronSize = 16.dp

/**
 * 标题字重下限为 SemiBold。用户把全局字重档位调到更粗（Bold）时保留其选择，
 * 只保证“不比 SemiBold 更细”，因此同一页内所有设置项标题字重不会再不一致。
 */
internal fun resolveAppPreferenceItemTitleWeight(themeWeight: FontWeight?): FontWeight {
    val weight = themeWeight ?: FontWeight.Normal
    return if (weight.weight >= FontWeight.SemiBold.weight) weight else FontWeight.SemiBold
}

private val PreferenceTextPlatformStyle = PlatformTextStyle(includeFontPadding = false)

// 关闭字体额外留白并按行高裁剪，标题与说明的行盒高度等于上面的取值，行高可精确核算。
private val PreferenceTextLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both,
)

/**
 * 设置页字号倍率。
 *
 * 主题先把整套字阶按「字体大小」档位缩放过，这里的目标字号却是固定值；直接把 sp 写死会让设置页
 * 完全不受该档位影响。所以用 titleLarge（Material3 基线 22sp，两个主题都取 Typography() 默认值）
 * 与当前主题值的比值反推倍率再乘到目标字号上，两个主题的字阶都能跟随档位。
 */
@Composable
internal fun rememberAppPreferenceFontScale(): Float {
    val current = MaterialTheme.typography.titleLarge.fontSize.value
    return if (current > 0f) current / APP_PREFERENCE_FONT_SCALE_BASELINE_SP else 1f
}

private const val APP_PREFERENCE_FONT_SCALE_BASELINE_SP = 22f

/**
 * app 层手写设置行的图标尺寸：按应用内「字体大小」档位与系统字体缩放一起放大，
 * 与共享行的图标保持同一比例；否则字号一调大，文字就会高于左侧图标。
 */
@Composable
fun appPreferenceScaledIconSize(size: Dp): Dp {
    val systemFontScale = LocalDensity.current.fontScale
    return size * rememberAppPreferenceFontScale() * systemFontScale
}

@Composable
fun appPreferenceItemTitleStyle(): TextStyle {
    val base = MaterialTheme.typography.bodyLarge
    val weight = resolveAppPreferenceItemTitleWeight(base.fontWeight)
    val scale = rememberAppPreferenceFontScale()
    return remember(base, weight, scale) {
        base.copy(
            fontSize = (APP_PREFERENCE_ITEM_TITLE_SIZE_SP * scale).sp,
            lineHeight = (APP_PREFERENCE_ITEM_TITLE_LINE_HEIGHT_SP * scale).sp,
            fontWeight = weight,
            platformStyle = PreferenceTextPlatformStyle,
            lineHeightStyle = PreferenceTextLineHeightStyle,
        )
    }
}

@Composable
fun appPreferenceItemSubtitleStyle(): TextStyle {
    val base = MaterialTheme.typography.bodySmall
    val scale = rememberAppPreferenceFontScale()
    return remember(base, scale) {
        base.copy(
            fontSize = (APP_PREFERENCE_ITEM_SUBTITLE_SIZE_SP * scale).sp,
            lineHeight = (APP_PREFERENCE_ITEM_SUBTITLE_LINE_HEIGHT_SP * scale).sp,
            platformStyle = PreferenceTextPlatformStyle,
            lineHeightStyle = PreferenceTextLineHeightStyle,
        )
    }
}

/** 分组标题样式：app 层自绘分组标题（插件中心、搜索页等）也取这一份，不再各写 titleSmall。 */
@Composable
fun appPreferenceSectionTitleStyle(): TextStyle {
    val base = MaterialTheme.typography.titleMedium
    val scale = rememberAppPreferenceFontScale()
    return remember(base, scale) {
        base.copy(
            fontSize = (APP_PREFERENCE_SECTION_TITLE_SIZE_SP * scale).sp,
            lineHeight = (APP_PREFERENCE_SECTION_TITLE_LINE_HEIGHT_SP * scale).sp,
            letterSpacing = 0.sp,
            platformStyle = PreferenceTextPlatformStyle,
            lineHeightStyle = PreferenceTextLineHeightStyle,
        )
    }
}

/**
 * 设置项文字列：标题在上、说明在下，两者间距为 0。
 * 所有偏好行（可点击、开关、滑块、单选、手写行）都渲染这一份内容，避免各页各写一套字阶。
 */
@Composable
fun AppPreferenceRowContent(
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    titleColor: Color = AppContentColors.primaryText(),
    subtitleColor: Color = AppContentColors.secondaryText(),
    titleTrailingContent: (@Composable () -> Unit)? = null,
) {
    // 空串说明不占行，避免不同调用点因为 null / "" 出现 14sp 的行高差。
    val subtitleText = subtitle?.takeIf { it.isNotBlank() }
    Column(modifier = modifier) {
        if (titleTrailingContent == null) {
            Text(
                text = appSearchHighlightedText(title),
                style = appPreferenceItemTitleStyle(),
                color = titleColor,
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = appSearchHighlightedText(title),
                    style = appPreferenceItemTitleStyle(),
                    color = titleColor,
                    modifier = Modifier.weight(1f),
                )
                titleTrailingContent()
            }
        }
        if (subtitleText != null) {
            Text(
                text = appSearchHighlightedText(subtitleText),
                style = appPreferenceItemSubtitleStyle(),
                color = subtitleColor,
            )
        }
    }
}

/**
 * 设置行统一几何：[左侧图标][14dp][标题 + 说明]，两者竖向居中。
 * 图标与文字列都从同一份取值渲染，图标与文字不会再各自对齐。
 */
@Composable
internal fun AppPreferenceRowBody(
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    icon: ImageVector? = null,
    iconPainter: Painter? = null,
    iconContainerSize: Dp,
    iconGlyphSize: Dp,
    iconCornerRadius: Dp,
    iconContainerColor: Color,
    iconContentColor: Color,
    iconBackgroundAlpha: Float,
    titleColor: Color,
    subtitleColor: Color,
    titleTrailingContent: (@Composable () -> Unit)? = null,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        val hasLeading = leading != null || icon != null || iconPainter != null
        // 图标容器与字形随「字体大小」档位同步缩放：文字列和图标一起变大，相对比例不被档位破坏。
        val scaledContainerSize = appPreferenceScaledIconSize(iconContainerSize)
        val scaledGlyphSize = appPreferenceScaledIconSize(iconGlyphSize)
        val scaledCornerRadius = appPreferenceScaledIconSize(iconCornerRadius)
        if (leading != null) {
            leading()
        } else if (icon != null || iconPainter != null) {
            Box(
                modifier = Modifier
                    .size(scaledContainerSize)
                    .appPreferenceIconBackground(
                        color = iconContainerColor.copy(alpha = iconBackgroundAlpha),
                        cornerRadius = scaledCornerRadius,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconContentColor,
                        modifier = Modifier.size(scaledGlyphSize),
                    )
                } else if (iconPainter != null) {
                    Icon(
                        painter = iconPainter,
                        contentDescription = null,
                        tint = iconContentColor,
                        modifier = Modifier.size(scaledGlyphSize),
                    )
                }
            }
        }
        if (hasLeading) {
            Spacer(modifier = Modifier.width(AppPreferenceIconTextGap))
        }
        AppPreferenceRowContent(
            title = title,
            subtitle = subtitle,
            modifier = Modifier.weight(1f),
            titleColor = titleColor,
            subtitleColor = subtitleColor,
            titleTrailingContent = titleTrailingContent,
        )
    }
}
