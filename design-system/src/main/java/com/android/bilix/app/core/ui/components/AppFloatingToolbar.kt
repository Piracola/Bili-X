package com.android.bilix.app.core.ui.components

import com.android.bilix.app.core.ui.components.appHorizontalScroll as horizontalScroll
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import top.yukonga.miuix.kmp.basic.FloatingToolbar

/** Owns the single horizontal scroll container; callers only supply action buttons and placement. */
@Composable
fun AppFloatingToolbar(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    FloatingToolbar(modifier = modifier, outSidePadding = PaddingValues()) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}
