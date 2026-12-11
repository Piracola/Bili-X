package com.android.bilix.app.navigation

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.android.bilix.app.core.store.AccountSessionSnapshot
import com.android.bilix.app.core.store.AccountSessionStore
import com.android.bilix.app.core.store.HomeSettings
import com.android.bilix.app.core.store.SettingsManager
import com.android.bilix.app.core.store.navigation.PhoneDockPlacement
import com.android.bilix.app.core.ui.LocalComponentMotionEnabled
import com.android.bilix.app.core.ui.LocalSystemReduceMotion
import com.android.bilix.app.core.ui.LocalVisualWorkAllowed
import com.android.bilix.app.core.ui.adaptive.MotionTier
import com.android.bilix.app.core.ui.blur.FloatingChromeBackdropDemand
import com.android.bilix.app.core.ui.motion.AppMotionTokens
import com.android.bilix.app.core.ui.transition.resolveVideoCardTransitionChromeReveal
import com.android.bilix.app.core.ui.transition.videoCardTransitionChromeReveal
import com.android.bilix.app.feature.dynamic.DynamicScrollRequest
import com.android.bilix.app.feature.home.HomeScrollRequest
import com.android.bilix.app.feature.home.HomeViewModel
import com.android.bilix.app.core.ui.foldable.foldableHingeDockParallax
import com.android.bilix.app.feature.home.components.BottomBarMatchedDockEdge
import com.android.bilix.app.feature.home.components.BottomBarMatchedDockVisibility
import com.android.bilix.app.feature.home.components.BottomBarUiSkinDecoration
import com.android.bilix.app.feature.home.components.BottomNavItem
import com.android.bilix.app.feature.home.components.FrostedBottomBar
import com.android.bilix.app.feature.home.components.LinkedDockPhase
import com.android.bilix.app.feature.home.components.LiquidGlassRenderConfig
import com.android.bilix.app.feature.home.components.SideDockPlaybackBottomSpacing
import com.android.bilix.app.feature.home.components.VerticalPhoneDockCompactSize
import com.android.bilix.app.feature.home.components.VerticalPhoneDockEdgePadding
import com.android.bilix.app.feature.home.components.verticalPhoneDockProtectedEdges
import com.android.bilix.app.feature.profile.AccountSwitchDialog
import com.android.bilix.app.feature.video.player.MiniPlayerManager
import com.android.bilix.app.navigation3.BiliPaiNavKey
import com.android.bilix.app.navigation3.legacyRouteToBiliPaiNavKey
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.blur.Backdrop

/**
 * 拆出侧栏账号切换弹层与底部导航宿主，降低 AppNavigation 巨型 Composable 的 DEX 指令规模。
 */
@Composable
internal fun AppNavigationSidebarAccountSwitchDialogHost(
    context: Context,
    coroutineScope: CoroutineScope,
    snapshot: AccountSessionSnapshot?,
    homeViewModel: HomeViewModel,
    onDismiss: () -> Unit,
    onAddAccount: () -> Unit,
    onSidebarSessionUpdated: () -> Unit,
    onAccountActivated: () -> Unit,
) {
    val activeAccountMid = snapshot?.activeAccountMid
    AccountSwitchDialog(
        accounts = snapshot?.accounts.orEmpty(),
        activeAccountMid = activeAccountMid,
        playbackAccountMid = snapshot?.playbackAccountMid,
        purposeAccountMids = snapshot?.purposeAccountMids,
        onSetPurpose = { purpose, mid ->
            coroutineScope.launch(Dispatchers.IO) {
                val updated = AccountSessionStore.setPurposeAccountMid(context, purpose, mid)
                withContext(Dispatchers.Main.immediate) {
                    if (updated) {
                        onAccountActivated()
                        com.android.bilix.app.data.repository.VideoRepository.clearVideoDetailCaches()
                        homeViewModel.refresh()
                        Toast.makeText(context, "账号用途已更新，下次请求生效", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "账号不可用，请重新登录后再试", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        },
        onDismiss = onDismiss,
        onAddAccount = onAddAccount,
        onSwitch = { mid ->
            coroutineScope.launch(Dispatchers.IO) {
                val switched = AccountSessionStore.activateAccount(context, mid)
                withContext(Dispatchers.Main.immediate) {
                    if (!switched) {
                        Toast.makeText(context, "切换账号失败", Toast.LENGTH_SHORT).show()
                        return@withContext
                    }
                    onAccountActivated()
                    homeViewModel.refresh()
                    onDismiss()
                    Toast.makeText(context, "已切换账号", Toast.LENGTH_SHORT).show()
                }
            }
        },
        onSetPlayback = { mid ->
            coroutineScope.launch(Dispatchers.IO) {
                val updated = AccountSessionStore.setPlaybackAccountMid(context, mid)
                withContext(Dispatchers.Main.immediate) {
                    if (updated) {
                        onSidebarSessionUpdated()
                    } else {
                        Toast.makeText(
                            context,
                            "播放账号不可用，请重新登录后再试",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
            }
        },
        onRemove = { mid ->
            if (mid == activeAccountMid) {
                Toast.makeText(context, "请先切换到其他账号后再移除当前账号", Toast.LENGTH_SHORT).show()
            } else {
                coroutineScope.launch(Dispatchers.IO) {
                    val removed = AccountSessionStore.removeAccount(context, mid)
                    withContext(Dispatchers.Main.immediate) {
                        if (removed) {
                            onSidebarSessionUpdated()
                        } else {
                            Toast.makeText(context, "移除账号失败", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        },
    )
}

@Composable
internal fun AppNavigationBottomBarDock(
    context: Context,
    coroutineScope: CoroutineScope,
    bottomBarAlignment: Modifier,
    companionFeedWidth: Dp?,
    companionSessionVisible: Boolean,
    companionContentWidth: Dp,
    companionPaneState: CompanionPaneState,
    driveBottomBarByProgress: Boolean,
    sharedNowPlayingTransitionVisible: Boolean,
    depthProgressProvider: () -> Float,
    bottomBarVisibilityState: MutableTransitionState<Boolean>,
    isReturningFromDetail: Boolean,
    navMotionSpec: AppNavigationMotionSpec,
    finalBottomBarVisible: Boolean,
    isBottomBarBlurEnabled: Boolean,
    mainHazeState: HazeState?,
    bottomBarBackdrop: Backdrop?,
    isBottomBarFloating: Boolean,
    phoneDockPlacement: PhoneDockPlacement,
    isBookPosture: Boolean,
    currentBottomNavItem: BottomNavItem,
    onNavItemClick: (BottomNavItem) -> Unit,
    homeScrollChannel: Channel<HomeScrollRequest>,
    dynamicScrollChannel: Channel<DynamicScrollRequest>,
    onSearchClick: () -> Unit,
    onSearchKeywordSubmit: (String) -> Unit,
    bottomBarSearchSuggestionEnabled: Boolean = false,
    bottomBarSearchLaunchKey: Int,
    bottomBarLabelMode: Int,
    visibleBottomBarItems: List<BottomNavItem>,
    bottomBarItemColors: Map<String, Int>,
    bottomBarItemLabels: Map<String, String>,
    dynamicUnreadDisplay: Int,
    bottomBarHomeSettings: HomeSettings,
    isPagerTransitionRunning: Boolean,
    isFeedScrollInProgress: Boolean,
    collapseLinkedPlaybackDock: Boolean,
    mainBottomPagerState: MainBottomPagerState,
    bottomPagerDraggingProvider: () -> Boolean,
    bottomBarUiSkinDecoration: BottomBarUiSkinDecoration?,
    linkedDockPhase: LinkedDockPhase,
    onLinkedDockPhaseChange: (LinkedDockPhase) -> Unit,
    isTopLevelDestination: Boolean,
    isBottomBarSearchSelected: Boolean,
    canToggleSidebar: Boolean,
) {
    val usesFloatingDock = isBottomBarFloating || phoneDockPlacement != PhoneDockPlacement.Horizontal
    val alignHorizontalDockForBook = isBookPosture && phoneDockPlacement == PhoneDockPlacement.Horizontal
    val bottomBarModifier = Modifier
        .then(bottomBarAlignment)
        .zIndex(1f)
        .then(
            if (companionFeedWidth != null && companionSessionVisible) {
                // 双栏共用同一内容宽度；玻璃与原生底栏都留在列表面板内。
                Modifier.layout { measurable, constraints ->
                    val feedWidth = (companionContentWidth.roundToPx() *
                        companionPaneState.measuredFeedFraction(companionContentWidth.value))
                        .toInt().coerceAtMost(constraints.maxWidth)
                    val placeable = measurable.measure(
                        constraints.copy(minWidth = feedWidth, maxWidth = feedWidth),
                    )
                    layout(constraints.maxWidth, placeable.height) {
                        if (companionPaneState.mode != CompanionPaneMode.Video) {
                            placeable.placeRelative(
                                (constraints.maxWidth - companionContentWidth.roundToPx()).coerceAtLeast(0),
                                0,
                            )
                        }
                    }
                }
            } else {
                Modifier
            },
        )
        .then(
            if (driveBottomBarByProgress && !sharedNowPlayingTransitionVisible) {
                Modifier.videoCardTransitionChromeReveal(
                    revealProvider = {
                        resolveVideoCardTransitionChromeReveal(depthProgressProvider())
                    },
                    slideDown = true,
                )
            } else {
                Modifier
            },
        )
        .foldableHingeDockParallax(enabled = !driveBottomBarByProgress)

    Box(modifier = bottomBarModifier) {
        BottomBarMatchedDockVisibility(
            visibleState = bottomBarVisibilityState,
            edge = BottomBarMatchedDockEdge.BOTTOM,
            // 普通视频返回只保留滑入和淡入；玻璃与原生共用，其他显隐沿用默认缩放。
            animateScale = !isReturningFromDetail,
            enterFadeDurationMillis = navMotionSpec.slowFadeDurationMillis,
            exitFadeDurationMillis = navMotionSpec.fastFadeDurationMillis,
        ) {
            // The dock may remain mounted at zero reveal during a card handoff.
            // Gate visual sampling explicitly instead of relying on viewport bounds.
            CompositionLocalProvider(
                LocalVisualWorkAllowed provides (finalBottomBarVisible && !driveBottomBarByProgress),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val toggleSidebarAction: (() -> Unit)? = if (canToggleSidebar) {
                        {
                            coroutineScope.launch {
                                SettingsManager.setTabletUseSidebar(context, true)
                            }
                        }
                    } else {
                        null
                    }
                    if (usesFloatingDock) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (alignHorizontalDockForBook) {
                                        Modifier.padding(start = 24.dp)
                                    } else {
                                        Modifier
                                    }
                                ),
                            contentAlignment = if (alignHorizontalDockForBook) Alignment.CenterStart else Alignment.Center,
                        ) {
                            FrostedBottomBar(
                                currentItem = currentBottomNavItem,
                                onItemClick = onNavItemClick,
                                onHomeDoubleTap = {
                                    homeScrollChannel.trySend(HomeScrollRequest.SCROLL_TO_TOP_AND_REFRESH)
                                },
                                onDynamicDoubleTap = {
                                    dynamicScrollChannel.trySend(DynamicScrollRequest.SCROLL_TO_TOP_AND_REFRESH)
                                },
                                onSearchClick = onSearchClick,
                                onSearchKeywordSubmit = onSearchKeywordSubmit,
                                bottomBarSearchSuggestionEnabled = bottomBarSearchSuggestionEnabled,
                                searchLaunchKey = bottomBarSearchLaunchKey,
                                hazeState = if (isBottomBarBlurEnabled) mainHazeState else null,
                                isFloating = true,
                                phoneDockPlacement = phoneDockPlacement,
                                dockInteractive = finalBottomBarVisible && !driveBottomBarByProgress,
                                labelMode = bottomBarLabelMode,
                                visibleItems = visibleBottomBarItems,
                                itemColorIndices = bottomBarItemColors,
                                itemLabels = bottomBarItemLabels,
                                dynamicUnreadCount = dynamicUnreadDisplay,
                                homeSettings = bottomBarHomeSettings,
                                miuixBackdrop = bottomBarBackdrop,
                                motionTier = MotionTier.Normal,
                                isTransitionRunning = isPagerTransitionRunning,
                                // 底栏是独立的常驻材质层。栏目切换时保持液态玻璃渲染树，
                                // 避免先卸载折射效果、页面落定后再等待 backdrop 重新捕获。
                                forceLowBlurBudget = false,
                                isFeedScrollInProgress = isFeedScrollInProgress,
                                collapseLinkedDock = collapseLinkedPlaybackDock,
                                indicatorPositionProvider = mainBottomPagerState.indicatorPositionProvider,
                                isPagerScrollInProgressProvider = mainBottomPagerState.scrollInProgressProvider,
                                isPagerDraggingProvider = bottomPagerDraggingProvider,
                                pagerTargetPositionProvider = mainBottomPagerState.targetPositionProvider,
                                isPagerNavigatingProvider = mainBottomPagerState.programmaticNavigationProvider,
                                uiSkinDecoration = bottomBarUiSkinDecoration,
                                linkedDockPhase = linkedDockPhase,
                                onLinkedDockPhaseChange = onLinkedDockPhaseChange,
                                isTopLevelDestination = isTopLevelDestination,
                                isSearchSelected = isBottomBarSearchSelected,
                                onToggleSidebar = toggleSidebarAction,
                            )
                        }
                    } else {
                        FrostedBottomBar(
                            currentItem = currentBottomNavItem,
                            onItemClick = onNavItemClick,
                            onHomeDoubleTap = {
                                homeScrollChannel.trySend(HomeScrollRequest.SCROLL_TO_TOP_AND_REFRESH)
                            },
                            onDynamicDoubleTap = {
                                dynamicScrollChannel.trySend(DynamicScrollRequest.SCROLL_TO_TOP_AND_REFRESH)
                            },
                            onSearchClick = onSearchClick,
                            onSearchKeywordSubmit = onSearchKeywordSubmit,
                            bottomBarSearchSuggestionEnabled = bottomBarSearchSuggestionEnabled,
                            searchLaunchKey = bottomBarSearchLaunchKey,
                            hazeState = if (isBottomBarBlurEnabled) mainHazeState else null,
                            isFloating = false,
                            labelMode = bottomBarLabelMode,
                            visibleItems = visibleBottomBarItems,
                            itemColorIndices = bottomBarItemColors,
                            itemLabels = bottomBarItemLabels,
                            dynamicUnreadCount = dynamicUnreadDisplay,
                            homeSettings = bottomBarHomeSettings,
                            miuixBackdrop = bottomBarBackdrop,
                            motionTier = MotionTier.Normal,
                            isTransitionRunning = isPagerTransitionRunning,
                            // 固定底栏同样保持材质连续，切页预算只作用于页面内容。
                            forceLowBlurBudget = false,
                            isFeedScrollInProgress = isFeedScrollInProgress,
                            collapseLinkedDock = collapseLinkedPlaybackDock,
                            indicatorPositionProvider = mainBottomPagerState.indicatorPositionProvider,
                            isPagerScrollInProgressProvider = mainBottomPagerState.scrollInProgressProvider,
                            isPagerDraggingProvider = bottomPagerDraggingProvider,
                            pagerTargetPositionProvider = mainBottomPagerState.targetPositionProvider,
                            isPagerNavigatingProvider = mainBottomPagerState.programmaticNavigationProvider,
                            uiSkinDecoration = bottomBarUiSkinDecoration,
                            linkedDockPhase = linkedDockPhase,
                            onLinkedDockPhaseChange = onLinkedDockPhaseChange,
                            isTopLevelDestination = isTopLevelDestination,
                            isSearchSelected = isBottomBarSearchSelected,
                            onToggleSidebar = toggleSidebarAction,
                        )
                    }
                }
            }
        }
    }
}
