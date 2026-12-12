package com.android.bilix.app.feature.settings.ui

import com.android.bilix.app.core.ui.AppContentColors

import com.android.bilix.app.core.ui.globalWallpaperAwareBackground
import com.android.bilix.app.core.ui.LocalGlobalWallpaperBackdropVisible
import com.android.bilix.app.core.ui.components.LocalMiuixPreferenceWallpaperGroups
import com.android.bilix.app.feature.home.LocalRootOwnsMovingWallpaper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import com.android.bilix.app.core.ui.rememberAppBackIcon
import com.android.bilix.app.core.util.LocalWindowSizeClass
import com.android.bilix.app.core.util.responsiveContentWidth
import com.android.bilix.app.core.ui.components.AppLazyColumn as LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import com.android.bilix.app.core.ui.components.AppIcon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import com.android.bilix.app.feature.home.components.BiliPaiImmersiveTopBar
import com.android.bilix.app.feature.home.components.shouldUseBiliPaiProgressiveTopBlur
import com.android.bilix.app.core.ui.blur.LocalChromeBackdropRecordingAllowed
import com.android.bilix.app.core.ui.blur.rememberChromeBackdropSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.android.bilix.app.core.ui.LocalAppThemeConfig
import com.android.bilix.app.core.ui.blur.BlurSurfaceType
import com.android.bilix.app.core.ui.blur.hazeSourceCompat
import com.android.bilix.app.core.ui.blur.rememberRecoverableHazeState
import com.android.bilix.app.core.ui.blur.recoverableBlurEnabled
import com.android.bilix.app.core.ui.blur.shouldAllowRenderEffectBackedHazeEffect
import com.android.bilix.app.core.ui.blur.unifiedBlur
import com.android.bilix.app.core.ui.performance.isLowBlurBudgetForced
import com.android.bilix.app.core.ui.AppScaffold
import com.android.bilix.app.core.ui.AppTopBar
import com.android.bilix.app.core.ui.AppTopBarStyle
import com.android.bilix.app.core.ui.AppSurfaceTokens
import com.android.bilix.app.core.ui.AppChromeSizeTokens
import com.android.bilix.app.core.ui.AdaptivePlainTooltipBox
import com.android.bilix.app.core.ui.LocalBottomBarContentPadding
import com.android.bilix.app.core.ui.LocalSetBottomBarVisible
import com.android.bilix.app.core.ui.appTopBarNestedScroll
import com.android.bilix.app.core.ui.isMiuixNonGlassEnabled
import com.android.bilix.app.core.ui.rememberAppTopBarCollapseBehavior
import com.android.bilix.app.R
import com.android.bilix.app.feature.settings.rememberSettingsVector
import com.android.bilix.app.core.ui.components.AppIconButton
import com.android.bilix.app.core.ui.components.AppPreferenceIconTreatment
import com.android.bilix.app.core.ui.components.AppPreferenceGroupPresentation
import com.android.bilix.app.core.ui.components.LocalAppPreferenceIconTreatment
import com.android.bilix.app.core.ui.components.LocalAppPreferenceGroupPresentation
import com.android.bilix.app.feature.settings.SettingsBottomBarScrollState
import com.android.bilix.app.feature.settings.SettingsBottomBarScrollTracker
import com.android.bilix.app.feature.settings.SettingsPageScrollHost
import com.android.bilix.app.feature.settings.reduceSettingsBottomBarScroll
import kotlinx.coroutines.flow.distinctUntilChanged
import top.yukonga.miuix.kmp.blur.Backdrop

internal val LocalSettingsTopContentPadding = staticCompositionLocalOf { 0.dp }

@Composable
internal fun settingsScrollContentPadding(
    extraTop: androidx.compose.ui.unit.Dp = 0.dp,
    extraBottom: androidx.compose.ui.unit.Dp = 0.dp,
    extraHorizontal: androidx.compose.ui.unit.Dp = 0.dp,
    extraVertical: androidx.compose.ui.unit.Dp = 0.dp,
): PaddingValues = PaddingValues(
    start = extraHorizontal,
    end = extraHorizontal,
    top = LocalSettingsTopContentPadding.current + extraTop + extraVertical,
    bottom = extraBottom + extraVertical,
)

@Composable
internal fun SettingsBottomBarScrollEffect(listState: LazyListState) {
    val setBottomBarVisible = LocalSetBottomBarVisible.current
    val density = LocalDensity.current
    val topRevealThresholdPx = with(density) { 24.dp.roundToPx() }
    val directionThresholdPx = with(density) { 32.dp.roundToPx() }

    LaunchedEffect(
        listState,
        setBottomBarVisible,
        topRevealThresholdPx,
        directionThresholdPx,
    ) {
        var tracker = SettingsBottomBarScrollTracker(
            previousState = SettingsBottomBarScrollState(
                firstVisibleItemIndex = listState.firstVisibleItemIndex,
                firstVisibleItemScrollOffset = listState.firstVisibleItemScrollOffset,
            ),
        )
        snapshotFlow {
            SettingsBottomBarScrollState(
                firstVisibleItemIndex = listState.firstVisibleItemIndex,
                firstVisibleItemScrollOffset = listState.firstVisibleItemScrollOffset,
            )
        }
            .distinctUntilChanged()
            .collect { currentState ->
                val update = reduceSettingsBottomBarScroll(
                    tracker = tracker,
                    currentState = currentState,
                    topRevealThresholdPx = topRevealThresholdPx,
                    directionThresholdPx = directionThresholdPx,
                )
                update.bottomBarVisible?.let(setBottomBarVisible)
                tracker = update.tracker
            }
    }

    DisposableEffect(setBottomBarVisible) {
        onDispose { setBottomBarVisible(true) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsPageScaffold(
    title: String,
    onBack: () -> Unit,
    backContentDescription: String,
    bottomContentPadding: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    scrollHost: SettingsPageScrollHost = SettingsPageScrollHost.LazyColumn,
    topBarBlurEnabled: Boolean? = null,
    externalContentHandlesTopPadding: Boolean = false,
    topBarStyle: AppTopBarStyle = AppTopBarStyle.CENTERED,
    /**
     * 大标题改用长圆角玻璃胶囊底：标题自己带材质，顶栏不再垫整块矩形磨砂底。
     */
    titleInGlassChip: Boolean = false,
    // 显式整页背景可延伸到系统栏；未提供时保留 MD3 / Miuix 原生及玻璃默认底色。
    pageBackgroundModifier: Modifier? = null,
    actions: @Composable RowScope.() -> Unit = {},
    header: (@Composable () -> Unit)? = null,
    glassSearchHeader: (@Composable (Backdrop?) -> Unit)? = null,
    lazyListContent: (LazyListScope.() -> Unit)? = null,
    content: @Composable () -> Unit = {},
) {
    if (scrollHost == SettingsPageScrollHost.LazyColumn) {
        SettingsBottomBarScrollEffect(listState)
    }
    val resolvedBottomContentPadding = maxOf(
        bottomContentPadding,
        LocalBottomBarContentPadding.current,
    )
    val appThemeConfig = LocalAppThemeConfig.current
    // 设置页导航槽补足窗口边距；大标题沿用顶栏自身的原生边距。
    val navigationStartInset = when {
        topBarStyle == AppTopBarStyle.LARGE -> 0.dp
        else -> 12.dp
    }
    val headerBlurEnabled = topBarBlurEnabled ?: appThemeConfig.headerBlurEnabled
    val lowBlurBudget = isLowBlurBudgetForced()
    val nativeLargeTitle = isMiuixNonGlassEnabled() && topBarStyle == AppTopBarStyle.LARGE
    val collapseBehavior = if (nativeLargeTitle && scrollHost == SettingsPageScrollHost.LazyColumn) {
        rememberAppTopBarCollapseBehavior()
    } else {
        null
    }
    val isExpandedScreen = LocalWindowSizeClass.current.isExpandedScreen
    val contentMaxWidth = 760.dp
    // 胶囊标题与原生大标题一样要避开刘海与导航条：两者的内容列宽度一致。
    val horizontalSafeArea = if (nativeLargeTitle || titleInGlassChip) {
        Modifier.windowInsetsPadding(
            WindowInsets.displayCutout.union(WindowInsets.navigationBars).only(WindowInsetsSides.Horizontal)
        )
    } else Modifier
    val nativeTitleWidth = if (isExpandedScreen) {
        Modifier.responsiveContentWidth(maxWidth = contentMaxWidth)
    } else Modifier.fillMaxWidth()
    val settingsContentWidth = when {
        nativeLargeTitle || titleInGlassChip -> horizontalSafeArea.then(nativeTitleWidth)
        isExpandedScreen -> Modifier.widthIn(max = contentMaxWidth).fillMaxWidth()
        else -> Modifier.fillMaxWidth()
    }
    // 渐进模糊只在磨砂档生效：其它档位不叠加第二种顶栏模糊。
    val progressiveBlurEnabled = shouldUseBiliPaiProgressiveTopBlur(
        enabled = appThemeConfig.progressiveTopBlurEnabled && headerBlurEnabled,
        hasBackdrop = true,
    ) && !lowBlurBudget
    // 顶栏与固定搜索框只采样下方列表，二者都留在录制节点之外。
    val chromeSource = rememberChromeBackdropSource(
        recordingEnabled = LocalChromeBackdropRecordingAllowed.current && !lowBlurBudget,
    )
    val backdrop = chromeSource.takeIf { it.isReady }?.backdrop
    val hazeState = if (
        headerBlurEnabled && !lowBlurBudget &&
        shouldAllowRenderEffectBackedHazeEffect(android.os.Build.VERSION.SDK_INT)
    ) rememberRecoverableHazeState().takeIf { recoverableBlurEnabled(it) } else null
    // Miuix page canvas is `background` / chromeBackground so the top bar, split
    // pane, and list share one tone. Cards stay on surfaceContainer.
    val pageContainerColor = AppSurfaceTokens.chromeBackground()
    val miuixWallpaperPage = LocalGlobalWallpaperBackdropVisible.current && pageBackgroundModifier == null
    val showsRootMovingWallpaper = LocalGlobalWallpaperBackdropVisible.current && LocalRootOwnsMovingWallpaper.current
    val usesTransparentChrome = pageBackgroundModifier != null || miuixWallpaperPage
    // 顶栏衬底的磨砂材质：下方滚动内容被模糊，衬底上的文字不会透字。
    val hazeHeaderSurface: Modifier = if (hazeState != null) {
        Modifier
            .unifiedBlur(hazeState = hazeState, surfaceType = BlurSurfaceType.HEADER)
            .background(if (pageBackgroundModifier == null) {
                pageContainerColor.copy(alpha = AppSurfaceTokens.FrostedScrimAlpha)
            } else Color.Transparent)
    } else Modifier

    // 设置首页的大标题胶囊与返回键共用同一份材质：形状不同（长圆角 / 圆形），材质完全一致。
    // 磨砂档沿用顶栏那份 haze 衬底；纯色档用不透明的页面底色（壁纸页回放壁纸本身），
    // 标题不会直接压在滚动内容上透字。
    val settingsHomeChromeMaterial: Modifier = when {
        !titleInGlassChip -> Modifier
        hazeState != null -> hazeHeaderSurface
        else -> Modifier.globalWallpaperAwareBackground(pageContainerColor)
    }

    CompositionLocalProvider(
        LocalAppPreferenceIconTreatment provides AppPreferenceIconTreatment.FILLED,
        LocalMiuixPreferenceWallpaperGroups provides miuixWallpaperPage,
        // Settings-only Miuix icons; shared defaults and MD3 remain unchanged in both glass states.
        com.android.bilix.app.core.ui.components.LocalAppPreferenceIconColors provides
            com.android.bilix.app.feature.settings.settingsIconColors(),
        LocalAppPreferenceGroupPresentation provides AppPreferenceGroupPresentation.CARD,
    ) {
        AppScaffold(
            modifier = modifier.appTopBarNestedScroll(collapseBehavior),
            topBarBlurHandledExternally = true,
            topBarIconBackdropSource = chromeSource,
            topBar = {
                BiliPaiImmersiveTopBar(
                    backdrop = backdrop,
                    modifier = if (nativeLargeTitle) hazeHeaderSurface else Modifier,
                    enabled = progressiveBlurEnabled,
                    // 衬底底色始终取页面容器色：显式整页背景与壁纸页也垫同一套磨砂，正文不再从顶栏透出。
                    surfaceColor = pageContainerColor,
                    // 标题自带玻璃胶囊时不再画整条顶栏衬底，否则胶囊下面又垫回矩形磨砂底。
                    drawSurface = !titleInGlassChip,
                ) {
                    val topBarContent: @Composable () -> Unit = {
                        AppTopBar(
                            title = if (titleInGlassChip) "" else title,
                            // 大屏标题和列表共用宽度，模糊与渐隐仍覆盖整个顶栏。
                            // 胶囊路径下标题自己带材质：顶栏不再垫那条矩形磨砂底。
                            modifier = if (nativeLargeTitle || titleInGlassChip) {
                                settingsContentWidth
                            } else hazeHeaderSurface,
                            navigationIcon = {
                                // 设置页自行提供导航边距；不修改共用顶栏默认值，玻璃与原生路径共用。
                                Box(modifier = Modifier.padding(start = navigationStartInset)) {
                                    AdaptivePlainTooltipBox(
                                        text = backContentDescription,
                                        enabled = true,
                                    ) {
                                        // 返回键与大标题胶囊共用同一份材质：返回键是圆形，标题是长圆角。
                                        // 圆形只画在图标后面：外层 matchParentSize 不参与父级定尺寸，
                                        // 导航槽宽度与点击区都保持原样。
                                        Box(contentAlignment = Alignment.Center) {
                                            if (titleInGlassChip) {
                                                Box(
                                                    modifier = Modifier.matchParentSize(),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(AppChromeSizeTokens.TopBarIconVisualSize)
                                                            .clip(CircleShape)
                                                            .then(settingsHomeChromeMaterial),
                                                    )
                                                }
                                            }
                                            AppIconButton(onClick = onBack) {
                                                AppIcon(
                                                    imageVector = rememberSettingsVector(R.drawable.ph_arrow_left_24) { rememberAppBackIcon() },
                                                    contentDescription = backContentDescription,
                                                )
                                            }
                                        }
                                    }
                                }
                            },
                            actions = actions,
                            colors = TopAppBarDefaults.topAppBarColors(
                                // 衬底由共用顶栏绘制，顶栏自身不再自绘底色。
                                containerColor = Color.Transparent,
                                scrolledContainerColor = Color.Transparent,
                                titleContentColor = AppContentColors.primaryText(),
                                navigationIconContentColor = AppContentColors.primaryText(),
                                actionIconContentColor = AppContentColors.primaryText(),
                            ),
                            style = if (titleInGlassChip) AppTopBarStyle.SMALL else topBarStyle,
                            collapseBehavior = collapseBehavior,
                        )
                    }
                    if (titleInGlassChip) {
                        // 大标题固定在顶栏里：滚动时不跟着内容跑，长标题也不会和任何文字叠在一起。
                        Column {
                            topBarContent()
                            // 胶囊与列表共用宽度：平板上标题不再贴屏幕最左边，与列表左缘对齐。
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.TopCenter,
                            ) {
                                Box(modifier = Modifier.then(settingsContentWidth)) {
                                    SettingsGlassTitleChip(
                                        title = title,
                                        modifier = Modifier.padding(
                                            start = 16.dp,
                                            top = 4.dp,
                                            bottom = 12.dp,
                                        ),
                                        // 与返回键共用同一份材质，只是裁成长圆角并贴住标题。
                                        surfaceModifier = settingsHomeChromeMaterial,
                                    )
                                }
                            }
                        }
                    } else {
                        topBarContent()
                    }
                }
            },
            containerColor = if (usesTransparentChrome || showsRootMovingWallpaper) Color.Transparent else pageContainerColor,
            contentWindowInsets = WindowInsets(0.dp),
        ) { padding ->
            val scrollModifier = Modifier
                .fillMaxSize()
                .then(chromeSource.modifier)
                .then(
                    if (hazeState != null &&
                        LocalChromeBackdropRecordingAllowed.current
                    ) Modifier.hazeSourceCompat(hazeState) else Modifier
                )
                .then(
                    pageBackgroundModifier ?: if (showsRootMovingWallpaper) {
                        Modifier
                    } else {
                        Modifier.globalWallpaperAwareBackground(pageContainerColor)
                    }
                )

            // 液态玻璃开启后的单选弹窗宿主：玻璃卡片与页面内容同窗渲染（Backdrop
            // 采样不跨平台窗口），关闭玻璃或设备不支持时不装配，条目回落原生弹窗。
            val glassPopupAvailable = appThemeConfig.liquidGlassEnabled &&
                com.android.bilix.app.core.ui.blur.shouldAllowHomeChromeLiquidGlass(
                    android.os.Build.VERSION.SDK_INT,
                )

            SettingsGlassChoicePopupHost(
                glassAvailable = glassPopupAvailable,
                bottomInset = resolvedBottomContentPadding,
            ) {
                val scrollContent: @Composable (Dp?) -> Unit = { pinnedTop ->
                    when (scrollHost) {
                        SettingsPageScrollHost.LazyColumn -> {
                            val listPadding = remember(padding, resolvedBottomContentPadding, pinnedTop) {
                                object : PaddingValues {
                                    override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp = 0.dp
                                    override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp = 0.dp
                                    override fun calculateTopPadding(): Dp = pinnedTop ?: padding.calculateTopPadding()
                                    override fun calculateBottomPadding(): Dp =
                                        maxOf(resolvedBottomContentPadding, padding.calculateBottomPadding())
                                }
                            }
                            Box(
                                modifier = scrollModifier,
                                contentAlignment = Alignment.TopCenter
                            ) {
                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .then(settingsContentWidth),
                                    contentPadding = listPadding,
                                ) {
                                    if (header != null) {
                                        item {
                                            header()
                                        }
                                    }
                                    if (lazyListContent != null) {
                                        lazyListContent()
                                    } else {
                                        item {
                                            content()
                                        }
                                    }
                                }
                            }
                        }

                        SettingsPageScrollHost.External -> {
                            val chromeTop = padding.calculateTopPadding()
                            val contentTop = pinnedTop ?: if (header != null) 0.dp else chromeTop
                            CompositionLocalProvider(LocalSettingsTopContentPadding provides contentTop) {
                                Box(
                                    modifier = scrollModifier,
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .then(settingsContentWidth)
                                    ) {
                                        if (header != null) {
                                            Box(modifier = Modifier.padding(top = chromeTop)) {
                                                header()
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f, fill = true)
                                                .fillMaxSize(),
                                        ) {
                                            content()
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (glassSearchHeader != null) {
                    SettingsPinnedChromeLayout(
                        modifier = Modifier.fillMaxSize(),
                        chrome = {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = padding.calculateTopPadding()),
                                contentAlignment = Alignment.TopCenter,
                            ) {
                                Box(settingsContentWidth) { glassSearchHeader(backdrop) }
                            }
                        },
                    ) { pinnedPadding ->
                        scrollContent(pinnedPadding.calculateTopPadding())
                    }
                } else {
                    scrollContent(null)
                }
            }
        }
    }
}
