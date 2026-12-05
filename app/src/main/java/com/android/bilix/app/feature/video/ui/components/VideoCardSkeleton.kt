package com.android.bilix.app.feature.video.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.android.bilix.app.core.store.HomeWallpaperEffectMode
import com.android.bilix.app.feature.home.HomeFeedSkeletonCard

/** BGM recommendations use ElegantVideoCard, so reuse its home-feed loading silhouette. */
@Composable
fun VideoCardSkeleton(
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") index: Int = 0,
    coverAspectRatio: Float = com.android.bilix.app.core.ui.videoCardCoverAspectRatio(),
    compactMetadata: Boolean = false,
) {
    val animationGate = com.android.bilix.app.core.ui.rememberDecorativeAnimationGate(
        respectComponentMotion = false,
    )
    val pulse = com.android.bilix.app.core.ui.skeleton.rememberSkeletonSweepState(
        animated = animationGate.active,
    )
    HomeFeedSkeletonCard(
        pulse = { pulse.value },
        wallpaperTintEnabled = false,
        wallpaperEffectMode = HomeWallpaperEffectMode.OFF,
        isDataSaverActive = true,
        coverAspectRatio = coverAspectRatio,
        modifier = modifier.then(animationGate.modifier),
        compactMetadata = compactMetadata,
    )
}
