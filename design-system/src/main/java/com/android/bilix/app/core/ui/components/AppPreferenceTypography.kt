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
 * 所以**单行不受 lineHeight 影响**，单行高 = 字体自然行高；行高只对折行后的行间距生效。
 *
 * 字号为什么是 14sp / 11sp：用户 2026-12-09 定「压缩文字、不动左侧图标容器」，同时要求
 * 标题—说明间距加大、说明折行行距减小、两者可区分，目标是「标题 + 说明」整块高度不超过
 * 左侧图标容器。只调间距做不到：2026-12-09 真机实测（2.75 px/dp）给出标题行盒 21.1dp、
 * 说明每行 15.6dp、间距 2.2dp、图标容器 48dp；两行说明实测 54.2dp、超 6.2dp
 * （分项各自取整后相加为 54.5dp，差值来自取整）；而说明第一行的
 * 15.6dp 是字形自然高、压不动，间距越大只会把整块推得更高。所以本轮同时降字号。
 * 改前 16sp / 12sp / 说明行高 15sp / 间距 2dp → 改后 14sp / 11sp / 说明行高 12sp / 间距 2.5dp。
 *
 * 高度核算（全部按上面那台真机实测的比例换算；这个比例不随应用内字号档位与系统字体缩放变化，
 * 图标容器与字形、间距按同一个倍率放大）：
 * 标题自然高 ≈ 1.319dp/sp、说明自然高 ≈ 1.30dp/sp、说明行距 ≈ 1.042dp/sp、间距 2.5dp。
 * 两行说明文字块 = 14×1.319 + 2.5 + 11×1.30 + 12×1.042 ≈ 18.5 + 2.5 + 14.3 + 12.5 = 47.8dp，
 * 对实测的 48dp 容器余 0.2dp；单行说明文字块 ≈ 35.3dp，余 12.7dp。
 * 注意容器口径：代码里只有 38dp（默认）与 32dp（多彩图标）两档规格，48dp 是 38dp 在实测设备上
 * 被字号倍率放大后的实际值。若某一档的容器不随字号倍率放大、而文字照样放大，同一份文字块对
 * 38dp 会超约 9.8dp、对 32dp 超约 15.8dp。这一条静态无法证实，需真机同时量图标容器与文字块高度。
 * 3 行及以上说明仍会超（每多一行再加 12.5dp），且说明没有 maxLines，Mode.Fixed 对中间行不补
 * 行盒边距、溢出会被裁；本轮验收只覆盖「标题 + 说明两行」的条目。
 *
 * 说明行高为什么是 12sp（比改前的 15sp 小）：折行时相邻两行的行盒空白必须小于标题—说明间距，
 * 否则多行说明的第二行会被读成标题的续行。12sp 行距 = 12.5dp，小于 11sp 说明的自然高 14.3dp，
 * 两行行盒因此重叠约 1.8dp；改前 14sp 行高配 12sp 说明只重叠约 1.0dp，本轮其实更紧。
 * 两行的首行与末行都是段落边界行，Mode.Fixed 会为首行顶、末行底在行盒外补边距、不裁切；
 * 只有 3 行及以上的中间行不补边距、溢出会被裁。行盒重叠在真机上会不会压到字形，未实测。
 * 于是「间距 2.5dp > 行盒重叠 1.8dp」成立，标题段与说明段仍可区分。
 *
 * 标题行高 16sp：沿用改前 18sp 配 16sp 的同一比例（1.125×），只在标题折行时生效。
 *
 * 图标容器与字形、间距都按应用内档位 × 系统字体缩放放大；系统开启非线性字体缩放
 * （`isNonLinearFontScalingActive` 的阈值是 1.05）时，字形与 dp 的比例会有偏差。
 * 说明折成多行时行盒更高——那是文案长度，这里不截断文案。
 */
internal const val APP_PREFERENCE_ITEM_TITLE_SIZE_SP = 14
internal const val APP_PREFERENCE_ITEM_TITLE_LINE_HEIGHT_SP = 16
internal const val APP_PREFERENCE_ITEM_SUBTITLE_SIZE_SP = 11
internal const val APP_PREFERENCE_ITEM_SUBTITLE_LINE_HEIGHT_SP = 12

/**
 * 标题与说明之间的小间距（基础值，实际值随字号倍率放大）。
 * 它要大于说明折行时相邻两行的行盒重叠，否则多行说明的第二行会被读成标题的续行。
 * 取值推导与高度核算都在文件头，不在这里重复。
 */
internal const val APP_PREFERENCE_TITLE_SUBTITLE_GAP_DP = 2.5f

/**
 * 分组标题：17sp / 行高 21sp。设置项标题本轮压到 14sp，分组标题按用户「其余口径不变」保持 17sp，
 * 两者差 3sp，层级只会更明显、不会出现“分组标题比设置项标题还小”；页面顶栏标题取 theme 的
 * titleLarge(22sp)，17sp 仍在它之下，层级不破。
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
        // 比说明折行后的行盒重叠(约 1.8dp)更明显，数字与推导见文件头。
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
