package com.android.bilix.app.feature.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.android.bilix.app.core.store.AppChromeMaterialSetting
import com.android.bilix.app.core.store.DEFAULT_APP_ICON_KEY
import com.android.bilix.app.core.store.AppIconAppearance
import com.android.bilix.app.core.store.SettingsManager
import com.android.bilix.app.core.store.SettingsPagePreferences
import com.android.bilix.app.core.store.PlaybackPreferencesSettings
import com.android.bilix.app.core.store.BottomBarSearchAutoExpandMode
import com.android.bilix.app.core.store.BottomBarSearchLayoutMode
import com.android.bilix.app.core.store.HomeFeedCardWidthPreset
import com.android.bilix.app.core.store.allManagedAppIconLauncherAliases
import com.android.bilix.app.core.store.normalizeAppIconKey
import com.android.bilix.app.core.store.resolveAppIconLauncherAlias
import com.android.bilix.app.core.store.supportsAppIconAppearance
import com.android.bilix.app.core.theme.AppFontWeightPreset
import com.android.bilix.app.core.theme.AppFontSizePreset
import com.android.bilix.app.core.theme.AppUiScalePreset
import com.android.bilix.app.core.ui.AppIconStyle
import com.android.bilix.app.core.ui.blur.BlurIntensity
import com.android.bilix.app.core.util.CacheClearTarget
import com.android.bilix.app.core.util.CacheUtils
import com.android.bilix.app.core.theme.SeedPaletteStyle
import com.materialkolor.Contrast
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.async
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class SettingsDiagnosticsLoadState {
    NOT_LOADED,
    LOADING,
    LOADED,
}

internal fun shouldStartSettingsDiagnostics(
    loadState: SettingsDiagnosticsLoadState,
    jobActive: Boolean,
): Boolean = loadState != SettingsDiagnosticsLoadState.LOADED && !jobActive

data class SettingsUiState(
    val hwDecode: Boolean = true,
    val themeMode: AppThemeMode = AppThemeMode.FOLLOW_SYSTEM,
    val darkThemeSchedule: DarkThemeSchedule = DarkThemeSchedule(),
    val darkThemeStyle: DarkThemeStyle = DarkThemeStyle.DEFAULT,
    val appLanguage: AppLanguage = AppLanguage.FOLLOW_SYSTEM,
    val dynamicColor: Boolean = true,
    val md3ColorSource: Md3ColorSource = Md3ColorSource.FOLLOW_WALLPAPER,
    val md3CustomColorHex: String = "#007AFF",
    val seedPaletteStyle: SeedPaletteStyle = SeedPaletteStyle.Standard,
    val colorStyle: PaletteStyle = PaletteStyle.TonalSpot,
    val colorSpec: ColorSpec.SpecVersion = ColorSpec.SpecVersion.SPEC_2025,
    val colorContrast: Contrast = Contrast.Default,
    val appFontSizePreset: AppFontSizePreset = AppFontSizePreset.DEFAULT,
    val appFontWeightPreset: AppFontWeightPreset = AppFontWeightPreset.FOLLOW_THEME,
    val appFontFileName: String = "",
    val appFontDisplayName: String = "",
    val appUiScalePreset: AppUiScalePreset = AppUiScalePreset.STANDARD,
    val appDpiOverridePercent: Int = 0,
    val bgPlay: Boolean = false,
    val gestureSensitivity: Float = 1.0f,
    val themeColorIndex: Int = 0,
    val appIcon: String = DEFAULT_APP_ICON_KEY,
    val appIconStyle: AppIconStyle = AppIconStyle.AUTO,
    val isBottomBarFloating: Boolean = true,
    val bottomBarLabelMode: Int = 1,  // 0=图标+文字, 1=仅图标, 2=仅文字
    val headerBlurEnabled: Boolean = true,
    val progressiveTopBlurEnabled: Boolean = true,
    val progressiveTopFadeEnabled: Boolean = true,
    val bottomBarBlurEnabled: Boolean = true,
    val blurIntensity: BlurIntensity = BlurIntensity.THIN,  //  模糊强度
    val displayMode: Int = 0,
    val cardTransitionEnabled: Boolean = false,    //  卡片过渡动画（默认关闭）
    /** 顶栏与底栏共用的界面材质档位。 */
    val chromeMaterial: AppChromeMaterialSetting = AppChromeMaterialSetting.SOLID,

    val cacheSize: String = "计算中…",
    val cacheBreakdown: CacheUtils.CacheBreakdown? = null,  //  详细缓存统计
    val installedApkSha256: String? = null,
    val currentReleaseEvidence: AppUpdateCheckResult? = null,
    val diagnosticsLoadState: SettingsDiagnosticsLoadState =
        SettingsDiagnosticsLoadState.NOT_LOADED,
    //  实验性功能
    val auto1080p: Boolean = true,
    val autoSkipOpEd: Boolean = false,
    val prefetchVideo: Boolean = false,
    val doubleTapLike: Boolean = true,

    //  空降助手
    val sponsorBlockEnabled: Boolean = false,
    val sponsorBlockAutoSkip: Boolean = true,
    // 触感反馈
    val hapticFeedbackEnabled: Boolean = true,
    val bottomBarSearchEnabled: Boolean = false,
    val bottomBarSearchAutoExpandMode: BottomBarSearchAutoExpandMode =
        BottomBarSearchAutoExpandMode.EXPAND_AT_HOME_TOP,
    val bottomBarSearchLayoutMode: BottomBarSearchLayoutMode =
        BottomBarSearchLayoutMode.FULL_DOCK,
    val androidNativeLiquidGlassEnabled: Boolean = true,
    // 平板导航模式
    val tabletUseSidebar: Boolean = false,
    val isHeaderCollapseEnabled: Boolean = true,
    val gridColumnCount: Int = 0,
    val homeFeedCardWidthPreset: HomeFeedCardWidthPreset = HomeFeedCardWidthPreset.AUTO
) {
    val isLiquidGlassEnabled: Boolean
        get() = androidNativeLiquidGlassEnabled
}

internal fun SettingsPagePreferences.toSettingsUiState(): SettingsUiState = SettingsUiState(
    hwDecode = hwDecode,
    themeMode = theme.themeMode,
    darkThemeSchedule = theme.darkThemeSchedule,
    darkThemeStyle = theme.darkThemeStyle,
    appLanguage = theme.appLanguage,
    dynamicColor = theme.md3ColorSource != Md3ColorSource.CUSTOM,
    md3ColorSource = theme.md3ColorSource,
    md3CustomColorHex = theme.md3CustomColorHex,
    seedPaletteStyle = theme.seedPaletteStyle,
    colorStyle = theme.colorStyle,
    colorSpec = theme.colorSpec,
    colorContrast = theme.colorContrast,
    appFontSizePreset = theme.appFontSizePreset,
    appFontWeightPreset = theme.appFontWeightPreset,
    appFontFileName = theme.appFontFileName,
    appFontDisplayName = appFontDisplayName,
    appUiScalePreset = theme.appUiScalePreset,
    appDpiOverridePercent = theme.appDpiOverridePercent,
    bgPlay = bgPlay,
    gestureSensitivity = gestureSensitivity,
    themeColorIndex = theme.themeColorIndex,
    appIcon = appIcon,
    appIconStyle = theme.appIconStyle,
    isBottomBarFloating = home.isBottomBarFloating,
    bottomBarLabelMode = home.bottomBarLabelMode,
    headerBlurEnabled = home.isHeaderBlurEnabled,
    progressiveTopBlurEnabled = progressiveTopBlurEnabled,
    progressiveTopFadeEnabled = progressiveTopFadeEnabled,
    bottomBarBlurEnabled = home.isBottomBarBlurEnabled,
    blurIntensity = blurIntensity,
    displayMode = home.displayMode,
    cardTransitionEnabled = home.cardTransitionEnabled,
    chromeMaterial = chromeMaterial,
    auto1080p = auto1080p,
    autoSkipOpEd = autoSkipOpEd,
    prefetchVideo = prefetchVideo,
    doubleTapLike = doubleTapLike,
    sponsorBlockEnabled = sponsorBlockEnabled,
    sponsorBlockAutoSkip = sponsorBlockAutoSkip,
    hapticFeedbackEnabled = hapticFeedbackEnabled,
    bottomBarSearchEnabled = home.isBottomBarSearchEnabled,
    bottomBarSearchAutoExpandMode = home.bottomBarSearchAutoExpandMode,
    bottomBarSearchLayoutMode = home.bottomBarSearchLayoutMode,
    androidNativeLiquidGlassEnabled = home.androidNativeLiquidGlassEnabled,
    tabletUseSidebar = tabletUseSidebar,
    isHeaderCollapseEnabled = home.isHeaderCollapseEnabled,
    gridColumnCount = home.gridColumnCount,
    homeFeedCardWidthPreset = home.homeFeedCardWidthPreset,
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    val searchHistory = com.android.bilix.app.core.store.SettingsSearchHistoryStore.observe(application)

    fun recordSearchQuery(query: String) {
        viewModelScope.launch {
            if (!SettingsManager.getPrivacyModeEnabled(getApplication()).first()) {
                com.android.bilix.app.core.store.SettingsSearchHistoryStore.record(getApplication(), query)
            }
        }
    }

    fun deleteSearchHistory(query: String) {
        viewModelScope.launch {
            com.android.bilix.app.core.store.SettingsSearchHistoryStore.delete(getApplication(), query)
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            com.android.bilix.app.core.store.SettingsSearchHistoryStore.clear(getApplication())
        }
    }

    private val context = application.applicationContext

    // 设置目的地退出不取消已接受的编辑；串行写入保持连续操作的提交顺序。
    private val navigationEditMutex = Mutex()

    fun saveBottomBarConfiguration(order: List<String>, visible: Set<String>) {
        val savedOrder = order.toList()
        val savedVisible = visible.toSet()
        viewModelScope.launch {
            navigationEditMutex.withLock {
                SettingsManager.setBottomBarConfiguration(context, savedOrder, savedVisible)
            }
        }
    }

    fun saveTopTabConfiguration(order: List<String>, visible: Set<String>) {
        val savedOrder = order.toList()
        val savedVisible = visible.toSet()
        viewModelScope.launch {
            navigationEditMutex.withLock {
                SettingsManager.setTopTabConfiguration(context, savedOrder, savedVisible)
            }
        }
    }

    fun saveSearchTabOrder(order: List<String>) {
        val savedOrder = order.toList()
        viewModelScope.launch {
            navigationEditMutex.withLock {
                SettingsManager.setSearchFilterTabOrder(context, savedOrder)
            }
        }
    }

    // 保留跨设置页的最新值；离开设置后停止订阅，重新进入时不重放假默认值。
    internal val playbackPreferences: StateFlow<PlaybackPreferencesSettings?> =
        SettingsManager.getPlaybackPreferencesSettings(context)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private data class DiagnosticsState(
        val installedApkSha256: String? = null,
        val currentReleaseEvidence: AppUpdateCheckResult? = null,
        val loadState: SettingsDiagnosticsLoadState = SettingsDiagnosticsLoadState.NOT_LOADED,
    )

    private val _cacheBreakdown = MutableStateFlow<CacheUtils.CacheBreakdown?>(null)
    private val _diagnosticsState = MutableStateFlow(DiagnosticsState())
    private var diagnosticsLoadJob: Job? = null

    private val pageSettings = SettingsManager.getSettingsPagePreferences(context)
        .map { it.toSettingsUiState() }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)

    val state: StateFlow<SettingsUiState> = combine(
        pageSettings,
        _cacheBreakdown,
        _diagnosticsState,
    ) { settings, cache, diagnostics ->
        settings.copy(
            cacheSize = cache?.format() ?: settings.cacheSize,
            cacheBreakdown = cache,
            installedApkSha256 = diagnostics.installedApkSha256,
            currentReleaseEvidence = diagnostics.currentReleaseEvidence,
            diagnosticsLoadState = diagnostics.loadState,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsUiState())

    // 功能方法

    // 同时获取缓存大小和详细统计
    fun refreshCacheSize() {
        viewModelScope.launch { 
            val breakdown = CacheUtils.getCacheBreakdown(context)
            _cacheBreakdown.value = breakdown
        }
    }

    fun ensureDiagnosticsLoaded() {
        if (!shouldStartSettingsDiagnostics(
                loadState = _diagnosticsState.value.loadState,
                jobActive = diagnosticsLoadJob?.isActive == true,
            )
        ) {
            return
        }
        diagnosticsLoadJob = viewModelScope.launch {
            _diagnosticsState.update {
                it.copy(loadState = SettingsDiagnosticsLoadState.LOADING)
            }
            try {
                val (installedApkSha256, releaseEvidence) = coroutineScope {
                    val digest = async { calculateInstalledApkSha256(context) }
                    val release = async {
                        AppUpdateChecker
                            .check(
                                currentVersion = com.android.bilix.app.BuildConfig.VERSION_NAME,
                                currentVersionCode = com.android.bilix.app.BuildConfig.VERSION_CODE
                            )
                            .getOrNull()
                    }
                    digest.await() to release.await()
                }
                _diagnosticsState.update { current ->
                    DiagnosticsState(
                        installedApkSha256 = installedApkSha256,
                        currentReleaseEvidence = current.currentReleaseEvidence ?: releaseEvidence,
                        loadState = SettingsDiagnosticsLoadState.LOADED,
                    )
                }
            } catch (error: CancellationException) {
                _diagnosticsState.update {
                    it.copy(loadState = SettingsDiagnosticsLoadState.NOT_LOADED)
                }
                throw error
            }
        }
    }

    fun recordReleaseEvidence(evidence: AppUpdateCheckResult) {
        _diagnosticsState.update { it.copy(currentReleaseEvidence = evidence) }
    }

    suspend fun clearCache(
        targets: Set<CacheClearTarget> = CacheClearTarget.entries.toSet(),
        onProgress: suspend (CacheUtils.CleanupProgress) -> Unit = {}
    ): Result<CacheUtils.CacheBreakdown> {
        val cleared = CacheUtils.clearCache(context, targets, onProgress)
        if (cleared.isFailure) return Result.failure(requireNotNull(cleared.exceptionOrNull()))
        return try {
            val breakdown = CacheUtils.getCacheBreakdown(context)
            _cacheBreakdown.value = breakdown
            Result.success(breakdown)
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Result.failure(error)
        }
    }

    fun toggleHwDecode(value: Boolean) { viewModelScope.launch { SettingsManager.setHwDecode(context, value) } }
    fun setThemeSwitchTransitionStyle(style: com.android.bilix.app.core.theme.ThemeSwitchTransitionStyle) {
        viewModelScope.launch {
            SettingsManager.setThemeSwitchTransitionStyle(context, style)
        }
    }
    fun setDarkThemeSchedule(schedule: DarkThemeSchedule) {
        viewModelScope.launch { SettingsManager.setDarkThemeSchedule(context, schedule) }
    }

    fun setThemeMode(mode: AppThemeMode) { 
        viewModelScope.launch { 
            SettingsManager.setThemeMode(context, mode)
            com.android.bilix.app.core.util.AnalyticsHelper.logSettingChange("theme_mode", mode.name.lowercase())
        } 
    }
    fun setDarkThemeStyle(style: DarkThemeStyle) {
        viewModelScope.launch {
            SettingsManager.setDarkThemeStyle(context, style)
            com.android.bilix.app.core.util.AnalyticsHelper.logSettingChange("dark_theme_style", style.name.lowercase())
        }
    }
    fun setAppLanguage(appLanguage: AppLanguage) {
        viewModelScope.launch {
            SettingsManager.setAppLanguage(context, appLanguage)
        }
    }
    fun setAppIconStyle(iconStyle: AppIconStyle) {
        viewModelScope.launch {
            SettingsManager.setAppIconStyle(context, iconStyle)
        }
    }
    fun toggleDynamicColor(value: Boolean) { viewModelScope.launch { SettingsManager.setDynamicColor(context, value) } }
    fun setMd3ColorSource(source: Md3ColorSource) {
        viewModelScope.launch { SettingsManager.setMd3ColorSource(context, source) }
    }
    fun setMd3CustomColorHex(hex: String) {
        viewModelScope.launch { SettingsManager.setMd3CustomColorHex(context, hex) }
    }
    fun applyMd3CustomColor(hex: String) {
        viewModelScope.launch { SettingsManager.applyMd3CustomColor(context, hex) }
    }
    fun setSeedPaletteStyle(style: SeedPaletteStyle) {
        viewModelScope.launch { SettingsManager.setSeedPaletteStyle(context, style) }
    }

    fun setThemeColorStyle(style: PaletteStyle) {
        viewModelScope.launch { SettingsManager.setThemeColorStyle(context, style) }
    }
    fun setThemeColorSpec(spec: ColorSpec.SpecVersion) {
        viewModelScope.launch { SettingsManager.setThemeColorSpec(context, spec) }
    }
    fun setThemeColorContrast(contrast: Contrast) {
        viewModelScope.launch { SettingsManager.setThemeColorContrast(context, contrast) }
    }
    fun setAppFontSizePreset(preset: AppFontSizePreset) {
        viewModelScope.launch { SettingsManager.setAppFontSizePreset(context, preset) }
    }
    fun setAppFontWeightPreset(preset: AppFontWeightPreset) {
        viewModelScope.launch { SettingsManager.setAppFontWeightPreset(context, preset) }
    }
    fun setAppFontFile(fileName: String, displayName: String) {
        viewModelScope.launch { SettingsManager.setAppFontFile(context, fileName, displayName) }
    }
    fun clearAppFontFile() {
        viewModelScope.launch { SettingsManager.clearAppFontFile(context) }
    }
    fun setAppUiScalePreset(preset: AppUiScalePreset) {
        viewModelScope.launch { SettingsManager.setAppUiScalePreset(context, preset) }
    }
    fun setAppDpiOverridePercent(percent: Int) {
        viewModelScope.launch { SettingsManager.setAppDpiOverridePercent(context, percent) }
    }
    fun toggleBgPlay(value: Boolean) {
        viewModelScope.launch {
            SettingsManager.setMiniPlayerMode(
                context,
                if (value) SettingsManager.MiniPlayerMode.SYSTEM_PIP else SettingsManager.MiniPlayerMode.OFF
            )
        }
    }
    // 手势灵敏度和主题色
    fun setGestureSensitivity(value: Float) { viewModelScope.launch { SettingsManager.setGestureSensitivity(context, value) } }
    fun setThemeColorIndex(index: Int) { 
        viewModelScope.launch { 
            SettingsManager.setThemeColorIndex(context, index)
        }
    }

    // 切换应用图标
    fun setAppIcon(iconKey: String) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val normalizedIconKey = normalizeAppIconKey(iconKey)
            // 1. 保存偏好
            SettingsManager.setAppIcon(context, normalizedIconKey)
            com.android.bilix.app.core.store.syncAppLauncherIcon(context)
        }
    }

    fun applyBiliPaiIconColor(colors: com.android.bilix.app.core.store.BiliPaiIconColorSettings, appPrimaryColor: Int) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            com.android.bilix.app.core.store.setBiliPaiIconColorSettings(context, colors)
            SettingsManager.setAppIcon(context, com.android.bilix.app.core.store.BILIPAI_THEME_ICON_KEY)
            com.android.bilix.app.core.store.syncAppThemeLauncherIcon(
                context,
                com.android.bilix.app.core.store.resolveBiliPaiThemeIconIndex(colors.foreground ?: appPrimaryColor, colors.background),
            )
        }
    }

    fun setAppIconAppearance(appearance: AppIconAppearance) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            SettingsManager.setAppIconAppearance(context, appearance)
            val currentIcon = SettingsManager.getAppIconSync(context)
            if (!supportsAppIconAppearance(currentIcon)) return@launch
            com.android.bilix.app.core.store.syncAppLauncherIcon(context)
        }
    }

    // 切换底栏样式
    fun toggleBottomBarFloating(value: Boolean) { viewModelScope.launch { SettingsManager.setBottomBarFloating(context, value) } }
    
    // 底栏显示模式 (0=图标+文字, 1=仅图标, 2=仅文字)
    fun setBottomBarLabelMode(mode: Int) { viewModelScope.launch { SettingsManager.setBottomBarLabelMode(context, mode) } }
    


    /**
     * 顶栏渐进模糊只决定磨砂档的呈现方式，不再改写统一材质档位。
     */
    fun toggleProgressiveTopBlur(value: Boolean) {
        viewModelScope.launch {
            val resolved = resolveProgressiveTopBlurToggleState(
                enableProgressiveTopBlur = value
            )
            SettingsManager.setProgressiveTopBlurEnabled(context, resolved.progressiveTopBlurEnabled)
        }
    }
    fun toggleProgressiveTopFade(value: Boolean) {
        viewModelScope.launch {
            SettingsManager.setProgressiveTopFadeEnabled(context, value)
        }
    }
    fun toggleHeaderCollapse(value: Boolean) { viewModelScope.launch { SettingsManager.setHeaderCollapseEnabled(context, value) } }
    fun setBlurIntensity(intensity: BlurIntensity) { viewModelScope.launch { SettingsManager.setBlurIntensity(context, intensity) } }  //  模糊强度设置
    
    // 卡片过渡动画开关
    fun toggleCardTransition(value: Boolean) { viewModelScope.launch { SettingsManager.setCardTransitionEnabled(context, value) } }

    fun toggleLiveSurfaceCardTransition(value: Boolean) {
        viewModelScope.launch {
            SettingsManager.setLiveSurfaceCardTransitionEnabled(context, value)
        }
    }

    fun toggleVideoTransitionRealtimeBlur(value: Boolean) {
        viewModelScope.launch {
            SettingsManager.setVideoTransitionRealtimeBlurEnabled(context, value)
        }
    }

    
    // 首页展示模式
    fun setDisplayMode(mode: Int) { 
        viewModelScope.launch { 
            // 兼容旧的 shared preferences
            context.getSharedPreferences("app_prefs", android.content.Context.MODE_PRIVATE)
                .edit().putInt("display_mode", mode).apply()
            // 触发 flow 更新 (如果需要，或者仅仅依赖 prefs 监听? 这里简化处理，假设 ViewModel 只负责写，读在 flow 中)
            // 实际上这里的 flow 是基于 SettingsManager (DataStore) 的。
            // 如果 display_mode 还是 SharedPreferences，我们需要一个 flow 来通过 DataStore 或者手动构建。
            //为了简单统一，建议迁移到 SettingsManager。但为了不破坏 HomeScreen 读取，我们先保持 Prefs，
            // 并在 SettingsManager 中增加对 display_mode 的支持 (或者直接在这里用 MutableStateFlow 桥接?)
            // 鉴于 HomeScreen 可能直接读 Prefs，我们这里只需写 Prefs。
            // 但为了 UI 响应，我们需要通知 UIState。
            // 由于 SettingsManager 目前不管理 display_mode，我们需要添加它。
            // 既然要 refactor，就彻底点。
            SettingsManager.setDisplayMode(context, mode)
        } 
    }
    
    // 实验性功能
    fun toggleAuto1080p(value: Boolean) { viewModelScope.launch { SettingsManager.setAuto1080p(context, value) } }
    fun toggleAutoSkipOpEd(value: Boolean) { viewModelScope.launch { SettingsManager.setAutoSkipOpEd(context, value) } }
    fun togglePrefetchVideo(value: Boolean) { viewModelScope.launch { SettingsManager.setPrefetchVideo(context, value) } }
    fun toggleDoubleTapLike(value: Boolean) { viewModelScope.launch { SettingsManager.setDoubleTapLike(context, value) } }
    
    // 空降助手
    fun toggleSponsorBlock(value: Boolean) { viewModelScope.launch { SettingsManager.setSponsorBlockEnabled(context, value) } }
    fun toggleSponsorBlockAutoSkip(value: Boolean) { viewModelScope.launch { SettingsManager.setSponsorBlockAutoSkip(context, value) } }
    
    // Splash Screen
    fun toggleSplashEnabled(value: Boolean) { viewModelScope.launch { SettingsManager.setSplashEnabled(context, value) } }
    fun toggleSplashRandomEnabled(value: Boolean) { viewModelScope.launch { SettingsManager.setSplashRandomEnabled(context, value) } }
    fun toggleSplashIconAnimationEnabled(value: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            SettingsManager.setSplashIconAnimationEnabled(context, value)
            com.android.bilix.app.core.store.syncAppLauncherIcon(context)
        }
    }

    // 触感反馈
    fun toggleHapticFeedback(value: Boolean) { viewModelScope.launch { SettingsManager.setHapticFeedbackEnabled(context, value) } }
    
    fun toggleBottomBarSearch(enabled: Boolean) {
        viewModelScope.launch {
            SettingsManager.setBottomBarSearchEnabled(context, enabled)
        }
    }

    fun setBottomBarSearchAutoExpandMode(mode: BottomBarSearchAutoExpandMode) {
        viewModelScope.launch {
            SettingsManager.setBottomBarSearchAutoExpandMode(context, mode)
        }
    }

    fun setBottomBarSearchLayoutMode(mode: BottomBarSearchLayoutMode) {
        viewModelScope.launch {
            SettingsManager.setBottomBarSearchLayoutMode(context, mode)
        }
    }

    /**
     * 顶栏与底栏共用一处材质档位：磨砂玻璃 / 液态玻璃 / 无特效节能。
     */
    fun setAppChromeMaterial(material: AppChromeMaterialSetting) {
        viewModelScope.launch {
            SettingsManager.setAppChromeMaterialSetting(context, material)
            com.android.bilix.app.core.util.AnalyticsHelper.logSettingChange(
                "chrome_material",
                material.name
            )
        }
    }

    // 平板导航模式
    fun toggleTabletUseSidebar(value: Boolean) {
        viewModelScope.launch {
            SettingsManager.setTabletUseSidebar(context, value)
        }
    }

    // 网格列数
    fun setGridColumnCount(count: Int) {
        viewModelScope.launch {
            SettingsManager.setGridColumnCount(context, count)
        }
    }

    fun setHomeFeedCardWidthPreset(preset: HomeFeedCardWidthPreset) {
        viewModelScope.launch {
            SettingsManager.setHomeFeedCardWidthPreset(context, preset)
        }
    }
    

}

internal class SettingsViewModelFactory(
    private val application: Application
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SettingsViewModel::class.java)) {
            return SettingsViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}

// Move DisplayMode enum here to be accessible
enum class DisplayMode(val title: String, val description: String, val value: Int) {
    DoubleGrid(title = "多列网格", description = "按屏幕宽度排列多列视频", value = 0),
    SingleColumn(title = "单列视频", description = "每行显示一个视频", value = 1)
}
