package com.android.bilix.app.feature.home.components.cards

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** 手机窄屏默认把发布时间收进作者行，这些用例锁住文案与卡片接线。 */
class VideoCardInlinePublishTimeTest {

    @Test
    fun `row text drops the standalone publish prefix`() {
        assertEquals("3小时前", resolveVideoCardInlinePublishText("发布于 3小时前"))
        assertEquals("昨天 18:30", resolveVideoCardInlinePublishText("发布于 昨天 18:30"))
    }

    @Test
    fun `blank publish time leaves the owner line untouched`() {
        assertEquals("", resolveVideoCardInlinePublishText(""))
        assertEquals("", resolveVideoCardInlinePublishText("   "))
    }

    @Test
    fun `text without the prefix is kept as is`() {
        assertEquals("08-20", resolveVideoCardInlinePublishText("08-20"))
    }

    @Test
    fun `elegant card moves the publish time from the footer row into the owner line`() {
        val source = File("src/main/java/com/android/bilix/app/feature/home/components/cards/VideoCard.kt")
            .readText()

        assertTrue(source.contains("footerPublishTimeText = if (inlinePublishTime) \"\" else publishTimeRowText"))
        assertTrue(source.contains("compactCornerFooter && !inlinePublishTime &&"))
        assertTrue(source.contains("inlinePublishText = inlinePublishText,"))
    }
}
