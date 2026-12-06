package com.android.bilix.app.feature.video

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.bilix.app.core.plugin.skin.InstalledUiSkinPackage
import com.android.bilix.app.core.plugin.skin.LocalUiSkinState
import com.android.bilix.app.core.plugin.skin.UiSkinAssets
import com.android.bilix.app.core.plugin.skin.UiSkinManifest
import com.android.bilix.app.core.plugin.skin.UiSkinState
import com.android.bilix.app.core.plugin.skin.UiSkinSurface
import com.android.bilix.app.core.plugin.skin.assetPath
import com.android.bilix.app.feature.video.ui.components.LikeBurstAnimation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LikeFeedbackSettingsUiTest {
    @get:Rule val rule = createComposeRule()

    private fun likeEffectSkin() = InstalledUiSkinPackage(
        manifest = UiSkinManifest(
            formatVersion = 1, skinId = "feedback-test", displayName = "Feedback", version = "1",
            apiVersion = 1, surfaces = setOf(UiSkinSurface.LIKE_EFFECT),
            assets = UiSkinAssets(likeEffectPreview = "like.png"),
        ),
        packageSha256 = "feedback-test", packagePath = "", installedAtMillis = 0L,
        assetFiles = mapOf("like.png" to "/unused/like.png"),
    )

    @Test
    fun likeBurstRendersArtAndConsumesEachEvent() {
        // 皮肤分支选择是纯逻辑：关闭时回落到内置图标，声明 LIKE_EFFECT 且启用时交给皮肤资源。
        val skin = likeEffectSkin()
        val selector: (UiSkinAssets) -> String? = { it.likeEffectAnimation ?: it.likeEffectPreview }
        assertNull(UiSkinState(enabled = false, activeSkin = skin).assetPath(UiSkinSurface.LIKE_EFFECT, selector))
        assertEquals(
            "/unused/like.png",
            UiSkinState(enabled = true, activeSkin = skin).assetPath(UiSkinSurface.LIKE_EFFECT, selector),
        )

        val visible = mutableStateOf(false)
        val skinEnabled = mutableStateOf(false)
        var completed = 0
        rule.setContent {
            CompositionLocalProvider(
                LocalUiSkinState provides UiSkinState(skinEnabled.value, skin),
            ) {
                LikeBurstAnimation(
                    visible = visible.value,
                    modifier = Modifier.testTag("like_feedback_art"),
                    onAnimationEnd = { completed++; visible.value = false },
                )
            }
        }
        // 未触发时不渲染，也不消费事件。
        rule.onNodeWithTag("like_feedback_art").assertDoesNotExist()
        rule.runOnIdle { assertEquals(0, completed) }

        // 内置图标分支：渲染并在展示时长后消费一次事件。
        rule.runOnIdle { visible.value = true }
        rule.waitForIdle()
        rule.onNodeWithTag("like_feedback_art").assertIsDisplayed()
        rule.waitUntil(5_000) { completed == 1 }
        rule.waitForIdle()
        rule.onNodeWithTag("like_feedback_art").assertDoesNotExist()

        // 皮肤分支：皮肤资源接管渲染（资源缺失也不影响事件消费）。
        rule.runOnIdle { skinEnabled.value = true; visible.value = true }
        rule.waitForIdle()
        rule.onNodeWithTag("like_feedback_art").assertExists()
        rule.waitUntil(5_000) { completed == 2 }
        rule.waitForIdle()
        rule.onNodeWithTag("like_feedback_art").assertDoesNotExist()
        rule.runOnIdle { assertEquals(2, completed) }
    }
}
