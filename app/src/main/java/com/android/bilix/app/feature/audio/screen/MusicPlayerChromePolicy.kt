package com.android.bilix.app.feature.audio.screen

import com.android.bilix.app.core.theme.AppNativeChromeTokens

internal data class MusicPlayerChromeSpec(
    val glassEnabled: Boolean,
    val usePaletteImmersiveBackdrop: Boolean,
    val coverShapeIsCircle: Boolean,
    val horizontalPaddingDp: Int,
    val playButtonSizeDp: Int,
    val skipButtonSizeDp: Int,
    val coverStyle: MusicCoverStyle = MusicCoverStyle.APPLE_MUSIC_CARD
)

internal fun resolveMusicPlayerChromeSpec(
    glassEnabled: Boolean,
    coverStyle: MusicCoverStyle = MusicCoverStyle.APPLE_MUSIC_CARD
): MusicPlayerChromeSpec {
    return MusicPlayerChromeSpec(
        glassEnabled = glassEnabled,
        // The artwork-derived backdrop is the screen identity. Disabling liquid refraction
        // switches chrome to frosted glass, but must not replace the backdrop with a theme fill.
        usePaletteImmersiveBackdrop = true,
        coverShapeIsCircle = true,
        horizontalPaddingDp = AppNativeChromeTokens.denseHorizontalSpacingDp,
        playButtonSizeDp = 68,
        skipButtonSizeDp = 48,
        coverStyle = coverStyle
    )
}
