package com.android.bilix.app.feature.video.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.android.bilix.app.core.ui.LocalAppThemeConfig
import com.android.bilix.app.core.ui.motion.AppMotionTokens
import com.android.bilix.app.core.ui.rememberAppBottomSheetMotion

/** Inline expansion, with one owner for both height and content lifetime. */
@Composable
internal fun CommentContentReveal(
    visible: Boolean,
    modifier: Modifier = Modifier,
    animateInitialAppearance: Boolean = false,
    content: @Composable () -> Unit,
) {
    val sheetMotion = rememberAppBottomSheetMotion()
    val reducedMotion = sheetMotion.reducedMotion ||
        !LocalAppThemeConfig.current.uiEntranceAnimationEnabled
    val visibility = remember {
        MutableTransitionState(visible && (!animateInitialAppearance || reducedMotion))
    }
    visibility.targetState = visible
    // Visibility owns both layout and content lifetime. Repeated taps retarget the
    // current transition; an outer animateContentSize must not chase the same height.
    AnimatedVisibility(
        visibleState = visibility,
        modifier = modifier,
        enter = if (reducedMotion) {
            fadeIn(AppMotionTokens.bottomSheetFadeEnterSpec())
        } else {
            // Shared with the cascading conversation transition.
            expandVertically(
                animationSpec = commentCascadeSpring(true),
                expandFrom = Alignment.Top,
            ) + fadeIn(commentCascadeSpring(true))
        },
        exit = if (reducedMotion) {
            fadeOut(AppMotionTokens.bottomSheetFadeExitSpec())
        } else {
            shrinkVertically(
                animationSpec = commentCascadeSpring(false),
                shrinkTowards = Alignment.Top,
            ) + fadeOut(commentCascadeSpring(false))
        },
    ) {
        content()
    }
}
