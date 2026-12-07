package com.android.bilix.app.feature.home.components.cards

import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VideoCardCoverOverlayTextPolicyTest {

    @Test
    fun coverOverlayTextShadowIsSoftAndReadable() {
        val shadow = resolveVideoCardCoverOverlayTextShadow()
        assertTrue(shadow.blurRadius in 2.5f..4.5f)
        assertTrue(shadow.color.alpha in 0.4f..0.7f)
        assertTrue(shadow.offset.y > 0f)
    }

    @Test
    fun elegantVideoCardAppliesSharedCoverOverlayStyle() {
        val source = File(
            "src/main/java/com/android/bilix/app/feature/home/components/cards/VideoCard.kt"
        ).readText()
        assertTrue(source.contains("rememberCoverOverlayTextStyle()"))
        assertTrue(source.contains("style = coverOverlayTextStyle"))
        // 阴影与字号封顶都收敛到共用解析里，页面内不再各取一份 shadow。
        assertFalse(source.contains("TextStyle(shadow = coverOverlayTextShadow)"))
    }

    @Test
    fun coverDurationTextUsesSharedOverlayStyle() {
        val source = File(
            "src/main/java/com/android/bilix/app/feature/home/components/cards/VideoCardCoverDurationText.kt"
        ).readText()
        assertTrue(source.contains("rememberCoverOverlayTextStyle()"))
        assertFalse(source.contains("Color.Black.copy"))
        assertFalse(source.contains("AppSurface("))
    }

    @Test
    fun sharedOverlayStyleOwnsShadowAndCappedSize() {
        val source = File(
            "src/main/java/com/android/bilix/app/feature/home/components/cards/CoverOverlayTextStyle.kt"
        ).readText()
        assertTrue(source.contains("resolveVideoCardCoverOverlayTextShadow()"))
        assertTrue(source.contains("feedContentTypography().coverBadge"))
        assertTrue(source.contains("COVER_OVERLAY_FONT_SCALE_CAP"))
    }
}
