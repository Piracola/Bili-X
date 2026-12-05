package com.android.bilix.app.feature.bangumi

import com.android.bilix.app.feature.home.collectAsHomeFeedState
import com.android.bilix.app.navigation.tabIndicatorPosition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import com.android.bilix.app.core.ui.LocalAppThemeConfig
import com.android.bilix.app.core.ui.AppTopBar
import com.android.bilix.app.core.ui.LocalNavigationBackHandler
import com.android.bilix.app.core.ui.components.AppIcon
import com.android.bilix.app.core.ui.components.AppIconButton
import com.android.bilix.app.core.ui.components.AppSnackbarHost
import com.android.bilix.app.core.ui.rememberAppBackIcon
import com.android.bilix.app.core.ui.globalWallpaperAwareBackground
import com.android.bilix.app.core.ui.blur.rememberChromeBackdropSource
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.android.bilix.app.core.store.SettingsManager
import com.android.bilix.app.core.ui.components.AppLiquidAwareTabRow
import com.android.bilix.app.core.ui.components.AppSegmentOption

/**
 * 首页顶栏「追番」独立页：留在首页 Pager 内，
 * 不切走导航，也不再套一层带返回的番剧二级页。
 */
@Composable
fun HomeBangumiTabPage(
    contentPadding: PaddingValues,
    onBangumiClick: (Long) -> Unit,
    onBangumiEpisodeClick: (Long, Long) -> Unit,
    initialType: Int = 1,
    scrollToTopRequestId: Int = 0,
    viewModel: BangumiHubViewModel = viewModel(),
    pageActive: Boolean = true,
    onOpenFavoritePgc: ((BangumiChannel) -> Unit)? = null,
) {
    val state by viewModel.uiState.collectAsHomeFeedState(pageActive)
    val channelPager = rememberBangumiChannelPagerState(
        channel = state.channel,
        enabled = pageActive && state.page == BangumiHubPage.HOME,
        onChannelSelected = viewModel::selectChannel,
    )
    val inHubHome = state.page == BangumiHubPage.HOME
    val snackbarHostState = remember { SnackbarHostState() }
    val bulletinController = com.android.bilix.app.core.ui.components.LocalAppBulletinController.current
    val handleBack: () -> Unit = { viewModel.consumeBack() }
    LocalNavigationBackHandler(enabled = pageActive && !inHubHome, onBackCompleted = handleBack)
    LaunchedEffect(viewModel, pageActive, bulletinController) {
        if (pageActive) {
            viewModel.messages.collect { message ->
                if (bulletinController != null) {
                    bulletinController.show(message = message)
                } else {
                    snackbarHostState.showSnackbar(message)
                }
            }
        }
    }
    val context = LocalContext.current
    val showPgcTimeline by SettingsManager.getShowPgcTimeline(context)
        .collectAsStateWithLifecycle(initialValue = true)
    val channelOptions = remember {
        BangumiChannel.entries.map { AppSegmentOption(it, it.label) }
    }

    LaunchedEffect(initialType, pageActive) { if (pageActive) viewModel.initialize(initialType) }
    LaunchedEffect(showPgcTimeline, pageActive) { if (pageActive) viewModel.setShowPgcTimeline(showPgcTimeline) }

    val layoutDirection = LocalLayoutDirection.current
    val themeConfig = LocalAppThemeConfig.current
    val chromeSource = if (themeConfig.liquidGlassEnabled) {
        rememberChromeBackdropSource(recordingBackground = MaterialTheme.colorScheme.background)
    } else null
    val channelBackdrop = chromeSource?.takeIf {
        shouldCaptureBangumiHubChrome(state) && it.isReady
    }?.backdrop
    val density = LocalDensity.current
    var channelHeightPx by remember { mutableIntStateOf(0) }
    val channelHeight = with(density) { channelHeightPx.toDp() }
    val homeTopPadding = contentPadding.calculateTopPadding()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = contentPadding.calculateStartPadding(layoutDirection),
                end = contentPadding.calculateEndPadding(layoutDirection),
            )
    ) {
        Box(
            modifier = Modifier.fillMaxSize()
                .then(chromeSource?.modifier ?: Modifier)
                .globalWallpaperAwareBackground(MaterialTheme.colorScheme.background),
        ) {
            // 顶部避让放进列表，让内容滚动到首页顶栏下方参与渐进模糊与纯色模糊采样。
            Box(Modifier.fillMaxSize().clipToBounds()) {
                BangumiHubContent(
                    state = state,
                    channelPagerState = channelPager,
                    onPrepareChannel = viewModel::prepareHomeChannel,
                    onBangumiClick = onBangumiClick,
                    onEpisodeClick = onBangumiEpisodeClick,
                    onRefreshHome = { viewModel.refreshHome() },
                    onRefreshHomeFollows = viewModel::refreshHomeFollows,
                    onLoadMoreHomeRecommendations = viewModel::loadMoreHomeRecommendations,
                    onLoadMoreHomeFollows = viewModel::loadMoreHomeFollows,
                    onRetryTimeline = viewModel::retryTimeline,
                    onOpenIndex = viewModel::openIndex,
                    onOpenFollow = {
                        if (onOpenFavoritePgc != null) onOpenFavoritePgc(state.channel)
                        else viewModel.openFollowManager()
                    },
                    onIndexCategorySelected = viewModel::selectIndexCategory,
                    onIndexFilterSelected = viewModel::selectIndexFilter,
                    onToggleFiltersExpanded = viewModel::toggleIndexFiltersExpanded,
                    onRetryIndexConditions = viewModel::retryIndexConditions,
                    onRetryIndexResults = viewModel::retryIndexResults,
                    onLoadMoreIndexResults = viewModel::loadMoreIndexResults,
                    onFollowStatusSelected = viewModel::selectFollowStatus,
                    onRefreshFollow = viewModel::refreshFollowManager,
                    onLoadMoreFollow = viewModel::loadMoreFollowManager,
                    onToggleFollowSelection = viewModel::toggleFollowSelection,
                    onSelectAllFollow = viewModel::selectAllFollowItems,
                    onClearFollowSelection = viewModel::clearFollowSelection,
                    onMoveSelectedFollow = viewModel::moveSelectedFollowItems,
                    onMoveSingleFollow = viewModel::updateSingleFollowItem,
                    onUnfollowSingle = viewModel::unfollowSingleItem,
                    onSearchCategorySelected = viewModel::selectSearchCategory,
                    onLoadMoreSearch = viewModel::loadMoreSearch,
                    scrollToTopRequestId = scrollToTopRequestId,
                    listBottomPadding = contentPadding.calculateBottomPadding(),
                    listTopPadding = homeTopPadding + channelHeight,
                    tabBackdrop = null,
                )
            }
        }
        Column(
            modifier = Modifier
                .padding(top = homeTopPadding)
                .fillMaxWidth()
                .onSizeChanged { channelHeightPx = it.height },
        ) {
            if (!inHubHome) {
                AppTopBar(
                    modifier = Modifier.consumeWindowInsets(WindowInsets.statusBars),
                    title = when (state.page) {
                        BangumiHubPage.INDEX -> "索引"
                        BangumiHubPage.FOLLOW -> if (state.channel == BangumiChannel.BANGUMI) "我的追番" else "我的追剧"
                        BangumiHubPage.SEARCH -> "搜索"
                        BangumiHubPage.HOME -> state.channel.label
                    },
                    navigationIcon = {
                        AppIconButton(onClick = handleBack) {
                            AppIcon(rememberAppBackIcon(), contentDescription = "返回")
                        }
                    },
                )
            } else {
                AppLiquidAwareTabRow(
                    // Glass indicator fills the measured slot; native geometry keeps its defaults.
                    liquidGlassAdaptIndicatorToLabel = !themeConfig.liquidGlassEnabled,
                    role = com.android.bilix.app.core.ui.components.AppTabRowRole.SECONDARY,
                    options = channelOptions,
                    selectedValue = state.channel,
                    indicatorPositionProvider = { channelPager.tabIndicatorPosition },
                    isScrollInProgressProvider = { channelPager.isScrollInProgress },
                    onSelectionChange = viewModel::selectChannel,
                    dragSelectionEnabled = channelOptions.size > 1,
                    tapPressRefractionEnabled = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    miuixBackdrop = channelBackdrop,
                )
            }
        }
        if (bulletinController == null) {
            AppSnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = contentPadding.calculateBottomPadding()),
            )
        }
    }
}
