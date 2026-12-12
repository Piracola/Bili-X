package com.android.bilix.app.feature.settings.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.android.bilix.app.core.ui.AppContentColors
import com.android.bilix.app.core.ui.LocalAppThemeConfig
import com.android.bilix.app.core.ui.blur.rememberSurfaceOverlayBackdrop
import com.android.bilix.app.core.ui.components.AppText
import com.android.bilix.app.core.ui.components.LocalAppTopBarIconBackdrop
import com.android.bilix.app.core.ui.components.LocalAppTopBarSurfaceColor
import com.android.bilix.app.feature.home.components.BottomBarMatchedReusableLiquidDock

/**
 * 设置页大标题的玻璃胶囊底。
 *
 * 取代原先垫在标题后面的整块矩形磨砂底：
 * - 液态玻璃档：胶囊与顶栏圆形返回按钮同一套中性玻璃外壳；
 * - 磨砂档：胶囊沿用顶栏衬底那份磨砂材质，只是裁成长圆角并贴住标题；
 * - 无特效节能档：不加材质，标题直接落在页面底色上。
 *
 * 百分比圆角让胶囊随标题宽度变化，始终是长圆角而不是直边矩形。
 */
@Composable
internal fun SettingsGlassTitleChip(
    title: String,
    modifier: Modifier = Modifier,
    /** 与顶栏衬底同材质的圆角衬底；磨砂档用，玻璃档由胶囊外壳自己带材质。 */
    surfaceModifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(percent = 50)
    val glassEnabled = LocalAppThemeConfig.current.liquidGlassEnabled
    if (glassEnabled) {
        BottomBarMatchedReusableLiquidDock(
            shape = shape,
            modifier = modifier,
            backdrop = rememberSurfaceOverlayBackdrop(
                LocalAppTopBarIconBackdrop.current,
                LocalAppTopBarSurfaceColor.current,
            ),
            reuseEnabled = true,
            useNeutralLiquidContainer = true,
            // 胶囊里只有文字，不需要再录制一层玻璃外壳。
            captureShellForContent = false,
        ) {
            SettingsGlassTitleChipContent(title)
        }
        return
    }
    Box(modifier = modifier.clip(shape).then(surfaceModifier)) {
        SettingsGlassTitleChipContent(title)
    }
}

@Composable
private fun SettingsGlassTitleChipContent(title: String) {
    Box(
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
    ) {
        AppText(
            text = title,
            color = AppContentColors.primaryText(),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            // 长标题单行省略：胶囊不会换行把文字挤成两行。
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
