package com.android.bilix.app.feature.plugin

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.android.bilix.app.R
import com.android.bilix.app.core.ui.components.AppPreference
import com.android.bilix.app.feature.settings.SettingsIconRole
import com.android.bilix.app.feature.settings.SettingsNavigationContainerOrigin
import com.android.bilix.app.feature.settings.rememberSettingsSemanticIcon
import com.android.bilix.app.navigation3.BiliPaiNavKey

@Composable
internal fun ContentFilterHistoryPreference(onClick: () -> Unit) {
    SettingsNavigationContainerOrigin(
        target = BiliPaiNavKey.ContentFilterHistory,
        onClick = onClick,
    ) { contentModifier, open ->
        AppPreference(
            title = stringResource(R.string.filtered_content_history_title),
            subtitle = stringResource(R.string.filtered_content_history_entry),
            icon = rememberSettingsSemanticIcon(SettingsIconRole.CONTENT_FILTER_HISTORY),
            onClick = open,
            contentModifier = contentModifier,
        )
    }
}
