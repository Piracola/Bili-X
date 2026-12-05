package com.android.bilix.app.core.ui.adaptive

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.android.bilix.app.core.ui.LocalSystemReduceMotion
import com.android.bilix.app.core.ui.WindowRegionLayout
import com.android.bilix.app.core.ui.foldable.FoldableHingePaneSide
import com.android.bilix.app.core.ui.foldable.foldableHingePaneParallax
import com.android.bilix.app.core.util.AppHingeOrientation
import com.android.bilix.app.core.util.LocalAppWindowAdaptiveInfo
import com.android.bilix.app.core.util.layoutHinges
import com.android.bilix.app.core.util.resolveHingeSafeContentRegions

/** Keeps media in the first physical pane and supporting content in the last safe pane. */
@Composable
internal fun AppHingePaneLayout(
    primaryContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    secondaryContent: (@Composable () -> Unit)? = null,
    tertiaryContent: (@Composable () -> Unit)? = null,
    applyPaneParallax: Boolean = true,
) {
    val adaptiveInfo = LocalAppWindowAdaptiveInfo.current
    val hinges = adaptiveInfo.foldingFeature.layoutHinges()
    val clearancePx = with(LocalDensity.current) { 16.dp.roundToPx() }
    val hingeOrientation = adaptiveInfo.foldingFeature.hingeOrientation
    val parallaxEnabled = applyPaneParallax &&
        (secondaryContent != null || tertiaryContent != null) &&
        !LocalSystemReduceMotion.current
    val isHorizontalHinge = hingeOrientation == AppHingeOrientation.Horizontal
    val primarySide = if (isHorizontalHinge) FoldableHingePaneSide.Top else FoldableHingePaneSide.Start
    val trailingSide = if (isHorizontalHinge) FoldableHingePaneSide.Bottom else FoldableHingePaneSide.End

    val wrappedPrimary: @Composable () -> Unit = if (parallaxEnabled) {
        {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .foldableHingePaneParallax(
                        side = primarySide,
                        enabled = true,
                        isDualPane = true,
                        hingeOrientation = hingeOrientation,
                    )
            ) {
                primaryContent()
            }
        }
    } else {
        primaryContent
    }
    val wrappedSecondary: (@Composable () -> Unit)? = secondaryContent?.let { content ->
        if (parallaxEnabled && tertiaryContent == null) {
            {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .foldableHingePaneParallax(
                            side = trailingSide,
                            enabled = true,
                            isDualPane = true,
                            hingeOrientation = hingeOrientation,
                        )
                ) {
                    content()
                }
            }
        } else {
            content
        }
    }
    val wrappedTertiary: (@Composable () -> Unit)? = tertiaryContent?.let { content ->
        if (parallaxEnabled) {
            {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .foldableHingePaneParallax(
                            side = trailingSide,
                            enabled = true,
                            isDualPane = true,
                            hingeOrientation = hingeOrientation,
                        )
                ) {
                    content()
                }
            }
        } else {
            content
        }
    }

    WindowRegionLayout(
        regionProvider = { size, origin ->
            resolveHingeSafeContentRegions(size.width, size.height, hinges, origin, clearancePx)
        },
        primaryContent = wrappedPrimary,
        secondaryContent = wrappedSecondary,
        tertiaryContent = wrappedTertiary,
        modifier = modifier,
    )
}
