package com.android.bilix.app.feature.message

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.android.bilix.app.feature.home.components.cards.WallpaperPalette
import com.android.bilix.app.feature.home.components.cards.resolveVideoCardAmbientDrawSpec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MessageGlassSurfacePolicyTest {

    @Test
    fun bubbleWidthAdaptsToAvailableSpaceAndCapsOnLargeScreens() {
        assertEquals(0.dp, resolveMessageBubbleMaxWidth(0.dp))
        assertEquals(275.52f, resolveMessageBubbleMaxWidth(328.dp).value, 0.01f)
        assertEquals(420.dp, resolveMessageBubbleMaxWidth(600.dp))
    }

    @Test
    fun yFractionClampsToVisibleScreen() {
        assertEquals(0.5f, resolveMessageGlassYFraction(positionY = Float.NaN, screenHeightPx = 1000f))
        assertEquals(0.5f, resolveMessageGlassYFraction(positionY = 100f, screenHeightPx = 0f))
        assertEquals(0f, resolveMessageGlassYFraction(positionY = -20f, screenHeightPx = 1000f))
        assertEquals(1f, resolveMessageGlassYFraction(positionY = 2000f, screenHeightPx = 1000f))
        assertEquals(0.25f, resolveMessageGlassYFraction(positionY = 250f, screenHeightPx = 1000f))
    }

    @Test
    fun bubbleFallbackKeepsOutgoingPrimaryAndIncomingVariant() {
        val primary = Color.Red
        val variant = Color.Gray
        assertEquals(
            primary,
            resolveMessageBubbleFallbackContainerColor(
                isOwnMessage = true,
                primary = primary,
                surfaceVariant = variant,
            ),
        )
        assertEquals(
            variant,
            resolveMessageBubbleFallbackContainerColor(
                isOwnMessage = false,
                primary = primary,
                surfaceVariant = variant,
            ),
        )
    }

    @Test
    fun glassSpecReusesCardWallpaperTintWhenBackdropIsVisible() {
        val palette = WallpaperPalette(
            topColor = Color.Blue,
            bottomColor = Color.Red,
        )
        val defaultContainerColor = Color.White
        val defaultBorderColor = Color.Black
        val spec = resolveMessageGlassDrawSpec(
            wallpaperPalette = palette,
            yFraction = 0f,
            isDarkTheme = true,
            defaultContainerColor = defaultContainerColor,
            defaultBorderColor = defaultBorderColor,
            wallpaperVisible = true,
            dynamicTintEnabled = true,
        )
        val cardSpec = resolveVideoCardAmbientDrawSpec(
            wallpaperPalette = palette,
            yFraction = 0f,
            coverTint = null,
            wallpaperTintEnabled = true,
            isDarkTheme = true,
            defaultContainerColor = defaultContainerColor,
            defaultBorderColor = defaultBorderColor,
            frostedGlassEnabled = true,
            dynamicTintEnabled = true,
        )

        assertEquals(cardSpec, spec)
        assertTrue(spec.containerColor != defaultContainerColor)
        assertTrue(spec.containerColor != palette.topColor)
        assertTrue(spec.containerColor.alpha < 1f)
    }

    @Test
    fun glassSpecFallsBackToDefaultColorsWhenTintDisabled() {
        val palette = WallpaperPalette(topColor = Color.Blue, bottomColor = Color.Red)
        val defaultContainerColor = Color.White
        val defaultBorderColor = Color.Black
        val spec = resolveMessageGlassDrawSpec(
            wallpaperPalette = palette,
            yFraction = 0f,
            isDarkTheme = false,
            defaultContainerColor = defaultContainerColor,
            defaultBorderColor = defaultBorderColor,
            wallpaperVisible = true,
            dynamicTintEnabled = false,
        )
        val cardSpec = resolveVideoCardAmbientDrawSpec(
            wallpaperPalette = palette,
            yFraction = 0f,
            coverTint = null,
            wallpaperTintEnabled = true,
            isDarkTheme = false,
            defaultContainerColor = defaultContainerColor,
            defaultBorderColor = defaultBorderColor,
            frostedGlassEnabled = false,
            dynamicTintEnabled = false,
        )

        assertEquals(cardSpec, spec)
        assertEquals(defaultContainerColor, spec.containerColor)
        assertEquals(1f, spec.containerColor.alpha)
        assertEquals(defaultBorderColor, spec.borderColor)
        assertEquals(0f, spec.coverGlowAlpha)
    }
}
