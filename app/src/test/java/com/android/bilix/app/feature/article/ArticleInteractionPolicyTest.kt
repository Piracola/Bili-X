package com.android.bilix.app.feature.article

import com.android.bilix.app.data.model.response.ArticleStats
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ArticleInteractionPolicyTest {
    @Test
    fun `partial interaction stats retain detail seed and preserve real zero`() {
        val merged = mergeArticleInteractionStats(
            primary = ArticleStats(like = 0),
            seed = ArticleStats(like = 15, reply = 40, favorite = 6),
        )
        assertEquals(0L, merged?.like)
        assertEquals(40L, merged?.reply)
        assertEquals(6L, merged?.favorite)
        assertNull(merged?.share)
        assertNull(mergeArticleInteractionStats(null, null))
    }

    @Test
    fun `action count follows unified stat format`() {
        val originalFormatLocale = Locale.getDefault(Locale.Category.FORMAT)
        Locale.setDefault(Locale.Category.FORMAT, Locale.ROOT)
        try {
            assertEquals("0", formatArticleActionCount(0))
            assertEquals("9999", formatArticleActionCount(9999))
            assertEquals("1.0万", formatArticleActionCount(10000))
            assertEquals("1.2万", formatArticleActionCount(12345))
            assertEquals("123.5万", formatArticleActionCount(1_234_567))
            assertEquals("1.0亿", formatArticleActionCount(100000000))
            assertEquals("1.2亿", formatArticleActionCount(123_456_789))
            assertEquals("92233720368.5亿", formatArticleActionCount(Long.MAX_VALUE))
        } finally {
            Locale.setDefault(Locale.Category.FORMAT, originalFormatLocale)
        }
    }
}
