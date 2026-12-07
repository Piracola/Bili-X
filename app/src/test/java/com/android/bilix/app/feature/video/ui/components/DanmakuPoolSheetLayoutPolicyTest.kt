package com.android.bilix.app.feature.video.ui.components

import androidx.compose.ui.unit.dp
import java.nio.file.Files
import java.nio.file.Paths
import kotlin.io.path.readText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DanmakuPoolSheetLayoutPolicyTest {

    @Test
    fun `danmaku pool search row matches item row height and uses thin border`() {
        assertEquals(40.dp, DANMAKU_POOL_ROW_MIN_HEIGHT)
        assertEquals(
            DANMAKU_POOL_ROW_INNER_HEIGHT + DANMAKU_POOL_ROW_VERTICAL_PADDING * 2,
            DANMAKU_POOL_ROW_MIN_HEIGHT
        )
        assertEquals(0.5.dp, DANMAKU_POOL_SEARCH_BORDER_WIDTH)
    }
}
