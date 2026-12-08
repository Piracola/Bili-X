package com.android.bilix.app.core.ui

import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class AppShapesTest {

    @Test
    fun nonGlassMiuix_fillAndBorderShareUpstreamSquircleGeometry() {
        val fill = AppShapes.resolveContainerShape(ContainerLevel.Card, liquidGlassEnabled = false)
        val border = AppShapes.resolveBorderedContainerShape(ContainerLevel.Card, liquidGlassEnabled = false)
        assertEquals(MiuixContainerShape(16.dp), fill)
        assertEquals(fill, border)
        assertIs<RoundedCornerShape>(
            AppShapes.resolveContainerShape(ContainerLevel.Card, liquidGlassEnabled = true)
        )
    }

    // 折叠后圆角表只剩一份，两种 uiStyle 的差异已不存在。
    @Test
    fun nonGlassMiuix_usesRoleCornersWithoutChangingOtherModes() {
        val expected = mapOf(
            ContainerLevel.Card to 16.dp,
            ContainerLevel.MediaCover to 12.dp,
            ContainerLevel.ProminentCard to 20.dp,
            ContainerLevel.Chip to 10.dp,
        )
        expected.forEach { (role, radius) ->
            assertEquals(radius, AppShapes.resolveContainerCornerDp(role, liquidGlassEnabled = false))
            assertEquals(radius, AppShapes.resolveContainerCornerDp(role, liquidGlassEnabled = true))
        }
    }

    @Test
    fun pillRadius_is22Dp() {
        assertEquals(22.dp, AppShapes.resolveContainerCornerDp(ContainerLevel.Pill, liquidGlassEnabled = false))
        assertEquals(22.dp, AppShapes.resolveContainerCornerDp(ContainerLevel.Pill, liquidGlassEnabled = true))
    }

    @Test
    fun dialogRadius_is32Dp() {
        assertEquals(32.dp, AppShapes.resolveContainerCornerDp(ContainerLevel.Dialog, liquidGlassEnabled = false))
        assertEquals(32.dp, AppShapes.resolveContainerCornerDp(ContainerLevel.Dialog, liquidGlassEnabled = true))
    }

    @Test
    fun scaledRoleCorners_useTheSingleCornerScale() {
        // Field 基准 10dp × 1.15 = 11.5dp，Tag 基准 4dp × 1.15 = 4.6dp。
        assertEquals(
            11.5f,
            AppShapes.resolveContainerCornerDp(ContainerLevel.Field, liquidGlassEnabled = true).value,
            1e-3f,
        )
        assertEquals(
            4.6f,
            AppShapes.resolveContainerCornerDp(ContainerLevel.Tag, liquidGlassEnabled = true).value,
            1e-3f,
        )
    }

    @Test
    fun prominentCard_isFullyRoundedWhileSheetIsTopRounded() {
        val prominentCard = AppShapes.resolveContainerShape(
            level = ContainerLevel.ProminentCard,
            liquidGlassEnabled = true,
        )
        val sheet = AppShapes.resolveContainerShape(
            level = ContainerLevel.Sheet,
            liquidGlassEnabled = true,
        ) as RoundedCornerShape

        assertEquals(RoundedCornerShape(20.dp), prominentCard)
        // Sheet 只有顶部圆角：底部保持直角，两个顶角相等且非零。
        assertEquals(CornerSize(0.dp), sheet.bottomStart)
        assertEquals(CornerSize(0.dp), sheet.bottomEnd)
        assertEquals(sheet.topStart, sheet.topEnd)
        assertTrue(sheet.topStart != CornerSize(0.dp))
    }

    @Test
    fun cornerRadiusOverride_replacesTokenWithoutChangingTheLevel() {
        // 首页网格卡在 4dp 间距下改用 8dp：覆盖值原样生效。
        assertEquals(
            RoundedCornerShape(8.dp),
            AppShapes.resolveContainerShape(ContainerLevel.Card, true, 8.dp),
        )
        // 非玻璃仍走同一条 squircle 轮廓，只是半径变小。
        assertEquals(
            MiuixContainerShape(8.dp),
            AppShapes.resolveContainerShape(ContainerLevel.Card, false, 8.dp),
        )
        // 不传覆盖时沿用档次 token，其余页面圆角不变。
        assertEquals(
            RoundedCornerShape(AppShapes.resolveContainerCornerDp(ContainerLevel.Card)),
            AppShapes.resolveContainerShape(ContainerLevel.Card),
        )
    }

    @Test
    fun borderedContainerShape_usesRoundedCornerShape() {
        val shape = AppShapes.resolveBorderedContainerShape(
            level = ContainerLevel.Dialog,
            liquidGlassEnabled = true,
        )
        assertIs<RoundedCornerShape>(shape)
    }
}
