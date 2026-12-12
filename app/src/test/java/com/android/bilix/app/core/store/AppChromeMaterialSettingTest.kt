package com.android.bilix.app.core.store

import com.android.bilix.app.core.ui.AppChromeMaterial
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 顶栏与底栏的材质已经并到同一处档位。
 *
 * 新键优先；还没有新键时尊重已有的全局液态玻璃选择，其次看旧的顶栏 / 底栏磨砂开关。
 */
class AppChromeMaterialSettingTest {

    @Test
    fun storedMaterialWinsOverLegacyFlags() {
        val material = resolveAppChromeMaterialSetting(
            storedValue = AppChromeMaterialSetting.SOLID.value,
            legacyLiquidGlassEnabled = true,
            legacyHeaderBlurEnabled = true,
            legacyBottomBarBlurEnabled = true,
        )

        assertEquals(AppChromeMaterialSetting.SOLID, material)
    }

    @Test
    fun existingGlobalLiquidGlassChoiceIsRespected() {
        val material = resolveAppChromeMaterialSetting(
            storedValue = null,
            legacyLiquidGlassEnabled = true,
            legacyHeaderBlurEnabled = true,
            legacyBottomBarBlurEnabled = false,
        )

        assertEquals(AppChromeMaterialSetting.LIQUID_GLASS, material)
    }

    @Test
    fun eitherLegacyBlurSwitchMapsToTheBlurTier() {
        assertEquals(
            AppChromeMaterialSetting.BLUR,
            resolveAppChromeMaterialSetting(
                storedValue = null,
                legacyLiquidGlassEnabled = false,
                legacyHeaderBlurEnabled = true,
                legacyBottomBarBlurEnabled = false,
            )
        )
        assertEquals(
            AppChromeMaterialSetting.BLUR,
            resolveAppChromeMaterialSetting(
                storedValue = null,
                legacyLiquidGlassEnabled = false,
                legacyHeaderBlurEnabled = false,
                legacyBottomBarBlurEnabled = true,
            )
        )
    }

    @Test
    fun noLegacyChoiceMapsToThePlainTier() {
        val material = resolveAppChromeMaterialSetting(
            storedValue = null,
            legacyLiquidGlassEnabled = false,
            legacyHeaderBlurEnabled = false,
            legacyBottomBarBlurEnabled = false,
        )

        assertEquals(AppChromeMaterialSetting.SOLID, material)
    }

    @Test
    fun blurTierDrivesBothTopBarAndBottomBar() {
        val blur = AppChromeMaterialSetting.BLUR
        assertTrue(blur.blurEnabled)
        assertFalse(blur.liquidGlassEnabled)
        assertEquals(AppChromeMaterial.BLUR, blur.chromeMaterial)

        val glass = AppChromeMaterialSetting.LIQUID_GLASS
        assertFalse(glass.blurEnabled)
        assertTrue(glass.liquidGlassEnabled)
        assertEquals(AppChromeMaterial.LIQUID_GLASS, glass.chromeMaterial)

        val solid = AppChromeMaterialSetting.SOLID
        assertFalse(solid.blurEnabled)
        assertFalse(solid.liquidGlassEnabled)
        assertEquals(AppChromeMaterial.SOLID, solid.chromeMaterial)
    }

    /** 机型不支持原生液态玻璃时落到磨砂档：不硬跑玻璃材质，也不改用户存下的档位。 */
    @Test
    fun unsupportedDeviceFallsBackToTheBlurTier() {
        assertEquals(
            AppChromeMaterialSetting.BLUR,
            resolveAppChromeMaterialSetting(
                storedValue = AppChromeMaterialSetting.LIQUID_GLASS.value,
                legacyLiquidGlassEnabled = false,
                legacyHeaderBlurEnabled = false,
                legacyBottomBarBlurEnabled = false,
                liquidGlassSupported = false,
            )
        )
        assertEquals(
            AppChromeMaterialSetting.LIQUID_GLASS,
            resolveAppChromeMaterialSetting(
                storedValue = AppChromeMaterialSetting.LIQUID_GLASS.value,
                legacyLiquidGlassEnabled = false,
                legacyHeaderBlurEnabled = false,
                legacyBottomBarBlurEnabled = false,
                liquidGlassSupported = true,
            )
        )
    }

    @Test
    fun unknownStoredValueFallsBackToPlainTier() {
        assertEquals(
            AppChromeMaterialSetting.SOLID,
            AppChromeMaterialSetting.fromValue(99)
        )
    }
}
