package com.android.bilix.app.core.ui

import androidx.compose.ui.text.style.TextOverflow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class VideoCardTitleDisplayPolicyTest {

    @Test
    fun truncatedTitlesStayAtTwoLines() {
        assertEquals(2, resolveVideoCardTitleMaxLines(showFullCardContent = false))
        assertEquals(TextOverflow.Ellipsis, resolveVideoCardTitleOverflow(showFullCardContent = false))
    }

    @Test
    fun fullCardContentExpandsTitles() {
        assertEquals(Int.MAX_VALUE, resolveVideoCardTitleMaxLines(showFullCardContent = true))
        assertEquals(TextOverflow.Visible, resolveVideoCardTitleOverflow(showFullCardContent = true))
    }

    @Test
    fun truncatedMaxLinesCanStayStricterThanDefault() {
        assertEquals(1, resolveVideoCardTitleMaxLines(showFullCardContent = false, truncatedMaxLines = 1))
        assertEquals(Int.MAX_VALUE, resolveVideoCardTitleMaxLines(showFullCardContent = true, truncatedMaxLines = 1))
    }
}
