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
import com.android.bilix.app.core.ui.components.AppText

/**
 * 设置页大标题的胶囊底。
 *
 * 取代原先垫在标题后面的整块矩形磨砂底：胶囊沿用顶栏衬底那份磨砂材质，
 * 只是裁成长圆角并贴住标题；无特效节能档没有衬底材质，标题直接落在页面底色上。
 *
 * 只在关闭液态玻璃的设置首页使用：那一档顶栏是原生小标题，没有玻璃外壳可借，
 * 所以这里不再保留液态玻璃分支。
 *
 * 百分比圆角让胶囊随标题宽度变化，始终是长圆角而不是直边矩形。
 */
@Composable
internal fun SettingsGlassTitleChip(
    title: String,
    modifier: Modifier = Modifier,
    /** 与顶栏衬底同材质的圆角衬底：磨砂档用，无特效档留空。 */
    surfaceModifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(percent = 50)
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
