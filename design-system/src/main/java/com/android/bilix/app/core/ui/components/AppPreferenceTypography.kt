package com.android.bilix.app.core.ui.components

import androidx.compose.foundation.layout.Arrangement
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
 * 行高什么时候生效：Trim.Both 会把「同一行既是首行又是末行」的首行顶、末行底额外行距裁掉，
 * 所以**单行不受 lineHeight 影响**，单行高 = 字体自然行高。（例外：单行恰好被 maxLines 截断时
 * Compose 不裁末行底，行高大于自然高时会给段末补空白——本项目没有这种组合。）
 * 行高只对折行后的行间距生效，这也是说明行高取 15sp 的理由：按主字体（Roboto）度量，多行说明
 * 相邻两行的行盒空白 ≈ 0.94dp，小于 2dp 的标题—说明间距。
 * 说明行高为什么停在 15sp：折行行间空白必须小于标题—说明间距（否则多行说明会被读成新的段落）。
 * 16sp 的行间空白 ≈1.94dp，与 2dp 只差 0.06dp，肉眼无法分辨；17sp 就反超 2dp。所以 15sp（≈0.94dp）
 * 是「小于间距且差距可辨」的最大可行值，代价是行间留白偏薄。若要更明显的节奏感，只能同时加大
 * 标题—说明间距，那会进一步推高单行文字块、加大超出 32dp 容器的量。
 * 若行度量改由更大的字体决定（行度量 ≈1.448em，12sp 自然高 ≈17.4dp），15sp 就小于自然高，折行
 * 会重叠约 2.4dp（比改前 14sp 的重叠 3.4dp 轻），那时"留出空白"不成立。中文走 fallback 是否
 * 会改变行度量，静态无法证实；本条按未证实处理，需真机确认。
 *
 * 与左侧图标容器的关系（「字体大小」档位 1.0）：最矮的图标容器是 32dp（多彩图标）。
 * 单行文字块 = 标题自然行高 + 间距 2dp + 说明自然行高。按 Roboto 度量
 * （ascent 1900/2048 + descent 500/2048 ≈ 1.172em）：16sp ≈ 18.75dp、12sp ≈ 14.06dp，
 * 合计 ≈ 34.8dp，比 32dp 容器高 ≈ 2.8dp；改动前（无间距）≈ 32.8dp，本来就高 ≈ 0.8dp。
 * 以上是按拉丁度量估算：若行度量改由更大的字体（Noto Sans CJK ≈ 1.448em）决定，或用户导入的
 * 自定义字体被设为主字体，自然行高会更高（届时单行块可达 ≈ 42.5dp，超容器 ≈ 10.5dp）。
 * 所以「文字块不高于图标」在多数字体下都不成立，且不是单行行高造成的（行高 18/14 与 18/15
 * 的单行结果相同）。取舍：16sp / 12sp 与 32dp 图标容器都不动，只把此前不存在的「标题—说明」
 * 间距补到 2dp，把已有的 ≈ 0.8dp 超出放大到 ≈ 2.8dp。要回到 ≤ 32dp 只有两条路——缩小字号或
 * 加大图标容器，两者都不在本轮范围内，因此保留现状并以本节数字备案。
 * 为什么不靠收紧行高解决：Trim.Both 配默认的 Mode.Fixed 时，「同一行既是首行又是末行」直接跳过
 * 行高（只有 Mode.Tight 例外），所以单行高度由字形自然行高决定，**调低行高对单行没有任何影响**；
 * 调低只会把折行时的行间空白压成重叠。Mode.Tight 会跳过这个早退、把行盒压到指定行高；行高
 * 小于字形自然高时上游 KDoc 明确警告会裁字，因此没有采用。
 * 因此在不改字号、不改图标容器的前提下，单行超出容器无法靠行高消除。
 * 图标容器与字形、间距都按应用内档位 × 系统字体缩放放大；系统开启非线性字体缩放
 * （`isNonLinearFontScalingActive` 的阈值是 1.05）时，字形与 dp 的比例会有偏差。
 * 说明折成多行时行盒更高——那是文案长度，这里不截断文案。
 */
internal const val APP_PREFERENCE_ITEM_TITLE_SIZE_SP = 16
internal const val APP_PREFERENCE_ITEM_TITLE_LINE_HEIGHT_SP = 18
internal const val APP_PREFERENCE_ITEM_SUBTITLE_SIZE_SP = 12
internal const val APP_PREFERENCE_ITEM_SUBTITLE_LINE_HEIGHT_SP = 15

/**
 * 标题与说明之间的小间距（基础值，实际值随字号倍率放大）。
 * 它要大于说明折行时相邻两行之间的空白，否则多行说明的第二行会被读成标题的续行。
 * 取值推导与拉丁/非拉丁两种行度量下的数字都在文件头，不在这里重复。
 */
internal const val APP_PREFERENCE_TITLE_SUBTITLE_GAP_DP = 2

/**
 * 分组标题：17sp / 行高 21sp。比设置项标题(16sp)大一档；页面顶栏标题取 theme 的 titleLarge(22sp)，
 * 17sp 仍在它之下，层级不破，也不会再出现“分组标题比设置项标题还小”。
 * 字重沿用主题字阶（受 AppFontWeightPreset 全局字重档位控制），不在这里写死。
 */
internal const val APP_PREFERENCE_SECTION_TITLE_SIZE_SP = 17
internal const val APP_PREFERENCE_SECTION_TITLE_LINE_HEIGHT_SP = 21

/**
 * 设置分组的水平外边距：分组卡片与列表左右边缘之间的距离。
 * 分组标题与设置项图标对齐要靠它参与计算，不要再写第二份 16dp。
 */
internal const val APP_PREFERENCE_GROUP_HORIZONTAL_MARGIN_DP = 16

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

// 关闭字体额外留白，并裁掉首行顶/末行底的额外行距；单行时行高不生效（见文件头），
// 折行时行高才是相邻两行的基线间距。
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
 * 按应用内「字体大小」档位与系统字体缩放一起放大一个 dp 值。
 * 图标几何与文字间距共用这一份换算，否则字号一调大，文字就会高于左侧图标、
 * 或者标题—说明间距被行高预算挤掉。
 */
@Composable
fun appPreferenceScaledSize(value: Dp): Dp {
    val systemFontScale = LocalDensity.current.fontScale
    return value * rememberAppPreferenceFontScale() * systemFontScale
}

@Composable
fun appPreferenceScaledIconSize(size: Dp): Dp = appPreferenceScaledSize(size)

/** 标题与说明之间的小间距；随字号倍率缩放，与共享行的行高保持同一比例。 */
@Composable
fun rememberAppPreferenceTitleSubtitleGap(): Dp =
    appPreferenceScaledSize(APP_PREFERENCE_TITLE_SUBTITLE_GAP_DP.dp)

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
 * 设置项文字列：标题在上、说明在下，两者之间是 [rememberAppPreferenceTitleSubtitleGap]。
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
    // 空串说明不占行，避免不同调用点因为 null / "" 多出一条说明的高度差。
    val subtitleText = subtitle?.takeIf { it.isNotBlank() }
    Column(
        modifier = modifier,
        // 标题与说明之间留 APP_PREFERENCE_TITLE_SUBTITLE_GAP_DP（随字号倍率放大），
        // 比说明折行后的行盒空白(约 0.94dp)大，理由与两种行度量的数字见文件头。
        verticalArrangement = Arrangement.spacedBy(rememberAppPreferenceTitleSubtitleGap()),
    ) {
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
