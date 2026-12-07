package com.android.bilix.app.feature.settings

import com.android.bilix.app.core.store.SettingsManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedSettingsSelectionPolicyTest {

    @Test
    fun `resolveFeedApiSegmentOptions should preserve enum order and labels`() {
        val options = resolveFeedApiSegmentOptions()

        assertEquals(SettingsManager.FeedApiType.entries.size, options.size)
        assertEquals(SettingsManager.FeedApiType.WEB, options[0].value)
        assertEquals("网页端", options[0].label)
        assertEquals(SettingsManager.FeedApiType.MOBILE, options[1].value)
        assertEquals("手机端", options[1].label)
    }

    @Test
    fun `legacy feed api type migrates to ordered feed sources`() {
        assertEquals(
            listOf(SettingsManager.FeedSource.WEB),
            SettingsManager.decodeFeedSources(raw = null, legacyType = SettingsManager.FeedApiType.WEB),
        )
        assertEquals(
            listOf(SettingsManager.FeedSource.MOBILE),
            SettingsManager.decodeFeedSources(raw = null, legacyType = SettingsManager.FeedApiType.MOBILE),
        )
        assertEquals(
            listOf(SettingsManager.FeedSource.MOBILE, SettingsManager.FeedSource.WEB),
            SettingsManager.decodeFeedSources(raw = null, legacyType = SettingsManager.FeedApiType.MERGED),
        )
        assertEquals(
            listOf(SettingsManager.FeedSource.DESKTOP, SettingsManager.FeedSource.WEB),
            SettingsManager.decodeFeedSources(
                raw = "desktop,web,desktop,invalid",
                legacyType = SettingsManager.FeedApiType.MOBILE,
            ),
        )
    }

    @Test
    fun `feed source draft keeps at least one item and reorders within bounds`() {
        val single = listOf(SettingsManager.FeedSource.WEB)
        assertEquals(single, toggleFeedSourceInDraft(single, SettingsManager.FeedSource.WEB))

        val added = toggleFeedSourceInDraft(single, SettingsManager.FeedSource.DESKTOP)
        assertEquals(
            listOf(SettingsManager.FeedSource.WEB, SettingsManager.FeedSource.DESKTOP),
            added,
        )

        val moved = moveFeedSourceInDraft(added, index = 1, delta = -1)
        assertEquals(
            listOf(SettingsManager.FeedSource.DESKTOP, SettingsManager.FeedSource.WEB),
            moved,
        )
        assertEquals(moved, moveFeedSourceInDraft(moved, index = 0, delta = -1))

        val dialogItems = buildFeedSourceDialogItems(moved)
        assertEquals(listOf(1, 2, null), dialogItems.map { it.orderNumber })
        assertEquals(
            listOf(
                SettingsManager.FeedSource.DESKTOP,
                SettingsManager.FeedSource.WEB,
                SettingsManager.FeedSource.MOBILE,
            ),
            dialogItems.map { it.source },
        )
    }
}
