package com.android.bilix.app.core.ui

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class BottomBarContentPaddingPolicyTest {

    @Test
    fun `floating phone content includes body inset gap and navigation bars`() {
        assertEquals(
            120.dp,
            resolveBottomBarContentPadding(
                navigationBarsBottom = 24.dp,
                reserveBottomBar = true,
                isBottomBarFloating = true,
                hasUiSkinDecoration = false,
                extraContentPadding = 8.dp,
            ),
        )
    }

    @Test
    fun `docked tablet content uses docked body without floating inset`() {
        assertEquals(
            108.dp,
            resolveBottomBarContentPadding(
                navigationBarsBottom = 24.dp,
                reserveBottomBar = true,
                isBottomBarFloating = false,
                hasUiSkinDecoration = false,
                extraContentPadding = 8.dp,
            ),
        )
    }

    @Test
    fun `side navigation content only keeps system and content padding`() {
        assertEquals(
            32.dp,
            resolveBottomBarContentPadding(
                navigationBarsBottom = 24.dp,
                reserveBottomBar = false,
                isBottomBarFloating = true,
                hasUiSkinDecoration = false,
                extraContentPadding = 8.dp,
            ),
        )
    }

    @Test
    fun `negative inputs are clamped`() {
        assertEquals(
            0.dp,
            resolveBottomBarContentPadding(
                navigationBarsBottom = (-4).dp,
                reserveBottomBar = false,
                isBottomBarFloating = false,
                hasUiSkinDecoration = false,
                extraContentPadding = (-8).dp,
            ),
        )
    }

    @Test
    fun `floating skin reserves actual decorated shell`() {
        assertEquals(
            144.dp,
            resolveBottomBarContentPadding(
                navigationBarsBottom = 24.dp,
                reserveBottomBar = true,
                isBottomBarFloating = true,
                hasUiSkinDecoration = true,
                extraContentPadding = 8.dp,
            ),
        )
    }

    @Test
    fun `vertical phone dock keeps only navigation bars and extra padding`() {
        assertEquals(
            32.dp,
            resolveBottomBarContentPadding(
                navigationBarsBottom = 24.dp,
                reserveBottomBar = true,
                isBottomBarFloating = true,
                hasUiSkinDecoration = true,
                extraContentPadding = 8.dp,
                isVerticalDock = true,
            ),
        )
    }
}
