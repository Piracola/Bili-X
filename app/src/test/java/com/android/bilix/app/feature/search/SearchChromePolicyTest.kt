package com.android.bilix.app.feature.search

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.android.bilix.app.core.ui.resolveAppTopChromePolicy
import com.android.bilix.app.feature.home.components.resolveHomeTopSearchContainerShape
import com.android.bilix.app.feature.home.components.resolveHomeTopSearchPillHeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchChromePolicyTest {

    @Test
    fun `search fields stay a capsule with all four corners at half height at any width`() {
        val chrome = resolveAppTopChromePolicy()
        assertEquals(
            "The search field must keep the home top search container policy",
            resolveHomeTopSearchContainerShape(chrome),
            resolveSearchInputShape(chrome),
        )
        val fields = listOf(
            resolveSearchInputShape(chrome) to resolveSearchChromeVisualSpec(chrome).inputHeightDp.toFloat(),
            resolveHomeTopSearchContainerShape(chrome) to resolveHomeTopSearchPillHeight(chrome).value,
        )
        for ((shape, heightDp) in fields) {
            for (density in listOf(Density(1f), Density(2.75f))) {
                for (direction in LayoutDirection.entries) {
                    val heightPx = heightDp * density.density
                    val halfHeightPx = heightPx / 2f
                    val widths = listOf(200f, 720f)
                    val outlines = widths.map { width ->
                        shape.createOutline(
                            Size(width * density.density, heightPx),
                            direction,
                            density,
                        ) as Outline.Rounded
                    }
                    val cornersByWidth = outlines.map { outline ->
                        listOf(
                            outline.roundRect.topLeftCornerRadius,
                            outline.roundRect.topRightCornerRadius,
                            outline.roundRect.bottomLeftCornerRadius,
                            outline.roundRect.bottomRightCornerRadius,
                        )
                    }
                    for ((width, corners) in widths.zip(cornersByWidth)) {
                        for (corner in corners) {
                            assertEquals(
                                "Search corners at ${width}dp must be half the height",
                                halfHeightPx,
                                corner.x,
                                0.001f,
                            )
                            assertEquals(halfHeightPx, corner.y, 0.001f)
                        }
                    }
                    assertEquals(cornersByWidth[0], cornersByWidth[1])
                }
            }
        }
    }

    @Test
    fun `search header blur requires the preference and a usable source`() {
        assertFalse(
            shouldUseSearchTopBarHeaderBlur(
                headerBlurRequested = false,
                hazeSourceEnabled = true,
                globalWallpaperVisible = false
            )
        )
        assertFalse(
            shouldUseSearchTopBarHeaderBlur(
                headerBlurRequested = true,
                hazeSourceEnabled = false,
                globalWallpaperVisible = false
            )
        )
        assertTrue(
            shouldUseSearchTopBarHeaderBlur(
                headerBlurRequested = true,
                hazeSourceEnabled = true,
                globalWallpaperVisible = false
            )
        )
    }

    @Test
    fun `disabled top effects select an opaque search chrome independently of liquid glass`() {
        assertTrue(
            shouldUseSearchSolidTopChrome(
                headerBlurRequested = false,
                progressiveBlurRequested = false,
            )
        )
        assertFalse(
            shouldUseSearchSolidTopChrome(
                headerBlurRequested = true,
                progressiveBlurRequested = false,
            )
        )
        assertFalse(
            shouldUseSearchSolidTopChrome(
                headerBlurRequested = false,
                progressiveBlurRequested = true,
            )
        )
    }

    @Test
    fun `global wallpaper disables search header blur`() {
        assertFalse(
            shouldUseSearchTopBarHeaderBlur(
                headerBlurRequested = true,
                hazeSourceEnabled = true,
                globalWallpaperVisible = true
            )
        )
        assertTrue(
            shouldUseSearchTopBarHeaderBlur(
                headerBlurRequested = true,
                hazeSourceEnabled = true,
                globalWallpaperVisible = false
            )
        )
    }
}
