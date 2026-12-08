package com.android.bilix.app.feature.dynamic.components

import com.android.bilix.app.core.ui.AppContentColors
import com.android.bilix.app.core.ui.components.AppIcon
import com.android.bilix.app.core.ui.components.appElasticPress
import com.android.bilix.app.core.ui.components.AppText

import com.android.bilix.app.core.ui.AppSpacingTokens

import com.android.bilix.app.core.ui.motion.AppMotionTokens
import com.android.bilix.app.feature.dynamic.DynamicStatusPalette
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import com.android.bilix.app.core.ui.icons.Icons
import com.android.bilix.app.core.ui.icons.outlined.IosShare
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.android.bilix.app.R
import com.android.bilix.app.core.ui.rememberAppLikeFilledIcon
import com.android.bilix.app.core.ui.rememberAppLikeIcon
import com.android.bilix.app.feature.dynamic.resolveDynamicActionButtonCountText
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
/**
 *  iOS 风格操作按钮 - 现代化胶囊设计
 *
 * @param icon 图标
 * @param count 数量
 * @param label 操作名称，用于选择图标和无障碍描述
 * @param isActive 是否激活状态（如已点赞）
 * @param onClick 点击回调
 */
@Composable
fun ActionButton(
    count: Int,
    label: String,
    isActive: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit = {},
    activeColor: Color = AppContentColors.secondaryText().copy(0.6f),
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val isLike = label == "点赞"
    val isForward = label == "转发"
    val isComment = label == "评论"

    // Ordinary actions remain neutral; confirmed likes use the active theme accent.
    val neutralContentColor = MiuixTheme.colorScheme.onSecondaryVariant
    val buttonColor = when {
        !enabled -> MiuixTheme.colorScheme.disabledOnSecondaryVariant
        isLike && isActive -> DynamicStatusPalette.liked()
        else -> neutralContentColor
    }
    val miuixButtonColors = MiuixButtonDefaults.buttonColors(
        contentColor = buttonColor,
    )

    val interactionSource = remember { MutableInteractionSource() }

    //  优雅的图标 - 根据状态切换填充/描边
    val commentBubbleIcon = ImageVector.vectorResource(R.drawable.ic_dynamic_comment_bubble_24)
    val buttonIcon = when {
        isLike && isActive -> rememberAppLikeFilledIcon()
        isLike -> rememberAppLikeIcon()
        isForward -> Icons.Outlined.IosShare
        isComment -> commentBubbleIcon
        else -> commentBubbleIcon
    }
    val countFadeAnimationSpec = AppMotionTokens.standardSpec<Float>()
    val countSlideAnimationSpec = AppMotionTokens.standardSpec<IntOffset>()
    Box(modifier = modifier) {
        val actionText = remember(count) {
            resolveDynamicActionButtonCountText(count)
        }

        // Miuix 动态底栏使用原生 Button 承载图标和计数。
        MiuixButton(
            onClick = onClick,
            enabled = enabled,
            colors = miuixButtonColors,
            modifier = Modifier
                .fillMaxWidth()
                .appElasticPress(enabled = enabled),
            // This remains a native Miuix button with glass enabled; keep its
            // content metrics independent from the material used by page docks.
            insideMargin = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
        ) {
            AppIcon(
                imageVector = buttonIcon,
                contentDescription = label,
                modifier = Modifier.size(20.dp),
                tint = buttonColor,
            )
            DynamicNativeActionText(
                actionText = actionText,
                countFadeAnimationSpec = countFadeAnimationSpec,
                countSlideAnimationSpec = countSlideAnimationSpec,
                spacing = AppSpacingTokens.ExtraSmall
            )
        }
    }
}

@Composable
private fun DynamicNativeActionText(
    actionText: String?,
    countFadeAnimationSpec: androidx.compose.animation.core.FiniteAnimationSpec<Float>,
    countSlideAnimationSpec: androidx.compose.animation.core.FiniteAnimationSpec<IntOffset>,
    spacing: androidx.compose.ui.unit.Dp
) {
    if (actionText == null) return
    Spacer(modifier = Modifier.width(spacing))
    AnimatedContent(
        targetState = actionText,
        transitionSpec = {
            (fadeIn(animationSpec = countFadeAnimationSpec) +
                slideInVertically(animationSpec = countSlideAnimationSpec) { it / 3 })
                .togetherWith(
                    fadeOut(animationSpec = countFadeAnimationSpec) +
                        slideOutVertically(animationSpec = countSlideAnimationSpec) { -it / 3 }
                )
        },
        label = "nativeActionButtonCount"
    ) { text ->
        AppText(
            text = text,
            // Both native themes share constrained action slots, with or without glass.
            style = MaterialTheme.typography.labelLarge,
            autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(
                minFontSize = MaterialTheme.typography.labelSmall.fontSize,
                maxFontSize = MaterialTheme.typography.labelLarge.fontSize,
            ),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}
