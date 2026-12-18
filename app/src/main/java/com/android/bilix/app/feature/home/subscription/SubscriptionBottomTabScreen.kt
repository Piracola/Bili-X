package com.android.bilix.app.feature.home.subscription

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import com.android.bilix.app.core.ui.icons.Icons
import com.android.bilix.app.core.ui.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.android.bilix.app.R
import com.android.bilix.app.core.ui.AppScaffold
import com.android.bilix.app.core.ui.AppSpacingTokens
import com.android.bilix.app.core.ui.AppTopBar
import com.android.bilix.app.core.ui.LocalAppThemeConfig
import com.android.bilix.app.core.ui.LocalBottomBarContentPadding
import com.android.bilix.app.core.ui.components.AppIcon
import com.android.bilix.app.core.ui.components.AppIconButton
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

@Composable
fun SubscriptionBottomTabScreen(
    pageActive: Boolean,
    isBottomPagerHosted: Boolean,
    scrollToTopChannel: Channel<Unit>? = null,
    onBack: () -> Unit,
    onOpenPluginSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var scrollToTopRequestId by remember { mutableIntStateOf(0) }
    var isArticleOpen by remember { mutableStateOf(false) }
    var searchExpanded by remember { mutableStateOf(false) }
    var refreshRequestId by remember { mutableIntStateOf(0) }
    var quickAddRequestId by remember { mutableIntStateOf(0) }
    var notesRequestId by remember { mutableIntStateOf(0) }
    var markAllReadRequestId by remember { mutableIntStateOf(0) }
    var toolbarState by remember { mutableStateOf(SubscriptionFeedToolbarState()) }
    val glassChrome = LocalAppThemeConfig.current.liquidGlassEnabled

    LaunchedEffect(scrollToTopChannel) {
        val channel = scrollToTopChannel ?: return@LaunchedEffect
        channel.receiveAsFlow().collect {
            scrollToTopRequestId += 1
        }
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomBarPadding = LocalBottomBarContentPadding.current

    AppScaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            if (!isArticleOpen) {
                AppTopBar(
                    title = stringResource(R.string.bottom_nav_subscriptions),
                    navigationIcon = {
                        if (!isBottomPagerHosted) {
                            AppIconButton(onClick = onBack) {
                                AppIcon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                            }
                        }
                    },
                    actions = {
                        val topBarActions: @Composable () -> Unit = {
                            SubscriptionToolbarActions(
                                searchExpanded = searchExpanded,
                                onSearchToggle = { searchExpanded = !searchExpanded },
                                onOpenQuickAdd = { quickAddRequestId += 1 },
                                loading = toolbarState.loading,
                                menuRefreshProgress = toolbarState.refreshProgress,
                                visibleUnreadCount = toolbarState.visibleUnreadCount,
                                savedNotesCount = toolbarState.savedNotesCount,
                                showQuickAddMenuItem = false,
                                onRefresh = { refreshRequestId += 1 },
                                onMarkAllRead = { markAllReadRequestId += 1 },
                                onOpenNotes = { notesRequestId += 1 },
                                onOpenPluginSettings = onOpenPluginSettings,
                            )
                        }
                        if (glassChrome) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) { topBarActions() }
                        } else {
                            topBarActions()
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        val innerTop = innerPadding.calculateTopPadding()
        val bottomPadding = maxOf(innerPadding.calculateBottomPadding(), bottomBarPadding)
        val feedContentPadding = remember(innerTop, bottomPadding) {
            PaddingValues(
                top = innerTop + AppSpacingTokens.Small,
                bottom = bottomPadding + AppSpacingTokens.Large,
                start = AppSpacingTokens.Large,
                end = AppSpacingTokens.Large,
            )
        }
        val articlePadding = remember(statusBarTop, bottomPadding) {
            PaddingValues(
                top = statusBarTop + AppSpacingTokens.Small,
                bottom = bottomPadding + AppSpacingTokens.Large,
                start = AppSpacingTokens.Large,
                end = AppSpacingTokens.Large,
            )
        }
        SubscriptionFeedPage(
            pageActive = pageActive,
            contentPadding = feedContentPadding,
            articleContentPadding = articlePadding,
            scrollToTopRequestId = scrollToTopRequestId,
            onArticleOpenChanged = { isArticleOpen = it },
            onOpenPluginSettings = onOpenPluginSettings,
            externalToolbarEnabled = true,
            externalSearchExpanded = searchExpanded,
            onExternalSearchExpandedChange = { searchExpanded = it },
            externalRefreshRequestId = refreshRequestId,
            externalQuickAddRequestId = quickAddRequestId,
            externalNotesRequestId = notesRequestId,
            externalMarkAllReadRequestId = markAllReadRequestId,
            onToolbarStateChanged = { toolbarState = it },
        )
    }
}
