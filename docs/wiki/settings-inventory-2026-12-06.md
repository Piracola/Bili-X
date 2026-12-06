# Bili X 设置项全量记录（2026-12-06 原始归档）

> 本文是「砍掉上游冗余设置项」这条线的**第一阶段原始记录**：只记录与归类，**不含任何删除动作**。后续每一批删除都以本文为对照基准，便于回退。

## 1. 目标与范围

- 产品定位：精简、高性能、流畅、低用户认知负担的第三方 B 站客户端（Bili X）。因此判断冗余时，优先砍掉「默认值恒定 / 只有一处读取 / 界面暴露但无效果 / 与其它项重叠 / 上游遗留且已有替代」的设置。
- 记录范围：设置页 UI 暴露的每一项、`SettingsManager` 与各独立 Settings 数据类里的字段、DataStore / SharedPreferences 的 key、`app/src/main/assets/default_settings_profile.json` 的默认档案，以及各模块（外观、播放、弹幕、直播、下载、网络、隐私、导航、实验性功能等）里带开关语义的配置。
- 本文不含：代码改动、删除动作、构建产物。相关删除留到后续批次提交。

## 2. 判定口径

### 2.1 来源判定（上游带来 / 本项目新增）

- 上游 = `jay3-yy/BiliPai`（remote `upstream`），本项目 = `Piracola/Bili-X`（remote `origin`）。上游尖端 `731b76b40` 恰好是本仓库 `main` 的 merge-base，所以 `git log 731b76b40..main` 里的改动全部是本项目自己的改动。
- 上游同名文件在 `app/src/main/java/com/android/purebilibili/...` 下，本项目在 `app/src/main/java/com/android/bilix/app/...` 下。
- 因此：**key 出现在上游版本 → 上游带来**；**只在本项目出现 → 本项目新增**；无法判定 → **未知**。
- 设置项总表（正文各域）由子代理逐文件读过代码确认；附录 A 是对 `SettingsManager.kt` 的机器抽取，两者在「访问器归属 / 引用计数」这类近似字段上可能有出入，以正文为准。

### 2.2 处置档位

| 档位 | 含义 |
|---|---|
| 核心必需 | 直接影响内容呈现、播放、账号、网络下载、数据安全，或用户高频依赖；删掉会改变核心行为 |
| 可选保留 | 低频但仍有真实价值，或与「个性化」定位强相关；删除收益小 |
| 冗余候选 | 命中任一条：①默认值恒定只有一个取值；②只有一处读取且无界面价值；③界面暴露但实际无效果；④与另一项功能重叠或已被新实现取代；⑤上游遗留且本项目已有替代；⑥纯调试/诊断用途且已有更轻替代；⑦状态型内部键 |

### 2.3 计数口径

- 「设置项总数」= 各功能域正文表格中的条目数（用户可见设置项 + 独立 store 的设置项）。
- 「key 总数」= `SettingsManager.kt` 里 `*PreferencesKey(...)` 定义的 key 数，以及其它 store / SharedPreferences 的 key 数。key 数大于设置项数，差额是内部状态键（例如「上次清理时间」「已看过的一次性提示」），已在附录 A.1 单列。

## 3. 总量统计

| 范围 | 数量 |
|---|---|
| **设置项总数（各域表格行合计）** | **631** |
| ├ 核心必需 | 74 |
| ├ 可选保留 | 455 |
| └ 冗余候选 | 84 |
| （另：内部状态键⑦ / 待核项，未计入上表档位） | 18 |
| SettingsManager key 总数 | 465 |
| 上游 key 总数（对照） | 477 |
| 上游有、本项目已删除的 key | 12 |
| 其它 store / SharedPreferences key | 51 |
| 设置搜索索引中的 UI 设置 ID | 228 |
| 首次安装默认档案里的 key | 100 |

各功能域统计见 3.1；档位分布见 3.2。

### 3.1 各功能域设置项数量与档位分布

| 功能域 | 核心必需 | 可选保留 | 冗余候选 | 小计 |
|---|---|---|---|---|
| 4.1 外观与主题 | 6 | 51 | 4 | 61 |
| 4.2 动画 / 动效 / 液态玻璃 | 0 | 33 | 10 | 43 |
| 4.3 播放 / 弹幕 / 直播播放 | 33 | 193 | 17 | 243 |
| 4.4 首页 / 动态 / 导航 / 底栏 / 顶栏 / 搜索 | 18 | 78 | 27 | 123 |
| 4.5 其余杂项（通知、权限、隐私、插件、下载、更新、诊断等） | 17 | 100 | 26 | 143 |
| **合计** | **74** | **455** | **84** | **613** |

### 3.2 冗余候选分组概览

按判据归类（理由全文见 4.x 各表「理由」列）：

| 判据 | 命中条目数 | 代表条目 |
|---|---|---|
| ③ 界面暴露但实际无效果（写进去没人读） | 29 | 顶栏 / 首页搜索 / 底栏液态玻璃三键、`smart_visual_guard_enabled`、`low_quality_home_cover_in_data_saver`、`live_portrait_expand_enabled`、`portrait_fullscreen_enabled`、`exp_auto_1080p`、`exp_prefetch_video`、卡片玻璃徽标四键、`bottom_bar_item_colors`、WebDAV 备份范围三开关、设置导出「附带设备信息」、关于页头图高度 |
| ⑤ 上游遗留且本项目已有替代实现 | 16 | `ui_preset`、`android_native_variant_v1`、`theme_color_index`、`dynamic_color`、顶栏 / 底栏液态玻璃旧键、智能视觉守卫、`bg_play`、`swipe_hide_player`、`auto_exit_fullscreen`、`next_watch_hint_enabled`、旧版推荐流类型 / 时长徽标 / 在线人数 |
| ④ 与其它设置项重叠或已被新实现取代 | 10 | `player_progress_placement` vs `bottom_progress_behavior`、`home_header_blur_mode` vs `header_blur_enabled`、热搜 / 搜索发现双开关、`liquid_glass_mode` / `liquid_glass_strength` vs 固定 tuning、`home_refresh_tip_visible` vs `refresh_locator_button_visible` |
| ② 只有一处读取且无界面价值 | 15 | `home_bar_hide_type`、`bottom_bar_search_auto_expand_mode`、`bottom_bar_search_layout_mode`、`dynamic_page_layout_direction`、`video_shared_transition_speed`、`video_shared_transition_custom_duration_millis`、`getDanmakuBlockRules` |
| ① 默认值恒定、没有可调空间 | 6 | `liquid_glass_style`、`smart_visual_guard_enabled`、`bottom_bar_item_colors`、`long_press_speed_hint_close_enabled`、`seek_fast_enabled`、`player_progress_placement` |
| ⑥ 纯调试 / 诊断用途 | 5 | `diagnostics_process_memory_overlay`、性能采集开关、折叠屏展开诊断、推送 `allow_plaintext` |
| ⑦ 状态型内部键（不算用户设置项） | 39 | `last_auto_cache_clear_at`、`quality_switch_failure_dialog_shown`、`msg_center`、`up_instance_token`、`plugin_data_*`、`update_highlights_*`、TV 的 `search_history` / `last_parts` 等 |

> 同一条目可能命中多条判据（例如 `player_progress_placement` 同时命中 ①②④），因此各列之和大于冗余候选的去重总数 84；条目明细见 4.x 各表「理由」列。

## 4. 各功能域设置项明细

> 每张表的列：设置项名称（界面文案）｜key｜默认值｜定义位置（文件:行号）｜主要使用点｜来源｜档位｜理由。

### 4.1 外观与主题

# 外观与主题 设置项盘点

**覆盖范围**：外观设置页（`AppearanceSettingsScreen` 的 `APPEARANCE` 模式，含「界面效果 / 主题与色彩 / 字体与缩放 / 开屏与图标 / 语言 / 图片显示 / 快速风格配方」全部分组）、应用图标二级页、壁纸重新调色与壁纸兼容取色、主题色取色器、首页配色预览；另含同一文件 `HOME` 模式里与外观强相关的「首页壁纸 / 壁纸效果 / 壁纸作用范围 / 卡片背景 / 封面统计」，以及范围内的关于页外观 store、主题图标颜色 store、在线装扮页。首页推荐流内容类开关（刷新数量、轮播、UP 徽章、手势等）属「首页与动态」域，不在本表。

**判定方法**：`731b76b40`（upstream/main 尖端）是本仓库 main 的祖先，故 `731b76b40..main` 的改动全部为本项目自有。逐 key 用 `git show 731b76b40:app/src/main/java/com/android/purebilibili/core/store/SettingsManager.kt | Select-String` 比对上游是否已有该 key；界面项用上游同名 `AppearanceSettingsScreen.kt` 的 `SettingsItemAnchor` 清单比对。

**关键结论**：本域几乎是纯上游代码。范围内 8 个文件与上游的实质差异只有三处（`git diff -M 731b76b40 HEAD`）：① 液态玻璃读取字段改名；② 应用图标显示名 BiliPai → Bili X；③ 封面统计从二值改为三态（新增「默认」档）。另有 `theme_selection_v1` 是本项目新增键，取代上游的 `ui_preset` + `android_native_variant_v1` 两键模型。

**行号口径**：`定义位置` 指存储 key 的声明处（`SettingsManager.kt` 等 store 文件），`主要使用点` 指真实读取/生效处；界面入口行号写在「理由」里。

---

## 一、外观设置页 · 界面效果

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 主题呈现（Material 3 / Miuix + 液态玻璃） | `theme_selection_v1`（连带写 `android_native_liquid_glass_enabled`） | `MATERIAL3`；玻璃默认开 | `core/store/theme/ThemeSelectionStore.kt:20`；写入 `core/store/SettingsManager.kt:2920-2928` | `MainActivity.kt:1525`（uiStyle 传入主题）；`core/theme/Theme.kt:1029-1042`（按 uiStyle 分支解析明暗方案） | 本项目新增（键）；功能上游带来 | 核心必需 | 决定整套视觉底座，删掉会改变全局呈现。界面入口 `AppearanceSettingsScreen.kt:657` |
| 主题切换转场 | `theme_switch_transition_style_v1` | `RADIAL_REVEAL` | `core/store/SettingsManager.kt:1412` | `MainActivity.kt:1592`（preferredStyle 驱动转场）；`feature/video/VideoActivity.kt:288` | 上游带来 | 可选保留 | 低频但有真实观感价值，与个性化定位强相关。入口 `AppearanceSettingsScreen.kt:677` |
| 屏幕刷新率（显示模式） | `screen_display_mode_id` | `0`（跟随系统） | `core/store/SettingsManager.kt:1618` | `MainActivity.kt:1149-1151`（收集后 applyPreferredDisplayMode）；`feature/video/VideoActivity.kt:164` | 上游带来 | 可选保留 | 高刷设备上有实际价值；无高刷设备上选项自动收敛。入口 `AppearanceSettingsScreen.kt:689` |
| 列表条目样式 | `app_list_item_style` | `AUTO`（跟随预设） | `core/store/SettingsManager.kt:1489` | `MainActivity.kt:1619` → `core/theme/Theme.kt:1148`（提供 LocalAppListItemStyle） | 上游带来 | 可选保留 | 与主题呈现有联动但可独立覆盖，保留。入口 `AppearanceSettingsScreen.kt:709` |
| 图标样式 | `app_icon_style` | `AUTO`（跟随预设） | `core/store/SettingsManager.kt:1486` | `MainActivity.kt:1617` → `core/theme/Theme.kt:1144`（提供 LocalAppIconStyle） | 上游带来 | 可选保留 | 全局功能图标配色，个性化价值高。入口 `AppearanceSettingsScreen.kt:731` |
| 线性图标颜色 | `app_line_icon_color` | `null`（跟随主题） | `core/store/SettingsManager.kt:1488` | `core/theme/Theme.kt:1142`（提供 LocalAppLineIconColor）；`feature/settings/LineIconColorPreference.kt:52` | 上游带来 | 可选保留 | 仅在图标样式选「单色线性」时显示（`AppearanceSettingsScreen.kt:753`），是它的子项 |
| 设置图标字形 | `settings_icon_glyphs` | `PHOSPHOR` | `core/store/SettingsManager.kt:1487` | `MainActivity.kt:1637` / `feature/video/VideoActivity.kt:349`（提供 LocalSettingsThemeConfiguration）；`feature/settings/SettingsSemanticIconPolicy.kt:421`（选字形） | 上游带来 | 可选保留 | 两套字形真实切换，入口 `AppearanceSettingsScreen.kt:757` |
| 选项弹窗样式 | `single_choice_presentation` | `WINDOW_POPUP` | `core/store/SettingsManager.kt:1410` | `MainActivity.kt:1663`（传给全局单选弹窗宿主） | 上游带来 | 可选保留 | 影响所有单选设置项的呈现方式，保留。入口 `AppearanceSettingsScreen.kt:786` |

## 二、外观设置页 · 主题与色彩

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 主题模式（跟随系统 / 浅色 / 深色） | `theme_mode_v2` | `0`（跟随系统） | `core/store/SettingsManager.kt:1384` | `MainActivity.kt:1446` + `:1503-1505`（按模式设 nightMode）；`core/theme/Theme.kt:866` | 上游带来 | 核心必需 | 最基础的外观开关，删掉会改变核心行为。入口 `AppearanceSettingsScreen.kt:820` |
| 定时深色模式（开关） | `dark_theme_schedule_enabled` | `false` | `core/store/SettingsManager.kt:1385` | `MainActivity.kt:1495-1505`（开启时按时段覆盖 nightMode）；`feature/video/player/PlaybackNotificationColorPolicy.kt:89-90` | 上游带来 | 可选保留 | 低频但对夜猫用户有真实价值。入口 `DarkThemeSchedulePreference.kt:37` |
| 定时深色 · 开始时间 | `dark_theme_schedule_start_minute` | `1320`（22:00） | `core/store/SettingsManager.kt:1386` | `MainActivity.kt:1495`（rememberScheduledDarkTheme 判定）；`core/store/SettingsManager.kt:2607` | 上游带来 | 可选保留 | 定时开关的子项。入口 `DarkThemeSchedulePreference.kt:45` |
| 定时深色 · 结束时间 | `dark_theme_schedule_end_minute` | `420`（07:00） | `core/store/SettingsManager.kt:1387` | 同上 | 上游带来 | 可选保留 | 定时开关的子项，支持跨午夜。入口 `DarkThemeSchedulePreference.kt:54` |
| 深色主题风格（普通黑 / AMOLED 纯黑） | `dark_theme_style_v1` | `0`（普通黑） | `core/store/SettingsManager.kt:1388` | `MainActivity.kt:1447` → `core/theme/Theme.kt:831-839`（amoledDarkTheme 分支） | 上游带来 | 可选保留 | OLED 设备上有实际省电与观感价值。入口 `AppearanceSettingsScreen.kt:858` |
| 颜色来源（跟随系统壁纸 / 壁纸重新调色 / 自定义颜色） | `md3_color_source` | `FOLLOW_WALLPAPER` | `core/store/SettingsManager.kt:1393` | `MainActivity.kt:1454` → `core/theme/Theme.kt:900/947-953`；`feature/video/player/PlaybackNotificationColorPolicy.kt:35-50` | 上游带来 | 核心必需 | 决定整套配色来源，删掉会改变核心呈现。入口 `AppearanceSettingsScreen.kt:885` |
| 壁纸重新调色 · 浅色 4 色（主色/副色/第三色/容器色） | `wallpaper_palette_light_primary` / `_secondary` / `_tertiary` / `_container` | 空（跟随壁纸） | `core/store/WallpaperPaletteOverrides.kt:20-25` | `MainActivity.kt:1609` → `core/theme/Theme.kt:1056`（wallpaperOverrides） | 上游带来 | 可选保留 | 强个性化项；仅在颜色来源选「壁纸重新调色」时显示（`AppearanceSettingsScreen.kt:904`） |
| 壁纸重新调色 · 深色 4 色 | `wallpaper_palette_dark_primary` / `_secondary` / `_tertiary` / `_container` | 空（跟随壁纸） | `core/store/WallpaperPaletteOverrides.kt:20-25` | `MainActivity.kt:1609` → `core/theme/Theme.kt:1073` | 上游带来 | 可选保留 | 同上，明暗分别保存 |
| 壁纸兼容取色（选择当前壁纸图片取色 / 恢复自动取色） | `wallpaper_compatibility_seed` + `wallpaper_compatibility_id` | 无（自动取色） | `core/theme/WallpaperColorCompatibility.kt:32-33` | `core/theme/WallpaperColorCompatibility.kt:98-107`（比对 wallpaperId 后决定是否采用手动种子）；`core/theme/Theme.kt:953` | 上游带来 | 可选保留 | 系统取色不准时的兜底方案，仅 Android 12+ 显示。入口 `WallpaperCompatibilitySettings.kt:37` |
| 自定义主题色（取色器） | `md3_custom_color_hex` | `#007AFF` | `core/store/SettingsManager.kt:1394` | `MainActivity.kt:1455` → `core/theme/Theme.kt:947-952`；`feature/video/player/PlaybackNotificationColorPolicy.kt:31` | 上游带来 | 可选保留 | 强个性化项。入口 `AppearanceSettingsScreen.kt:915` |
| 主题色板（预设 10 色网格） | `md3_custom_color_hex`（同时写 `theme_color_index`） | 索引 0 | `core/store/SettingsManager.kt:1394` / `:1476` | `core/theme/Theme.kt:157`（CUSTOM 模式只读 hex）；`core/store/SettingsManager.kt:2990-2999`（点击预设时双写） | 上游带来 | 可选保留 | 取色器的快捷预设，与上一项共用生效键。入口 `AppearanceSettingsScreen.kt:1155` |
| 主题色索引（内部影子键） | `theme_color_index` | `0` | `core/store/SettingsManager.kt:1476` | `core/theme/Theme.kt:157-163`（仅 FOLLOW_WALLPAPER / 无壁纸种子时作回退）；`feature/onboarding/FirstLaunchSetupScreen.kt:202` | 上游带来 | 冗余候选 | 命中④：与 `md3_custom_color_hex` 功能重叠。CUSTOM 模式下 `resolveMd3ThemeSeedColor` 直接忽略它（`Theme.kt:157`），界面点击预设时却仍写入（`SettingsManager.kt:2997`），是只写不生效的影子键 |
| 高级配色（总开关） | `theme_role_overrides_enabled` | `false` | `core/store/SettingsManager.kt:1395-1396` | `core/theme/Theme.kt:1018-1021`（resolveEffectiveThemeRoleOverrides）；`core/theme/ThemeRoleOverridePolicy.kt:78-87` | 上游带来 | 可选保留 | 仅在「自定义颜色 + 调色板 Standard」下可用，界面已同步门控（`AppearanceSettingsScreen.kt:928`、`:1016`）。入口 `AppearanceSettingsScreen.kt:936` |
| 高级配色 · 浅色 4 角色（背景/主文字/次文字/控件色） | `theme_light_background` / `theme_light_primary_text` / `theme_light_secondary_text` / `theme_light_control_accent` | `#FFFDF8` / `#1C1B1F` / `#49454F` / `#0061A4` | `core/store/SettingsManager.kt:1397-1400` | `core/theme/Theme.kt:1014`（themeRoleOverridesFromSchemes）；`core/theme/ThemeRoleOverridePolicy.kt:227-236`（applyThemeRoleOverrides） | 上游带来 | 可选保留 | 深度个性化项，附带对比度校验与一键修复。入口 `AppearanceSettingsScreen.kt:993` |
| 高级配色 · 深色 4 角色 | `theme_dark_background` / `theme_dark_primary_text` / `theme_dark_secondary_text` / `theme_dark_control_accent` | `#121212` / `#E6E1E5` / `#CAC4D0` / `#9ECAFF` | `core/store/SettingsManager.kt:1401-1404` | 同上 | 上游带来 | 可选保留 | 同上 |
| 调色板（种子色板风格，24 档） | `seed_palette_style` | `Standard` | `core/store/SettingsManager.kt:1405` | `MainActivity.kt:1610` → `core/theme/Theme.kt:831-839`（启用时走 createSeedColorScheme）；`core/theme/ThemeRoleOverridePolicy.kt:228` | 上游带来 | 可选保留 | 强个性化项。入口 `AppearanceSettingsScreen.kt:1061` |
| 色彩风格（MaterialKolor PaletteStyle） | `theme_color_style` | `TonalSpot` | `core/store/SettingsManager.kt:1406` | `MainActivity.kt:1457` → `core/theme/Theme.kt:798` | 上游带来 | 可选保留 | 调色板选 Standard 时才显示。入口 `AppearanceSettingsScreen.kt:1091` |
| 色彩标准（SPEC_2021 / SPEC_2025 / SPEC_2026） | `theme_color_spec` | `SPEC_2025` | `core/store/SettingsManager.kt:1407` | `MainActivity.kt:1458` → `core/theme/Theme.kt:799` | 上游带来 | 可选保留 | 进阶项，选项随风格动态收敛。入口 `AppearanceSettingsScreen.kt:1110` |
| 对比度（Reduced / Default / Medium / High） | `theme_color_contrast` | `Default` | `core/store/SettingsManager.kt:1408` | `MainActivity.kt:1459` → `core/theme/Theme.kt:848`（contrastLevel） | 上游带来 | 可选保留 | 有无障碍价值。入口 `AppearanceSettingsScreen.kt:1123` |
| 动态取色（旧键） | `dynamic_color` | 由 `md3_color_source` 派生 | `core/store/SettingsManager.kt:1392`；双写 `:2996` | `feature/settings/ThemePreferencePolicy.kt:64-73`（仅作旧版回退解析）；`feature/onboarding/FirstLaunchSetupScreen.kt:201` | 上游带来 | 冗余候选 | 命中④+⑦：每次写 `md3_color_source` 都同步双写（`SettingsManager.kt:2996`），读取只在 `resolveMd3ColorSourcePreference` 里当 `md3_color_source` 缺失时回退；无独立界面，是派生状态键 |

## 三、外观设置页 · 字体与缩放

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 字体大小（8 档） | `app_font_size_preset` | `DEFAULT` | `core/store/SettingsManager.kt:1477` | `MainActivity.kt:1461` + `:1561`（fontSizePreset 传入主题）；`feature/video/VideoActivity.kt:306` | 上游带来 | 核心必需 | 直接影响内容可读性，用户高频依赖。入口 `AppearanceSettingsScreen.kt:1362` |
| 文字粗细（跟随主题 / 中 / 半粗 / 粗） | `app_font_weight` | `FOLLOW_THEME` | `core/store/SettingsManager.kt:1478` | `MainActivity.kt:1462` → `core/theme/Theme.kt:928`、`:941`（withFontWeight） | 上游带来 | 可选保留 | 有真实可读性价值。入口 `AppearanceSettingsScreen.kt:1385` |
| 自定义字体文件（导入 / 重置） | `app_font_file_name` + `app_font_display_name` | 空（系统字体） | `core/store/SettingsManager.kt:1479-1480` | `MainActivity.kt:1463` → `core/theme/Theme.kt:908-922`（loadStoredAppFontFamily） | 上游带来 | 可选保留 | 强个性化项；导入时会提示 CJK 覆盖情况。入口 `AppearanceSettingsScreen.kt:1404` / `:1426` |
| 界面缩放（紧凑 / 标准 / 舒适 / 大） | `app_ui_scale_preset` | `STANDARD` | `core/store/SettingsManager.kt:1481` | `MainActivity.kt:1464` + `:1560`（uiScalePreset 传入主题） | 上游带来 | 可选保留 | 与字体大小互补，保留。入口 `AppearanceSettingsScreen.kt:1444` |
| 显示缩放（DPI 覆盖，90%–115%） | `app_dpi_override_percent` | `0`（关闭） | `core/store/SettingsManager.kt:1482` | `MainActivity.kt:1465` + `:1562`（dpiOverridePercent） | 上游带来 | 可选保留 | 强需求用户依赖；写入时钳制到 90–115（`SettingsManager.kt:3206`）。入口 `AppearanceSettingsScreen.kt:1464` / `:1488` |
| 点按文字复制 | `global_text_tap_copy_enabled` | `false` | `core/store/SettingsManager.kt:1419` | `core/store/SettingsManager.kt:7504`（进 AppThemeConfig）；`design-system/.../AppTextTapCopy.kt:28`（`LocalAppThemeConfig.current.globalTextTapCopyEnabled` 判定） | 上游带来 | 可选保留 | 已确认真实生效（`AppText.kt:69` 挂 `globalTextTapCopy` 修饰符）。入口 `SettingsTextCopyPreference.kt:21` |

## 四、外观设置页 · 开屏与图标

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 应用图标（9 款：蓝雪女仆 ×3 / 3D / Bili X ×4 / Monet） | `app_icon_key` | `icon_blue_snow_maid` | `core/store/SettingsManager.kt:1484`；默认值 `core/store/AppIconKeyNormalizer.kt:6` | `core/store/AppLauncherIconSync.kt:41`（切换 launcher alias）；`core/notification/AppNotificationIconPolicy.kt:35`；`feature/screenshot/AppScreenshotWatermark.kt:242` | 上游带来 | 可选保留 | 强个性化项，且影响通知小图标与截图水印。入口 `IconSettingsScreen.kt:246-306` |
| 应用图标明暗外观（跟随系统 / 浅 / 深） | `app_icon_appearance` | `0`（跟随系统） | `core/store/SettingsManager.kt:1485` | `core/store/AppLauncherIconSync.kt:43`；`feature/settings/screen/IconSettingsScreen.kt:134` | 上游带来 | 可选保留 | 仅对 4 款支持明暗的图标有效（`AppIconKeyNormalizer.kt:11-16`），切换时若当前图标不支持会静默跳过（`SettingsViewModel.kt:983-985`）。入口 `IconSettingsScreen.kt:230` |
| 主题图标前景色 | `bilipai_theme_icon_custom_color` | `null`（跟随应用主色） | `core/store/BiliPaiThemeIconColorStore.kt:10` | `core/theme/AppThemeLauncherIcon.kt:27`；`feature/settings/SettingsViewModel.kt:971-976`（写完同步 launcher） | 上游带来 | 可选保留 | 主题图标的实时取色，720 个预生成 alias 精确匹配。入口 `BiliPaiIconLiveColorEditor.kt:83` |
| 主题图标背景色 | `bilipai_theme_icon_background` | `null`（按前景亮度自动） | `core/store/BiliPaiThemeIconColorStore.kt:11` | 同上 | 上游带来 | 可选保留 | 同上 |
| 使用开屏壁纸 | `splash_enabled` | `false` | `core/store/SettingsManager.kt:1530` | `MainActivity.kt:2250`（customSplashEnabled 决定是否走自定义开屏） | 上游带来 | 可选保留 | 开屏是启动体验的一部分，保留。入口 `AppearanceSettingsScreen.kt:1566` |
| 随机开屏壁纸 | `splash_random_enabled` | `false` | `core/store/SettingsManager.kt:1531` | `MainActivity.kt:2224`（配合壁纸池随机取图） | 上游带来 | 可选保留 | 入口 `AppearanceSettingsScreen.kt:1578` |
| 开屏壁纸池（数量与预览） | `splash_random_pool_uris` | 空列表 | `core/store/SettingsManager.kt:1529` | `MainActivity.kt:2224`（getSplashRandomPoolUrisSync）；`AppearanceSettingsScreen.kt:1524`（预览） | 上游带来 | 可选保留 | 实际增删在壁纸选择 Sheet 里，本页只做预览。入口 `AppearanceSettingsScreen.kt:1601` |
| 开屏图标动画 | `splash_icon_animation_enabled` | `true` | `core/store/SettingsManager.kt:1532` | `core/theme/AppThemeLauncherIcon.kt:43`；`core/store/AppLauncherIconSync.kt:42`（决定用带图标还是 NoIcon 的 alias） | 上游带来 | 可选保留 | 同时影响 launcher alias 选择，删掉会改变启动图标行为。入口 `AppearanceSettingsScreen.kt:1654` |
| 开屏壁纸（选择 / 更换） | `splash_wallpaper_uri` | `""` | `core/store/SettingsManager.kt:1527` | `MainActivity.kt:2222`；`navigation/AppNavigation.kt:895`；`feature/home/HomeScreen.kt:1009`（首页壁纸回退来源） | 上游带来 | 可选保留 | 入口 `AppearanceSettingsScreen.kt:1717` |

## 五、外观设置页 · 语言 / 图片显示 / 快速配方

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 应用语言（跟随系统 / 简体 / 繁体 / 英语） | `app_language_v1` | 跟随系统 | `core/store/SettingsManager.kt:1389` | `app/PureApplication.kt:846-862`（启动时 applyAppLanguage）；`MainActivity.kt:1448` | 上游带来 | 核心必需 | 决定全应用文案，删掉会改变核心行为；切换时提示重启。入口 `AppearanceSettingsScreen.kt:1766` |
| 列表图片质量 | `content_list_image_quality` | `0`（原图） | `core/store/ContentDisplayPreferences.kt:26` | `core/ui/components/PageAwareAsyncImage.kt:95-98`；`core/util/BiliImageQualityInterceptor.kt:29-33` | 上游带来 | 核心必需 | 直接影响流量消耗，用户高频依赖。入口 `ContentDisplayPreferencesUi.kt:75` |
| 大图预览质量 | `content_preview_image_quality` | `0`（原图） | `core/store/ContentDisplayPreferences.kt:27` | `feature/dynamic/components/ImagePreviewDialog.kt:1356-1359`（resolvePreviewUrl） | 上游带来 | 可选保留 | 只影响打开大图时的质量，查看原图与保存不受影响。入口 `ContentDisplayPreferencesUi.kt:90` |
| 深色图片减亮 | `content_dark_image_dim_percent` | `0`（关闭） | `core/store/ContentDisplayPreferences.kt:28` | `core/ui/components/ContentDisplayLocals.kt:20`（读取 darkDimPercent） | 上游带来 | 可选保留 | 夜间护眼价值。入口 `ContentDisplayPreferencesUi.kt:101` |
| 快速风格配方（引导卡片开关） | `settings_recipe_guides_enabled` | `true` | `core/store/SettingsManager.kt:1513` | `feature/settings/SettingsSceneRecipesSection.kt:87`（决定是否显示配方区）；`feature/settings/screen/TipsSettingsScreen.kt:72` | 上游带来 | 可选保留 | 一次性引导，可关；关掉不影响任何外观行为。入口 `AppearanceSettingsScreen.kt:644` |

## 六、首页与动态页（同一文件 HOME 模式）中的外观相关项

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 首页壁纸（选择 / 调整位置与缩放） | `home_wallpaper_uri` + `home_wallpaper_scale_mobile` / `offset_x_mobile` / `offset_y_mobile` / `scale_tablet` / `offset_x_tablet` / `offset_y_tablet` | `""`（回退到开屏壁纸） | `core/store/SettingsManager.kt:1705-1711` | `feature/settings/screen/AppearanceSettingsScreen.kt:473-490`（解析与预览）；`feature/profile/SplashWallpaperPickerSheet.kt:100` | 上游带来 | 可选保留 | 强个性化项；未设置时自动跟随开屏壁纸。入口 `AppearanceSettingsScreen.kt:2254` |
| 壁纸效果（关闭 / 轻微模糊 / 强模糊 / 原图） | `home_wallpaper_effect_mode` | `OFF` | `core/store/SettingsManager.kt:1712` | `feature/home/subscription/SubscriptionFeedPage.kt:2035`；`feature/message/ChatScreen.kt:691` | 上游带来 | 可选保留 | 决定壁纸是否可读，直接影响内容呈现。入口 `AppearanceSettingsScreen.kt:2333` |
| 壁纸作用范围（仅首页 / 全局页面） | `home_wallpaper_effect_scope` | `GLOBAL` | `core/store/SettingsManager.kt:1713` | `navigation/AppNavigation.kt:1086`、`:1091-1092`（判定全局壁纸是否启用）；`feature/home/HomeGlassVisualPolicy.kt:49-53` | 上游带来 | 可选保留 | 入口 `AppearanceSettingsScreen.kt:2360` |
| 首页卡片背景（关闭 / 跟随图片 / 固定模糊） | `home_card_dynamic_tint_enabled` + `home_card_fixed_blur_enabled` | `false` / `false`（即「关闭」） | `core/store/SettingsManager.kt:1729` / `:1731` | `feature/video/VideoActivity.kt:267-270`；`core/store/SettingsManager.kt:4461`（getHomeCardBackgroundMode 合成三态） | 上游带来 | 可选保留 | 两个布尔键合成一个三态界面项（`HomeCardBackgroundMode.fromSettings`，`SettingsManager.kt:595-607`）。入口 `AppearanceSettingsScreen.kt:2388` |
| 封面统计信息（默认 / 显示 / 隐藏） | `compact_video_stats_on_cover` | `null`（按网格列数自动推导） | `core/store/SettingsManager.kt:1698` | `AppearanceSettingsScreen.kt:461-467`（null 时用 `usesCompactRecommendGrid` 推导）；`core/store/SettingsManager.kt:4184-4187` | 本项目新增（三态「默认」档） | 可选保留 | 上游是二值开关；本项目改为可空三态，未设置时按列数自动决定（`git diff 731b76b40 HEAD` 可见）。入口 `AppearanceSettingsScreen.kt:1981` |

## 七、关于页外观 / 在线装扮（范围内 store 文件）

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 关于页背景模式（默认渐变 / 跟随主题 / 自定义颜色 / 纯色背景） | `about_miuix_background_mode` | `DEFAULT` | `core/store/AboutAppearanceStore.kt:26` | `feature/settings/ui/AboutBackgroundEditor.kt:57`、`:68`；宿主 `feature/settings/screen/SettingsScreen.kt:1291` | 上游带来 | 可选保留 | 仅影响 Miuix 关于页背景。入口 `AboutBackgroundEditor.kt:63` |
| 关于页背景三色（顶部 / 底部 / 光晕） | `about_miuix_background_top` / `_bottom` / `_glow` | `0xFFC5B8F5` / `0xFFF6D3E6` / `0xFFD9E5FC` | `core/store/AboutAppearanceStore.kt:27-29` | 同上 | 上游带来 | 可选保留 | 同上 |
| 关于页卡片圆角（4 个角 + 4 个预设） | `about_md3_card_top_start` / `top_end` / `bottom_start` / `bottom_end` | `48` / `20` / `20` / `48` | `core/store/AboutCardShapeStore.kt:17-20` | `feature/settings/ui/AboutCardShapeEditor.kt:59`、`:72`（提供 LocalAboutCardShape） | 上游带来 | 可选保留 | 仅影响 MD3/玻璃关于页卡片形状。入口 `AboutCardShapeEditor.kt:67` |
| 开发者详情显示（关于页蜂窝） | `about_honeycomb_show_developer_details` | `false` | `core/store/AboutAppearanceStore.kt:31` | `feature/settings/ui/AboutDevelopersHoneycomb.kt:712`（读取）、`:929`（写入） | 上游带来 | 可选保留 | 低频但对开发者用户有真实价值。入口 `AboutDevelopersHoneycomb.kt:929` |
| 在线装扮（UI 皮肤选择与安装） | `UiSkinSettingsStore` 选择项（非 SettingsManager 键） | 无 | `core/plugin/skin/UiSkinSettingsStore.kt:20` | `feature/settings/screen/SkinCatalogScreen.kt:247`、`:418`（安装后写选择）；`core/plugin/bpx/BpxInstaller.kt:234` | 上游带来 | 可选保留 | 皮肤/插件域的入口，本域只做呈现。入口 `SkinCatalogScreen.kt:165` |
| 个人主页背景使用皮肤 | `profile_bg_use_skin` | `false` | `core/store/SettingsManager.kt:10024` | `feature/profile/ProfileScreen.kt:541`（preferSkinBackground） | 上游带来 | 可选保留 | 由装扮页安装时自动置 true（`SkinCatalogScreen.kt:256`），无独立开关 |

## 八、冗余候选：上游遗留键（本项目已取代）

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| （无界面）旧主题底座键 A | `ui_preset` | 迁移后被删除 | `core/store/SettingsManager.kt:1390` | `core/store/SettingsManager.kt:2914`、`:2927`（写入新键后立即 remove）；`ThemeSelectionStore.kt:85`（迁移输入） | 上游带来 | 冗余候选 | 命中⑤：上游遗留，本项目已用 `theme_selection_v1` 取代。写入路径会主动删除该键，仅作为一次性迁移输入 |
| （无界面）旧主题底座键 B | `android_native_variant_v1` | 迁移后被删除 | `core/store/SettingsManager.kt:1391` | `core/store/SettingsManager.kt:2915`、`:2928`；`ThemeSelectionStore.kt:85` | 上游带来 | 冗余候选 | 命中⑤：同上，与 `ui_preset` 一起构成上游的两值模型 |

---

## 小结

**本域总数**：61 项（含 8 个「按组列出」的复合项，每个复合项内含 4 个子键，实际存储 key 约 80 个）。

**按档位统计**

| 档位 | 数量 |
|---|---|
| 核心必需 | 6 |
| 可选保留 | 51 |
| 冗余候选 | 4 |
| 合计 | 61 |

核心必需 6 项：主题呈现、主题模式、颜色来源、字体大小、应用语言、列表图片质量。

**冗余候选按理由归类**

- 命中④（功能重叠）：`theme_color_index`、`dynamic_color`。前者与 `md3_custom_color_hex` 重叠且在 CUSTOM 模式下被忽略；后者每次写 `md3_color_source` 都双写，只在旧版迁移时回退。
- 命中⑤（上游遗留、本项目已有替代）：`ui_preset`、`android_native_variant_v1`。本项目已改为单键 `theme_selection_v1`，并在写入时主动 remove 旧键。

**界面暴露但无效果 / 只写不读 疑点清单**

1. **死代码（非设置项，但占用本页读取）** — `feature/settings/screen/AppearanceSettingsScreen.kt:154` 的 `appearanceInteractionLevel` 与 `:159` 的 `appearanceAnimationSpeed` 计算后全仓库无任何读取（`grep` 只命中定义行本身）。连带 `:152` 的 `displayLevel`、`state.displayMode`（`display_mode`）、`state.dynamicColor` 在本页无实际作用。
2. **只写不生效** — `theme_color_index`（`core/store/SettingsManager.kt:1476`）：外观页预设色板点击时写入（`SettingsManager.kt:2997`），但 `core/theme/Theme.kt:157` 的 `resolveMd3ThemeSeedColor` 在 CUSTOM 模式下只读 `md3_custom_color_hex`；只有 FOLLOW_WALLPAPER / WALLPAPER_RETONED 且无壁纸种子时才作回退。
3. **派生双写** — `dynamic_color`（`core/store/SettingsManager.kt:1392`）：`SettingsManager.kt:2996` 每次写 `md3_color_source` 都同步 `source != CUSTOM`；读取仅在 `feature/settings/ThemePreferencePolicy.kt:64-73` 作旧版回退。无独立界面。
4. **写入即删除** — `ui_preset` / `android_native_variant_v1`：`core/store/SettingsManager.kt:2914-2915`、`:2927-2928` 在 `setUiStyle` / `setThemePresentation` 里写完新键就 remove 旧键；仅 `core/store/theme/ThemeSelectionStore.kt:85` 的 `ensureThemeSelectionMigrated` 读取。
5. **导出遗漏** — `about_honeycomb_show_developer_details`（`core/store/AboutAppearanceStore.kt:31`）未登记进设置共享清单：`core/store/SettingsManager.kt:10145-10148` 只登记了 `AboutAppearanceStore` 的 4 个背景键。导出/导入设置时会丢失该开关。
6. **同一键两个入口（观察，非缺陷）** — `android_native_liquid_glass_enabled` 既由外观页「主题呈现」连带写入（`core/store/SettingsManager.kt:2926`），也在「动效与反馈」页有独立开关；外观页注释已说明（`AppearanceSettingsScreen.kt:703-704`）。
7. **条件可见但已同步门控（无问题）** — 「高级配色」仅在 `md3_color_source == CUSTOM` 且 `seed_palette_style` 未启用时有效（`core/theme/ThemeRoleOverridePolicy.kt:78-87`、`:228`），界面门控与之一致（`AppearanceSettingsScreen.kt:928`、`:1016`），不构成「暴露但无效果」。

### 4.2 动画 / 动效 / 液态玻璃

# 02 动画 / 动效 / 液态玻璃 / 触感 —— 设置项盘点

## 覆盖范围与判定方法

- 覆盖「动效与反馈」二级页（`app/src/main/java/com/android/bilix/app/feature/settings/screen/AnimationSettingsScreen.kt`，1045 行）全部条目：液态玻璃与磨砂、卡片与转场、返回与导航、页面动效、触感（总开关 / 质感 / 11 个振动场景）、骨架屏、滚动反馈、折叠屏铰链动效与诊断面板；另含 `SettingsSceneRecipesSection.kt` 的配方引导开关、`SkeletonSettingsStore.kt`、`BackToTopSettingsStore.kt`、`design-system/.../AppHapticSettings.kt`，以及三轮「精简液态玻璃」之后仍留在 `SettingsManager.kt` 里但已无界面的键。
- 上游判定：上游尖端 `731b76b40` 是本仓库 main 的祖先，用 `git grep -F "<key>" 731b76b40 -- '*.kt'` 逐 key 核对。**本次盘点的 51 个持久化 key 全部在上游已存在（上游带来），本项目未新增任何持久化 key**；本项目改动集中在删减界面（三轮精简）与新增「液态玻璃总开关」这一处入口语义。
- 档位口径按任务给的七条判据；本域**没有「核心必需」项**——全部属于视觉与手感层，删掉不改变内容、播放、账号、网络下载与数据安全行为。最接近核心的三项是「一镜到底动画 / 接口」「打开页面时淡入」「触感反馈」，理由见小结。
- 表格按分组顺序排列：液态玻璃与磨砂 → 卡片与转场 → 返回与导航 → 页面动效 → 触感 → 引导与回顶 → 无界面 / 只写不读 → 边界项。
- 路径省略前缀 `app/src/main/java/com/android/bilix/app/`，写为 `core/store/SettingsManager.kt:行号`；其它模块写全相对路径。

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 液态玻璃（总开关） | appearance.effective_liquid_glass_enabled → android_native_liquid_glass_enabled | 开（getter 5389 与 AppThemeConfig 7483 默认 true；HomeSettings 1877-1879 默认 false，两处不一致） | core/store/SettingsManager.kt:1602-1603、5385-5401 | feature/home/HomeScreen.kt:928-930（顶栏/搜索/底栏玻璃统一取它）；navigation/AppNavigation.kt:3359；feature/settings/screen/AnimationSettingsScreen.kt:317-347（唯一开关） | 上游带来 | 可选保留 | 全应用玻璃观感的唯一总开关，与本项目个性化定位强相关；开启时强制关闭顶栏与底栏磨砂（5396-5400） |
| 顶部栏磨砂 | animation.header_blur_enabled → header_blur_enabled（联动 home_header_blur_mode） | 关（resolveHomeHeaderBlurModePreference 203-214：未写入即 ALWAYS_OFF） | core/store/SettingsManager.kt:1574、5071-5093 | core/ui/blur/UnifiedBlur.kt:100；feature/search/SearchScreen.kt:789、1064；AnimationSettingsScreen.kt:120（设置页自身顶栏） | 上游带来 | 可选保留 | 顶栏三种观感之一；与渐进模糊互斥（5089-5091） |
| 顶栏渐进模糊 | animation.progressive_top_blur_enabled | 关（5097） | core/store/SettingsManager.kt:1741-1742、5095-5109 | core/ui/ImmersiveAppScaffold.kt:57；feature/search/SearchScreen.kt:1070、1410；feature/home/components/ProgressiveTopChrome.kt:104 | 上游带来 | 可选保留 | 开启时关闭顶栏磨砂（5104-5107），有独立渲染路径 |
| 渐进模糊方案 | animation.progressive_blur_renderer → progressive_blur_renderer | 0 = Miuix（LiquidGlassSettingsStore.kt:16） | core/store/home/LiquidGlassSettingsStore.kt:11-21 | core/ui/blur/ProgressiveBlurRendererPreference.kt:18-23（仅官方支持时读存储）；ProgressiveTopChrome.kt:104-105；AnimationSettingsScreen.kt:388-423 | 上游带来 | 可选保留 | 两档可选；仅 Android 37.2+ 有效，界面已给出不支持时的说明（res/values/strings.xml:1132） |
| 顶栏纯色渐变 | animation.progressive_top_fade_enabled | 开（5113） | core/store/SettingsManager.kt:1743-1744、5111-5121 | core/ui/ImmersiveAppScaffold.kt:89；feature/dynamic/components/DynamicTopBar.kt:127；ProgressiveTopChrome.kt:201 | 上游带来 | 可选保留 | 无模糊时的顶栏可读性兜底，被十余个页面读取 |
| 底栏磨砂 | animation.bottom_bar_blur_enabled | 关（5212） | core/store/SettingsManager.kt:1583、5211-5217 | core/ui/blur/UnifiedBlur.kt:101；navigation/AppNavigationAppearancePolicy.kt:41；navigation/AppNavigation.kt:635 | 上游带来 | 可选保留 | 液态玻璃开启时被强制关闭（5397） |
| 卡片背景模糊 | appearance.home_card_frosted_glass_enabled | 关（HomeSettings 587；resolveHomeCardFrostedGlassEnabled） | core/store/SettingsManager.kt:1732-1733、4480-4492 | feature/home/components/cards/VideoCard.kt:896-960；navigation/AppNavigation.kt:789；AnimationSettingsScreen.kt:454-471 | 上游带来 | 可选保留 | 首页卡片材质，读取点集中在 VideoCard |
| 转场时模糊背景 | animation.video_transition_realtime_blur_enabled | 关（4006） | core/store/SettingsManager.kt:1665-1666、4004-4012 | navigation/AppNavigation.kt:632、769、1863；navigation3/BiliPaiNavDisplayHost.kt:246 | 上游带来 | 可选保留 | 仅在一镜到底返回路径生效；副标题按设备能力变化（AnimationSettingsScreen.kt:230-238） |
| 模糊强度 | animation.blur_intensity → blur_intensity | THIN 轻度（5466-5474；AppThemeConfig 7488-7492） | core/store/SettingsManager.kt:1614、5466-5474、5526-5530；UI 在 feature/settings/ui/SettingsComponents.kt:11-33 | core/ui/blur/UnifiedBlur.kt:56-68；feature/list/CommonListScreen.kt:1286；feature/home/components/VerticalPhoneDock.kt:376 | 上游带来 | 可选保留 | 三档（THIN / THICK / APPLE_DOCK）读写闭环完整；仅在任一模糊开启时显示（AnimationSettingsScreen.kt:486） |
| 首页卡片淡入 | animation.card_animation_enabled | 关（3845） | core/store/SettingsManager.kt:1639、3844-3849 | navigation/AppNavigation.kt:3404；feature/home/HomeCategoryPage.kt:674、726；feature/watchlater/WatchLaterScreen.kt:1881 | 上游带来 | 可选保留 | 列表入场动效，默认关闭 |
| 一镜到底动画 | animation.card_transition_enabled | 关（3853） | core/store/SettingsManager.kt:1641、3852-3857 | navigation/AppNavigation.kt:746、748（sharedVideoCardTransitionEnabled）；AppNavigation.kt:769 | 上游带来 | 可选保留 | 视频卡片转场总开关；系统「减弱动效」会覆盖（AppNavigation.kt:740-748） |
| 一镜到底接口 | animation.card_transition_method | AUTO（fromStorageValue(null) = AUTO，494-495） | core/store/SettingsManager.kt:1642、3859-3865；枚举 484-497 | navigation/AppNavigation.kt:750-764；AnimationSettingsScreen.kt:206-208（设备能力探测） | 上游带来 | 可选保留 | 七个厂商接口可选，界面显示当前实际生效方式 |
| 卡片移除粒子消散 | animation.card_removal_dissolve_enabled（+ card_removal_dissolve_quick 编码三态） | STANDARD 标准（3867-3871） | core/store/SettingsManager.kt:1643-1644、3867-3882 | feature/home/HomeScreen.kt:967、2720；feature/watchlater/WatchLaterScreen.kt:1077 | 上游带来 | 可选保留 | 三态由两个布尔键编码（编码键另列在内部键） |
| 设置容器动画 | animation.app_navigation_settings.settings_container_morph_enabled | 开（9858） | core/store/SettingsManager.kt:9857-9858；core/store/navigation/NavigationSettingsStore.kt:154-155、305-307 | navigation3/BiliPaiNavDisplayHost.kt:230、1203、1265；navigation/AppNavigation.kt:760 | 上游带来 | 可选保留 | 设置页条目展开为页面的容器形变，两档 |
| 预测性返回手势 | animation.predictive_back_enabled | 开（9849） | core/store/SettingsManager.kt:9794、9849 | core/theme/Theme.kt:892-894、1136（提供 LocalPredictiveBackGestureEnabled）；BiliPaiNavDisplayHost.kt:183、1111、1120；core/ui/transition/SharedCardContainerHost.kt:157-163 | 上游带来 | 可选保留 | 关闭后「页面内右滑返回」同时禁用（AnimationSettingsScreen.kt:706） |
| 页面切换动画 | animation.page_transition_style → predictive_back_animation_style | miuix（9850） | core/store/SettingsManager.kt:9795、9850 | navigation3/BiliPaiNavDisplayHost.kt:150、417；AnimationSettingsScreen.kt:255-275（19 个选项） | 上游带来 | 可选保留 | 19 种样式；部分子项依赖所选样式才显示 |
| 返回预览幅度 | animation.back_preview_progress → miuix_predictive_back_max_progress_percent | 100（9854-9856） | core/store/navigation/NavigationSettingsStore.kt:45-46；SettingsManager.kt:9854-9856 | navigation3/predictiveback/BiliPaiMiuixNavTransition.kt:19、29；navigation/AppNavigation.kt:6911-6912 | 上游带来 | 可选保留 | 仅在页面切换动画选 Miuix 时显示（AnimationSettingsScreen.kt:626-648） |
| 返回时模糊背景 | animation.app_navigation_settings.miuix_transition_blur_enabled | 开（9853） | core/store/SettingsManager.kt:9797-9798、9853 | navigation3/predictiveback/BiliPaiMiuixNavTransition.kt:58；BiliPaiNavDisplayHost.kt:1052；navigation/AppNavigation.kt:3927 | 上游带来 | 可选保留 | 样式为「无」时隐藏（AnimationSettingsScreen.kt:649） |
| 缩放退出方向 | animation.back_exit_direction → predictive_back_exit_direction | always_right（9851-9852） | core/store/SettingsManager.kt:9796、9851-9852 | navigation/AppNavigation.kt:2587-2588；navigation3/BiliPaiNavDisplayHost.kt:454 | 上游带来 | 可选保留 | 仅缩放样式显示（AnimationSettingsScreen.kt:675-694） |
| 页面内右滑返回 | animation.full_screen_swipe_back_enabled | 关（NavigationSettingsStore.kt:313） | core/store/navigation/NavigationSettingsStore.kt:156-157、311-319；SettingsManager.kt:9923-9924 | navigation3/BiliPaiNavDisplayHost.kt:180-181、1111 | 上游带来 | 可选保留 | 依赖预测性返回手势开启 |
| 滚动反馈 | animation.scroll_feedback_preset → scroll_feedback_preset | 0 = 标准（ContentDisplayPreferences.kt:63） | core/store/ContentDisplayPreferences.kt:18-23、29、63、139；UI 在 feature/settings/ContentDisplayPreferencesUi.kt:156-170 | MainActivity.kt:1440、1643；core/ui/components/ContentDisplayLocals.kt:37-43；feature/home/HomePullRefreshMotion.kt | 上游带来 | 可选保留 | 三档（标准 / 稳重 / 灵动），控制下拉释放与底栏收合回弹 |
| 打开页面时淡入 | animation.ui_entrance_animation_enabled | 开（4071） | core/store/SettingsManager.kt:1674-1675、4070-4076 | core/ui/animation/AppEntrance.kt:80；navigation/AppNavigation.kt:3403、741-742（同时决定播放交接与小窗动效）；feature/video/VideoActivity.kt:286-313 | 上游带来 | 可选保留 | 全应用入场总开关；系统「减弱动效」会降级并在界面给出提示（AnimationSettingsScreen.kt:244、985-998） |
| 折叠屏铰链磨砂动效 | animation.foldable_unfold_effect_enabled | 开（4079） | core/store/SettingsManager.kt:1676-1677、4078-4082 | core/ui/foldable/FoldableUnfoldFrostedEffect.kt:459；AnimationSettingsScreen.kt:775-790（仅折叠屏显示） | 上游带来 | 可选保留 | 仅折叠屏设备可见 |
| 折叠屏磨砂强度 | animation.foldable_unfold_effect_intensity | STANDARD（fromStorageValue 默认） | core/store/SettingsManager.kt:1678-1679、4088-4104 | core/ui/foldable/FoldableUnfoldFrostedEffect.kt:462；AnimationSettingsScreen.kt:793-830 | 上游带来 | 可选保留 | 三档，仅在动效开启时显示 |
| 折叠屏翻折模式 | animation.foldable_unfold_effect_mode | AUTO（fromStorageValue 默认） | core/store/SettingsManager.kt:1680-1681、4106-4122 | core/ui/foldable/FoldableUnfoldFrostedEffect.kt:465；AnimationSettingsScreen.kt:832-876 | 上游带来 | 可选保留 | 四档，仅在动效开启时显示 |
| 折叠屏动效诊断 | animation.foldable_unfold_diagnostics（无持久化键） | — | AnimationSettingsScreen.kt:78、885-893、1039-1043 | feature/settings/screen/FoldableUnfoldDiagnosticsSheet.kt:226（面板本体）；feature/settings/ui/SettingsSections.kt:882-895（诊断页同一面板） | 上游带来（上游 AnimationSettingsScreen.kt:1119 已有同一入口） | 冗余候选 | 命中④与⑥：与「设置 → 诊断」页入口打开同一个 FoldableUnfoldDiagnosticsSheet（SettingsSections.kt:895 与 AnimationSettingsScreen.kt:1040），纯诊断用途且已有独立入口 |
| 全局拖拽反馈 | animation.global_drag_feedback_enabled | 开（4055） | core/store/SettingsManager.kt:1672、4054-4060 | core/ui/popup/AppPopupDragFeedback.kt:29；core/ui/popup/AppGlassPopupHost.kt:1279；feature/home/components/LinkedBottomDock.kt:557 | 上游带来 | 可选保留 | 弹窗与底栏的拖拽形变 |
| 跨应用全局拖拽分享 | animation.external_drag_share_enabled | 开（4063） | core/store/SettingsManager.kt:1673、4062-4068 | MainActivity.kt:1586-1587、1655；feature/video/share/VideoShareSheet.kt:140-146 | 上游带来 | 可选保留 | 控制卡片预览与跨应用系统拖拽 |
| 加载占位动画 | animation.skeleton_breathing_enabled → skeleton_breathing_enabled | 关（SkeletonSettingsStore.kt:12） | core/store/SkeletonSettingsStore.kt:9-17 | core/ui/skeleton/SkeletonBreathing.kt:25-38；feature/video/ui/components/SkeletonComponents.kt:350 | 上游带来 | 可选保留 | 骨架屏呼吸效果，默认关闭 |
| 触感反馈 | animation.haptic_feedback_enabled | 开（3227） | core/store/SettingsManager.kt:1416、3226-3271（含 SharedPreferences 镜像） | design-system/src/main/java/com/android/bilix/app/core/ui/AppHapticSettings.kt:47-58（按总开关与场景判定）；SettingsManager.kt:3267-3271（同步读取） | 上游带来 | 可选保留 | 全应用振动总开关；关闭后子项保留选择但不生效 |
| 触感质感 | animation.haptic_texture → haptic_texture | CRISP_TIGHT（3235-3237） | core/store/SettingsManager.kt:1417、3235-3251 | core/util/ModifierExt.kt:233；AppHapticSettings.kt:50-54（RichHapticEngine.perform）；feature/settings/HapticScenePreference.kt:219 | 上游带来 | 可选保留 | 切换时即时试振（AnimationSettingsScreen.kt:951-960） |
| 振动场景（11 个子开关） | animation.haptic_scenes + animation.haptic_scene.* → haptic_scenes_disabled（位掩码） | 0 = 全部开启（3232） | core/store/SettingsManager.kt:1415、3230-3258；design-system/src/main/java/com/android/bilix/app/core/ui/AppHapticSettings.kt:14-35（11 个场景位） | AppHapticSettings.kt:47-58（按场景判定是否振动）；feature/settings/HapticScenePreference.kt:107-108、189-200 | 上游带来 | 可选保留 | 位固定分配，11 个场景覆盖按钮、导航、菜单、滑块、长按、文字、播放器手势、进度、互动、刷新、结果 |
| 配方与玩法引导 | settings_recipe_guides_enabled | 开（8222） | core/store/SettingsManager.kt:8220-8229 | feature/settings/SettingsSceneRecipesSection.kt:87、211、474（三个区块读取）；feature/settings/screen/TipsSettingsScreen.kt:72、242（唯一开关入口） | 上游带来 | 可选保留 | 控制外观/播放配方栏与「隐藏手感精选」卡；其中「液态玻璃」配方卡只是写 android_native_liquid_glass_enabled 与 dynamic_color（SettingsSceneRecipesSection.kt:153-156），不是独立设置项 |
| 显示一键回顶 | appearance.back_to_top_button_enabled | 开（BackToTopSettingsStore.kt:9、30） | core/store/BackToTopSettingsStore.kt:14、29-37 | core/ui/BackToTopPreference.kt:15；core/ui/components/AppLiquidGlassBackToTopButton.kt:85-93；feature/settings/screen/AppearanceSettingsScreen.kt:2508-2525 | 上游带来 | 可选保留 | 入口在外观页，本域仅因文件归属收录 |
| 一键回顶自定义位置 | back_to_top_button_offset_x_dp、back_to_top_button_offset_y_dp | 0 / 0（BackToTopSettingsStore.kt:10-11、41-43） | core/store/BackToTopSettingsStore.kt:15-16、39-63 | core/ui/components/AppLiquidGlassBackToTopButton.kt:216-231（拖拽写入）；AppearanceSettingsScreen.kt:2526-2539（仅「重置」） | 上游带来 | ⑦ 状态型内部键 | 用户拖拽按钮产生的位置记忆，不是可调设置项；界面只有重置入口 |
| 视频转场速度 | video_shared_transition_speed | STANDARD（4014-4022） | core/store/SettingsManager.kt:1667-1668、4014-4031 | feature/settings/SettingsViewModel.kt:446（读入 state，无界面消费）；SettingsViewModel.kt:1062-1066（setter 无调用）；navigation/AppNavigation.kt:727（渲染恒用默认 VideoSharedTransitionSpeedSettings()） | 上游带来 | 冗余候选 | 命中③与②：界面已无（AnimationSettingsScreen.kt:46-55 八个 import 与 res/values/strings.xml:554 文案残留），写入值无人读，渲染侧恒用默认值；上游同样无界面（731b76b40 只有 ViewModel setter） |
| 视频转场自定义时长 | video_shared_transition_custom_duration_millis | VIDEO_SHARED_TRANSITION_CUSTOM_DEFAULT_MILLIS（4033-4041） | core/store/SettingsManager.kt:1669-1670、4033-4051 | feature/settings/SettingsViewModel.kt:447；SettingsViewModel.kt:1068-1072（无调用）；navigation/AppNavigation.kt:727、736-738 | 上游带来 | 冗余候选 | 同上，命中③与② |
| 顶栏液态玻璃 | top_bar_liquid_glass_enabled | 关（HomeSettings 1858） | core/store/SettingsManager.kt:1584、5248-5257、1858 | feature/settings/SettingsViewModel.kt:450（唯一读取）；feature/home/HomeScreen.kt:928（改用 androidNativeLiquidGlassEnabled） | 上游带来 | 冗余候选 | 命中⑤与③：场景化开关已在 791c542de 删除（LiquidGlassScenePreference.kt 整文件移除），渲染改由总开关驱动，setter 5253 无调用 |
| 首页搜索液态玻璃 | home_search_liquid_glass_enabled | 关（1859-1861） | core/store/SettingsManager.kt:1585-1586、5259-5269 | feature/settings/SettingsViewModel.kt:451；feature/home/HomeScreen.kt:929 | 上游带来 | 冗余候选 | 同上，命中⑤与③ |
| 底栏液态玻璃 | bottom_bar_liquid_glass_enabled | 回退到旧版 liquid_glass_enabled（1862） | core/store/SettingsManager.kt:1587、5271-5279 | feature/settings/SettingsViewModel.kt:452；feature/onboarding/OnboardingSettingsGuidePolicy.kt:119（引导预设写入，渲染不读）；feature/home/HomeScreen.kt:930 | 上游带来 | 冗余候选 | 命中③与⑤：只写不读，引导预设写入的值不参与渲染 |
| 液态玻璃模式 | liquid_glass_mode | 由旧风格推导（1831-1833） | core/store/SettingsManager.kt:1739、5422-5441 | feature/settings/SettingsViewModel.kt:458、1153-1157（无调用）；feature/home/components/LiquidGlassTuning.kt:65（材质已固定为常量） | 上游带来 | 冗余候选 | 命中③与④：e81a62da4 删除材质配方与调节面板后 resolveLiquidGlassTuning() 恒返回 DefaultLiquidGlassTuning（LiquidGlassTuning.kt:39-65），键值无效果 |
| 液态玻璃强度 | liquid_glass_strength | 由模式推导（1834-1837） | core/store/SettingsManager.kt:1740、5443-5462 | feature/settings/SettingsViewModel.kt:459、1159-1163（无调用）；feature/home/components/LiquidGlassTuning.kt:39-65 | 上游带来 | 冗余候选 | 同上，命中③与④ |
| 液态玻璃风格 | liquid_glass_style | SUKISU（1828-1830、5405-5410） | core/store/SettingsManager.kt:5232（键）、5405-5420（读写） | feature/home/components/HomeHeader.kt:1944；feature/home/components/TopBar.kt:3106；feature/home/components/HomeTopTabChrome.kt:250；写入链 SettingsViewModel.kt:1147-1151（无调用） | 上游带来 | 冗余候选 | 命中①：仍被三处渲染读取，但唯一写入链无调用，值恒为默认；feature/search/SearchTopBar.kt:127 另硬编码 CLASSIC |
| 智能视觉守卫 | smart_visual_guard_enabled | 恒 false（4161-4163） | core/store/SettingsManager.kt:1693、4161-4169 | feature/settings/SettingsViewModel.kt:448、1074-1078；feature/home/HomeScreen.kt:935、2732（硬编码 false） | 上游带来 | 冗余候选 | 命中①与③：getter 恒返回 false、setter 恒写 false，键与 ViewModel 方法均为死代码；已被 runtime_visual_guard_enabled 取代（SettingsManager.kt:564-568 注释） |
| 运行时视觉守卫 | runtime_visual_guard_enabled | 开（4174、7507） | core/store/SettingsManager.kt:1695-1696、4172-4181 | SettingsManager.kt:7507 → core/ui/performance/RuntimeVisualGuardLocals.kt:44（生效）；setter 4177-4181 无任何调用 | 上游带来 | ⑦ 状态型内部键 | 生效但用户无法更改，不构成用户设置项 |
| 旧版液态玻璃总开关 | liquid_glass_enabled | 关（1827） | core/store/SettingsManager.kt:1606-1607、1827、1862 | SettingsManager.kt:1862（仅作底栏玻璃的迁移回退） | 上游带来 | ⑦ 状态型内部键 | 迁移回退键，无界面 |
| 旧版顶栏标签玻璃 | android_native_top_tab_liquid_glass_enabled | — | core/store/SettingsManager.kt:1604-1605 | 无（全文件仅声明，无读写） | 上游带来 | ⑦ 状态型内部键 | 声明后无任何引用 |
| 首页顶栏磨砂模式 | home_header_blur_mode | ALWAYS_OFF（203-214） | core/store/SettingsManager.kt:1575、203-214、5084-5088、5106、5399 | SettingsManager.kt:5071-5079、7484-7495（由它推导顶栏磨砂）；feature/settings 下无任何引用 | 上游带来 | ⑦ 状态型内部键 | 由三个开关联动写入的内部状态键，无独立界面 |
| 卡片移除消散编码键 | card_removal_dissolve_quick（与 _enabled 共同编码三态） | false（3869） | core/store/SettingsManager.kt:1644、3867-3882 | SettingsManager.kt:3867-3871（readCardRemovalDissolveMode） | 上游带来 | ⑦ 状态型内部键 | 与 _enabled 一起把三态压成两个布尔，无独立界面 |
| 用当前画面过渡 | live_surface_card_transition_enabled | 关（3893） | core/store/SettingsManager.kt:1646-1647、3890-3899 | feature/video/screen/VideoDetailScreenStateHolder.kt:550（读取并生效）；写入仅 feature/onboarding/OnboardingSettingsGuidePolicy.kt:136 与无调用的 feature/settings/SettingsViewModel.kt:1050-1054 | 上游带来 | ⑦ 状态型内部键 | 键生效但设置界面无入口，用户无法调整；文案 res/values/strings.xml:550 残留 |
| 点按文字复制 | animation.global_text_tap_copy_enabled → global_text_tap_copy_enabled | 关（3274） | core/store/SettingsManager.kt:1418-1419、3273-3281 | feature/settings/SettingsTextCopyPreference.kt:20-23（外观页唯一入口） | 上游带来 | 边界项（归属外观域） | 本域只剩 AnimationSettingsScreen.kt:82 的标题映射死分支（该 id 在本文件无其它引用） |

## 小结

### 数量与档位

- 表格共 51 行：带界面入口的用户可见条目 35 行（33 个可选保留 + 折叠屏动效诊断 + 一键回顶自定义位置），其余为无界面或内部编码键。
- 核心必需 0；可选保留 33；冗余候选 10；⑦ 状态型内部键 7；边界项 1。
- 本域无「核心必需」项：全部属于视觉与手感层，删除不改变内容呈现正确性、播放、账号、网络下载与数据安全。最接近核心的三项是「一镜到底动画 / 一镜到底接口」（决定视频卡片转场路径，AppNavigation.kt:746-764）、「打开页面时淡入」（同时决定播放交接与小窗动效，AppNavigation.kt:741-744）、「触感反馈」（全应用振动总开关，AppHapticSettings.kt:47-58），若后续做删减应最后动它们。
- 来源：51 个持久化 key 全部「上游带来」，本项目未新增持久化 key；本项目的改动是删界面（三轮精简）与把玻璃观感收敛到「液态玻璃」一个总开关。

### 冗余候选按理由归类

- ③ 界面暴露但无效果 / 写进去没人读（8 项）：视频转场速度、视频转场自定义时长、顶栏液态玻璃、首页搜索液态玻璃、底栏液态玻璃、液态玻璃模式、液态玻璃强度、智能视觉守卫。
- ⑤ 上游遗留且本项目已有替代（4 项）：顶栏 / 首页搜索 / 底栏液态玻璃（被 android_native_liquid_glass_enabled 取代，HomeScreen.kt:928-930）、智能视觉守卫（被 runtime_visual_guard_enabled 取代，SettingsManager.kt:564-568）。
- ④ 与另一设置项重叠或已被新实现取代（3 项）：液态玻璃模式、液态玻璃强度（被固定常量 tuning 取代，LiquidGlassTuning.kt:65）、折叠屏动效诊断（与诊断页入口重叠）。
- ① 默认值恒定、无可调空间（2 项）：液态玻璃风格（写入链无调用，恒为 SUKISU）、智能视觉守卫（读恒 false、写恒 false）。
- ② 只有一处读取且无界面价值（2 项）：视频转场速度、视频转场自定义时长（仅 SettingsViewModel 读入 state）。
- ⑥ 纯诊断用途且已有更轻替代（1 项）：折叠屏动效诊断（诊断页已有同一面板入口）。

### 界面暴露但无效果 / 只写不读 疑点清单

1. 视频转场速度与自定义时长完全失效：getter 仅 core/store/SettingsManager.kt:4014、4033 被 feature/settings/SettingsViewModel.kt:446-447 读入 state；ViewModel setter 1062-1066、1068-1072 无任何调用；渲染侧 navigation/AppNavigation.kt:727 用 `remember { VideoSharedTransitionSpeedSettings() }` 恒取默认值，736-738 据此算时长。已存值对界面无任何影响。UI 残留：AnimationSettingsScreen.kt:46-55 八个未使用 import、res/values/strings.xml:554 `animation_title_video_speed`。
2. 顶栏 / 首页搜索 / 底栏液态玻璃只写不读：getter 仅 SettingsViewModel.kt:450-452；setter SettingsManager.kt:5253、5265 无调用，5276 仅被 feature/onboarding/OnboardingSettingsGuidePolicy.kt:119 写入；feature/home/HomeScreen.kt:928-930 三者都改用 androidNativeLiquidGlassEnabled。引导预设写入的玻璃开关不参与渲染。
3. 液态玻璃模式与强度无效果：getter 仅 SettingsViewModel.kt:458-459；setter 链 SettingsManager.kt:5433、5454 ← SettingsViewModel.kt:1153、1159 无调用；feature/home/components/LiquidGlassTuning.kt:65 已恒返回 DefaultLiquidGlassTuning（39-63 行注释写明「对应设置入口已删除」）。
4. 液态玻璃风格不可调但仍被渲染读取：读取点 feature/home/components/HomeHeader.kt:1944、TopBar.kt:3106、HomeTopTabChrome.kt:250；唯一写入链 SettingsManager.kt:5412 ← SettingsViewModel.kt:1147 无调用，值恒为默认 SUKISU；feature/search/SearchTopBar.kt:127 另硬编码 CLASSIC。
5. 智能视觉守卫是死代码：core/store/SettingsManager.kt:4161-4163 读恒 false，4165-4169 写恒 false；SettingsViewModel.kt:448 仍订阅、1074-1078 仍暴露 toggle；feature/home/HomeScreen.kt:935、2732 硬编码 false。
6. 运行时视觉守卫生效但不可调：键经 SettingsManager.kt:7507 进入 AppThemeConfig，由 core/ui/performance/RuntimeVisualGuardLocals.kt:44 消费；setRuntimeVisualGuardEnabled（4177-4181）无任何调用。
7. 旧版顶栏标签玻璃键：core/store/SettingsManager.kt:1604-1605 声明后全文件无引用。
8. 用当前画面过渡无界面：键生效（feature/video/screen/VideoDetailScreenStateHolder.kt:550），但设置界面与搜索目录均无该 id；setter 仅 feature/onboarding/OnboardingSettingsGuidePolicy.kt:136 与无调用的 SettingsViewModel.kt:1050-1054；res/values/strings.xml:550 文案残留。
9. 折叠屏动效诊断双入口：AnimationSettingsScreen.kt:885-893 与 feature/settings/ui/SettingsSections.kt:882-895 打开同一个 feature/settings/screen/FoldableUnfoldDiagnosticsSheet.kt:226。
10. 点按文字复制标题映射死分支：AnimationSettingsScreen.kt:82（真实入口 feature/settings/SettingsTextCopyPreference.kt:20）。
11. 默认值不一致，可能造成首帧与实际状态不符：AppThemeConfig 首帧快照 SettingsManager.kt:7458（headerBlur = true）、7460（progressiveTopBlur = true）、7470（liquidGlass = true），而实际读取为 7495（headerBlur 由模式推导，未写入即 false）、7497（progressiveTopBlur = false）；getAndroidNativeLiquidGlassEnabled 5389 默认 true，而 HomeSettings 1877-1879 默认 false。
12. 三个开关相互强制联动，容易被当成缺陷：setAndroidNativeLiquidGlassEnabled(true) 关闭顶栏与底栏磨砂（5396-5400）；setHeaderBlurEnabled(true) 关闭渐进模糊（5089-5091）；setProgressiveTopBlurEnabled(true) 关闭顶栏磨砂（5104-5107）。
13. 卡片移除消散三态由两个布尔键编码（SettingsManager.kt:3867-3882），无独立界面。

### 历史佐证（三轮精简）

- 791c542de（第一档：独立开关类）：删除 feature/settings/LiquidGlassScenePreference.kt 整文件（AppLiquidGlassScene 场景开关）与动画页四个锚点 appearance.liquid_controls_use_theme_color、appearance.switch_thumb_mode、animation.app_navigation_settings.liquid_indicator_dynamic_length_enabled、animation.app_navigation_settings.liquid_indicator_wobble_enabled；当前仓库已无 AppLiquidGlassScene 与 getLiquidGlassScenes。
- d689733af（第二档第一批：底栏动画 / 菜单动画 / 弹窗配色）：删除 core/store/home/LiquidGlassSettingsStore.kt 的 glassDockMotionStyle、glassPopupMotionStyle、glassPopupPalette 三个键与对应枚举。
- e81a62da4（第二档第二批：材质配方与调节面板）：删除 LiquidGlassLivePreview.kt、LiquidGlassSavedPresets.kt、AnimationSettingsPolicy.kt、LiquidGlassReadabilityMode.kt、SettingsShareService.kt，SettingsManager.kt 减 465 行；LiquidGlassTuning.kt 改为常量。
- 三轮之后仍残留、本次盘点标为冗余候选或内部键的项：top_bar / home_search / bottom_bar 液态玻璃、liquid_glass_mode、liquid_glass_strength、liquid_glass_style、smart_visual_guard_enabled、video_shared_transition_speed、video_shared_transition_custom_duration_millis、android_native_top_tab_liquid_glass_enabled。

### 4.3 播放 / 弹幕 / 直播播放

# 设置项盘点 03 · 播放 / 播放器交互 / 弹幕 / 直播播放 / 音频

**覆盖范围**：设置页 `feature/settings/screen/PlaybackSettingsScreen.kt` 中分类为 `VIDEO_DECODER` / `PLAYBACK_QUALITY` / `FULLSCREEN_GESTURE` / `PLAYER_DIAGNOSTICS` 的全部条目（文案与 settingId 取自 `feature/settings/PlaybackSettingDirectory.kt` 与 `SettingsAdditionalDirectory.kt`），以及播放页内嵌面板（`VideoSettingsPanel` / `DanmakuSettingsPanel` / `PlayerSleepTimerSettings` / `PlayerSubtitleSettingsPanel` / `PiliPlayerMenuSession` / `FullscreenTopBarSettings` / `FullscreenActionCountSettings` / `PlayerMenuStore`）、直播播放（`LivePlaybackPreferencesDialog` + 直播弹幕设置对话框 + `live_*` 键）、音频（`AudioLyricsSettingsStore` + `pili_*` 音频键）、字幕（`SubtitleToolsStore`）与弹幕（无作用域 legacy 键 + landscape/portrait 两套作用域键）。分类为 `COMMENTS_CONTENT` 的评论/内容类条目属其它域，本文不逐条列入，仅保留其中 2 条弹幕行为项并标注分类。

**判定方法**：①设置页 `SettingsItemAnchor` + 两个目录文件取「界面文案 / settingId / 分类」；②`SettingsManager.kt` 与各 store 取存储 key、默认值、定义行号；③全仓 `git grep` 取真实消费点（设置页自身与 `core/store` 定义不计入，聚合读取函数作为中间层注明）；④`git grep <key> 731b76b40 -- '*.kt'` 判来源（上游 `731b76b40` 为本仓库 main 的祖先）。

**路径基准**：表中路径均相对 `app/src/main/java/com/android/bilix/app/`；`SettingsManager.kt` 即 `core/store/SettingsManager.kt`。

**未做 / 局限**：未跑构建与单测，未改任何已跟踪文件；「无调用方」类结论来自全仓 `*.kt` 文本检索，未覆盖运行时反射、资源引用与动态拼接键名；`PlayerMenuStore` 的 `_top_shortcut` / `_bottom_control_placements` 两组键未单独做上游存在性核验。

## 1. 解码 / 画质 / 网络 / 省流量

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 优先硬件解码 | `hw_decode`；镜像 `hw_decode_enabled`；遗留 `hw_decode_cache` | true | `core/store/SettingsManager.kt:1383`；`core/store/PlayerSettingsCache.kt:18`、`:22` | `core/player/AppVideoDecoderPreference.kt:11/15` 决定解码器偏好；`core/util/MediaUtils.kt:65/73` 选解码器；`feature/video/state/VideoDetailPlayerFactory.kt:61` 建播放器时应用 | 上游带来 | 核心必需 | 硬解/软解决策，多处真实消费；`PlayerSettingsCache` 为同步镜像，`hw_decode_cache` 为遗留缓存键 |
| 优先使用（首选编码） | `video_codec_preference` | `"hev1"` | `core/store/SettingsManager.kt:7119` | `feature/video/screen/VideoDetailPlayerTransitionHost.kt:388` 换流时选编码；`feature/video/screen/VideoDetailScreenStateHolder.kt:4281`；`feature/video/viewmodel/VideoPlaybackViewModel.kt:2709` | 上游带来 | 核心必需 | 决定首选编码，多处消费 |
| 无法播放时改用（次选编码） | `video_second_codec_preference` | `"avc1"` | `core/store/SettingsManager.kt:7120` | `feature/video/screen/VideoDetailPlayerTransitionHost.kt:389`；`feature/video/screen/VideoDetailScreenStateHolder.kt:4283`；`feature/video/viewmodel/VideoPlaybackViewModel.kt:2714` | 上游带来 | 可选保留 | 首选不可用时的兜底路径 |
| 自动最高画质 | `auto_highest_quality` | false | `core/store/SettingsManager.kt:7268` | `data/repository/VideoRepository.kt:515/521` 选最高可用画质；`feature/bangumi/BangumiPlayerViewModel.kt:639` | 上游带来 | 核心必需 | 决定是否跳过默认画质 |
| 无线网络默认画质 | `wifi_default_quality` | 80 | `core/store/SettingsManager.kt:7115` | `core/util/NetworkUtils.kt:64-69` 读 `quality_settings` 影子缓存；`feature/video/viewmodel/VideoPlaybackViewModel.kt:5357`；`feature/video/player/MiniPlayerManager.kt:3712` | 上游带来 | 核心必需 | 经影子缓存间接生效，不是「写进去没人读」 |
| 移动网络默认画质 | `mobile_default_quality` | 64 | `core/store/SettingsManager.kt:7117` | `core/util/NetworkUtils.kt:64-69` 读影子缓存；`feature/bangumi/BangumiPlayerViewModel.kt:638` | 上游带来 | 核心必需 | 同上 |
| 默认音质 | `default_audio_quality` | `DEFAULT_AUDIO_QUALITY_FOLLOW_LAST`（-2，跟随上次） | `core/store/player/PlayerSettingsStore.kt:27` | `feature/video/playback/loader/PlaybackLoadPreferences.kt:38`；`feature/download/FeedBatchDownload.kt:352`；`feature/bangumi/BangumiPlayerViewModel.kt:218` | 上游带来 | 核心必需 | 新视频音质来源 |
| CDN | `playback_cdn_preference` | `PlaybackCdnPreference.DEFAULT.storageValue` | `core/store/SettingsManager.kt:8965`；`core/store/player/PiliPlayerMenuStore.kt:26`（播放页菜单共用同一键） | `feature/download/DownloadManager.kt:1238`；`feature/video/viewmodel/VideoPlaybackViewModel.kt:1528`；`feature/video/ui/pager/PortraitVideoPager.kt:619` | 上游带来 | 可选保留 | 设置页与播放页菜单共用一个 key，值一致 |
| 抗波动缓冲 | `resilient_video_buffer` | false | `core/store/SettingsManager.kt:2237` | `feature/video/state/VideoDetailPlayerFactory.kt:51` 建播放器时加大缓冲；`feature/video/state/VideoPlayerState.kt:247` | 上游带来 | 可选保留 | 弱网缓冲策略，有真实消费 |
| 弱网降画质提示 | `weak_network_degrade_prompt_enabled` | true | `core/store/SettingsManager.kt:2260` | `feature/video/ui/overlay/WeakNetworkQualityDegradeBanner.kt:387` 控制降画质横幅 | 上游带来 | 可选保留 | 提示开关，有真实消费 |
| B站定向流量支持 | `bili_directed_traffic` | false | `core/store/SettingsManager.kt:7269` | `core-data/src/main/java/com/android/bilix/app/data/repository/VideoLoadPolicy.kt:165/172` 决定是否走定向流量 | 上游带来 | 可选保留 | 界面已标注实验性；有真实消费 |
| 省流量模式 | `data_saver_mode`（DataStore）；`mode`（`SharedPreferences("data_saver")`） | `DataSaverMode.MOBILE_ONLY` | `core/store/SettingsManager.kt:8752`；`core/store/DataSaverState.kt:15` | `feature/video/playback/loader/PlaybackLoadPreferences.kt:35` 限制最高画质；`navigation/AppNavigation.kt:955`；`feature/onboarding/OnboardingSettingsGuidePolicy.kt:129` | 上游带来 | 核心必需 | 双写 DataStore 与独立 SharedPreferences，跨进程读取 |
| 省流量时降低首页封面清晰度 | `low_quality_home_cover_in_data_saver` | false | `core/store/SettingsManager.kt:1699-1700` | 未找到运行时消费点：除设置页（`PlaybackSettingsScreen.kt:1820-1833`）、目录、引导策略写入（`feature/onboarding/OnboardingSettingsGuidePolicy.kt:130`）与单测外，全仓无读取 | 上游带来 | 冗余候选 | 命中③界面暴露但无效果：引导策略会写、设置页可开关，但未检索到图片加载链路读取该键 |

## 2. 播放行为与续播提示

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 进入视频自动播放 | `click_to_play` | true | `core/store/SettingsManager.kt:2147` | `feature/video/screen/VideoDetailScreenStateHolder.kt:633`；`feature/video/ui/section/VideoPlayerSection.kt:3899`；`feature/download/OfflineVideoPlayerScreen.kt:1197` | 上游带来 | 核心必需 | 进页是否自动起播 |
| 分 P 和合集续播 | `auto_play` | true | `core/store/SettingsManager.kt:1381` | `feature/video/ui/pager/PortraitVideoPager.kt:534` 决定播完是否续播 | 上游带来 | 核心必需 | 连播核心开关 |
| 播放列表续播 | `external_playlist_auto_continue` | true | `core/store/SettingsManager.kt:2397` | `feature/video/ui/pager/PortraitVideoPager.kt:537` | 上游带来 | 可选保留 | 与「分 P 和合集续播」相邻但作用对象不同（外部播放列表） |
| 合集播完后继续播放 UP 主投稿 | `space_collection_continue_to_uploads` | false | `core/store/SettingsManager.kt:2400` | `feature/video/viewmodel/VideoPlaybackViewModel.kt:3383/3621/5238` | 上游带来 | 可选保留 | 合集播完后的续播来源 |
| 视频播完后 | `playback_completion_behavior` | `CONTINUE_CURRENT_LOGIC` | `core/store/SettingsManager.kt:1382` | `feature/video/state/VideoPlayerState.kt:1315`；`feature/video/ui/overlay/VideoPlayerOverlay.kt:2852`；`feature/download/OfflineVideoPlayerScreen.kt:304` | 上游带来 | 核心必需 | 播完行为总开关 |
| 自动跳过片头片尾 | `exp_auto_skip_op_ed` | false | `core/store/SettingsManager.kt:6879` | `feature/bangumi/BangumiPlayerScreen.kt:212` | 上游带来 | 可选保留 | 番剧跳过片头片尾，有真实消费 |
| 继续播放提示 | `resume_playback_prompt_enabled` | true | `core/store/SettingsManager.kt:2148` | `feature/video/viewmodel/VideoPlaybackViewModel.kt:9684` | 上游带来 | 可选保留 | 提示类开关 |
| 上次观看分P跳转提示 | `show_continue_part_notice` | true | `core/store/SettingsManager.kt:1421` | `feature/video/viewmodel/VideoPlaybackViewModel.kt:4666/7414` | 上游带来 | 可选保留 | 提示类开关 |
| UP 主主页观看定位 | `space_played_video_locate_prompt_enabled` | true | `core/store/SettingsManager.kt:2149` | `feature/space/SpaceScreen.kt:535` | 上游带来 | 可选保留 | 提示类开关 |
| 显示视频详情页相关推荐 | `show_detail_related_videos` | true | `core/store/SettingsManager.kt:1376` | `feature/video/screen/DetailRelatedVisibility.kt:30` | 上游带来 | 可选保留 | 详情页区块可见性 |
| 完结纪念弹窗 | `completion_keepsake_prompt_enabled` | true | `core/store/SettingsManager.kt:1380` | `feature/bangumi/BangumiPlayerViewModel.kt:348`；`feature/video/viewmodel/VideoPlaybackViewModel.kt:2949` | 上游带来 | 可选保留 | 播完弹窗开关 |
| 片尾下一集提示 | `end_screen_next_prompt_mode` | `resolveEndScreenNextPromptMode`（无新值时按 legacy 双布尔默认 true/true → `BOTTOM_RIGHT_COUNTDOWN`） | `core/store/SettingsManager.kt:1378`；策略 `core/store/EndScreenNextPromptPolicy.kt` | `feature/video/ui/overlay/NextWatchOverlay.kt:74` 决定片尾提示形态 | 上游带来 | 核心必需 | 已由 legacy 双布尔迁移为单枚举，读取仅一处但直接决定片尾 UI |

## 3. 小窗 / 后台 / 离开播放页

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 离开播放页后的方式 | `mini_player_mode` | `MiniPlayerMode.OFF` | `core/store/SettingsManager.kt:7995` | `feature/video/player/MiniPlayerManager.kt:1481/1482` 决定小窗/画中画/停止 | 上游带来 | 核心必需 | 离开播放页的总行为 |
| 离开播放页后停止 | `stop_playback_on_exit` | false | `core/store/SettingsManager.kt:1784` | `feature/video/player/MiniPlayerManager.kt:1481/1482` 与小窗模式共同判定 | 上游带来 | 可选保留 | 与「离开播放页后的方式」语义相邻（一个选模式、一个强制停止），功能不重叠但易混淆 |
| 后台播放 | `background_playback_enabled` | true | `core/store/SettingsManager.kt:1785` | `feature/video/player/PlayerBackgroundPlaybackSession.kt:43/194`；`feature/video/ui/overlay/PiliPlayerMenuSession.kt:200` | 上游带来 | 核心必需 | 后台/锁屏续播 |
| 播放时暂停其他应用的声音 | `audio_focus_enabled` | true | `core/store/SettingsManager.kt:1787` | `feature/video/player/MiniPlayerManager.kt:1048` 请求音频焦点 | 上游带来 | 可选保留 | 音频焦点策略 |
| 小窗中隐藏弹幕 | `pip_no_danmaku` | false | `core/store/SettingsManager.kt:1426` | `feature/live/LivePlayerScreen.kt:544`（画中画/小窗分支不渲染弹幕） | 上游带来 | 可选保留 | 小窗弹幕可见性 |
| 连续播放后返回首页 | `return_home_from_video_chain` | false | `core/store/navigation/NavigationSettingsStore.kt:94`（getter `:96`、setter `:100`） | `navigation/AppNavigation.kt:1192` 决定视频链返回目标 | 上游带来 | 可选保留 | 键在 `NavigationSettingsStore` 而非 `SettingsManager`，设置页通过 settingId `playback.return_home_from_video_chain` 暴露 |
| 设备接力 | `nearby_handoff_enabled` | false | `feature/nearby/NearbySession.kt:838`（`PREF_ENABLED`）；读 `:143`、写 `:172` | `feature/nearby/NearbyHandoffHost.kt:228`；`MainActivity.kt:1954`；`feature/audio/screen/MusicPlayerContent.kt:460/2016` | 上游带来 | 可选保留 | 独立 SharedPreferences，非 DataStore；入口由 `LocalNearbyHandoff` 控制是否展示 |

## 4. 音频与听视频

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 底部播放条 | `audio_now_playing_bar_enabled` | true | `core/store/SettingsManager.kt:1789` | `navigation/AppNavigation.kt:2719`；`MainActivity.kt:2039`；`feature/video/screen/AudioModeMusicPlayer.kt:510` | 上游带来 | 核心必需 | 离开播放页后的底部入口 |
| 点击底部播放条进入听视频 | `audio_now_playing_bar_opens_audio_mode` | false | `core/store/SettingsManager.kt:1793-1794` | `navigation/AppNavigation.kt:2721` 决定点击跳转目标 | 上游带来 | 可选保留 | 有真实消费 |
| 底部播放条关闭按钮 | `audio_now_playing_bar_delete_button` | true | `core/store/SettingsManager.kt:1790` | `navigation/AppNavigation.kt:2724` | 上游带来 | 可选保留 | 有真实消费 |
| 底部播放条自动隐藏标题 | `audio_now_playing_bar_immersive_enabled` | true | `core/store/SettingsManager.kt:1791-1792` | `navigation/AppNavigationBottomChrome.kt:553` | 上游带来 | 可选保留 | 有真实消费 |
| 听视频离开时自动进入画中画 | `audio_mode_auto_pip_enabled` | false | `core/store/SettingsManager.kt:1788` | `MainActivity.kt:2937`（`getAudioModeAutoPipEnabledSync`） | 上游带来 | 可选保留 | 仅在 `shouldEnableAudioModeAutoPipToggle`（`SettingsManager.kt:8428`）允许时可在设置页操作 |
| 响度均衡 | `loudness_normalization_enabled` | false | `core/store/SettingsManager.kt:1510` | `feature/video/player/MiniPlayerManager.kt:1022/2936`（Sync 读取，决定是否挂 `LoudnessAwareRenderersFactory`） | 上游带来 | 可选保留 | 有真实消费 |
| 封面律动 | `audio_spectrum_enabled` | false | `core/store/SettingsManager.kt:1515` | `feature/audio/screen/MusicPlayerContent.kt:771/1977` | 上游带来 | 可选保留 | 有真实消费 |
| 重新打开后继续播放 | `startup_auto_play_enabled` | false | `core/store/SettingsManager.kt:1516` | `feature/video/screen/AudioModeMusicPlayer.kt:435` | 上游带来 | 可选保留 | 有真实消费 |
| 小米超级岛拖拽分享 | `super_island_media_share_enabled` | true | `core/store/SettingsManager.kt:1786` | `feature/audio/player/SystemMediaPreferences.kt:61`（镜像到音频进程）；`feature/video/player/MiniPlayerManager.kt:4270` | 上游带来 | 可选保留 | 有真实消费 |
| 听视频界面 | `music_player_ui_style` | `ALBUM` | `core/store/SettingsManager.kt:1796` | `feature/audio/screen/MusicPlayerContent.kt:685/689` | 上游带来 | 可选保留 | 有真实消费 |
| 听视频歌词界面 | `music_lyrics_ui_style` | `ARC` | `core/store/SettingsManager.kt:1795` | `feature/audio/screen/MusicPlayerContent.kt:693/698` | 上游带来 | 可选保留 | 有真实消费 |
| 听视频背景主题色 | `music_theme_color_mode` | `FOLLOW_COVER`（0） | `core/store/AudioLyricsSettingsStore.kt:88` | `feature/audio/screen/MusicPlayerContent.kt:645/649` | 上游带来 | 可选保留 | 有真实消费 |
| 自定义主题色（仅「自定义颜色」档生效） | `music_custom_theme_color_hex` | `#2F7DFF` | `core/store/AudioLyricsSettingsStore.kt:90`（常量 `:81`） | `feature/audio/screen/MusicPlayerContent.kt:2238/2298` | 上游带来 | 可选保留 | 写入时会把主题色模式一并置为 `CUSTOM` |
| 弧面倾斜强度 | `music_lyrics_arc_tilt_intensity` | `STANDARD`（1） | `core/store/AudioLyricsSettingsStore.kt:85` | `feature/audio/screen/MusicPlayerContent.kt:4652/4657` | 上游带来 | 可选保留 | 仅弧面歌词样式下有意义 |
| 弧面弯曲方向 | `music_lyrics_arc_curve_direction` | `LEFT`（0） | `core/store/AudioLyricsSettingsStore.kt:86` | `feature/audio/screen/MusicPlayerContent.kt:4662` | 上游带来 | 可选保留 | 同上 |
| 歌词翻译字号 | `music_lyrics_translation_font_scale` | `STANDARD`（1） | `core/store/AudioLyricsSettingsStore.kt:87` | `feature/audio/screen/MusicPlayerContent.kt:5063/5072` | 上游带来 | 可选保留 | 仅开启翻译时生效 |
| 显示歌词翻译（听视频歌词页） | `music_lyrics_show_translations` | true（`!videoAudioMode`） | `core/store/AudioLyricsSettingsStore.kt:91-93`（`translationKey` 动态键） | `feature/audio/screen/MusicPlayerContent.kt:2594/5081`（读+写） | 上游带来 | 可选保留 | 无设置页入口，仅听视频页内开关 |
| 听视频字幕显示翻译 | `audio_mode_subtitle_show_translations` | false（`videoAudioMode=true` 时） | `core/store/AudioLyricsSettingsStore.kt:91-93` | `feature/audio/screen/MusicPlayerContent.kt:2594/5081` | 上游带来 | 可选保留 | 同上，与上一项共用一套读写函数 |
| 单耳模式（立体声合单声道） | `pili_player_mono_audio_enabled` | false | `core/store/player/PiliPlayerMenuStore.kt:17` | `feature/video/ui/overlay/PiliPlayerMenuSession.kt:176/383`；`core/player/audio/PlayerAudioEffectController.kt:32` | 上游带来 | 可选保留 | 播放页菜单写入，音频控制器消费 |
| 切耳机防震耳保护 | `pili_bt_safe_gain_enabled` | true | `core/store/player/PiliPlayerMenuStore.kt:18` | `feature/video/ui/overlay/PiliPlayerMenuSession.kt:178/387`；`core/player/audio/BluetoothAudioExperiencePolicy.kt:135-146` | 上游带来 | 可选保留 | 有真实消费 |
| 断连回退与淡入续播 | `pili_bt_disconnect_rewind_enabled` | true | `core/store/player/PiliPlayerMenuStore.kt:19` | `feature/video/ui/overlay/PiliPlayerMenuSession.kt:180/391`；`core/player/audio/BluetoothAudioExperiencePolicy.kt:210` | 上游带来 | 可选保留 | 有真实消费 |
| 耳机优先高音质（外放省流） | `pili_bt_headphone_hires_policy` | false | `core/store/player/PiliPlayerMenuStore.kt:20` | `feature/video/ui/overlay/PiliPlayerMenuSession.kt:182/406` | 上游带来 | 可选保留 | 有真实消费 |
| 耳机上下曲按键 | `pili_bt_media_button_behavior` | 未核（枚举默认值在 `core/player/audio/BluetoothAudioExperiencePolicy.kt`） | `core/store/player/PiliPlayerMenuStore.kt:21` | `feature/video/ui/overlay/PiliPlayerMenuSession.kt:184/395` | 上游带来 | 可选保留 | 播放页菜单写入；默认值本次未核 |

## 5. 倍速与长按手势

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 记住上次倍速 | `remember_last_playback_speed` | false | `core/store/player/PlayerSettingsStore.kt:39` | `feature/video/ui/components/VideoSettingsPanel.kt:1350`（写）；`feature/video/ui/components/glass/VideoSettingsPanel.kt:1543`（写） | 上游带来 | 可选保留 | 面板内可读写；播放侧应用「上次倍速」（`last_playback_speed`，`PlayerSettingsStore.kt:40`）的读取点本次未单独定位 |
| 长按倍速滑动调节 | `long_press_speed_slide_mode`；legacy `long_press_speed_slide_adjust_enabled` | `PRESETS`（无新值且 legacy=true 时） | `core/store/SettingsManager.kt:8932-8933`（mode）、`:8930-8931`（legacy）；解析 `:9396-9403`、`:1045-1051` | `feature/video/ui/components/VideoSettingsPanel.kt:791/834` 读取并切换档位 | 上游带来 | 可选保留 | 新枚举 + 旧布尔双写（`setLongPressSpeedSlideMode` 同时写两个键） |
| 长按锁倍速 | `long_press_speed_lock_enabled` | false | `core/store/SettingsManager.kt:1450` | `feature/video/ui/components/VideoSettingsPanel.kt:1511`（写）；`feature/video/ui/components/glass/VideoSettingsPanel.kt:1704` 附近（写） | 上游带来 | 可选保留 | 面板可读写；播放侧手势消费点本次未单独定位 |
| 倍速锁定与解锁气泡 | `long_press_speed_lock_feedback_enabled` | true | `core/store/SettingsManager.kt:1452` | `feature/video/ui/components/VideoSettingsPanel.kt:1531`（写） | 上游带来 | 可选保留 | 面板可读写 |
| 双指上下调速 | `two_finger_vertical_speed_enabled` | false | `core/store/SettingsManager.kt:1460` | `feature/video/ui/components/VideoSettingsPanel.kt:1548`（写） | 上游带来 | 可选保留 | 面板可读写 |
| 隐藏长按倍速提示 | `long_press_speed_hint_hidden` | false | `core/store/SettingsManager.kt:1448` | `feature/video/ui/pager/PortraitVideoPager.kt:550/551`；`feature/video/ui/section/VideoPlayerSection.kt:1166/1168` | 上游带来 | 可选保留 | 有真实消费 |
| 手势灵敏度（设置页无锚点、无目录条目） | `gesture_sensitivity` | 1.0f | `core/store/SettingsManager.kt:1423` | `feature/bangumi/ui/player/BangumiPlayerComponents.kt:627/646`；`feature/download/OfflineVideoPlayerScreen.kt:1380` | 上游带来 | 可选保留 | 设置页 `PlaybackSettingsScreen.kt:3069-3072` 用 `AppSliderDialogPreference` 暴露，但既无 `SettingsItemAnchor` 也无目录条目 → 设置搜索不可达 |
| 双击快进或后退（设置页无锚点、无目录条目） | `double_tap_seek_enabled` | false | `core/store/SettingsManager.kt:1437` | `feature/video/ui/components/VideoSettingsPanel.kt:1398`（写）、`:427-466`（读） | 上游带来 | 可选保留 | 设置页 `PlaybackSettingsScreen.kt:3112` 写入，同样无锚点、无目录条目 → 搜索不可达；播放面板另有同一开关 |

## 6. 竖屏 / 全屏 / 手势

> 本节多数键经聚合 `getPlayerInteractionSettings`（`SettingsManager.kt:2104` 附近，映射函数 `:2020-2098`）读取，聚合消费点为 `feature/video/ui/section/VideoPlayerSection.kt`、`feature/video/ui/overlay/FullscreenPlayerOverlay.kt:390`、`feature/download/OfflineVideoPlayerScreen.kt:268`、`feature/bangumi/ui/player/BangumiPlayerComponents.kt:206`；下表「主要使用点」优先写已定位到字段级的位置。

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 浏览时缩小视频 | `portrait_player_collapse_mode`；legacy `swipe_hide_player` | `INTRO_ONLY`（`resolvePortraitPlayerCollapseModePreference`，`SettingsManager.kt:8987-8993`） | `core/store/SettingsManager.kt:8898`；legacy `:8897` | `feature/bangumi/BangumiPlayerScreen.kt:1191`；`feature/video/screen/VideoDetailScreenStateHolder.kt:4362` | 上游带来 | 核心必需 | 已由 legacy 布尔迁移为三档枚举 |
| 缩小后自动暂停 | `pause_on_player_collapse` | true | `core/store/SettingsManager.kt:8900` | `feature/bangumi/BangumiPlayerScreen.kt:1194`；`feature/video/screen/VideoDetailScreenStateHolder.kt:4527` | 上游带来 | 可选保留 | 有真实消费 |
| 竖屏上滑进入全屏 | `portrait_swipe_to_fullscreen` | true | `core/store/SettingsManager.kt:8901` | 经聚合 `PlayerInteractionSettings.portraitSwipeToFullscreenEnabled`（`SettingsManager.kt:1059`）供 `feature/video/ui/section/VideoPlayerSection.kt` 手势分支使用 | 上游带来 | 可选保留 | 字段级消费点本次未单独定位 |
| 点竖屏视频直接全屏 | `auto_portrait_fullscreen` | false | `core/store/SettingsManager.kt:6918` | `feature/video/SystemVideoCardTransition.kt:305`；`feature/video/screen/VideoDetailScreenStateHolder.kt:541` | 上游带来 | 可选保留 | 聚合字段名为 `directPortraitStoryEntry`（`SettingsManager.kt:2088` 附近） |
| 刷视频时只推荐竖屏（测试） | `portrait_only_vertical_recommendations` | false | `core/store/SettingsManager.kt:6920` | `feature/story/StoryScreen.kt:71`；`feature/video/screen/VideoDetailPortraitOverlayAdapter.kt:127` | 上游带来 | 可选保留 | 界面已标「测试」 |
| 打开应用直接刷视频 | `launch_to_portrait_feed_on_startup` | false | `core/store/SettingsManager.kt:6919` | `MainActivity.kt:1140`；`navigation/AppNavigation.kt:690/700` | 上游带来 | 可选保留 | 有真实消费 |
| 竖屏播放器下拉收起 | `portrait_swipe_down_minimize_enabled` | true | `core/store/SettingsManager.kt:8952-8953` | `feature/video/ui/section/VideoPlayerSection.kt:1208/1212/2767` | 上游带来 | 可选保留 | 有真实消费 |
| 中部滑动切换全屏 | `center_swipe_to_fullscreen` | true | `core/store/SettingsManager.kt:8902` | `feature/bangumi/ui/player/BangumiPlayerComponents.kt:590/591`；`feature/download/OfflineVideoPlayerScreen.kt:1360-1362`；`feature/video/ui/section/VideoPlayerSection.kt:1188/1189` | 上游带来 | 可选保留 | 有真实消费 |
| 滑动调亮度和音量 | `slide_volume_brightness_enabled` | true | `core/store/SettingsManager.kt:1424` | `feature/bangumi/ui/player/BangumiPlayerComponents.kt:591`；`feature/download/OfflineVideoPlayerScreen.kt:1360-1362/1399`；`feature/video/ui/section/VideoPlayerSection.kt:3006` | 上游带来 | 核心必需 | 手势基础能力 |
| 调节系统亮度 | `set_system_brightness` | false | `core/store/SettingsManager.kt:1425` | `feature/download/OfflineVideoPlayerScreen.kt:1399`；`feature/video/ui/section/VideoPlayerSection.kt:3006` | 上游带来 | 可选保留 | 依赖上一项开启 |
| 固定秒数滑动调进度 | `fullscreen_swipe_seek_enabled` | true | `core/store/SettingsManager.kt:8903` | `feature/download/OfflineVideoPlayerScreen.kt:1382`；`feature/video/ui/overlay/FullscreenPlayerOverlay.kt:1072`；`feature/video/ui/pager/PortraitPageGestureModifier.kt:286` | 上游带来 | 可选保留 | 有真实消费 |
| 滑动跳转秒数 | `swipe_seek_seconds` | 30（coerce 1..300） | `core/store/SettingsManager.kt:8904` | `feature/download/OfflineVideoPlayerScreen.kt:1383`；`feature/video/ui/overlay/FullscreenPlayerOverlay.kt:1073`；`feature/video/ui/pager/PortraitPageGestureModifier.kt:287` | 上游带来 | 可选保留 | 依赖上一项开启 |
| 快进秒数（双击右侧） | `seek_forward_seconds` | 10（coerce 1..60） | `core/store/SettingsManager.kt:1438` | `feature/video/ui/components/VideoSettingsPanel.kt:1424`（写）、`:427-466`（读） | 上游带来 | 可选保留 | 面板可读写 |
| 后退秒数（双击左侧） | `seek_backward_seconds` | 10（coerce 1..60） | `core/store/SettingsManager.kt:1445` | `feature/video/ui/components/VideoSettingsPanel.kt:1443`（写）、`:427-466`（读） | 上游带来 | 可选保留 | 面板可读写 |
| 快进高能空降建议 | `double_tap_jump_ahead_enabled` | true | `core/store/SettingsManager.kt:8936-8937` | 经聚合 `PlayerInteractionSettings.doubleTapJumpAheadEnabled` 供播放页双击手势使用 | 上游带来 | 可选保留 | 字段级消费点本次未单独定位 |
| 双指双击切换章节 | `two_finger_chapter_skip_enabled` | true | `core/store/SettingsManager.kt:8950-8951` | `feature/video/ui/section/VideoPlayerZoomGestureModifier.kt:141` | 上游带来 | 可选保留 | 有真实消费 |
| 双指缩放铺满吸附与倍率提示 | `pinch_zoom_snap_and_badge_enabled` | true | `core/store/SettingsManager.kt:8948-8949` | `feature/video/ui/section/VideoPlayerZoomGestureModifier.kt:308` | 上游带来 | 可选保留 | 有真实消费 |
| 全屏上滑推荐抽屉 | `fullscreen_swipe_up_more_enabled` | true | `core/store/SettingsManager.kt:8944-8945` | `feature/download/OfflineVideoPlayerScreen.kt:1595/1598`；`feature/video/ui/section/VideoPlayerSection.kt:611` | 上游带来 | 可选保留 | 有真实消费 |
| 全屏手势反向 | `fullscreen_gesture_reverse` | false | `core/store/SettingsManager.kt:8905` | `feature/live/LivePlayerScreen.kt:380`；聚合字段供全屏手势判定 | 上游带来 | 可选保留 | 有真实消费 |
| 自动横竖屏切换 | `auto_rotate_enabled` | false | `core/store/SettingsManager.kt:7085` | `feature/bangumi/BangumiPlayerScreen.kt:295`；`feature/download/OfflineVideoPlayerScreen.kt:334`；`feature/live/LivePlayerScreen.kt:346`；`feature/video/screen/VideoDetailScreenStateHolder.kt:2160` | 上游带来 | 核心必需 | 四个播放入口统一消费 |
| 横屏保持 | `landscape_hold_enabled` | false | `core/store/SettingsManager.kt:7099` | `feature/bangumi/BangumiPlayerScreen.kt:304`；`feature/download/OfflineVideoPlayerScreen.kt:339`；`feature/live/LivePlayerScreen.kt:351`；`feature/video/screen/VideoDetailScreenStateHolder.kt:2172` | 上游带来 | 可选保留 | 有真实消费 |
| 横屏适配 | `horizontal_adaptation_enabled` | `isLargeScreenOrFoldableConfiguration(context)` | `core/store/SettingsManager.kt:8979`；默认判定 `:9084-9086` | `feature/bangumi/BangumiPlayerScreen.kt:220`；`feature/video/screen/VideoDetailEntryHost.kt:81` | 上游带来 | 核心必需 | 大屏分栏布局总开关 |
| 横屏返回先看评论 | `landscape_back_shows_comments` | false | `core/store/SettingsManager.kt:8980` | `feature/video/screen/VideoDetailScreenStateHolder.kt:1466` | 上游带来 | 可选保留 | 有真实消费 |
| 浏览评论时收起排序栏 | `video_detail_chrome_scroll_hide_enabled` | false | `core/store/SettingsManager.kt:1804` | `feature/bangumi/ui/player/BangumiCommentPanel.kt:121`；`feature/video/screen/VideoContentSection.kt:942`；`feature/video/ui/section/TabletVideoLayout.kt:1427` | 上游带来 | 可选保留 | 有真实消费 |
| 自动进入全屏 | `auto_enter_fullscreen` | false | `core/store/SettingsManager.kt:8915` | `feature/live/LivePlayerScreen.kt:374`；聚合字段 `autoEnterFullscreenEnabled` | 上游带来 | 可选保留 | 有真实消费 |
| 自动退出全屏 | `auto_exit_fullscreen_mode`；legacy `auto_exit_fullscreen` | `ALL_PARTS`（无新值时按 legacy 默认 true 映射，`SettingsManager.kt:1028-1034`） | `core/store/SettingsManager.kt:8917`；legacy `:8916` | `feature/video/ui/section/VideoPlayerSectionPolicy.kt:986-995` 判定退出时机；`feature/video/ui/section/VideoPlayerSection.kt:6101-6190` | 上游带来 | 核心必需 | 三档粒度直接影响连播体验 |
| 默认全屏方向 | `fullscreen_mode` | `AUTO` | `core/store/SettingsManager.kt:8981` | `feature/download/OfflineVideoPlayerScreen.kt:302`；`feature/video/screen/VideoDetailScreenStateHolder.kt:1520`；`feature/video/ui/overlay/FullscreenPlayerOverlay.kt:276` | 上游带来 | 核心必需 | 有真实消费 |
| 固定全屏比例 | `fullscreen_aspect_ratio` | `FIT` | `core/store/SettingsManager.kt:8982` | `feature/download/OfflineVideoPlayerScreen.kt:302`；`feature/video/screen/VideoDetailScreenStateHolder.kt:1520`；`feature/video/ui/overlay/FullscreenPlayerOverlay.kt:276` | 上游带来 | 可选保留 | 聚合字段名为 `fixedFullscreenAspectRatio` |
| 状态栏背景模糊 | `hide_video_page_status_bar` | false | `core/store/SettingsManager.kt:8906` | `feature/bangumi/BangumiPlayerScreen.kt:281`；`feature/bangumi/ui/player/BangumiPlayerComponents.kt:329`；`feature/video/screen/VideoDetailScreenStateHolder.kt:1459` | 上游带来 | 可选保留 | 有真实消费 |
| 竖屏上下环境光 | `portrait_letterbox_ambient_haze` | true | `core/store/SettingsManager.kt:8907-8908` | `feature/video/ui/pager/PortraitVideoPager.kt:554`（`getPortraitLetterboxAmbientHazeSync`） | 上游带来 | 可选保留 | 有真实消费 |
| 动态环境光 | `video_ambient_enabled` | false | `core/store/SettingsManager.kt:9097`；聚合 `:9101-9108` | `feature/video/ambient/AmbientPlayerBinding.kt:42` | 上游带来 | 可选保留 | 有真实消费 |
| 环境光强度 | `video_ambient_strength` | 1（coerce 0..2） | `core/store/SettingsManager.kt:9098` | `feature/video/ambient/AmbientPlayerBinding.kt:42`（经 `getVideoAmbientSettings`） | 上游带来 | 可选保留 | 依赖「动态环境光」开启 |
| 环境光省电模式 | `video_ambient_saving` | false | `core/store/SettingsManager.kt:9099` | `feature/video/ambient/AmbientPlayerBinding.kt:42`（经 `getVideoAmbientSettings`） | 上游带来 | 可选保留 | 依赖「动态环境光」开启 |

## 7. 大屏 / 平板播放布局

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 平板评论区宽度 | `tablet_comment_panel_width_preset` | `STANDARD` | `core/store/SettingsManager.kt:8909-8910` | `feature/video/screen/VideoDetailEntryHost.kt:90` | 上游带来 | 可选保留 | 依赖「横屏适配」开启 |
| 大屏右侧默认显示 | `tablet_secondary_default_tab` | `RELATED` | `core/store/SettingsManager.kt:8911-8912` | `feature/video/screen/LargeScreenVideoLayout.kt:161`；`feature/video/screen/TabletCinemaLayout.kt:239`；`feature/video/ui/section/TabletVideoLayout.kt:365` | 上游带来 | 可选保留 | 三套大屏布局统一消费 |
| 大屏右栏弹幕按钮 | `tablet_secondary_danmaku_actions_enabled` | true | `core/store/SettingsManager.kt:8913-8914` | `feature/video/ui/section/TabletVideoLayout.kt:368` | 上游带来 | 可选保留 | 有真实消费 |

## 8. 播放器控件可见性

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 显示投屏按钮 | `show_player_cast_button` | true | `core/store/SettingsManager.kt:1429` | 经聚合 `getPlayerControlVisibilitySettings`（`SettingsManager.kt:2106-2115`）→ `feature/video/ui/section/VideoInfoSection.kt:1260`；字段级使用 `feature/video/ui/overlay/TopControlBar.kt:111/164/386` | 上游带来 | 可选保留 | 同时控制半屏/横屏全屏/竖屏全屏入口 |
| 显示关注按钮 | `show_video_follow_button` | true | `core/store/SettingsManager.kt:1430` | 经同一聚合 → `feature/video/ui/section/VideoInfoSection.kt:1260`；另有 androidTest 回归 `FollowButtonVisibilityUiRegressionTest` 覆盖 | 上游带来 | 可选保留 | 字段级消费点本次未单独定位 |
| 精简播放按钮 | `compact_player_chrome` | false | `core/store/SettingsManager.kt:1432`；默认见 `:2106-2115` | `feature/video/ui/overlay/VideoPlayerOverlay.kt:1728`；`feature/video/ui/overlay/glass/BottomControlBar.kt:504` | 上游带来 | 可选保留 | 有真实消费 |
| 中央播放/暂停按钮 | `hide_glass_center_playback`（语义取反：true = 隐藏中央按钮） | true | `core/store/player/PlayerSettingsStore.kt:45` | `feature/video/ui/overlay/CenterPlaybackControl.kt:35-38`；`feature/video/ui/overlay/VideoPlayerOverlay.kt:851`；`feature/video/ui/overlay/glass/BottomControlBar.kt:534/538`（读+写） | 上游带来 | 可选保留 | 播放页底栏可直接改写，绕过设置页 |
| 全屏显示锁定按钮 | `show_fullscreen_lock_button` | true | `core/store/SettingsManager.kt:8918`；聚合 `:7538` | `feature/video/ui/overlay/VideoPlayerOverlay.kt:1126/1981/2535`；`feature/video/ui/overlay/glass/VideoPlayerOverlay.kt:981/1752`；`feature/download/OfflineVideoPlayerScreen.kt:2093` | 上游带来 | 可选保留 | 有真实消费 |
| 全屏显示截图按钮 | `show_fullscreen_screenshot_button` | true | `core/store/SettingsManager.kt:8919`；聚合 `:7539` | `feature/video/ui/overlay/VideoPlayerOverlay.kt:1127/2000/2536`；`feature/video/ui/overlay/glass/VideoPlayerOverlay.kt:982/1770` | 上游带来 | 可选保留 | 有真实消费 |
| 全屏显示电量 | `show_fullscreen_battery_level` | true | `core/store/SettingsManager.kt:8927`；聚合 `:7540` | `feature/video/ui/overlay/VideoPlayerOverlay.kt:1128/1693`；`feature/video/ui/overlay/glass/VideoPlayerOverlay.kt:983/1477` | 上游带来 | 可选保留 | 有真实消费 |
| 全屏显示时间 | `show_fullscreen_time` | true | `core/store/SettingsManager.kt:8928`；聚合 `:7541` | `feature/video/ui/overlay/VideoPlayerOverlay.kt:1129/1694`；`feature/video/ui/overlay/glass/VideoPlayerOverlay.kt:984/1478` | 上游带来 | 可选保留 | 有真实消费 |
| 全屏显示互动按钮 | `show_fullscreen_action_items` | true | `core/store/SettingsManager.kt:8929`；聚合 `:7542` | `feature/video/ui/overlay/VideoPlayerOverlay.kt:1130/1695`；`feature/video/ui/overlay/TopControlBarLayoutPolicy.kt:27/34`；`feature/video/ui/overlay/TopControlBar.kt:164` | 上游带来 | 可选保留 | 有真实消费 |
| 视频页观看人数 | `show_online_count` | false | `core/store/SettingsManager.kt:8955` | `feature/video/viewmodel/VideoPlaybackViewModel.kt:7254` | 上游带来 | 可选保留 | 有真实消费 |
| 全屏互动数量 · 点赞数 | `show_fullscreen_like_count` | true | `core/store/FullscreenActionCountSettings.kt:10`（读取 `:22-24`） | `feature/video/ui/components/VideoSettingsPanel.kt:421/424`；`feature/video/ui/overlay/PlayerActionCountBadge.kt:38` | 上游带来 | 可选保留 | 5 个子开关共用一套读写 |
| 全屏互动数量 · 投币数 | `show_fullscreen_coin_count` | true | `core/store/FullscreenActionCountSettings.kt:11` | 同上 | 上游带来 | 可选保留 | 同上 |
| 全屏互动数量 · 收藏数 | `show_fullscreen_favorite_count` | true | `core/store/FullscreenActionCountSettings.kt:12` | 同上 | 上游带来 | 可选保留 | 同上 |
| 全屏互动数量 · 分享数 | `show_fullscreen_share_count` | true | `core/store/FullscreenActionCountSettings.kt:13` | 同上 | 上游带来 | 可选保留 | 同上 |
| 全屏互动数量 · 评论数 | `show_fullscreen_comment_count` | true | `core/store/FullscreenActionCountSettings.kt:14` | 同上 | 上游带来 | 可选保留 | 同上 |
| 横屏顶部按钮 · 返回首页 | `show_fs_top_home` | true | `core/store/FullscreenTopBarSettings.kt:20`（读取 `:44-48`） | `feature/video/ui/components/VideoSettingsPanel.kt:424/876`（读+写）；`feature/video/ui/components/glass/VideoSettingsPanel.kt:441/687/703`；`feature/video/ui/overlay/PlayerActionCountBadge.kt:46-47` | 上游带来 | 可选保留 | 18 项共用 `getVisibleItems` / `setVisible`；`defaultVisibleItems` = 全部 |
| 横屏顶部按钮 · 电量与时间 | `show_fs_top_status` | true | `core/store/FullscreenTopBarSettings.kt:21` | 同上 | 上游带来 | 可选保留 | 同上 |
| 横屏顶部按钮 · 听音频 | `show_fs_top_audio` | true | `core/store/FullscreenTopBarSettings.kt:22` | 同上 | 上游带来 | 可选保留 | 同上 |
| 横屏顶部按钮 · 投屏 | `show_fs_top_cast` | true | `core/store/FullscreenTopBarSettings.kt:23` | 同上 | 上游带来 | 可选保留 | 与设置页「显示投屏按钮」(`show_player_cast_button`) 语义相邻、作用范围不同（顶栏入口 vs 全局入口），属④重叠疑点但两者都有效 |
| 横屏顶部按钮 · 设备接力 | `show_fs_top_nearby_handoff` | true | `core/store/FullscreenTopBarSettings.kt:24` | 同上 | 上游带来 | 可选保留 | 同上 |
| 横屏顶部按钮 · 空降助手 | `show_fs_top_sponsor` | true | `core/store/FullscreenTopBarSettings.kt:25` | 同上 | 上游带来 | 可选保留 | 同上 |
| 横屏顶部按钮 · 发弹幕 | `show_fs_top_send_danmaku` | true | `core/store/FullscreenTopBarSettings.kt:26` | 同上 | 上游带来 | 可选保留 | 同上 |
| 横屏顶部按钮 · 弹幕开关 | `show_fs_top_danmaku_toggle` | true | `core/store/FullscreenTopBarSettings.kt:27` | 同上 | 上游带来 | 可选保留 | 同上 |
| 横屏顶部按钮 · 弹幕设置 | `show_fs_top_danmaku_settings` | true | `core/store/FullscreenTopBarSettings.kt:28` | 同上 | 上游带来 | 可选保留 | 同上 |
| 横屏顶部按钮 · 画中画 | `show_fs_top_pip` | true | `core/store/FullscreenTopBarSettings.kt:29` | 同上 | 上游带来 | 可选保留 | 同上 |
| 横屏顶部按钮 · 评论 | `show_fs_top_comment` | true | `core/store/FullscreenTopBarSettings.kt:30` | 同上 | 上游带来 | 可选保留 | 同上 |
| 横屏顶部按钮 · 相关推荐 | `show_fs_top_related` | true | `core/store/FullscreenTopBarSettings.kt:31` | 同上 | 上游带来 | 可选保留 | 与设置页「显示视频详情页相关推荐」(`show_detail_related_videos`) 语义相邻，作用范围不同（顶栏入口 vs 详情页区块），属④重叠疑点但两者都有效 |
| 横屏顶部按钮 · AI 总结 | `show_fs_top_ai_summary` | true | `core/store/FullscreenTopBarSettings.kt:32` | 同上 | 上游带来 | 可选保留 | 同上 |
| 横屏顶部按钮 · 点赞 | `show_fs_top_like` | true | `core/store/FullscreenTopBarSettings.kt:33` | 同上 | 上游带来 | 可选保留 | 同上 |
| 横屏顶部按钮 · 点踩 | `show_fs_top_dislike` | true | `core/store/FullscreenTopBarSettings.kt:34` | 同上 | 上游带来 | 可选保留 | 同上 |
| 横屏顶部按钮 · 投币 | `show_fs_top_coin` | true | `core/store/FullscreenTopBarSettings.kt:35` | 同上 | 上游带来 | 可选保留 | 同上 |
| 横屏顶部按钮 · 收藏 | `show_fs_top_favorite` | true | `core/store/FullscreenTopBarSettings.kt:36` | 同上 | 上游带来 | 可选保留 | 同上 |
| 横屏顶部按钮 · 分享 | `show_fs_top_share` | true | `core/store/FullscreenTopBarSettings.kt:37` | 同上 | 上游带来 | 可选保留 | 同上 |

## 9. 截图

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 应用内截图 | `app_gesture_screenshot_enabled` | false | `core/store/SettingsManager.kt:8920-8921`；getter `:9312-9313` | `feature/screenshot/AppScreenshotGestureDetector.kt:15/38`（`enabled` 入参）；`MainActivity.kt:178/183` 装配检测器 | 上游带来 | 可选保留 | 有真实消费 |
| 截图触发方式 | `app_screenshot_gesture_mode` | `TOP_RIGHT_TWO_FINGER_LONG_PRESS` | `core/store/SettingsManager.kt:8922`；getter `:9321-9326` | `feature/screenshot/AppScreenshotGestureDetector.kt:38/43/65/90` 按模式分支；聚合字段 `SettingsManager.kt:645-646`、映射 `:2682` | 上游带来 | 可选保留 | 依赖「应用内截图」开启 |
| 截图范围 | `app_screenshot_capture_mode` | `FULL_WINDOW` | `core/store/SettingsManager.kt:8923`；getter `:9335-9340` | `MainActivity.kt:1787`（`== SELECT_REGION` 分支）；聚合字段 `SettingsManager.kt:647-648`、映射 `:2682` | 上游带来 | 可选保留 | 依赖「应用内截图」开启 |
| 应用内截图附带品牌标识 | `app_screenshot_watermark_enabled` | false | `core/store/SettingsManager.kt:8924` | `MainActivity.kt:1466-1470/1674/1677`（截图保存与水印拼接分支） | 上游带来 | 可选保留 | 依赖「应用内截图」开启 |
| 截屏水印分享浮层 | `global_screenshot_share_overlay_enabled` | true | `core/store/SettingsManager.kt:8925-8926` | `MainActivity.kt:1775-1787`（系统截屏浮层链路） | 上游带来 | 可选保留 | 有真实消费 |

## 10. 进度条与章节

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 章节显示方式 | `chapter_display_mode` | `WITH_CONTROLS` | `core/store/SettingsManager.kt:8973` | `feature/video/ui/overlay/VideoPlayerOverlay.kt:1136`；`feature/video/ui/overlay/glass/VideoPlayerOverlay.kt:991` | 上游带来 | 可选保留 | 有真实消费 |
| 底部进度条展示 | `bottom_progress_behavior` | `ALWAYS_HIDE` | `core/store/SettingsManager.kt:8974` | `feature/video/ui/overlay/VideoPlayerOverlay.kt:134/429/433` | 上游带来 | 可选保留 | 有真实消费；与无界面的 `player_progress_placement` 语义重叠（见第 15 节） |
| 进度条显示弹幕热度 | `progress_peak_danmaku_enabled` | false | `core/store/SettingsManager.kt:8975-8976` | `feature/video/ui/components/VideoSettingsPanel.kt:1578`（写）、`:427-466`（读）；进度条渲染侧字段级消费点本次未单独定位 | 上游带来 | 可选保留 | 面板可读写 |
| 进度条上滑精准时间轴 | `progress_fine_scrubbing_enabled` | true | `core/store/SettingsManager.kt:8938-8939` | `feature/download/OfflineVideoPlayerScreen.kt:2159`；`feature/video/ui/overlay/FullscreenPlayerOverlay.kt:1500`；`feature/video/ui/overlay/VideoPlayerOverlay.kt:1874` | 上游带来 | 可选保留 | 有真实消费 |
| 进度条磁吸与回原点取消 | `progress_snap_and_origin_cancel_enabled` | true | `core/store/SettingsManager.kt:8940-8941` | `feature/download/OfflineVideoPlayerScreen.kt:2160`；`feature/video/ui/overlay/FullscreenPlayerOverlay.kt:1501`；`feature/video/ui/overlay/VideoPlayerOverlay.kt:1875` | 上游带来 | 可选保留 | 有真实消费 |
| 进度条相对位移拖动 | `progress_relative_drag_enabled` | false | `core/store/SettingsManager.kt:8942-8943` | `feature/video/ui/overlay/glass/PortraitPagerControls.kt:59` | 上游带来 | 可选保留 | 有真实消费 |

## 11. 字幕

> 设置页入口为 `playback.subtitle_appearance`，标题「字幕样式」（`SUBTITLE_APPEARANCE_TITLE`，`feature/video/ui/components/PlayerSubtitleSettingsPanel.kt:41`）；12 项样式参数存 `SubtitleToolsStore`，面板为 `feature/video/ui/components/PlayerSubtitleSettingsPanel.kt`。

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 自动启用字幕 | `subtitle_auto_preference` | `SubtitleAutoPreference.OFF` | `core/store/SettingsManager.kt:8972` | `feature/bangumi/ui/player/BangumiPlayerFeatures.kt:72/74`；`feature/video/subtitle/PiliSubtitleTools.kt:92/131/189` | 上游带来 | 可选保留 | 有真实消费 |
| 字幕样式 · 字体大小 | `subtitle_tools_inline_scale` | 1f（coerce 0.5..2.5） | `feature/video/subtitle/SubtitleToolsStore.kt:14` | `feature/video/ui/components/PlayerSubtitleSettingsPanel.kt:135`；`feature/video/subtitle/PiliSubtitleTools.kt:486/531` | 上游带来 | 可选保留 | 面板可读写，渲染侧消费 |
| 字幕样式 · 全屏字体大小 | `subtitle_tools_fullscreen_scale` | 1.5f（coerce 0.5..2.5） | `feature/video/subtitle/SubtitleToolsStore.kt:15` | `feature/video/ui/components/PlayerSubtitleSettingsPanel.kt:138` | 上游带来 | 可选保留 | 同上 |
| 字幕样式 · 字体粗细 | `subtitle_tools_weight` | 6（coerce 1..9） | `feature/video/subtitle/SubtitleToolsStore.kt:16` | `feature/video/ui/components/PlayerSubtitleSettingsPanel.kt:141` | 上游带来 | 可选保留 | 同上 |
| 字幕样式 · 描边粗细 | `subtitle_tools_stroke` | 2f（coerce 0..5） | `feature/video/subtitle/SubtitleToolsStore.kt:17` | `feature/video/ui/components/PlayerSubtitleSettingsPanel.kt:144` | 上游带来 | 可选保留 | 同上 |
| 字幕样式 · 左右边距 | `subtitle_tools_horizontal_padding` | 24（coerce 0..100） | `feature/video/subtitle/SubtitleToolsStore.kt:18` | `feature/video/ui/components/PlayerSubtitleSettingsPanel.kt:170` | 上游带来 | 可选保留 | 同上 |
| 字幕样式 · 下边距 | `subtitle_tools_bottom_padding` | 24（coerce 0..200） | `feature/video/subtitle/SubtitleToolsStore.kt:19` | `feature/video/ui/components/PlayerSubtitleSettingsPanel.kt:173` | 上游带来 | 可选保留 | 同上 |
| 字幕样式 · 背景不透明度 | `subtitle_tools_background_opacity` | 0.67f（coerce 0..1） | `feature/video/subtitle/SubtitleToolsStore.kt:20` | `feature/video/ui/components/PlayerSubtitleSettingsPanel.kt:183` | 上游带来 | 可选保留 | 同上 |
| 字幕样式 · 文字颜色 | `subtitle_tools_text_color` | `Color.WHITE` | `feature/video/subtitle/SubtitleToolsStore.kt:22` | `feature/video/ui/components/PlayerSubtitleSettingsPanel.kt:216/247/313` | 上游带来 | 可选保留 | 同上 |
| 字幕样式 · 描边颜色 | `subtitle_tools_stroke_color` | `Color.BLACK` | `feature/video/subtitle/SubtitleToolsStore.kt:23` | `feature/video/ui/components/PlayerSubtitleSettingsPanel.kt:216/247/313` | 上游带来 | 可选保留 | 同上 |
| 字幕样式 · 字体文件 | `subtitle_tools_font_file` | 空字符串 | `feature/video/subtitle/SubtitleToolsStore.kt:24` | `feature/video/ui/components/PlayerSubtitleSettingsPanel.kt:117`（字体导入） | 上游带来 | 可选保留 | 导入字体后才有值 |
| 字幕样式 · 字体名称 | `subtitle_tools_font_name` | 空字符串 | `feature/video/subtitle/SubtitleToolsStore.kt:25` | `feature/video/ui/components/PlayerSubtitleSettingsPanel.kt:117` | 上游带来 | 可选保留 | 与字体文件成对 |
| 字幕样式 · 字幕位置 | `subtitle_tools_placement` | `SubtitlePlacement.fromStored(null)` | `feature/video/subtitle/SubtitleToolsStore.kt:26` | `feature/video/ui/components/PlayerSubtitleSettingsPanel.kt:166` | 上游带来 | 可选保留 | 位置选项 |
| 字幕垂直偏移（横屏） | `subtitle_vertical_offset_fraction` | 0.0f | `core/store/SettingsManager.kt:1466` | `feature/bangumi/ui/player/BangumiPlayerFeatures.kt:148/176/200`；`feature/video/subtitle/PiliSubtitleTools.kt:92/131/189` | 上游带来 | 可选保留 | 有真实消费 |
| 竖屏字幕垂直偏移 | `subtitle_portrait_vertical_offset_fraction` | 0.0f | `core/store/SettingsManager.kt:1468` | `feature/video/ui/overlay/PortraitSubtitleOverlay.kt:263`；`feature/video/screen/VideoDetailScreenStateHolder.kt:2705` | 上游带来 | 可选保留 | 与横屏偏移独立 |
| 字幕位置锁定 | `subtitle_position_locked` | true | `core/store/SettingsManager.kt:1470` | `feature/bangumi/ui/player/BangumiPlayerFeatures.kt:72/74`；`feature/video/subtitle/PiliSubtitleTools.kt:486/487` | 上游带来 | 可选保留 | 防手势误移字幕 |

## 12. 弹幕

> 作用域键规则（`SettingsManager.kt:5601-5610`）：`buildScopedDanmakuKeyName(scope, suffix)` 生成 `"danmaku_" + prefix + "_" + suffix`，`prefix` 取 `DanmakuSettingsScope.PORTRAIT.keyPrefix="portrait"` / `LANDSCAPE.keyPrefix="landscape"`（枚举定义 `SettingsManager.kt:891-905`）。**`enabled` / `line_height` / `area` 三个 suffix 强制使用 landscape**（跨横竖屏共享），其余按作用域拆成两套。无作用域 `danmaku_*` 键作为 legacy 回退；另有 legacy `danmaku_portrait_enabled` / `danmaku_portrait_line_height` / `danmaku_portrait_area`（`SettingsManager.kt:5679-5684`）。默认值常量见 `feature/video/danmaku/DanmakuSettingsPolicy.kt:5-15`，其余默认值在 `mapDanmakuSettingsFromPreferences`（`SettingsManager.kt:5780+`）。
> 直播弹幕样式（普通字号 / 全屏字号 / 不透明度 / 滚动速度 / 按类型屏蔽 / 显示区域 / 高级设置）复用本节同一套 scoped 键，写入点在 `feature/live/LivePlayerScreen.kt:2028-2090`。

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 弹幕显示（弹幕开关） | `danmaku_landscape_enabled`（强制共享）；legacy `danmaku_enabled`、`danmaku_portrait_enabled` | true | scoped `core/store/SettingsManager.kt:5655`；legacy `:5612`、`:5679-5680` | `feature/video/ui/overlay/FullscreenPlayerOverlay.kt:1720-1831`；`feature/video/ui/pager/PortraitVideoPager.kt:4318-4339`；`feature/bangumi/ui/player/BangumiPlayerOverlayHost.kt:354-372` | 上游带来 | 核心必需 | 横竖屏共用一个开关 |
| 弹幕不透明度 | `danmaku_landscape_opacity` / `danmaku_portrait_opacity`；legacy `danmaku_opacity` | 0.8f | scoped `SettingsManager.kt:5657`；legacy `:5613` | `feature/video/ui/overlay/FullscreenPlayerOverlay.kt:1720-1831`；`feature/live/LivePlayerScreen.kt:2040`（`setDanmakuOpacity`） | 上游带来 | 核心必需 | 两套作用域键 |
| 弹幕字号 | `danmaku_landscape_font_scale` / `danmaku_portrait_font_scale`；legacy `danmaku_font_scale` | 1.0f | scoped `SettingsManager.kt:5659`；legacy `:5614` | `feature/video/ui/components/DanmakuSettingsPanel.kt:625`；`feature/live/LivePlayerScreen.kt:2036-2037`（普通/全屏字号分别写 portrait/landscape） | 上游带来 | 核心必需 | 两套作用域键 |
| 弹幕速度 | `danmaku_landscape_speed` / `danmaku_portrait_speed`；legacy `danmaku_speed` | 1.0f | scoped `SettingsManager.kt:5661`；legacy `:5615` | `feature/video/ui/components/DanmakuSettingsPanel.kt:700`；`feature/live/LivePlayerScreen.kt:2041` | 上游带来 | 核心必需 | 两套作用域键，本项目新增拆分 |
| 弹幕显示区域 | `danmaku_landscape_area`（强制共享）；legacy `danmaku_area`、`danmaku_portrait_area` | 0.5f | scoped `SettingsManager.kt:5663`；legacy `:5616`、`:5683-5684` | `feature/video/ui/overlay/FullscreenPlayerOverlay.kt:1720-1831`；`feature/live/LivePlayerScreen.kt:2019`（`setDanmakuArea`） | 上游带来 | 核心必需 | 横竖屏共用 |
| 竖屏弹幕显示区域模式 | `danmaku_portrait_display_area_mode`（仅竖屏） | `SCREEN_TOP` | scoped `SettingsManager.kt:5665-5666` | `feature/video/ui/components/DanmakuSettingsPanel.kt:1696` | 上游带来 | 可选保留 | 竖屏专用档位 |
| 弹幕字体粗细 | `danmaku_landscape_font_weight` / `danmaku_portrait_font_weight`；legacy `danmaku_font_weight` | 5 | scoped `SettingsManager.kt:5669`；legacy `:5617` | `feature/video/ui/components/DanmakuSettingsPanel.kt:746`；`feature/live/LivePlayerScreen.kt:2042` | 上游带来 | 可选保留 | 两套作用域键，本项目新增拆分 |
| 弹幕描边粗细 | `danmaku_landscape_stroke_width` / `danmaku_portrait_stroke_width`；legacy `danmaku_stroke_width` | 1.0f | scoped `SettingsManager.kt:5671`；legacy `:5618` | `feature/video/ui/components/DanmakuSettingsPanel.kt:762`；`feature/live/LivePlayerScreen.kt:2043` | 上游带来 | 可选保留 | 两套作用域键 |
| 弹幕文字颜色 | `danmaku_landscape_text_color` / `danmaku_portrait_text_color`；legacy `danmaku_text_color` | 0 | scoped `SettingsManager.kt:5673`；legacy `:5619` | `feature/video/ui/components/DanmakuSettingsPanel.kt:1928`；`feature/live/LivePlayerScreen.kt:2058` | 上游带来 | 可选保留 | 两套作用域键，本项目新增拆分 |
| 弹幕行高 | `danmaku_landscape_line_height`（强制共享）；legacy `danmaku_line_height`、`danmaku_portrait_line_height` | 1.2f | scoped `SettingsManager.kt:5675`；legacy `:5620`、`:5681-5682` | `feature/video/ui/components/DanmakuSettingsPanel.kt:671/783`；`feature/live/LivePlayerScreen.kt:2044` | 上游带来 | 可选保留 | 横竖屏共用 |
| 滚动弹幕时长 | `danmaku_landscape_scroll_duration_seconds` / `danmaku_portrait_scroll_duration_seconds`；legacy `danmaku_scroll_duration_seconds` | 8.0f | scoped `SettingsManager.kt:5677`；legacy `:5621-5622` | `feature/video/ui/components/DanmakuSettingsPanel.kt:641/797` | 上游带来 | 可选保留 | 两套作用域键，本项目新增拆分 |
| 静态弹幕时长 | `danmaku_landscape_static_duration_seconds` / `danmaku_portrait_static_duration_seconds`；legacy `danmaku_static_duration_seconds` | 4.0f | scoped `SettingsManager.kt:5733`；legacy `:5623-5624` | `feature/video/ui/components/DanmakuSettingsPanel.kt:656/812` | 上游带来 | 可选保留 | 两套作用域键，本项目新增拆分 |
| 固定滚动速度 | `danmaku_landscape_scroll_fixed_velocity` / `danmaku_portrait_scroll_fixed_velocity`；legacy `danmaku_scroll_fixed_velocity` | 未核（映射函数默认值） | scoped `SettingsManager.kt:5735`；legacy `:5625-5626` | `feature/video/ui/components/DanmakuSettingsPanel.kt:828`；`feature/live/LivePlayerScreen.kt:2067` | 上游带来 | 可选保留 | 两套作用域键，本项目新增拆分 |
| 固定弹幕转滚动 | `danmaku_landscape_static_to_scroll` / `danmaku_portrait_static_to_scroll`；legacy `danmaku_static_to_scroll` | 未核（映射函数默认值） | scoped `SettingsManager.kt:5737`；legacy `:5627-5628` | `feature/video/ui/components/DanmakuSettingsPanel.kt:835`；`feature/live/LivePlayerScreen.kt:2063` | 上游带来 | 可选保留 | 两套作用域键，本项目新增拆分 |
| 海量弹幕模式 | `danmaku_landscape_massive_mode` / `danmaku_portrait_massive_mode`；legacy `danmaku_massive_mode` | 未核（映射函数默认值） | scoped `SettingsManager.kt:5739`；legacy `:5629` | `feature/video/ui/components/DanmakuSettingsPanel.kt:859`；`feature/live/LivePlayerScreen.kt:2056` | 上游带来 | 可选保留 | 两套作用域键，本项目新增拆分 |
| 按类型屏蔽 · 滚动 | `danmaku_landscape_allow_scroll` / `danmaku_portrait_allow_scroll`；legacy `danmaku_allow_scroll` | true | scoped `SettingsManager.kt:5741`；legacy `:5630` | `feature/video/ui/components/DanmakuSettingsPanel.kt:1059`；`feature/live/LivePlayerScreen.kt:2070-2076` | 上游带来 | 核心必需 | 两套作用域键，本项目新增拆分 |
| 按类型屏蔽 · 顶部 | `danmaku_landscape_allow_top` / `danmaku_portrait_allow_top`；legacy `danmaku_allow_top` | true | scoped `SettingsManager.kt:5743`；legacy `:5631` | `feature/video/ui/components/DanmakuSettingsPanel.kt:1065` 附近；`feature/live/LivePlayerScreen.kt:2077-2083` | 上游带来 | 核心必需 | 同上 |
| 按类型屏蔽 · 底部 | `danmaku_landscape_allow_bottom` / `danmaku_portrait_allow_bottom`；legacy `danmaku_allow_bottom` | true | scoped `SettingsManager.kt:5745`；legacy `:5632` | `feature/video/ui/components/DanmakuSettingsPanel.kt:1071` 附近；`feature/live/LivePlayerScreen.kt:2084-2090` | 上游带来 | 核心必需 | 同上 |
| 按类型屏蔽 · 彩色 | `danmaku_landscape_allow_colorful` / `danmaku_portrait_allow_colorful`；legacy `danmaku_allow_colorful` | true | scoped `SettingsManager.kt:5747`；legacy `:5633` | `feature/video/ui/components/DanmakuSettingsPanel.kt:1077` 附近 | 上游带来 | 核心必需 | 同上 |
| 按类型屏蔽 · 高级 | `danmaku_landscape_allow_special` / `danmaku_portrait_allow_special`；legacy `danmaku_allow_special` | true | scoped `SettingsManager.kt:5749`；legacy `:5634` | `feature/video/ui/components/DanmakuSettingsPanel.kt:1083` 附近 | 上游带来 | 可选保留 | 同上 |
| 智能弹幕遮罩 | `danmaku_landscape_smart_occlusion` / `danmaku_portrait_smart_occlusion`；legacy `danmaku_smart_occlusion` | 未核（由 `readDanmakuSmartOcclusion`，`SettingsManager.kt:5754-5760` 合并 legacy 与 scoped） | scoped `SettingsManager.kt:5752`；legacy `:5638` | `feature/video/ui/components/DanmakuSettingsPanel.kt:1014` | 上游带来 | 可选保留 | 两套作用域键 |
| 自定义屏蔽词 | `danmaku_landscape_block_rules` / `danmaku_portrait_block_rules`；legacy `danmaku_block_rules` | 空字符串 | scoped `SettingsManager.kt:5763`；legacy `:5642` | `feature/video/ui/components/DanmakuSettingsPanel.kt:1130/1145` | 上游带来 | 核心必需 | 两套作用域键 |
| 合并重复弹幕 | `danmaku_landscape_merge_duplicates` / `danmaku_portrait_merge_duplicates`；legacy `danmaku_merge_duplicates` | 未核（映射函数默认值） | scoped `SettingsManager.kt:5765`；legacy `:5643` | `feature/video/ui/components/DanmakuSettingsPanel.kt:909`；`feature/video/ui/overlay/FullscreenPlayerOverlay.kt:1782-1790` | 上游带来 | 可选保留 | 两套作用域键，本项目新增拆分；与「屏蔽大量重复」功能相邻（④重叠疑点，两者都有效） |
| 合并时间窗口 | `danmaku_landscape_duplicate_merge_window_ms` / `danmaku_portrait_duplicate_merge_window_ms`；legacy `danmaku_duplicate_merge_window_ms` | 15000 | scoped `SettingsManager.kt:5767`；legacy `:5644-5645` | `feature/video/ui/components/DanmakuSettingsPanel.kt:937` | 上游带来 | 可选保留 | 依赖「合并重复弹幕」开启 |
| 合并计数阈值 | `danmaku_landscape_duplicate_merge_count_threshold` / `danmaku_portrait_duplicate_merge_count_threshold`；legacy `danmaku_duplicate_merge_count_threshold` | 2（coerce 2..10） | scoped `SettingsManager.kt:5769`；legacy `:5646-5647` | `feature/video/ui/components/DanmakuSettingsPanel.kt:952` | 上游带来 | 可选保留 | 依赖「合并重复弹幕」开启 |
| 屏蔽大量重复 | `danmaku_duplicate_suppress_threshold`（无作用域） | 0（coerce 0..20） | `core/store/SettingsManager.kt:9182`；范围 `:9184-9186` | `feature/video/danmaku/DanmakuConfig.kt:62`；`feature/video/ui/components/DanmakuSettingsPanel.kt:524/983`（读写） | 上游带来 | 可选保留 | 与「合并重复弹幕」三件套功能相邻，均有效，属④重叠疑点但不定为冗余 |
| 智能云屏蔽等级 | `danmaku_weight_filter_level`（无作用域） | 0（coerce 0..11） | `core/store/SettingsManager.kt:5639` | `feature/video/ui/components/DanmakuSettingsPanel.kt:396` | 上游带来 | 可选保留 | 有真实消费 |
| 全屏弹幕面板宽度 | `danmaku_fullscreen_panel_width_mode`（无作用域） | `THIRD` | `core/store/SettingsManager.kt:5640-5641` | `feature/video/ui/components/DanmakuSettingsPanel.kt`（面板宽度档位，具体行未核） | 上游带来 | 可选保留 | 仅全屏面板布局 |
| 点击弹幕操作 | `danmaku_tap_interaction_enabled`（无作用域） | true | `core/store/SettingsManager.kt:5635`；getter `:6445` | `feature/video/danmaku/DanmakuManager.kt:1136-1138`；设置页 `PlaybackSettingsScreen.kt:1895/2286` | 上游带来 | 可选保留 | 目录分类为 `COMMENTS_CONTENT`，但属弹幕行为项，故列入本域 |
| 隐藏视频内互动提示 | `danmaku_block_attention_commands`（无作用域） | false | `core/store/SettingsManager.kt:5636-5637`；getter `:6453`（`getDanmakuBlockAttentionCommands` 为其别名） | `feature/video/ui/section/VideoPlayerSection.kt:3396/4886-4887`；`feature/video/ui/overlay/FullscreenPlayerOverlay.kt:1659/1700/1817-1819`；`feature/video/ui/pager/PortraitVideoPager.kt:4115/4333` | 上游带来 | 可选保留 | 目录分类为 `COMMENTS_CONTENT`，但属弹幕行为项，故列入本域 |
| 发送弹幕颜色 | `danmaku_send_color`（无作用域） | 未核 | `core/store/SettingsManager.kt:5648` | `feature/video/screen/VideoDetailInputOverlayAdapter.kt:103-162`；`feature/video/screen/VideoDetailScreenStateHolder.kt:3864-3870` | 上游带来 | 可选保留 | 发送侧记忆 |
| 发送弹幕模式 | `danmaku_send_mode`（无作用域） | 未核 | `core/store/SettingsManager.kt:5649` | 同上 | 上游带来 | 可选保留 | 同上 |
| 发送弹幕字号 | `danmaku_send_font_size`（无作用域） | 未核 | `core/store/SettingsManager.kt:5650` | 同上 | 上游带来 | 可选保留 | 同上 |

## 13. 直播播放

> 直播播放偏好在 `feature/live/components/LivePlaybackPreferencesDialog.kt`（6 项）与直播弹幕设置对话框（`feature/live/LivePlayerScreen.kt:2598-2808`，文案如「弹幕显示」「普通字号」「全屏字号」「不透明度」「滚动速度」「按类型屏蔽」「醒目留言」「聊天区显示 SC 页面」「显示 SC 横排和弹窗」「SC 卡片常驻显示」「SC 详情宽度」「SC 不透明度」「SC 缩放」「键盘控制」「屏蔽管理」「显示区域」）中暴露。

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 直播 Wi-Fi 画质 | `live_wifi_quality`（回退 `live_quality`） | 10000（对话框初始值） | `core/store/SettingsManager.kt:1441`；回退 `:1439` | `feature/live/components/LivePlaybackPreferencesDialog.kt:88`；`feature/live/LivePlayerViewModel.kt:350/355/356/357` | 上游带来 | 核心必需 | 直播清晰度来源 |
| 直播流量画质 | `live_mobile_quality` | 250（对话框初始值） | `core/store/SettingsManager.kt:1442` | `feature/live/components/LivePlaybackPreferencesDialog.kt:94` | 上游带来 | 核心必需 | 同上 |
| 直播 CDN 域名 | `live_cdn_host` | 未核 | `core/store/SettingsManager.kt:1440` | `feature/live/components/LivePlaybackPreferencesDialog.kt:103` | 上游带来 | 可选保留 | 有真实消费 |
| 直播优先线路 | `live_preferred_stream` | 未核 | `core/store/SettingsManager.kt:1444` | `feature/live/LivePlayerViewModel.kt:682/867`；界面入口本次未核（`LivePlayerScreen.kt:1616` 有「切换线路」入口，是否绑定该键未验证） | 上游带来 | 可选保留 | 需人工确认入口 |
| 退出直播间时开启小窗 | `live_auto_mini_player_enabled` | true | `core/store/SettingsManager.kt:1654` | `feature/live/components/LivePlaybackPreferencesDialog.kt:110` | 上游带来 | 可选保留 | 有真实消费 |
| 自动佩戴当前主播的勋章 | `live_auto_wear_medal` | false | `core/store/SettingsManager.kt:1653` | `feature/live/components/LivePlaybackPreferencesDialog.kt:125`；`feature/live/components/LiveRoomMedalPanel.kt:69` | 上游带来 | 可选保留 | 有真实消费 |
| 弹幕显示（直播） | `live_danmaku_enabled` | true | `core/store/SettingsManager.kt:1652` | `feature/live/LivePlayerScreen.kt:577-578`（`setLiveDanmakuEnabled`）；`feature/live/LivePlayerViewModel.kt:1092` | 上游带来 | 核心必需 | 直播弹幕总开关 |
| 显示醒目留言 | `live_super_chat_enabled` | true | `core/store/SettingsManager.kt:1443` | `feature/live/LivePlayerScreen.kt:2005` | 上游带来 | 可选保留 | 有真实消费 |
| 聊天区显示 SC 页面 | `live_super_chat_panel_enabled` | true | `core/store/SettingsManager.kt:1646` | `feature/live/LivePlayerScreen.kt:2009` | 上游带来 | 可选保留 | 有真实消费 |
| 显示 SC 横排和弹窗 | `live_super_chat_flash_enabled` | true | `core/store/SettingsManager.kt:1649-1650` | `feature/live/LivePlayerScreen.kt:2108` | 上游带来 | 可选保留 | 有真实消费 |
| SC 卡片常驻显示 | `live_super_chat_persistent` | false | `core/store/SettingsManager.kt:1655` | `feature/live/LivePlayerScreen.kt:2117`；`feature/live/LivePlayerViewModel.kt:867` | 上游带来 | 可选保留 | 有真实消费 |
| SC 详情宽度 | `live_super_chat_max_width_dp` | 360（coerce 260..640） | `core/store/SettingsManager.kt:1657` | `feature/live/LivePlayerScreen.kt:2045` | 上游带来 | 可选保留 | 有真实消费 |
| SC 不透明度 | `live_super_chat_flash_opacity` | 1f（coerce 0.1..1） | `core/store/SettingsManager.kt:1659` | `feature/live/LivePlayerScreen.kt:2046` | 上游带来 | 可选保留 | 有真实消费 |
| SC 缩放 | `live_super_chat_flash_scale` | 1f（coerce 0.1..1） | `core/store/SettingsManager.kt:1660` | `feature/live/LivePlayerScreen.kt:2047` | 上游带来 | 可选保留 | 有真实消费 |
| 键盘控制 | `live_keyboard_controls_enabled` | true | `core/store/SettingsManager.kt:1663` | `feature/live/LivePlayerScreen.kt:2122` | 上游带来 | 可选保留 | 有真实消费 |
| 直播竖屏展开 | `live_portrait_expand_enabled` | false | `core/store/SettingsManager.kt:1661-1662`；getter `:3982`、setter `:3987` | 未找到调用方：`getLivePortraitExpandEnabled` / `setLivePortraitExpandEnabled` 在全仓 `*.kt` 中无调用方，键字面量仅出现在声明处 | 上游带来 | 冗余候选 | 命中②③：无界面入口、无消费者 |

## 14. 播放诊断与实验

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 显示播放信息 | `player_insight_mode` | 全新安装 `OFF`（`resolvePlayerInsightMode`，`core/store/player/PlayerSettingsStore.kt:301-315`） | `core/store/player/PlayerSettingsStore.kt:42` | `feature/video/ui/overlay/VideoPlayerOverlay.kt:2672`；`feature/video/ui/section/VideoPlayerSection.kt:1143` | 上游带来 | 可选保留 | 三档（关闭 / 智能显示 / 始终显示），有真实消费 |
| 记录播放问题 | `player_diagnostic_logging_enabled` | `DEFAULT_PLAYER_DIAGNOSTIC_LOGGING_ENABLED`（常量值未核） | `core/store/SettingsManager.kt:8961-8962`；镜像 `core/store/PlayerSettingsCache.kt:20` | `feature/video/playback/session/PlaybackUserActionTracker.kt:57/87`；`feature/video/screen/VideoDetailOverlayHost.kt:432` | 上游带来 | 可选保留 | 反馈问题用的排查日志；与「显示播放信息」同属诊断类但作用不同（⑥重叠疑点，不定为冗余） |
| 分段加载兼容模式（实验性） | `dash_segment_requests_enabled` | `DEFAULT_DASH_SEGMENT_REQUESTS_ENABLED`（false） | `core/store/SettingsManager.kt:8963-8964`；镜像 `core/store/PlayerSettingsCache.kt:21` | `feature/video/usecase/VideoPlaybackUseCase.kt:1425` | 上游带来 | 可选保留 | 界面已标实验性，有真实消费 |
| 画质切换失败时提示 | `quality_switch_failure_dialog_enabled` | true | `core/store/SettingsManager.kt:8966-8967` | `feature/video/screen/VideoDetailPlayerSettingsOverlayAdapter.kt:32/35`；`feature/video/screen/VideoDetailOverlayHost.kt:457/473` | 上游带来 | 可选保留 | 有真实消费 |
| 只提醒一次 | `quality_switch_failure_dialog_once_enabled` | false | `core/store/SettingsManager.kt:8968-8969` | `feature/video/screen/VideoDetailPlayerSettingsOverlayAdapter.kt:35`；`feature/video/screen/VideoDetailOverlayHost.kt:473` | 上游带来 | 可选保留 | 依赖上一项开启；配合状态键 `quality_switch_failure_dialog_shown`（见第 16 节） |

## 15. 播放页内嵌面板（设置页无入口或双入口）

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 音量放大（100%–300%） | `pili_player_amplification` | 1f（coerce 1..3） | `core/store/player/PiliPlayerMenuStore.kt:15` | `feature/video/ui/overlay/PiliPlayerMenuSession.kt:160/362`；`core/player/audio/PlayerAudioEffectController.kt:32/56-62`；`feature/video/player/MiniPlayerManager.kt:1288/1345` | 上游带来 | 可选保留 | 播放页菜单独有 |
| 音频特效预设 | `pili_player_audio_effect_preset` | 未核 | `core/store/player/PiliPlayerMenuStore.kt:16` | `feature/video/ui/overlay/PiliPlayerMenuSession.kt:189/372`；`core/player/audio/PlayerAudioEffectController.kt:239-242` | 上游带来 | 可选保留 | 播放页菜单独有 |
| 设备级音频预设（按输出设备记忆） | `pili_device_audio_preset_$deviceKey` | 未核 | `core/store/player/PiliPlayerMenuStore.kt:136` | `feature/video/ui/overlay/PiliPlayerMenuSession.kt:373`；`core/player/audio/PlayerAudioEffectController.kt:239-242` | 上游带来 | 可选保留 | 每设备一个动态键 |
| 设备级音画同步偏移 | `pili_device_av_sync_ms_$deviceKey` | 0 | `core/store/player/PiliPlayerMenuStore.kt:154/164` | `feature/video/ui/overlay/PiliPlayerMenuSession.kt:196/401`；`feature/audio/screen/MusicPlayerContent.kt:2317/2329/2372` | 上游带来 | 可选保留 | 每设备一个动态键 |
| 定时关闭 · 退出应用 | `pili_sleep_exit_app` | false | `core/store/player/PiliPlayerMenuStore.kt:22` | `feature/video/ui/components/VideoSettingsPanel.kt:369/1004`；`feature/video/ui/overlay/PiliPlayerMenuSession.kt:121/211/435` | 上游带来 | 可选保留 | 定时关闭面板（`feature/video/ui/components/PlayerSleepTimerSettings.kt:91-92`） |
| 定时结束前渐弱淡出 | `sleep_timer_fade_out_enabled` | true | `core/store/SettingsManager.kt:1511` | `feature/video/ui/components/PlayerSleepTimerSettings.kt:79`（写）；`feature/video/screen/AudioModeScreen.kt:559/566` | 上游带来 | 可选保留 | 设置页与播放页双入口 |
| 渐弱淡出时长 | `sleep_timer_fade_duration_sec` | `SLEEP_TIMER_FADE_DURATION_DEFAULT_SEC` | `core/store/SettingsManager.kt:1512` | `feature/video/ui/components/PlayerSleepTimerSettings.kt:83`（写）；`feature/video/screen/AudioModeScreen.kt:609/615`；`feature/video/player/MiniPlayerManager.kt:912-1056` | 上游带来 | 可选保留 | 依赖上一项开启 |
| 播放页合集倒序（每视频记忆） | `pili_player_reverse_$bvid` | false | `core/store/player/PiliPlayerMenuStore.kt:172/174` | `feature/video/ui/overlay/PiliCollectionMenuSession.kt:55/105` | 上游带来 | 状态型内部键（⑦） | 每视频一个动态键，有 UI |
| 默认播放速度 | `default_playback_speed` | 1f | `core/store/player/PlayerSettingsStore.kt:38` | `feature/video/ui/components/VideoSettingsPanel.kt:1366`（写）；设置页 `PlaybackSettingsScreen.kt:682` 附近（写） | 上游带来 | 可选保留 | 设置页与播放面板双入口 |
| 长按临时倍速 | `long_press_speed` | `DEFAULT_LONG_PRESS_SPEED`（聚合默认 2.0f） | `core/store/player/PlayerSettingsStore.kt:28` | `feature/video/ui/components/VideoSettingsPanel.kt:1492`（写） | 上游带来 | 可选保留 | 播放面板独有 |
| 自定义倍速档位 | `playback_speed_options` | 由 `resolvePlaybackSpeedOptions` 解析 | `core/store/player/PlayerSettingsStore.kt:29` | `feature/video/ui/components/VideoSettingsPanel.kt:427-466`（读）；设置页 `PlaybackSettingsScreen.kt:682` 附近（增删档位） | 上游带来 | 可选保留 | 双入口 |
| 双指左右调速 | `two_finger_horizontal_speed_enabled` | false | `core/store/SettingsManager.kt:1462` | `feature/video/ui/components/VideoSettingsPanel.kt:1561`（写） | 上游带来 | 可选保留 | 仅播放面板有入口，设置页无 |
| 播放菜单自定义 · 排序 | `fullscreen_more_menu_order` / `portrait_more_menu_order` / `listen_video_more_menu_order` | 空（无值时用默认顺序） | `core/store/player/PlayerMenuStore.kt:26` | `PlayerMenuStore.configuration`（`PlayerMenuStore.kt:33-45`）读取；播放页更多菜单编辑页写入 | 本项目新增 | 可选保留 | 3 个前缀 × 4 类键 = 12 个键 |
| 播放菜单自定义 · 隐藏项 | `fullscreen_more_menu_hidden` / `portrait_more_menu_hidden` / `listen_video_more_menu_hidden` | 空集合 | `core/store/player/PlayerMenuStore.kt:27` | 同上 | 本项目新增 | 可选保留 | 同上 |
| 播放菜单自定义 · 顶部快捷项 | `fullscreen_more_menu_top_shortcut` / `portrait_more_menu_top_shortcut` / `listen_video_more_menu_top_shortcut` | 不写入（null） | `core/store/player/PlayerMenuStore.kt:28` | 同上 | 未核（未单独做上游存在性核验） | 可选保留 | 同族另两组键已核为「本项目新增」，本组未单独核 |
| 播放菜单自定义 · 底部控件位置 | `fullscreen_more_menu_bottom_control_placements` / `portrait_more_menu_bottom_control_placements` / `listen_video_more_menu_bottom_control_placements` | 空映射 | `core/store/player/PlayerMenuStore.kt:29` | 同上 | 未核（未单独做上游存在性核验） | 可选保留 | 同上 |

## 16. 无界面 / 遗留 / 状态键（不在界面暴露）

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| （无界面）播放器首选音量 | `preferred_player_volume` | 1.0f | `core/store/player/PlayerSettingsStore.kt:41` | 无消费者：get/set 仅出现在 store 与 `core/store/SettingsManager.kt:3677/3680/3681` | 上游带来 | 冗余候选 | 命中②③：无 UI、无播放侧读取 |
| （无界面）原生 Miuix 播放器弹窗 | `native_miuix_player_popups` | true | `core/store/player/PlayerSettingsStore.kt:43` | 无消费者：仅 `PlayerSettingsStore.kt:43/69/71/74` | 上游带来 | 冗余候选 | 命中②③：无 UI、无读取 |
| （无界面）播放器进度条位置 | `player_progress_placement` | `ABOVE_CONTROLS` | `core/store/SettingsManager.kt:1431`；setter `:2139` | 读方存在（`getPlayerOverlaySettings` → `feature/video/ui/overlay/glass/BottomControlBar.kt:110/496/860`），但 `setPlayerProgressPlacement` 全仓无调用方、无界面 → 值恒为默认 | 上游带来 | 冗余候选 | 命中①默认值恒定 + ②无写入方；并与「底部进度条展示」(`bottom_progress_behavior`) 语义重叠（④） |
| （无界面）长按倍速浮层关闭按钮 | `long_press_speed_hint_close_enabled` | false | `core/store/SettingsManager.kt:1446`；setter `:3468` | 读方存在（`feature/video/ui/pager/PortraitVideoPager.kt:550`、`feature/video/ui/section/VideoPlayerSection.kt:1166`），setter 无调用方、无界面 → 值恒为 false | 上游带来 | 冗余候选 | 命中①；聚合字段注释已写明「不在设置页暴露」 |
| （无界面）快速拖动 | `seek_fast_enabled` | true | `core/store/PlayerSettingsCache.kt:19`；setter `:99` | 读方 `feature/video/state/VideoDetailPlayerFactory.kt:45`、`feature/video/ui/pager/PortraitVideoPager.kt:880`；setter 无调用方、无界面 → 值恒为 true | 上游带来 | 冗余候选 | 命中① |
| （无界面）解锁高画质 | `unlock_high_quality` | 未核 | `core/store/SettingsManager.kt:1550` | 该 KEY 常量在 `SettingsManager.kt` 内除声明外零引用（`feature/video/usecase/VideoPlaybackUseCase.kt:690-693` 出现的是 `UnlockHighQuality` 标识符，非该键） | 上游带来 | 冗余候选 | 命中②③；需人工确认是否被资源/反射引用 |
| （无界面）竖屏全屏开关 | `portrait_fullscreen_enabled` | true | `core/store/SettingsManager.kt:6917`；getter `:6991`、setter `:6994` | 无调用方：仅 store 读写 + 设置分享快照 `SettingsManager.kt:10377` | 上游带来 | 冗余候选 | 命中②③：设置页「点竖屏视频直接全屏」写的是 `auto_portrait_fullscreen`，本键无入口 |
| （无界面）实验：自动 1080P | `exp_auto_1080p` | 未核 | `core/store/SettingsManager.kt:6878` | 声明后全仓零引用（无 getter、无消费者） | 上游带来 | 冗余候选 | 命中②③ |
| （无界面）实验：视频预加载 | `exp_prefetch_video` | 未核 | `core/store/SettingsManager.kt:6880` | 声明后全仓零引用 | 上游带来 | 冗余候选 | 命中②③ |
| （无界面）旧后台播放开关 | `bg_play` | 未核 | `core/store/SettingsManager.kt:1413`；get/set `:3217/3221` | 无外部调用方，已被 `background_playback_enabled` 取代 | 上游带来 | 冗余候选 | 命中⑤上游遗留、本项目已有替代 |
| （无界面）旧下滑隐藏播放器 | `swipe_hide_player` | 未核 | `core/store/SettingsManager.kt:8897` | 仅用于迁移（`resolvePortraitPlayerCollapseModePreference`，`SettingsManager.kt:8987-8993`） | 上游带来 | 冗余候选 | 命中⑤，已被 `portrait_player_collapse_mode` 取代 |
| （无界面）旧自动退出全屏布尔 | `auto_exit_fullscreen` | 未核 | `core/store/SettingsManager.kt:8916` | 仅用于迁移（`resolveAutoExitFullscreenMode`，`SettingsManager.kt:1028-1034`） | 上游带来 | 冗余候选 | 命中⑤，已被 `auto_exit_fullscreen_mode` 取代 |
| （无界面）旧片尾下一集提示 | `next_watch_hint_enabled` | 未核 | `core/store/SettingsManager.kt:1377` | 仅用于迁移（`resolveEndScreenNextPromptMode`） | 上游带来 | 冗余候选 | 命中⑤，已被 `end_screen_next_prompt_mode` 取代 |
| （无界面）旧片尾倒计时 | `end_screen_next_countdown_enabled` | 未核 | `core/store/SettingsManager.kt:8946-8947` | 仅用于迁移与派生（`resolveEndScreenNextPromptMode`、`shouldShowBottomRightEndScreenCountdown`） | 上游带来 | 冗余候选 | 命中⑤，已被 `end_screen_next_prompt_mode` 取代 |
| （无界面）弹幕云同步开关 | `danmaku_cloud_sync_enabled` | 未核 | `core/store/SettingsManager.kt:1428` | 仅出现在迁移清理逻辑 `SettingsManager.kt:6656/6657/6666` | 上游带来 | 状态型内部键（⑦） | 遗留迁移键，无读写入口 |
| （无界面）弹幕默认值版本 | `danmaku_defaults_version` | 未核 | `core/store/SettingsManager.kt:5651` | 仅 `forceDanmakuDefaults`（`SettingsManager.kt:6665/6670/6696`）使用 | 上游带来 | 状态型内部键（⑦） | 内部版本键 |
| （无界面）倍速锁定提示已展示 | `long_press_speed_lock_hint_shown` | false | `core/store/SettingsManager.kt:1454` | 写 `feature/video/ui/components/VideoSettingsPanel.kt:1514`、`feature/video/ui/components/glass/VideoSettingsPanel.kt:1707`；读 `feature/video/ui/section/VideoPlayerSection.kt:2170/5442` | 上游带来 | 状态型内部键（⑦） | 一次性提示标记 |
| （无界面）Hi-Res 长按兼容提示已展示 | `hi_res_long_press_compat_hint_shown` | false | `core/store/SettingsManager.kt:1464` | 聚合字段 `PlayerInteractionSettings.hiResLongPressCompatHintShown`（`SettingsManager.kt:1085` 附近） | 上游带来 | 状态型内部键（⑦） | 一次性提示标记 |
| （无界面）画质切换失败弹窗已展示 | `quality_switch_failure_dialog_shown` | 未核 | `core/store/SettingsManager.kt:8970-8971` | 读 `feature/video/screen/VideoDetailPlayerSettingsOverlayAdapter.kt:38` | 上游带来 | 状态型内部键（⑦） | 配合「只提醒一次」 |
| （无界面）继续播放提示已展示 | `CACHE_KEY_RESUME_PROMPT_SHOWN` | 未核 | `core/store/SettingsManager.kt:2153` | 缓存键，配合 `resume_playback_prompt_enabled` | 上游带来 | 状态型内部键（⑦） | 一次性提示标记 |
| （无界面）硬解缓存（遗留） | `hw_decode_cache` | 未核 | `core/store/PlayerSettingsCache.kt:22` | 标注为 LEGACY 的缓存键 | 上游带来 | 状态型内部键（⑦） | 遗留缓存 |
| （入口未核）平板影院模式 | `tablet_theater_mode_enabled` | 未核 | `core/store/SettingsManager.kt:9194` | 未在设置页锚点与两个目录文件中出现；入口与消费点本次未核 | 上游带来 | 待核 | 需人工确认是否属本域及是否有界面 |
| （入口未核）手机影院模式 | `phone_theater_mode_enabled` | 未核 | `core/store/SettingsManager.kt:9195` | 同上 | 上游带来 | 待核 | 同上 |
| （API 层）`getDanmakuBlockRules` | 无自有 key（读 `danmaku_block_rules` / scoped 键） | — | `core/store/SettingsManager.kt:6518` | 无消费者（实际使用 `getDanmakuBlockRulesRaw`） | 上游带来 | 冗余候选 | 命中②：API 层冗余，底层 key 本身有效 |

## 17. 非设置项说明（避免误判为冗余设置）

- **`feature/audio/lyrics/halcyon/HalcyonLyricSettings.kt`**：全部为 `const val` 硬编码常量（`appleMusicLyricsSustainThresholdMs=1200`、`playerAppleFlowSpeed=10`、`lyricPauseCurrentOnly=true`、`lyricNonCurrentBlurPercent=70`、`lyricWordSeekEnabled=false`、`lyricTouchFeedbackEnabled=false`、`lyricPronunciationBelow=false`、`appleMusicLyricsFullTrailBreath=false`、`lyricHdrHighlightEnabled=false`、`lyricRainbowEnabled=false`、`primaryTextSizeSp=32f`、`secondaryTextSizeSp=16f`、`lyricFontWeight=800`、`HALCYON_DEFAULT_SUSTAIN_THRESHOLD_MS`、`HALCYON_DEFAULT_APPLE_FLOW_SPEED`、`PLAYER_POSITION_BACKWARD_DRIFT_TOLERANCE_MS=600L`）。无 key、无 UI、无存储 → **不是用户设置项**，属硬编码参数。
- **`feature/audio/player/SystemMediaPreferences.kt`**：`system_media_preferences` 是跨进程镜像（`MultiProcessPreferences`）。`libraryProtectionKey` / `privateHistory` / `audioEffectPresetKey` / `audioAmplificationKey` / `devicePresetsKey` / `bluetoothSafeGainKey` / `monoAudioEnabledKey` / `bluetoothDisconnectRewindKey` / `bluetoothMediaButtonBehaviorKey` / `headphoneHiResPolicyKey` / `superIslandMediaShareKey` 均由 `observe()` 从 `SettingsManager` / `PiliPlayerMenuStore` 单向写入，音频进程只读 → **镜像键，不是独立用户设置项**。
- **`core/store/PlaybackPreferencesSettings.kt`**：内部 data class 快照（含 `loudnessNormalizationEnabled` 等），无自有 key → 仅作聚合读取载体。
- **`core/store/PlaybackCompletionBehaviorSyncPolicy.kt`、`core/store/EndScreenNextPromptPolicy.kt`、`feature/settings/PlaybackSettingsSelectionPolicy.kt`、`feature/settings/PlaybackCdnPreferenceMenu.kt`**：策略 / UI 辅助，无自有 key（`PlaybackCdnPreferenceMenu` 展示 CDN 测速并写 `playback_cdn_preference`）。
- **播放页会话态开关（不持久化，不计入本表）**：左右/上下翻转（`feature/video/ui/components/VideoSettingsPanel.kt:918-919`）、A-B 区间循环（`:911-914`）、画面缩放（`:931`）、画质增强 Anime4K（`:974-977`）、AI 原生翻译（`:1222`）、线路诊断（`:1036`）、编辑播放地址（`feature/video/ui/overlay/PiliPlayerMenuSession.kt:312`）、举报视频（`:351`）。

## 小结

**本域总数**：253 条（表 1–16）。设置页共 146 个 `SettingsItemAnchor`，按目录分类统计：`FULLSCREEN_GESTURE` 58、`PLAYBACK_QUALITY` 56、`PLAYER_DIAGNOSTICS` 5、`VIDEO_DECODER` 3（合计 122 个属本域）；`COMMENTS_CONTENT` 24 个属其它域，其中「点击弹幕操作」「隐藏视频内互动提示」2 条弹幕行为项仍列入本域表 12。其余行来自设置页 2 个无锚点项（手势灵敏度、双击快进或后退）、播放页内嵌面板、直播、音频、字幕与弹幕作用域键，以及无界面 / 遗留 / 状态键。

**按档位统计**：核心必需 33；可选保留 193；冗余候选 17；状态型内部键（⑦）8；待核 2。

**冗余候选按理由归类**：
- ①默认值恒定、缺少写入方（3 条）：`long_press_speed_hint_close_enabled`、`seek_fast_enabled`、`player_progress_placement`（兼②④）。
- ②只有一处读取且无界面价值 / ③界面暴露但无效果（9 条）：`preferred_player_volume`、`native_miuix_player_popups`、`unlock_high_quality`、`portrait_fullscreen_enabled`、`exp_auto_1080p`、`exp_prefetch_video`、`live_portrait_expand_enabled`、`low_quality_home_cover_in_data_saver`（③）、`getDanmakuBlockRules`（API 层②）。
- ④与另一设置项功能重叠（1 条，兼①②）：`player_progress_placement` 与 `bottom_progress_behavior`。
- ⑤上游遗留、本项目已有替代实现（5 条）：`bg_play`、`swipe_hide_player`、`auto_exit_fullscreen`、`next_watch_hint_enabled`、`end_screen_next_countdown_enabled`。
- ④重叠但**不**定为冗余（两者都有效，仅记录）：「屏蔽大量重复」(`danmaku_duplicate_suppress_threshold`) 与「合并重复弹幕」三件套；「横屏顶部按钮 · 投屏」与「显示投屏按钮」；「横屏顶部按钮 · 相关推荐」与「显示视频详情页相关推荐」。

**「界面暴露但无效果 / 只写不读」疑点清单（含证据）**：
1. `low_quality_home_cover_in_data_saver` — 设置页可开关（`PlaybackSettingsScreen.kt:1820-1833`）、引导策略会写（`feature/onboarding/OnboardingSettingsGuidePolicy.kt:130`），但全仓未检索到图片加载链路读取（getter `SettingsManager.kt:4194` 无调用方）。
2. `live_portrait_expand_enabled` — 键声明 `SettingsManager.kt:1661-1662`，getter `:3982` / setter `:3987` 全仓无调用方。
3. `portrait_fullscreen_enabled` — 键声明 `SettingsManager.kt:6917`，getter `:6991` / setter `:6994` 无调用方，仅出现在设置分享快照 `:10377`。
4. `exp_auto_1080p`（`SettingsManager.kt:6878`）、`exp_prefetch_video`（`:6880`）— 声明后零引用，无 getter。
5. `unlock_high_quality`（`SettingsManager.kt:1550`）— 常量除声明外零引用。
6. `preferred_player_volume`（`PlayerSettingsStore.kt:41`）、`native_miuix_player_popups`（`:43`）— 无 UI、无播放侧读取。
7. `player_progress_placement`（`SettingsManager.kt:1431`）— 有读方但 `setPlayerProgressPlacement`（`:2139`）无调用方，值恒为 `ABOVE_CONTROLS`。
8. `long_press_speed_hint_close_enabled`（`SettingsManager.kt:1446`）— `setLongPressSpeedHintCloseEnabled`（`:3468`）无调用方，值恒为 false。
9. `seek_fast_enabled`（`PlayerSettingsCache.kt:19`）— `setSeekFastEnabled`（`:99`）无调用方，值恒为 true。
10. `getDanmakuBlockRules`（`SettingsManager.kt:6518`）— 无消费者，实际使用 `getDanmakuBlockRulesRaw`。

**本次未核、需人工确认的点**：
- `tablet_theater_mode_enabled`（`SettingsManager.kt:9194`）、`phone_theater_mode_enabled`（`:9195`）的入口与消费点。
- `live_preferred_stream`（`SettingsManager.kt:1444`）的界面入口（`LivePlayerScreen.kt:1616`「切换线路」是否绑定该键未验证）。
- 直播页定时关闭 UI（`feature/live/LivePlayerScreen.kt:2916-2956`，含「暂停直播」「退出应用」）的存储键。
- 默认值未核：`pili_bt_media_button_behavior`、`pili_player_audio_effect_preset`、`pili_device_audio_preset_$deviceKey`、`live_cdn_host`、`live_preferred_stream`、`danmaku_scroll_fixed_velocity` / `static_to_scroll` / `massive_mode` / `merge_duplicates` / `smart_occlusion` / `send_color` / `send_mode` / `send_font_size`、`unlock_high_quality`、`bg_play`、`swipe_hide_player`、`auto_exit_fullscreen`、`next_watch_hint_enabled`、`end_screen_next_countdown_enabled`、`danmaku_cloud_sync_enabled`、`danmaku_defaults_version`、`quality_switch_failure_dialog_shown`、`CACHE_KEY_RESUME_PROMPT_SHOWN`、`hw_decode_cache`。
- `PlayerMenuStore` 的 `_top_shortcut` / `_bottom_control_placements` 两组键的上游存在性。
- 「主要使用点」中标注「字段级消费点本次未单独定位」的条目：`portrait_swipe_to_fullscreen`、`double_tap_jump_ahead_enabled`、`progress_peak_danmaku_enabled`、`remember_last_playback_speed`（播放侧应用上次倍速）、`long_press_speed_lock_enabled`、`show_video_follow_button`、`danmaku_fullscreen_panel_width_mode`。

### 4.4 首页 / 动态 / 导航 / 底栏 / 顶栏 / 搜索

# 设置项盘点 · 04 首页 / 动态 / 导航 / 底栏 / 顶栏 / 搜索 / 信息流

覆盖范围：首页推荐流与刷新、首页卡片与网格列数、顶栏（标签顺序/可见性/收起/模糊/玻璃）、底栏与平板侧栏、动态页、搜索页，以及「首页与动态」「导航布局」两个设置根分类的入口与其详情页。设置根页（SettingsScreen.kt）本身只有分类入口与搜索入口，不含可调项，故不单列成行；根分类定义见 SettingsRootCategoryPolicy.kt:6-64（HOME_RECOMMENDATION、NAVIGATION_INTERACTION），分类页只做跳转（SettingsSections.kt:519-563）。
判定方法：key 字符串用 `git grep -F "<key>" 731b76b40 -- '*.kt'` 判上游是否已有；用对照键 `zzz_nonexistent_key_12345` 验证过该方法会正确返回未命中。本域 123 个 key **全部**在 731b76b40 命中，来源一律「上游带来」——这只说明 key 层面来自上游，不代表界面与实现是上游原样。
路径约定：「定义位置」用仓库相对全路径；「主要使用点」用 `app/src/main/java/com/android/bilix/app/` 下的模块相对路径。行号取自当前工作区（HEAD 2149d28d9）。

## A. 首页推荐与刷新（信息流）

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 首页推荐来源 | `feed_sources` | `web`（空值归一为 WEB） | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:6736 | data/repository/VideoRepository.kt:417、:1777（getFeedSourcesSync 决定推荐接口按序混排）；UI：feature/settings/FeedSourcePreference.kt:62 | 上游带来 | 核心必需 | 直接决定首页推荐内容来自哪个接口 |
| （无界面）旧版推荐流类型 | `feed_api_type` | `WEB(0)` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:6735 | core/store/SettingsManager.kt:6806、:6816（仅作 feed_sources 的旧值回退与回写）；:10621-10627（设置分享导入兼容） | 上游带来 | 冗余候选 | ⑤上游遗留且已被 `feed_sources` 取代：getFeedApiType 只是 deriveLegacyFeedApiType 的派生值，setFeedApiType 全仓无调用者 |
| 动态刷新保留当前列表 | `incremental_timeline_refresh` | `false` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:6737 | feature/dynamic/DynamicViewModel.kt:258；feature/home/HomeViewModel.kt:380（collect 后决定刷新是否重排） | 上游带来 | 可选保留 | 低频但有真实价值；同时是 `recommend_keep_old_content` 的一次性迁移输入（ContentDisplayPreferences.kt:37） |
| 推荐保留旧内容 | `recommend_keep_old_content` | 由旧键推导：`(incremental ?: false) || (tip ?: true)`，即默认 `true` | app/src/main/java/com/android/bilix/app/core/store/ContentDisplayPreferences.kt:34 | core/store/ContentDisplayPreferences.kt:66-76（读取并在缺失时回写）；UI：feature/settings/ContentDisplayPreferencesUi.kt:115 | 上游带来 | 核心必需 | 决定下拉刷新是否丢弃已看内容，直接改变首页内容呈现 |
| 首页后台自动刷新 | `home_background_auto_refresh_minutes` | `30`（可选 0/15/30/60） | app/src/main/java/com/android/bilix/app/core/store/ContentDisplayPreferences.kt:35 | feature/home/HomeViewModel.kt:267、:428（转成超时毫秒决定回前台是否刷新）；UI：feature/settings/ContentDisplayPreferencesUi.kt:132 | 上游带来 | 可选保留 | 低频但真实有用（久置回前台自动刷新） |
| 首页刷新条数 | `home_refresh_count` | `20`（范围 10–30） | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:6738 | feature/home/HomeViewModel.kt:204、:385、:2028（refreshCount 传给 VideoRepository） | 上游带来 | 核心必需 | 直接决定单次刷新请求的推荐条数 |
| 上次刷新提示 | `home_refresh_tip_visible` | `true` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1715 | feature/home/HomeScreen.kt:854、:858、:1938（刷新分界提示） | 上游带来 | 可选保留 | 与「推荐保留」联动的分界提示，删掉会少一层信息 |
| 定位上次刷新按钮 | `refresh_locator_button_visible` | `true` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1716 | feature/home/HomeScreen.kt:1941；feature/dynamic/DynamicScreen.kt:419、:1485 | 上游带来 | 可选保留 | 首页与动态共用的回看入口，低频但有用 |
| 定位按钮停留时间 | `refresh_locator_duration_seconds` | `3`（0=不自动收起） | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1717 | feature/home/components/LastPositionPill.kt:102-104（延时自动收起） | 上游带来 | 可选保留 | 有明确可调空间且与个性化定位按钮强相关 |
| （无界面）定位按钮位置 | `refresh_locator_position_x` / `refresh_locator_position_y` | `1f` / `1f` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1718-1719 | feature/home/components/LastPositionPill.kt:86-91（拖动后记住位置） | 上游带来 | 冗余候选 | ⑦状态型内部键：由拖拽写入、跨启动保持，不算用户设置项 |
| 撤销刷新按钮 | `home_refresh_undo_visible` | `true` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1720 | feature/home/HomeScreen.kt:1927、:3085（刷新后撤销） | 上游带来 | 可选保留 | 防手滑丢内容的兜底入口 |
| 首页顶部轮播封面 | `home_hero_carousel_enabled` | `false` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1635 | feature/home/HomeCategoryPage.kt:419-430；feature/home/HomeScreen.kt:1816 | 上游带来 | 可选保留 | 改变推荐页首屏形态，属个性化 |
| 轮播默认播放 | `home_hero_carousel_autoplay_enabled` | `false` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1637 | feature/home/HomeCategoryPage.kt:997；feature/home/HomeScreen.kt:2749 | 上游带来 | 可选保留 | 轮播的子开关，随主开关显示 |
| 追番时间表 | `show_pgc_timeline` | `true` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1579 | feature/bangumi/BangumiHubContent.kt:272、:489 | 上游带来 | 可选保留 | 入口在首页设置但作用于番剧页，低频有价值 |

## B. 首页卡片与网格列数

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 首页展示样式（网格/单列） | `display_mode` | `0`（网格） | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1616 | feature/home/HomeScreen.kt:898；feature/category/CategoryScreen.kt:212；feature/home/WeeklySeriesScreen.kt:169 | 上游带来 | 核心必需 | 决定首页卡片排布形态，删掉会改变核心呈现 |
| 自定义列表列数 | `grid_column_customization_enabled` | `true` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1626 | feature/home/FeedGridColumnPreference.kt:18、:33、:42、:82（总闸，关闭后列数全归自动） | 上游带来 | 核心必需 | 列数自定义的总开关 |
| 跨页面共用列数 | `grid_columns_shared_across_pages` | `true` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1628 | feature/home/FeedGridColumnPreference.kt:81、:98 | 上游带来 | 可选保留 | 决定缩放列数是否跨页保留 |
| 窄屏默认列数 | `grid_column_count_compact` | `0`（自动） | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1624 | feature/home/FeedGridColumnPreference.kt:18、:36、:78 | 上游带来 | 核心必需 | 手机竖屏/外屏的列数，高频依赖 |
| 宽屏竖屏列数 | `grid_column_count_wide_portrait` | 回退 `grid_column_count`，默认 `0` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1621 | feature/home/FeedGridColumnPreference.kt:37、:80 | 上游带来 | 可选保留 | 平板/内屏竖屏列数，低频但有真实价值 |
| 宽屏横屏列数 | `grid_column_count` | `0`（自动） | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1620 | feature/home/FeedGridColumnPreference.kt:38、:79 | 上游带来 | 可选保留 | 平板横屏列数，同时是竖屏列数的回退源 |
| 双指缩放调整列数 | `pinch_to_change_grid_columns_enabled` | `true` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1630 | feature/home/FeedGridColumnPreference.kt:42（与总闸相与） | 上游带来 | 可选保留 | 手势入口，个性化强相关 |
| 推荐卡片宽度 | `home_feed_card_width_preset` | `AUTO` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1632 | feature/home/HomeScreen.kt:1087、:1099、:1118、:2055 | 上游带来 | 可选保留 | 仅平板显示（AppearanceSettingsScreen.kt:1904），低频有价值 |
| 卡片封面比例 | `home_feed_card_style` | `CURRENT` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1633 | feature/home/HomeScreen.kt:817；feature/category/CategoryScreen.kt:205-209；feature/search/SearchScreen.kt:826 | 上游带来 | 核心必需 | 首页/搜索/列表/相关推荐同步生效的封面比例 |
| 标题完整显示 | `full_video_card_content_visible` | `false` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1724 | feature/home/HomeScreen.kt:353；feature/category/CategoryScreen.kt:313；feature/home/HomeCategoryPage.kt:305、:461 | 上游带来 | 可选保留 | 标题是否截断，个性化 |
| 封面显示播放量和弹幕数 | `compact_video_stats_on_cover` | `false`（未设置时为 `null`=随页面布局） | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1698 | feature/home/HomeScreen.kt:2499（statsOnCoverPreference）；feature/search/SearchScreen.kt:772 | 上游带来 | 可选保留 | 三态（开/关/随布局），有真实可调空间 |
| 首页视频时长 | `home_duration_style` | `OUTSIDE_COVER` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1736 | feature/category/CategoryScreen.kt:353、:374；feature/home/HomeCategoryPage.kt:304、:688；feature/search/SearchScreen.kt:770 | 上游带来 | 可选保留 | 三选一显示方式 |
| （无界面）旧版时长徽标开关 | `home_video_duration_badges_visible` | `true`（仅作回退） | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1735 | core/store/SettingsManager.kt:1949-1953（仅在 `home_duration_style` 缺失时回退） | 上游带来 | 冗余候选 | ⑤上游遗留已被 `home_duration_style` 取代，无独立读写入口 |
| 发布时间 | `home_publish_time_visible` | `true` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1722 | feature/home/HomeScreen.kt:2524、:2559、:2745；feature/partition/PartitionScreen.kt:1718 | 上游带来 | 可选保留 | 卡片信息密度调节 |
| UP主头像 | `home_up_avatars_visible` | `false` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1721 | feature/home/HomeScreen.kt:796-809 | 上游带来 | 可选保留 | 卡片信息密度调节 |
| UP主标识 | `home_up_badges_visible` | `false` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1714 | feature/home/HomeScreen.kt:2743；feature/home/WeeklySeriesScreen.kt:259 | 上游带来 | 可选保留 | 首页与相关推荐同步生效 |
| 卡片观看人数 | `show_card_online_count` | `false`（回退 `show_online_count`） | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:8954 | feature/home/HomeScreen.kt:815；feature/category/CategoryScreen.kt:211；feature/list/CommonListScreen.kt:329；feature/search/SearchScreen.kt:825 | 上游带来 | 可选保留 | 需额外请求在线人数，低频但有真实价值 |
| （无界面）旧版在线人数开关 | `show_online_count` | `false` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:8955 | core/store/SettingsManager.kt:9518、:9527、:9541（被新键优先覆盖，写入时仅作镜像）；:7543（另一处映射） | 上游带来 | 冗余候选 | ⑤上游遗留已被 `show_card_online_count` 取代：读取被新键覆盖、写入只是镜像 |
| 视频卡片背景（关闭/跟随封面/固定模糊） | `home_card_dynamic_tint_enabled` + `home_card_fixed_blur_enabled` | `false` / `false` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1729、:1731 | feature/home/HomeScreen.kt:1200；feature/home/components/cards/VideoCard.kt:895-901；navigation/AppNavigation.kt:787、:910 | 上游带来 | 可选保留 | 三选一卡片背景，个性化强相关 |
| 卡片背景模糊 | `home_card_frosted_glass_enabled` | `false`（回退旧 `dynamic_tint` 值） | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1733 | feature/home/components/cards/VideoCard.kt:896-901；feature/home/HomeScreen.kt:1201；UI：feature/settings/screen/AnimationSettingsScreen.kt:454 | 上游带来 | 可选保留 | 入口在「动效与反馈」，但作用于首页卡片 |
| （无界面）封面玻璃徽标 | `home_cover_glass_badges_visible` | 恒 `false`（映射忽略存储值） | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1701 | core/store/SettingsManager.kt:1937（硬编码 false）；feature/home/HomeScreen.kt:2736、feature/search/SearchScreen.kt:809（均传 false） | 上游带来 | 冗余候选 | ③写进去没人读：setHomeCoverGlassBadgesVisible 全仓无调用者，映射层硬编码 false |
| （无界面）信息玻璃徽标 | `home_info_glass_badges_visible` | 恒 `false` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1702 | core/store/SettingsManager.kt:1938（硬编码 false）；无 feature 读取 | 上游带来 | 冗余候选 | ③同上：setter 无调用者、映射硬编码 |
| （无界面）卡片徽标效果 | `home_card_badge_effect_mode` | 恒 `OFF` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1703 | core/store/SettingsManager.kt:1939（硬编码 OFF）；feature/home/HomeScreen.kt:2739（读取但恒为 OFF） | 上游带来 | 冗余候选 | ③setHomeCardBadgeEffectMode 无调用者，映射硬编码 OFF |
| （无界面）卡片信息玻璃 | `home_card_info_glass_mode` | 恒 `OFF` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1704 | core/store/SettingsManager.kt:1940（硬编码 OFF）；feature/home/HomeScreen.kt:2740 | 上游带来 | 冗余候选 | ③setHomeCardInfoGlassMode 无调用者，映射硬编码 OFF |
| 长按视频卡片 | `video_card_long_press_action_enabled` | `false` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1726 | feature/home/HomeScreen.kt:2590-2592；navigation/AppNavigation.kt:3507 | 上游带来 | 可选保留 | 长按快捷操作与预览，默认关闭防误触 |
| 点击视频卡片 UP 主名 | `video_card_open_up_space` | `true` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1727 | navigation/AppNavigation.kt:3509 | 上游带来 | 可选保留 | 防误触开关，有真实价值 |
| 列表顶栏显示 | `common_list_header_collapse_mode` | `SHOW_AT_TOP_ONLY(2)` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1581 | feature/list/CommonListScreen.kt:527、:842、:1007-1009 | 上游带来 | 可选保留 | 搜索/收藏/历史等通用列表顶栏折叠策略 |
| 显示一键回顶 | `back_to_top_button_enabled` | `true` | app/src/main/java/com/android/bilix/app/core/store/BackToTopSettingsStore.kt:14 | core/ui/BackToTopPreference.kt:15（读取开关）；UI：feature/settings/screen/AppearanceSettingsScreen.kt:2508 | 上游带来 | 可选保留 | 长页面回顶，高频依赖 |
| （无界面）回顶按钮位置 | `back_to_top_button_offset_x_dp` / `back_to_top_button_offset_y_dp` | `0f` / `0f` | app/src/main/java/com/android/bilix/app/core/store/BackToTopSettingsStore.kt:15-16 | core/ui/components/AppLiquidGlassBackToTopButton.kt:85（读取偏移） | 上游带来 | 冗余候选 | ⑦状态型内部键：长按拖动保存，仅「重置位置」入口 |
| 省流量时降低首页封面清晰度 | `low_quality_home_cover_in_data_saver` | `false` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1700 | feature/home/HomeScreen.kt:2070、:2734 | 上游带来 | 可选保留 | 入口在播放设置（PlaybackSettingsScreen.kt:1820），作用于首页封面 |

## C. 顶栏

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 顶部标签顺序 | `top_tab_order` | `RECOMMEND,FOLLOW,POPULAR,LIVE,GAME` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1504 | feature/home/HomeScreen.kt:418（orderIds）；navigation/AppNavigation.kt:599（getHomeTopTabSettings） | 上游带来 | 核心必需 | 决定首页分类栏内容与顺序 |
| 顶部标签可见性 | `top_tab_visible_tabs` | 同上 | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1505 | feature/home/HomeScreen.kt:419；feature/home/HomeTopCategoryPolicy.kt:121-129 | 上游带来 | 核心必需 | 决定首页有哪些分类可切换 |
| 隐藏首页分类栏 | `hide_top_tabs` | `false` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1499 | feature/home/HomeScreen.kt:1494、:1501；feature/home/HomeDrawerGesturePolicy.kt:23-32 | 上游带来 | 可选保留 | 极简首页形态，个性化 |
| 顶部标签样式 | `top_tab_label_mode` | `TEXT_ONLY(2)` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1497 | feature/home/HomeScreen.kt:1472-1508；feature/home/components/HomeHeader.kt:2118 | 上游带来 | 可选保留 | 图标/文字三选一 |
| 首页右上角入口 | `home_top_right_action` | `SETTINGS(0)` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1500 | feature/home/components/HomeHeader.kt:1744-1759 | 上游带来 | 可选保留 | 设置/消息二选一 |
| 首页顶部布局 | `home_top_layout_order` | `SEARCH_THEN_TABS(0)` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1582 | feature/home/components/HomeHeader.kt:2482、:2567、:3066、:3440 | 上游带来 | 可选保留 | 搜索框与标签栏上下顺序 |
| 首页顶栏显示（收起策略） | `home_header_collapse_mode` | `BOTH(2)` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1577 | feature/home/HomeScreen.kt:1563-1577 | 上游带来 | 核心必需 | 五选一收起策略，直接决定顶栏浏览行为 |
| （无界面）旧版顶栏收起开关 | `header_collapse_enabled` | `true`（仅作回退） | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1576 | core/store/SettingsManager.kt:1823-1826（回退）、:5166（与新键同步写） | 上游带来 | 冗余候选 | ⑤上游遗留已被 `home_header_collapse_mode` 取代 |
| 顶部栏磨砂 | `header_blur_enabled` | `false`（回退用） | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1574 | core/store/SettingsManager.kt:1818-1821（resolveHomeHeaderBlurModePreference）；:5123-5136（setTopBarVisualEffects 同步写） | 上游带来 | 可选保留 | 界面真实入口（AnimationSettingsScreen.kt:363 → toggleHeaderBlur），顶栏视觉 |
| （无独立界面）首页顶栏模糊模式 | `home_header_blur_mode` | `ALWAYS_OFF`（两键皆空时） | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1575 | feature/home/HomeScreen.kt:901-903；feature/home/components/HomeHeader.kt:1722；feature/list/CommonListAppearancePolicy.kt:48 | 上游带来 | 冗余候选 | ④与 `header_blur_enabled` 重叠：界面只有开关，setTopBarVisualEffects 同时写两键，`ALWAYS_ON` 无任何入口 |
| （无界面）顶栏收起方式 | `home_bar_hide_type` | `SYNC(0)` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1578 | feature/home/HomeScreen.kt:1565、:1638 → feature/home/policy/HomeScrollCoordinator.kt:162-184 | 上游带来 | 冗余候选 | ②只有一处读取且没有界面入口：setHomeBarHideType 全仓无调用者，值恒为默认 SYNC（仅设置分享导入可改） |
| （无界面）顶栏液态玻璃 | `top_bar_liquid_glass_enabled` | `false` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1584 | 无 feature 读取：`isTopBarLiquidGlassEnabled` 在 app/src/main 全仓 0 命中；仅 feature/settings/SettingsViewModel.kt:450 收进状态 | 上游带来 | 冗余候选 | ③写进去没人读：HomeSettings 字段无任何消费点（并行「顶栏线」会话正在改顶栏文件，结论可能变化） |
| （无界面）首页搜索液态玻璃 | `home_search_liquid_glass_enabled` | 回退 `top_bar_liquid_glass_enabled`，默认 `false` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1586 | 无 feature 读取（`isHomeSearchLiquidGlassEnabled` 全仓 0 命中）；仅 feature/settings/SettingsViewModel.kt:451 | 上游带来 | 冗余候选 | ③同上 |
| （无界面）底栏液态玻璃 | `bottom_bar_liquid_glass_enabled` | 回退 `liquid_glass_enabled`，默认 `false` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1587 | 无 feature 读取（`isBottomBarLiquidGlassEnabled` 全仓 0 命中）；仅 feature/onboarding/OnboardingSettingsGuidePolicy.kt:119 写入、SettingsViewModel.kt:452 读状态 | 上游带来 | 冗余候选 | ③同上：引导页会写，但没有任何渲染消费点 |
| （无界面）旧版顶栏液态玻璃 | `android_native_top_tab_liquid_glass_enabled` | 迁移回退键 | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1605 | 仅 SettingsManager 内部迁移回退 | 上游带来 | 冗余候选 | ⑤上游遗留迁移键，已被 `android_native_liquid_glass_enabled` 取代 |
| 顶栏渐进模糊 | `progressive_top_blur_enabled` | 见 SettingsManager 映射 | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1742 | feature/search/SearchScreen.kt:790（经 appThemeConfig）；UI：feature/settings/screen/AnimationSettingsScreen.kt:374 | 上游带来 | 可选保留 | 顶栏视觉，Android 13+ 生效 |
| 顶栏纯色渐变 | `progressive_top_fade_enabled` | 见 SettingsManager 映射 | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1744 | core/ui/ImmersiveAppScaffold.kt:89；feature/home/components/HomeHeader.kt:1863、:2460；feature/dynamic/components/DynamicTopBar.kt:127 | 上游带来 | 可选保留 | 比模糊省电的顶栏过渡方案 |
| 首页头像侧边抽屉 | `home_avatar_drawer_enabled` | `false` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1501 | feature/home/HomeScreen.kt:1143-1144 | 上游带来 | 可选保留 | 头像点击行为二选一 |
| 首标签右滑展开侧边栏 | `home_top_tab_swipe_drawer_enabled` | `true` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1502 | feature/home/HomeScreen.kt:1144、:2120、:2136 | 上游带来 | 可选保留 | 手势入口，个性化 |

## D. 底栏与导航（含平板侧栏）

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 底栏项目顺序 | `bottom_bar_order` | `HOME,DYNAMIC,HISTORY,LISTEN_VIDEO,PROFILE` | app/src/main/java/com/android/bilix/app/core/store/navigation/NavigationSettingsStore.kt:158 | feature/home/HomeScreen.kt:1027；navigation/AppNavigation.kt:1010-1012（orderedVisibleTabIds） | 上游带来 | 核心必需 | 决定底栏项目与顺序 |
| 底栏可见项目 | `bottom_bar_visible_tabs` | 同上 | app/src/main/java/com/android/bilix/app/core/store/navigation/NavigationSettingsStore.kt:159 | 同上（与顺序一起归一为 orderedVisibleTabIds） | 上游带来 | 核心必需 | 决定底栏显示哪些入口 |
| 底栏项目自定义文字 | `bottom_bar_item_labels` | 空（用默认名） | app/src/main/java/com/android/bilix/app/core/store/navigation/NavigationSettingsStore.kt:20 | navigation/AppNavigation.kt:1141、:3767、:7158；navigation/AppNavigationBottomChrome.kt:229、:441 | 上游带来 | 可选保留 | 底栏改名，个性化强相关 |
| （无界面）底栏项目颜色 | `bottom_bar_item_colors` | `""`（空映射） | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1748 | 读取：feature/home/HomeScreen.kt:1032、navigation/AppNavigation.kt:1140、:3766、navigation/AppNavigationBottomChrome.kt:228、:440、:486；写入：setBottomBarItemColor 全仓无调用者 | 上游带来 | 冗余候选 | ①默认值恒定（恒为空映射）＋③无任何写入入口：整条读取链路存在，但没有任何界面或代码写它 |
| 标签样式（底栏） | `bottom_bar_label_mode` | `ICON_AND_TEXT(0)` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1495 | feature/home/HomeScreen.kt:900；feature/home/components/BottomBarIconAndTextSpec.kt:10 | 上游带来 | 可选保留 | 图标/文字三选一 |
| 悬浮底栏 | `bottom_bar_floating` | `false` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1491 | feature/home/HomeScreen.kt:899、:1450-1481 | 上游带来 | 可选保留 | 底栏形态，个性化 |
| 底栏显示模式 | `bottom_bar_visibility_mode` | `ALWAYS_VISIBLE(1)` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:8529 | feature/home/HomeScreen.kt:1311；feature/dynamic/DynamicScreen.kt:557；feature/dynamic/DynamicDetailScreen.kt:285；feature/article/ArticleDetailScreen.kt:139 | 上游带来 | 核心必需 | 三选一，含「永久隐藏」，删掉会改变核心导航行为 |
| 底栏磨砂 | `bottom_bar_blur_enabled` | `false` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1583 | feature/home/HomeRefreshOverlays.kt:46-61（经 appThemeConfig）；UI：feature/settings/screen/AnimationSettingsScreen.kt:442 | 上游带来 | 可选保留 | 底栏视觉 |
| 底栏搜索按钮 | `bottom_bar_search_enabled` | `usesSideDockSearchDefaults()`（竖直 Dock 时 true，其余 false） | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1588 | feature/home/HomeScreen.kt:1493；feature/home/components/BottomBar.kt:2563-2641 | 上游带来 | 核心必需 | 决定底栏是否提供搜索入口 |
| 搜索图标在底栏中 | `bottom_bar_search_inside_dock` | `false` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1592 | feature/home/components/BottomBar.kt:2643、:2763、:3501、:3576 | 上游带来 | 可选保留 | 底栏搜索的两种形态 |
| 底栏搜索联想 | `bottom_bar_search_panel_enabled` | `false` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1591 | navigation/AppNavigation.kt:643；feature/settings/screen/BottomBarSettingsScreen.kt:253 | 上游带来 | 可选保留 | 点击底栏搜索后是否弹联想面板 |
| 保留首页顶部搜索条 | `keep_home_top_search_with_bottom_search` | `usesSideDockSearchDefaults()` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1593 | feature/home/HomeScreen.kt:1495；feature/home/components/HomeHeader.kt:2108-2115 | 上游带来 | 可选保留 | 顶/底搜索共存开关 |
| （无界面）底栏搜索自动展开 | `bottom_bar_search_auto_expand_mode` | `EXPAND_AT_HOME_TOP(1)` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1599 | feature/home/components/BottomBar.kt:2766、:3502、:4139、:4233 | 上游带来 | 冗余候选 | ②只有底栏读取、无任何设置界面控件：SettingsViewModel 有状态（:125、:478）但没有界面条目，值恒为默认 |
| （无界面）底栏搜索布局模式 | `bottom_bar_search_layout_mode` | `FULL_DOCK(0)` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1601 | feature/home/components/BottomBar.kt:2564-2569、:2767、:3428 | 上游带来 | 冗余候选 | ②同上：只有读取、无界面入口 |
| 滚动时收成当前入口 | `bottom_bar_scroll_compact_enabled` | `true` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1594 | feature/home/components/BottomBar.kt:2650、:2676、:2765、:3499 | 上游带来 | 可选保留 | 底栏随滚动收起 |
| 滚动时合并底栏控件 | `linked_dock_merge_on_scroll_enabled` | `true` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1596 | feature/home/components/BottomBar.kt:2644、:2764；feature/dynamic/DynamicDetailScreen.kt:287；feature/article/ArticleDetailScreen.kt:143 | 上游带来 | 可选保留 | 搜索按钮/评论栏合并行为 |
| 用底栏搜索当前列表 | `list_scoped_search_enabled` | `false` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1597 | navigation/AppNavigation.kt:3104；feature/list/ListScopedSearchPolicy.kt:6-7 | 上游带来 | 可选保留 | 收藏/历史内筛选 |
| 切换时放大图标 | `navigation_icon_cross_scale_enabled` | HomeSettings 映射 `true`（独立 getter 默认 `false`） | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1493 | feature/home/components/BottomBar.kt:2760、:3493、:4131、:4226 | 上游带来 | 可选保留 | 动效细节；注意两处默认值不一致（见疑点清单） |
| 导航栏位置 | `phone_dock_placement` | `Horizontal` | app/src/main/java/com/android/bilix/app/core/store/navigation/NavigationSettingsStore.kt:21 | feature/home/HomeScreen.kt:1137；navigation/AppNavigation.kt:1143-1146；feature/home/components/BottomBar.kt:2382、:2420 | 上游带来 | 可选保留 | 底/左/右竖直 Dock，单手操作强相关 |
| 冷启动默认页 | `startup_bottom_tab_id` | `""`（跟随底栏首位） | app/src/main/java/com/android/bilix/app/core/store/navigation/NavigationSettingsStore.kt:23 | navigation/AppNavigation.kt:1034 | 上游带来 | 可选保留 | 启动落地页 |
| 侧边导航栏 | `tablet_use_sidebar` | 依设备：大屏/折叠屏 `true`，其余 `false` | app/src/main/java/com/android/bilix/app/core/store/navigation/NavigationSettingsStore.kt:145 | feature/home/HomeScreen.kt:1127-1132；navigation/AppNavigation.kt:1150；core/util/NavigationUiPolicy.kt:12-23 | 上游带来 | 核心必需 | 平板/大屏导航形态总闸 |
| 侧边导航栏位置 | `tablet_sidebar_placement` | `Left` | app/src/main/java/com/android/bilix/app/core/store/navigation/NavigationSettingsStore.kt:22 | navigation/AppNavigation.kt:3734 | 上游带来 | 可选保留 | 左/右二选一 |
| （无设置项）侧边栏展开状态 | `sidebar_expanded` | `true` | app/src/main/java/com/android/bilix/app/core/store/navigation/NavigationSettingsStore.kt:146 | feature/home/components/SideBar.kt:109-225、:412-501 | 上游带来 | 冗余候选 | ⑦状态型内部键：侧栏展开/收起状态持久化，不是设置项 |
| 侧边栏账号切换 | `sidebar_account_switcher_enabled` | `true` | app/src/main/java/com/android/bilix/app/core/store/navigation/NavigationSettingsStore.kt:148 | navigation/AppNavigation.kt:3782、:4350 | 上游带来 | 可选保留 | 侧栏底部账号切换按钮 |
| 大屏视频分栏 | `video_companion_enabled` | 见 NavigationSettingsStore 映射 | app/src/main/java/com/android/bilix/app/core/store/navigation/NavigationSettingsStore.kt:123 | navigation/AppNavigation.kt:1167、:1610、:4329、:5360、:6858-6859 | 上游带来 | 可选保留 | 平板/折叠屏双栏播放 |
| （无设置项）大屏分栏比例 | `video_companion_split_fraction` | 见 NavigationSettingsStore 映射 | app/src/main/java/com/android/bilix/app/core/store/navigation/NavigationSettingsStore.kt:124 | 由拖动分界线写入并读取 | 上游带来 | 冗余候选 | ⑦状态型内部键：拖动分界线保存的比例 |
| 分区侧栏位置 | `partition_side_rail_on_right` | `false`（左侧） | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1498 | feature/partition/PartitionScreen.kt:608 | 上游带来 | 可选保留 | 分区页侧栏左右 |
| （无设置项）听视频底栏迁移标记 | `listen_video_bottom_tab_migration_complete` | `false` | app/src/main/java/com/android/bilix/app/core/store/navigation/NavigationSettingsStore.kt:160 | 仅 NavigationSettingsStore 内部迁移判断 | 上游带来 | 冗余候选 | ⑦状态型内部键：一次性迁移标记 |

## E. 动态

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 动态分类（可见性） | `dynamic_tab_visible_tabs` | `all,video,pgc,article` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1508 | feature/dynamic/DynamicScreen.kt:424；UI：feature/settings/ui/SettingsSections.kt:1271-1394 | 上游带来 | 核心必需 | 决定动态页有哪些分类 |
| 动态分类（顺序） | `dynamic_tab_order` | `all,video,pgc,article` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1509 | feature/dynamic/DynamicScreen.kt:426 | 上游带来 | 核心必需 | 决定动态分类顺序 |
| 动态页面布局 | `dynamic_feed_layout_mode` | `WATERFALL(0)` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:9994 | feature/dynamic/DynamicScreen.kt:421 | 上游带来 | 可选保留 | 瀑布流/列表二选一 |
| 动态详情图片展示 | `dynamic_detail_image_layout` | `EXPANDED(0)` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1519 | feature/dynamic/DynamicDetailScreen.kt:229-231 | 上游带来 | 可选保留 | 展开大图/缩略图 |
| 看动态图片时显示文字 | `dynamic_image_preview_text_visible` | `true` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1518 | navigation3/BiliPaiNavDisplayHost.kt:1127 | 上游带来 | 可选保留 | 图文动态默认是否带文字 |
| 显示动态评论提示 | `dynamic_comment_preview_visible` | `false` | app/src/main/java/com/android/bilix/app/core/store/home/DynamicSettingsStore.kt:13 | navigation3/BiliPaiNavDisplayHost.kt:1129 | 上游带来 | 可选保留 | 动态卡片评论摘要 |
| 显示动态UP主头像栏 | `dynamic_up_list_visible` | `true` | app/src/main/java/com/android/bilix/app/core/store/home/DynamicSettingsStore.kt:15 | feature/dynamic/DynamicScreen.kt:506 | 上游带来 | 可选保留 | 动态页顶部头像栏 |
| 浏览动态时收起顶部栏 | `dynamic_top_bar_collapse_on_scroll` | `false` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1521 | feature/dynamic/DynamicScreen.kt:428 | 上游带来 | 可选保留 | 动态顶栏折叠 |
| （无设置项）动态顶栏操作坞折叠 | `dynamic_top_actions_collapsed` | `false` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1523 | feature/dynamic/DynamicScreen.kt:432、:525 | 上游带来 | 冗余候选 | ⑦状态型内部键：页内折叠状态跨启动保持 |
| （无界面）动态页布局方向 | `dynamic_page_layout_direction` | `LEFT(0)` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:9965 | 无任何 feature 调用：getDynamicLayoutDirection / setDynamicLayoutDirection 只存在于 SettingsManager | 上游带来 | 冗余候选 | ②③既无读取点也无界面入口；仅在设置分享定义里出现（SettingsManager.kt:10528） |
| 动态可见性检查（动态反诈） | `dynamic_auto_visibility_check` | `false` | app/src/main/java/com/android/bilix/app/core/store/ContentDisplayPreferences.kt:33 | feature/dynamic/visibility/DynamicVisibilityCheck.kt:78、:82、:85 | 上游带来 | 可选保留 | 发布/转发前匿名检查可见性，隐私相关 |
| 动态侧栏直播用户 | `dynamic_sidebar_live_users_visible` | `true` | app/src/main/java/com/android/bilix/app/core/store/home/DynamicSettingsStore.kt:28 | feature/dynamic/DynamicViewModel.kt:161；feature/dynamic/DynamicScreen.kt:504、:934 | 上游带来 | 可选保留 | 页内开关，个性化 |
| 动态过滤：隐藏转发 | `dynamic_filter_hide_forward` | `false` | app/src/main/java/com/android/bilix/app/core/store/home/DynamicSettingsStore.kt:29 | feature/dynamic/DynamicScreen.kt:263、:323；feature/plugin/QuickContentFilterOverlay.kt:425-426 | 上游带来 | 可选保留 | 内容过滤，真实价值 |
| 动态过滤：隐藏抽奖 | `dynamic_filter_hide_lottery` | `false` | app/src/main/java/com/android/bilix/app/core/store/home/DynamicSettingsStore.kt:30 | 同上 | 上游带来 | 可选保留 | 内容过滤 |
| 动态过滤：隐藏带货 | `dynamic_filter_hide_goods` | `false` | app/src/main/java/com/android/bilix/app/core/store/home/DynamicSettingsStore.kt:31 | 同上 | 上游带来 | 可选保留 | 内容过滤 |
| 动态过滤：隐藏预约 | `dynamic_filter_hide_reserve` | `false` | app/src/main/java/com/android/bilix/app/core/store/home/DynamicSettingsStore.kt:32 | 同上 | 上游带来 | 可选保留 | 内容过滤 |
| 动态过滤：隐藏专栏 | `dynamic_filter_hide_article` | `false` | app/src/main/java/com/android/bilix/app/core/store/home/DynamicSettingsStore.kt:33 | 同上 | 上游带来 | 可选保留 | 内容过滤 |
| 动态过滤：隐藏直播推荐 | `dynamic_filter_hide_live_rcmd` | `false` | app/src/main/java/com/android/bilix/app/core/store/home/DynamicSettingsStore.kt:34 | 同上 | 上游带来 | 可选保留 | 内容过滤 |
| 显示 UP 主页小店标签 | `content.show_member_shop` | `true`（defaultEnabled 仅此项为 true） | core-data/src/main/java/com/android/bilix/app/core/store/ContentDisplaySettings.kt:12 | feature/space/SpaceScreen.kt:1632 | 上游带来 | 可选保留 | UP 主页小店入口显示 |
| 显示动态警告/争议信息 | `content.dynamic_warning` | `false` | core-data/src/main/java/com/android/bilix/app/core/store/ContentDisplaySettings.kt:13 | feature/dynamic/components/DynamicCard.kt:1038-1039 | 上游带来 | 可选保留 | 动态风险提示显示 |
| 屏蔽带货动态 | `content.block_goods_dynamic` | `false` | core-data/src/main/java/com/android/bilix/app/core/store/ContentDisplaySettings.kt:14 | data/repository/GoodsDynamicFilter.kt:96-97 | 上游带来 | 可选保留 | 内容过滤 |
| 屏蔽带货评论 | `content.block_goods_reply` | `false` | core-data/src/main/java/com/android/bilix/app/core/store/ContentDisplaySettings.kt:15 | core-data/.../ContentFilterRules.kt:98、:123（同一 `content_display_prefs` 存储）；data/repository/GoodsReplyFilter.kt:74、:164 | 上游带来 | 可选保留 | 内容过滤，已核实写入与读取同库 |

## F. 搜索

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 显示大家都在搜 | `search_hot_control_visible` | `true` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:4751 | feature/search/SearchScreen.kt:775 → feature/search/SearchLandingUi.kt:411、:444 | 上游带来 | 可选保留 | 搜索落地页分区开关 |
| 显示搜索历史 | `search_history_control_visible` | `true` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:4752 | feature/search/SearchScreen.kt:776 → SearchLandingUi.kt（历史分区渲染） | 上游带来 | 可选保留 | 搜索落地页分区开关 |
| 显示搜索发现 | `search_discover_control_visible` | `true` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:4753 | feature/search/SearchScreen.kt:777 → feature/search/SearchLandingUi.kt:412、:446 | 上游带来 | 可选保留 | 搜索落地页分区开关 |
| （页内开关）热搜开关 | `search_hot_section_enabled` | `true` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1433 | feature/search/SearchScreen.kt:778、:1794 → feature/search/SearchLandingUi.kt:289 | 上游带来 | 冗余候选 | ④与 `search_hot_control_visible` 功能重叠：两者都能让「大家都在搜」消失（一个不渲染分区、一个把分区 enabled 置 false） |
| （页内开关）搜索发现开关 | `search_discover_section_enabled` | `true` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1434 | feature/search/SearchScreen.kt:779、:1799；feature/search/SearchViewModel.kt:258 → feature/search/SearchLandingUi.kt:306 | 上游带来 | 冗余候选 | ④与 `search_discover_control_visible` 功能重叠 |
| 个性化搜索推荐 | `search_suggestions_enabled` | `true` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1435 | feature/search/SearchViewModel.kt:259 | 上游带来 | 可选保留 | 决定用官方推荐还是公开热搜词，涉及网络请求来源 |
| 搜索框推荐词 | `search_default_hint_enabled` | `true` | app/src/main/java/com/android/bilix/app/core/store/SearchHintSettingsStore.kt:9 | feature/search/SearchScreen.kt:746-748 | 上游带来 | 可选保留 | 搜索框提示词显示 |
| 搜索分类栏顺序 | `search_filter_tab_order` | `video,bili_user,media_bangumi,media_ft,live_room,live_user,article,topic,photo` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1507 | feature/search/SearchScreen.kt:752 | 上游带来 | 可选保留 | 搜索结果分类顺序 |
| 搜索历史记录（页内开关） | `search_history_recording_enabled` | `true` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:7962 | feature/search/SearchViewModel.kt:249、:303 | 上游带来 | 核心必需 | 决定是否记录搜索历史，属数据安全项 |
| （已下线）智能流畅优先 | `smart_visual_guard_enabled` | 恒 `false` | app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt:1693 | core/store/SettingsManager.kt:1933（硬编码 false）；feature/home/HomeScreen.kt:935、:2732（硬编码传 false）；feature/settings/SettingsViewModel.kt:1074 toggleSmartVisualGuard 无 UI 调用者 | 上游带来 | 冗余候选 | ③写进去没人读：映射层与调用方都硬编码 false，ViewModel 开关没有任何界面入口 |

## 小结

**总数**：123 个用户可见或曾暴露的设置项/相关键（本域）。

**按档位统计**

| 档位 | 数量 |
|---|---|
| 核心必需 | 18 |
| 可选保留 | 78 |
| 冗余候选 | 27 |

**冗余候选按理由归类**

| 判据 | 数量 | 项目 |
|---|---|---|
| ③ 界面暴露但实际无效果（写进去没人读） | 8 | 封面玻璃徽标、信息玻璃徽标、卡片徽标效果、卡片信息玻璃、顶栏液态玻璃、首页搜索液态玻璃、底栏液态玻璃、智能流畅优先 |
| ⑤ 上游遗留且本项目已有替代实现 | 5 | 旧版推荐流类型、旧版时长徽标、旧版在线人数、旧版顶栏收起开关、旧版顶栏液态玻璃 |
| ⑦ 状态型内部键（不算用户设置项） | 6 | 定位按钮位置、回顶按钮位置、侧边栏展开状态、大屏分栏比例、听视频底栏迁移标记、动态顶栏操作坞折叠 |
| ② 只有一处读取且没有界面价值 | 4 | 顶栏收起方式、底栏搜索自动展开、底栏搜索布局模式、动态页布局方向 |
| ④ 与另一设置项功能重叠 | 3 | 首页顶栏模糊模式（与 `header_blur_enabled`）、热搜开关、搜索发现开关 |
| ① 默认值恒定、没有可调空间 | 1 | 底栏项目颜色（同时命中 ③） |

**界面暴露但无效果 / 只写不读 疑点清单**

1. 液态玻璃三键整体无消费点（③）
   - `top_bar_liquid_glass_enabled`（SettingsManager.kt:1584）、`home_search_liquid_glass_enabled`（:1586）、`bottom_bar_liquid_glass_enabled`（:1587）
   - 证据：`isTopBarLiquidGlassEnabled` / `isHomeSearchLiquidGlassEnabled` / `isBottomBarLiquidGlassEnabled` 三个 HomeSettings 字段在 `app/src/main/java` 全仓 0 命中；只有 SettingsViewModel.kt:450-452 把 Flow 收进状态、OnboardingSettingsGuidePolicy.kt:119 写底栏那一个。
   - 风险提示：并行「顶栏线」会话正在改顶栏相关文件，本条结论可能很快失效，处置前需复核。
2. 卡片玻璃徽标四键被映射层硬编码（③）
   - `home_cover_glass_badges_visible`（:1701）、`home_info_glass_badges_visible`（:1702）、`home_card_badge_effect_mode`（:1703）、`home_card_info_glass_mode`（:1704）
   - 证据：SettingsManager.kt:1937-1940 全部写死 `false` / `OFF`；四个 setter（:4234-4268）在全仓无任何调用者；HomeScreen.kt:2736-2740 与 SearchScreen.kt:809 读取但值恒定。
3. 智能流畅优先已下线但仍可写（③）
   - `smart_visual_guard_enabled`（:1693）：SettingsManager.kt:1933 硬编码 `false`，HomeScreen.kt:935 与 :2732 硬编码传 `false`，SettingsViewModel.kt:1074 的 `toggleSmartVisualGuard` 无 UI 调用者。
4. 底栏项目颜色：只有读取链路、没有任何写入入口（①＋③）
   - `bottom_bar_item_colors`（:1748）：读取点 HomeScreen.kt:1032、AppNavigation.kt:1140/3766、AppNavigationBottomChrome.kt:228/440/486；`setBottomBarItemColor`（:8849）与 `getBottomBarItemColors`（:5521）在 `app/src/main` 无任何调用者，值恒为空映射。仍被列进设置分享定义（:10509），导入可写入。
5. 动态页布局方向：既无读取也无界面（②③）
   - `dynamic_page_layout_direction`（:9965）：`getDynamicLayoutDirection` / `setDynamicLayoutDirection`（:9982-9990）在全仓无 feature 调用者；仅出现在设置分享定义（:10528）。
6. 顶栏收起方式：无界面入口（②）
   - `home_bar_hide_type`（:1578）：只在 HomeScreen.kt:1565 → HomeScrollCoordinator.kt:162-184 读取，`setHomeBarHideType` 无调用者。
7. 底栏搜索两个模式：无界面控件（②）
   - `bottom_bar_search_auto_expand_mode`（:1599）、`bottom_bar_search_layout_mode`（:1601）：只在 BottomBar.kt 读取；SettingsViewModel.kt:125-127、:478-479 有状态但设置界面没有任何条目（SettingsAdditionalDirectory 与 BottomBarSettingsScreen 均无）。
8. 搜索页双开关重叠（④）
   - `search_hot_section_enabled`（:1433）vs `search_hot_control_visible`（:4751）；`search_discover_section_enabled`（:1434）vs `search_discover_control_visible`（:4753）。
   - 证据：SearchScreen.kt:775-779 同时 collect 两套；SearchLandingUi.kt:411-412 用 `showHotSection/showDiscoverSection` 决定是否渲染分区，:289/:306 用 `hotSearchEnabled/discoverSectionEnabled` 决定分区是否 enabled。
9. 默认值不一致（非冗余，但需留意）
   - `navigation_icon_cross_scale_enabled`（:1493）：独立 getter 默认 `false`（:4740），HomeSettings 映射默认 `true`（:1841-1842）。实际渲染走 HomeSettings，但两处默认值不一致。

**未覆盖 / 边界说明**

- 首页壁纸（`home_wallpaper_*`）与「卡片背景模糊」入口在「动效与反馈」页，归外观/动效域，本文只列了与首页卡片直接相关的部分。
- 设置根页（SettingsScreen.kt）只含分类入口与搜索入口，无可调项；`SettingsDiscoveryPolicy.kt` 的「隐藏亮点」与场景配方属引导内容，不是设置项。
- 本域未发现任何「本项目新增」key；123 个 key 在 731b76b40 全部命中。

### 4.5 其余杂项（通知、权限、隐私、插件、下载、更新、诊断等）

# 05 · 其余杂项 设置项盘点

**覆盖范围**：通知/消息、自定义推送、权限、隐私与遥测、网络代理、插件、手柄、键盘快捷键、登录页、提示与设置引导、黑名单、内容过滤与评论检测历史、应用更新与镜像、WebDAV 与本地备份、缓存清理、关于页、折叠屏诊断、性能采集，以及 16 个独立设置 store 与 app-tv / app-wear 形态专属设置。

**判定方法**：上游尖端 `731b76b40` 是本仓库 main 的祖先。key 级用 `git grep -F "<key>" 731b76b40 -- '*.kt'` 判定；独立 store 用 `git cat-file -e 731b76b40:<上游同名路径>` 判定。本域共抽查 132 个 key 字面量与 32 个文件（另加 app-tv / app-wear 各 1 个），**全部在上游命中**，因此来源列全为「上游带来」；未做逐字节行为比对，若某项默认值或语义被本项目改过，本表不体现。

**路径简写**：`A/` = `app/src/main/java/com/android/bilix/app/`；`D/` = `core-data/src/main/java/com/android/bilix/app/`；`N/` = `network-core/src/main/java/com/android/bilix/app/`；`TV/` = `app-tv/src/main/java/com/android/bilix/app/tv/`。多键共用的 DataStore / SharedPreferences 文件名写在 key 前。

**未列行的页面**（只读展示或会话内状态，不落任何持久化 key）：PermissionSettingsScreen、LoginActivitySettingsScreen、SpacePrivacySettingsScreen（15 个开关直接同步 B 站服务端，见 `A/feature/settings/SpacePrivacyPolicy.kt:9`）、FoldableUnfoldDiagnosticsSheet、BlockedListScreen、ContentFilterHistoryScreen、CommentFraudHistoryScreen、PerformanceCaptureSection。app-wear 无任何设置项（`app-wear/.../WearRemoteActivity.kt` 无 SharedPreferences / DataStore / SettingsManager 调用）。

## 1. 消息与通知

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 消息通知总开关 | `message_notification_settings` / `enabled` | false | A/feature/message/notification/MessageNotificationSettingsStore.kt:31 | A/feature/settings/screen/MessageNotificationSettingsScreen.kt:260 开关；同 store:47 getSettings 读取、:82 setEnabled | 上游带来 | 核心必需 | 决定是否接收全部消息推送，关闭即停用整条通知链路 |
| 前台新消息提示 | `foreground_toast` | true | MessageNotificationSettingsStore.kt:42 | MessageNotificationSettingsScreen.kt:293 开关；同 store:120 setForegroundToastEnabled | 上游带来 | 可选保留 | 前台不打扰，低频但有真实价值 |
| 通知模式（省电 / 更及时） | `mode` | POWER_SAVING | MessageNotificationSettingsStore.kt:32 | MessageNotificationSettingsScreen.kt:308 单选；同 store:87 setMode | 上游带来 | 核心必需 | 决定后台轮询与常驻策略，直接影响耗电与及时性 |
| 私信通知 | `private_msg` | true | MessageNotificationSettingsStore.kt:34 | MessageNotificationSettingsScreen.kt:349 开关 | 上游带来 | 可选保留 | 接收范围细项 |
| 回复通知 | `reply` | true | MessageNotificationSettingsStore.kt:35 | MessageNotificationSettingsScreen.kt:367 开关 | 上游带来 | 可选保留 | 接收范围细项 |
| @我通知 | `at_me` | true | MessageNotificationSettingsStore.kt:36 | MessageNotificationSettingsScreen.kt:385 开关 | 上游带来 | 可选保留 | 接收范围细项 |
| 收到的赞通知 | `like_me` | true | MessageNotificationSettingsStore.kt:37 | MessageNotificationSettingsScreen.kt:403 开关 | 上游带来 | 可选保留 | 接收范围细项 |
| 系统通知 | `system_notice` | true | MessageNotificationSettingsStore.kt:38 | MessageNotificationSettingsScreen.kt:421 开关 | 上游带来 | 可选保留 | 接收范围细项 |
| 动态更新通知 | `dynamic` | true | MessageNotificationSettingsStore.kt:40 | MessageNotificationSettingsScreen.kt:439 开关 | 上游带来 | 可选保留 | 接收范围细项 |
| 直播提醒 | `live` | true | MessageNotificationSettingsStore.kt:41 | MessageNotificationSettingsScreen.kt:457 开关 | 上游带来 | 可选保留 | 接收范围细项 |
| 常驻通知 | `resident` | false | MessageNotificationSettingsStore.kt:33 | MessageNotificationSettingsScreen.kt:478 开关；同 store:92 setResidentEnabled | 上游带来 | 可选保留 | 后台保活能力，耗电相关但对及时性有真实价值 |
| 旧版消息中心总开关（仅内部） | `msg_center` | 无默认，读取即迁移并删除 | MessageNotificationSettingsStore.kt:39 | 同 store:52-63 一次性迁移写入 5 个细项键后 remove | 上游带来 | 冗余候选 ⑦ | 状态型内部键，已被 5 个细项键取代，迁移后不再写入 |
| 禁用收到的赞 | `disable_likes` | false | A/core/store/MessageCenterPreferences.kt:23 | A/feature/message/MessageAuxiliaryPages.kt:205 开关；A/data/repository/MessageRepository.kt:160 读取 | 上游带来 | 可选保留 | 关闭消息页赞入口与未读提醒 |
| 动态未读标记形态（隐藏/红点/数字） | `dynamic_badge_mode` | NUMBER(2) | MessageCenterPreferences.kt:24 | MessageAuxiliaryPages.kt:208 选择、:299 写入；A/navigation/AppNavigation.kt:2873 读取 | 上游带来 | 可选保留 | 底栏动态入口未读形态 |
| 消息未读标记形态（隐藏/红点/数字） | `message_badge_mode` | NUMBER(2) | MessageCenterPreferences.kt:25 | MessageAuxiliaryPages.kt:209 选择、:300 写入；A/feature/home/HomeScreen.kt:347 读取 | 上游带来 | 可选保留 | 首页顶栏消息入口未读形态 |

## 2. 自定义推送（`custom_push_settings`）

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 接收通道（关闭 / UnifiedPush / FCM 中转） | `mode` | DISABLED | A/core/push/PushConfigStore.kt:41 | A/feature/settings/screen/CustomPushSettingsScreen.kt:313 单选；PushConfigStore.kt:80 setMode | 上游带来 | 核心必需 | 自建推送总闸，决定是否注册分发器或拉取 FCM Token |
| 允许明文调试 | `allow_plaintext` | false | PushConfigStore.kt:42 | CustomPushSettingsScreen.kt:489 开关；PushConfigStore.kt:85 setAllowPlaintext | 上游带来 | 冗余候选 ⑥ | 纯联调开关，界面自述「仅建议在可信内网临时联调」，默认关闭且强制拒绝明文包 |
| UnifiedPush 分发器 | `up_distributor` | 空串 | PushConfigStore.kt:43 | CustomPushSettingsScreen.kt:330 选择；PushConfigStore.kt:91 setUnifiedPushDistributor | 上游带来 | 可选保留 | 选择接收分发器，切换即清空旧端点 |
| UnifiedPush 实例令牌（仅内部） | `up_instance_token` | 首次自动生成 UUID | PushConfigStore.kt:44 | PushConfigStore.kt:66 ensureInitialized 生成 | 上游带来 | 冗余候选 ⑦ | 注册凭据，用户不可调 |
| 推送端点（Endpoint） | `up_endpoint` | 空串 | PushConfigStore.kt:45 | CustomPushSettingsScreen.kt:377 显示/复制；PushConfigStore.kt:99 setUnifiedPushEndpoint | 上游带来 | 可选保留 | 注册结果，用户需复制到自建服务端 |
| FCM 设备 Token | `fcm_token` | 空串 | PushConfigStore.kt:46 | CustomPushSettingsScreen.kt:416 显示/获取；PushConfigStore.kt:105 setFcmToken | 上游带来 | 可选保留 | 同上 |
| 中转网关地址（可选） | `fcm_relay_url` | 空串 | PushConfigStore.kt:47 | CustomPushSettingsScreen.kt:443 编辑弹窗；PushConfigStore.kt:110 setFcmRelayUrl | 上游带来 | 可选保留 | 自建 Worker 地址，导出配置时带入 |
| AES-256-GCM 共享密钥（仅内部） | `wrapped_secret` | 首次自动生成 | PushConfigStore.kt:48 | CustomPushSettingsScreen.kt:465 复制、:478 重置；PushConfigStore.kt:117 rotateSecretKey | 上游带来 | 冗余候选 ⑦ | Keystore 包裹的凭据，非可调设置 |
| 最近事件 ID 滑动窗口（仅内部） | `recent_event_ids` | 空数组 | PushConfigStore.kt:49 | PushConfigStore.kt:129 isDuplicateAndRecord 去重 | 上游带来 | 冗余候选 ⑦ | 去重状态，上限 50 条 |
| 最近接收记录 | `delivery_logs` | 空数组 | PushConfigStore.kt:50 | CustomPushSettingsScreen.kt:551 列表、:560 清空 | 上游带来 | 可选保留 | 自建推送唯一的排查手段，界面可清空 |

## 3. 权限、隐私与遥测

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 无痕模式（开启后不再新增播放和搜索历史） | `privacy_mode_enabled` | false | A/core/store/SettingsManager.kt:7935 | A/feature/settings/ui/SettingsSections.kt:1672 开关；SettingsManager.kt:7953 同步 SharedPreferences 并通知磁贴 | 上游带来 | 核心必需 | 直接决定账号数据是否写入，磁贴与多处同步读取 |
| 隐私内容身份认证 | `privacy_content_authentication_enabled` | false | SettingsManager.kt:7936 | SettingsSections.kt:1683 开关；SettingsManager.kt:7984 读取 | 上游带来 | 可选保留 | 收藏、历史等页面前置系统认证 |
| 链接预览 | `link_preview_enabled` | true | SettingsManager.kt:7939 | SettingsSections.kt:1705 开关；SettingsManager.kt:7941 读取 | 上游带来 | 可选保留 | 外链预览开关 |
| 历史页阅读与观看统计 | `subscription_recap_enabled` | false | SettingsManager.kt:6959 | SettingsSections.kt:1696 开关、:1700 写入；SettingsManager.kt:6973 读取 | 上游带来 | 可选保留 | 历史页统计模块 |
| 遥测与数据收集（总开关） | 组合键 `crash_tracking_enabled` + `analytics_enabled` | false / DEFAULT_ANALYTICS_ENABLED | SettingsManager.kt:7787、7847 | SettingsSections.kt:1528 总开关同时写两个键；:1542、:1553 分项 | 上游带来 | 核心必需 | 隐私合规总闸，写入即同步 SharedPreferences 供 Application 冷启动读取 |
| 崩溃追踪 | `crash_tracking_enabled` | false | SettingsManager.kt:7787 | SettingsSections.kt:1542 开关；SettingsManager.kt:7813 同步 `crash_tracking` SP | 上游带来 | 可选保留 | 与总开关联动，单独可关 |
| 使用分析 | `analytics_enabled` | DEFAULT_ANALYTICS_ENABLED | SettingsManager.kt:7847 | SettingsSections.kt:1553 开关；SettingsManager.kt:7852 同步 `analytics_tracking` SP | 上游带来 | 可选保留 | 与总开关联动，单独可关 |
| 显示大家都在搜 | `search_hot_control_visible` | true | SettingsManager.kt:4751 | SettingsSections.kt:1413 开关；A/feature/search/SearchScreen.kt:775 读取 | 上游带来 | 可选保留 | 搜索页分区展示控制 |
| 显示搜索历史 | `search_history_control_visible` | true | SettingsManager.kt:4752 | SettingsSections.kt:1414 开关；SearchScreen.kt:776 读取 | 上游带来 | 可选保留 | 搜索页分区展示控制 |
| 显示搜索发现 | `search_discover_control_visible` | true | SettingsManager.kt:4753 | SettingsSections.kt:1415 开关；SearchScreen.kt:777 读取 | 上游带来 | 可选保留 | 搜索页分区展示控制 |
| 搜索框推荐词 | `search_default_hint_enabled` | true | A/core/store/SearchHintSettingsStore.kt:9 | SettingsSections.kt:1436 开关；A/feature/search/SearchScreen.kt:747 读取 | 上游带来 | 可选保留 | 搜索框提示形态 |
| 个性化搜索推荐 | `search_suggestions_enabled` | true | SettingsManager.kt:1435 | SettingsSections.kt:1447 开关；A/feature/search/SearchViewModel.kt:259 读取 | 上游带来 | 可选保留 | 官方推荐 vs 公开热搜 |
| 记录搜索历史 | `search_history_recording_enabled` | true | SettingsManager.kt:7962 | A/feature/search/SearchViewModel.kt:223 读取、:303 写入 | 上游带来 | 可选保留 | 写入同时同步 `privacy_mode` SP；界面在搜索页（不在本域文件范围） |
| 网络代理（总开关） | `network_proxy_prefs` / `enabled` | false | D/core/store/NetworkProxyStore.kt:16 | SettingsSections.kt:1474 开关；NetworkProxyStore.kt:52 save | 上游带来 | 核心必需 | 影响应用内全部网络请求（播放始终直连） |
| 代理主机 | `host` | 空串 | NetworkProxyStore.kt:17 | SettingsSections.kt:1490 弹窗入口、:2043 主机输入 | 上游带来 | 核心必需 | 代理生效必需 |
| 代理端口 | `port` | 空串 | NetworkProxyStore.kt:18 | SettingsSections.kt:2048 端口输入 | 上游带来 | 核心必需 | 代理生效必需 |
| 仅指定域名走代理 | `route_mode` | GLOBAL | NetworkProxyStore.kt:19 | SettingsSections.kt:2078 开关（切到 SPLIT） | 上游带来 | 可选保留 | 分流策略 |
| 代理域名（每行一个） | `proxied_domains` | 空集合 | NetworkProxyStore.kt:20 | SettingsSections.kt:2094 域名输入 | 上游带来 | 可选保留 | 仅 SPLIT 模式生效 |

## 4. 插件（`plugin_prefs`）

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 插件启用开关（每个插件一个） | `plugin_enabled_$pluginId` | false | A/core/plugin/PluginStore.kt:39 | PluginStore.kt:55 setEnabled；A/app/PureApplication.kt:596-611 注册全部内置插件；A/feature/settings/screen/PluginsScreen.kt 卡片开关 | 上游带来 | 核心必需 | 决定空降助手、去广告、弹幕增强等插件是否生效 |
| 插件配置 JSON | `plugin_config_$pluginId` | 无 | PluginStore.kt:83 | A/feature/plugin/GamepadControlPlugin.kt:110 读取、:140 写入 | 上游带来 | 可选保留 | 各插件自有配置，手柄配置也存这里 |
| 插件运行期数据（仅内部） | `plugin_data_${pluginId}_$name` | 无 | PluginStore.kt:113 | PluginStore.kt:122 setDataJson | 上游带来 | 冗余候选 ⑦ | 插件自用数据，非用户设置 |
| 显示插件生效提示 | `effect_match_hints_enabled` | false | PluginStore.kt:25 | PluginsScreen.kt:1357 开关、:1383 写入；PluginStore.kt:67 读取 | 上游带来 | 可选保留 | 命中去广告/过滤时是否提示 |
| JS 插件参数（仅内部） | `bilipai_js_plugin_params`（SharedPreferences） | 无 | A/feature/plugin/js/BiliPaiJsPluginContentScreen.kt:990 | 同文件:1004 写入；A/core/plugin/feed/FeedSourceCatalog.kt:87 读取 | 上游带来 | 冗余候选 ⑦ | 插件参数存储，非用户设置项 |

## 5. 手柄（`GamepadConfig`，整体存于 `plugin_config_gamepad_control`）

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 启用手柄全局控制 | `plugin_enabled_gamepad_control` | false | A/core/plugin/PluginStore.kt:39（按 pluginId 拼键） | A/feature/settings/screen/GamepadControlSettingsScreen.kt:208 开关 | 上游带来 | 可选保留 | 手柄总闸，未开启时其余项全部置灰 |
| 按键图标与适配方案 | `controllerProfileOverride` | AUTO | A/core/input/gamepad/GamepadAxisNormalizer.kt:289 | GamepadControlSettingsScreen.kt:267 选择；GamepadControlPlugin.kt:140 落盘 | 上游带来 | 可选保留 | 手柄型号识别覆盖 |
| 互换确认与返回键 | `swapConfirmBack` | false | GamepadAxisNormalizer.kt:291 | GamepadControlSettingsScreen.kt:282 开关 | 上游带来 | 可选保留 | 日式手柄习惯 |
| Nintendo Switch 手柄自动适配 A/B | `autoSwapSwitchConfirmBack` | true | GamepadAxisNormalizer.kt:293 | GamepadControlSettingsScreen.kt:297 开关 | 上游带来 | 可选保留 | 特定手柄适配 |
| 隐藏底部键位显示 | `showLegendHud` | false | GamepadAxisNormalizer.kt:277 | GamepadControlSettingsScreen.kt:313 开关 | 上游带来 | 可选保留 | 底部提示条显隐 |
| 虚拟光标尺寸 | `cursorSize` | MEDIUM | GamepadAxisNormalizer.kt:297 | GamepadControlSettingsScreen.kt:345 选择 | 上游带来 | 可选保留 | 光标外观 |
| 虚拟光标颜色主题 | `cursorColorStyle` | CLASSIC_WHITE | GamepadAxisNormalizer.kt:299 | GamepadControlSettingsScreen.kt:370 选择 | 上游带来 | 可选保留 | 光标外观 |
| 光标悬停卡片高亮 | `hoverHighlightEnabled` | true | GamepadAxisNormalizer.kt:279 | GamepadControlSettingsScreen.kt:394 开关 | 上游带来 | 可选保留 | 悬浮反馈 |
| 触屏与静止自动隐藏光标 | `autoHideCursor` + `hideCursorOnTouch` | true / true | GamepadAxisNormalizer.kt:281、283 | GamepadControlSettingsScreen.kt:405 开关同时写两个字段（:413） | 上游带来 | 可选保留 | 一个开关控制两个字段，二者不构成重复设置 |
| 默认操控模式（智能光标 / 焦点导航） | `defaultMode` | CURSOR | GamepadAxisNormalizer.kt:267 | GamepadControlSettingsScreen.kt:453 选择 | 上游带来 | 可选保留 | 模式默认值，随时可按键切换 |
| 左摇杆光标灵敏度 | `cursorSensitivity` | 1.0f | GamepadAxisNormalizer.kt:269 | GamepadControlSettingsScreen.kt:469 滑杆 | 上游带来 | 可选保留 | 手感 |
| 右摇杆滚动速度 | `scrollSensitivity` | 1.0f | GamepadAxisNormalizer.kt:271 | GamepadControlSettingsScreen.kt:478 滑杆 | 上游带来 | 可选保留 | 手感 |
| 摇杆防漂移死区 | `stickDeadzone` | 0.15f | GamepadAxisNormalizer.kt:273 | GamepadControlSettingsScreen.kt:487 滑杆 | 上游带来 | 可选保留 | 硬件适配 |
| 反转右摇杆滚动方向 | `invertRightStickScroll` | false | GamepadAxisNormalizer.kt:287 | GamepadControlSettingsScreen.kt:497 开关 | 上游带来 | 可选保留 | 手感 |
| 播放页手柄快捷操控 | `playerShortcutsEnabled` | true | GamepadAxisNormalizer.kt:285 | GamepadControlSettingsScreen.kt:512 开关 | 上游带来 | 可选保留 | 播放页专属操控 |
| 按住右扳机倍速档位 | `rtBoostSpeed` | 2.0f | GamepadAxisNormalizer.kt:275 | GamepadControlSettingsScreen.kt:539 选择 | 上游带来 | 可选保留 | 播放操控 |
| 快进 / 快退步长 | `seekStepSeconds` | 10 秒 | GamepadAxisNormalizer.kt:295 | GamepadControlSettingsScreen.kt:558 选择 | 上游带来 | 可选保留 | 播放操控 |
| 自定义键位（按操作槽位） | `customBindings` | 空 Map | GamepadAxisNormalizer.kt:301 | GamepadControlSettingsScreen.kt:569 起录制、:613 恢复默认键位、:617 恢复默认配置 | 上游带来 | 可选保留 | 手柄深度用户的高频项 |

## 6. 键盘快捷键、提示与设置搜索

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 自定义键盘快捷键（全部槽位） | `custom_keyboard_shortcuts_v1` | 空（用内置默认） | A/core/store/KeyboardShortcutStore.kt:17 | A/feature/settings/screen/KeyboardShortcutsSettingsScreen.kt:287 保存、:253 导入、:267 全部重置；A/MainActivity.kt:2764 读取 | 上游带来 | 可选保留 | 外接键盘用户高频项；单一 JSON 键承载全部槽位 |
| 显示配方与玩法引导 | `settings_recipe_guides_enabled` | true | A/core/store/SettingsManager.kt:1513 | A/feature/settings/screen/TipsSettingsScreen.kt:242 写入；A/feature/settings/SettingsSceneRecipesSection.kt:87、211、474 读取 | 上游带来 | 可选保留 | 设置页引导总开关，与「个性化」定位相关 |
| 设置搜索历史（仅内部数据） | `settings_search_history` | 空数组 | A/core/store/SettingsSearchHistoryStore.kt:16 | A/feature/settings/SettingsViewModel.kt:285 读取、:290 记录、:303 清空 | 上游带来 | 冗余候选 ⑦ | 搜索历史数据（上限 20），非设置项但用户可见可清空 |

## 7. 应用更新与镜像

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 自动检查更新 | `auto_check_app_update` | true | SettingsManager.kt:7848 | A/feature/settings/ui/SettingsSections.kt:2392 开关；A/MainActivity.kt:1409 读取 | 上游带来 | 可选保留 | 启动时是否请求更新 |
| 更新渠道（正式版 / 测试版） | `app_update_channel` | STABLE(0) | SettingsManager.kt:7862 | SettingsSections.kt:2404 单选；MainActivity.kt:1410 读取 | 上游带来 | 可选保留 | 决定是否检测预发布版本 |
| 更新镜像加速开关 | `app_update_mirror_enabled` | false | SettingsManager.kt:7863 | SettingsSections.kt:2460 开关；SettingsManager.kt:7914 同步写入 GithubMirrorStore | 上游带来 | 可选保留 | 国内下载更新包的可选加速 |
| 镜像源（GHFast / GH-Proxy / HiWiki / 自定义） | `app_update_mirror` | GHFAST | SettingsManager.kt:7864 | SettingsSections.kt:2476 单选；N/core/network/policy/GithubMirrorPolicy.kt:5 枚举 | 上游带来 | 可选保留 | 镜像节点选择 |
| 自定义镜像前缀 | `app_update_custom_mirror` | 空串 | SettingsManager.kt:7865 | SettingsSections.kt:2502 弹窗；A/feature/settings/update/AppUpdateDialogHost.kt:136 写入 | 上游带来 | 可选保留 | 自建镜像 |
| GitHub 镜像同步缓存（仅内部） | `github_mirror_prefs` / `enabled`·`source`·`custom_prefix` | false / GHFAST / 空串 | D/core/store/GithubMirrorStore.kt:17-19 | SettingsManager.kt:7914、7921、7930 写入；A/app/PureApplication.kt:426 初始化 | 上游带来 | 冗余候选 ⑦ | 与上面三项同值的 SharedPreferences 镜像，仅供 OkHttp 拦截器同步读取，无独立界面 |
| 本次更新说明历史（仅内部） | `update_highlights_last_version` | 0 | A/core/store/UpdateHighlightsStore.kt:13 | A/feature/settings/highlights/UpdateHighlightsHost.kt:147 prepare | 上游带来 | 冗余候选 ⑦ | 安装本地状态，导出设置时排除 |
| 待展示更新亮点 ID（仅内部） | `update_highlights_pending_ids` | 空集合 | UpdateHighlightsStore.kt:14 | UpdateHighlightsHost.kt:184、200、225 markPresented | 上游带来 | 冗余候选 ⑦ | 同上 |
| 已展示更新亮点 ID（仅内部） | `update_highlights_handled_ids` | 空集合 | UpdateHighlightsStore.kt:15 | 同上 | 上游带来 | 冗余候选 ⑦ | 同上 |

## 8. WebDAV 备份、本地备份与设置分享

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 每天自动备份 | `webdav_backup_prefs` / `webdav_enabled` | false | A/feature/settings/webdav/WebDavBackupStore.kt:28 | A/feature/settings/webdav/WebDavBackupScreen.kt:235 开关；A/feature/settings/webdav/WebDavAutoBackupWorker.kt:22 读取 | 上游带来 | 可选保留 | 决定是否注册 24 小时周期任务 |
| 服务器 | `webdav_base_url` | 空串 | WebDavBackupStore.kt:24 | WebDavBackupScreen.kt:246 入口；A/feature/settings/webdav/WebDavBackupViewModel.kt:59 保存 | 上游带来 | 核心必需 | 备份目标，缺失则自动备份不调度 |
| 用户名 | `webdav_username` | 空串 | WebDavBackupStore.kt:25 | WebDavBackupScreen.kt:257 编辑弹窗 | 上游带来 | 核心必需 | 备份目标凭据 |
| 密码 | `webdav_password` | 空串 | WebDavBackupStore.kt:26 | WebDavBackupScreen.kt:257 同一编辑弹窗 | 上游带来 | 核心必需 | 数据安全相关 |
| 云端文件夹 | `webdav_remote_dir` | DEFAULT_WEBDAV_REMOTE_DIR | WebDavBackupStore.kt:27 | WebDavBackupScreen.kt:268 编辑弹窗 | 上游带来 | 可选保留 | 远端路径 |
| 自动保留份数 | `webdav_max_remote_backups` | DEFAULT_WEBDAV_MAX_REMOTE_BACKUPS（0..100） | WebDavBackupStore.kt:29 | WebDavBackupScreen.kt:279 弹窗；WebDavBackupViewModel.kt:77 写入 | 上游带来 | 可选保留 | 远端快照轮转 |
| 备份范围（设置 / 插件 / 个人数据） | 无持久化键（ViewModel 会话状态） | 三项全选 | A/feature/settings/webdav/WebDavBackupViewModel.kt:21 | WebDavBackupScreen.kt:174、183、192 开关；ViewModel:97、149、228 读取 | 上游带来 | 冗余候选 ③ | 选择不落盘，重开页面即恢复全选，跨会话无效果 |
| 导出附带设备信息 | 无持久化键（ViewModel 会话状态） | true | A/feature/settings/share/SettingsShareViewModel.kt:24 | A/feature/settings/share/SettingsShareScreen.kt:180 开关；ViewModel:100、130 读取 | 上游带来 | 冗余候选 ③ | 同上，不落盘，仅本次导出有效 |

## 9. 缓存清理

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 自动清理缓存（从不 / 每周 / 每月） | `auto_cache_clear_interval_days` | NEVER(0) | SettingsManager.kt:1755 | SettingsSections.kt:1872 单选；A/core/util/CacheUtils.kt:88 读取 | 上游带来 | 可选保留 | 启动时按周期清理可重下缓存 |
| 缓存容量上限 | `auto_cache_clear_threshold_gb` | 5（1..20） | SettingsManager.kt:1756 | SettingsSections.kt:1888 滑杆；CacheUtils.kt:89 读取 | 上游带来 | 可选保留 | 容量触发清理 |
| 上次自动清理时间（仅内部） | `last_auto_cache_clear_at` | 0 | SettingsManager.kt:1757 | CacheUtils.kt:90 读取、:111 写入 | 上游带来 | 冗余候选 ⑦ | 状态型内部键 |

## 10. 关于页

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 关于页背景模式（默认渐变/跟随主题/自定义/纯色） | `about_miuix_background_mode` | DEFAULT | A/core/store/AboutAppearanceStore.kt:26 | A/feature/settings/ui/AboutBackgroundEditor.kt:57 读取、:138 单选、:68 保存 | 上游带来 | 可选保留 | 关于页个性化 |
| 关于页背景顶部色 | `about_miuix_background_top` | 0xFFC5B8F5 | AboutAppearanceStore.kt:27 | AboutBackgroundEditor.kt:68 保存 | 上游带来 | 可选保留 | 自定义配色 |
| 关于页背景底部色 | `about_miuix_background_bottom` | 0xFFF6D3E6 | AboutAppearanceStore.kt:28 | AboutBackgroundEditor.kt:68 保存 | 上游带来 | 可选保留 | 自定义配色 |
| 关于页背景光晕色 | `about_miuix_background_glow` | 0xFFD9E5FC | AboutAppearanceStore.kt:29 | AboutBackgroundEditor.kt:68 保存 | 上游带来 | 可选保留 | 自定义配色 |
| 关于页卡片圆角（四角） | `about_md3_card_top_start` / `_top_end` / `_bottom_start` / `_bottom_end` | 0 | A/core/store/AboutCardShapeStore.kt:17-20 | A/feature/settings/ui/AboutCardShapeEditor.kt:59 读取、:72 保存 | 上游带来 | 可选保留 | 关于页个性化 |
| 蜂窝页显示开发者详情 | `about_honeycomb_show_developer_details` | false | AboutAppearanceStore.kt:31 | A/feature/settings/ui/AboutDevelopersHoneycomb.kt:712 读取、:929 写入 | 上游带来 | 可选保留 | 关于页细节展示 |
| 趣味彩蛋 | `easter_egg_enabled` | false | SettingsManager.kt:8876 | SettingsSections.kt:2437 开关；A/feature/video/viewmodel/VideoEngagementViewModel.kt:589 读取 | 上游带来 | 可选保留 | 刷新/点赞/投币/搜索的趣味提示 |
| 关于页头图高度 | 无持久化键 | — | A/feature/settings/screen/SettingsScreen.kt:1290 | 同文件:1310 回写；A/feature/settings/ui/MiuixAboutContent.kt:262 onSizeChanged | 上游带来 | 冗余候选 ③ | 仅用于滚动淡出计算，不落盘，用户无法调节 |

## 11. 诊断与性能采集

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 详细运行日志 | `enhanced_diagnostic_logging_enabled` | false | SettingsManager.kt:7788 | SettingsSections.kt:1935 开关（带同意弹窗）；SettingsManager.kt:7821 读取并同步 SP | 上游带来 | 可选保留 | 本地排查日志，上限 256KB，不上传 |
| 进程内存悬浮窗 | `diagnostics_process_memory_overlay` | false | A/core/store/ProcessMemoryOverlayPreferences.kt:10 | A/feature/settings/diagnostics/ProcessMemoryScreen.kt:154 开关；A/core/performance/ProcessMemoryOverlay.kt:51 读取 | 上游带来 | 冗余候选 ⑥ | 纯诊断悬浮窗；进程内存页本身已提供同等信息 |
| 性能采集开关 | 无持久化键（会话内状态） | false | A/feature/settings/diagnostics/PerformanceCaptureSection.kt:83 | A/core/performance/PerformanceCapture.kt:41 状态对象 | 上游带来 | 冗余候选 ⑥ | 采集状态不落盘，退出即结束；属诊断用途 |
| 折叠屏展开诊断 | 无持久化键 | — | A/feature/settings/screen/FoldableUnfoldDiagnosticsSheet.kt:252 | 同文件:269 探针状态 | 上游带来 | 冗余候选 ⑥ | 只读传感器探针，无可调项 |

## 12. 内容显示（ContentDisplayPreferences）

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 列表图片质量 | `content_list_image_quality` | 0（原图） | A/core/store/ContentDisplayPreferences.kt:26 | A/feature/settings/ContentDisplayPreferencesUi.kt:77 单选；A/core/util/BiliImageQualityInterceptor.kt:29 读取 | 上游带来 | 核心必需 | 直接影响流量与封面呈现 |
| 大图预览质量 | `content_preview_image_quality` | 0（原图） | ContentDisplayPreferences.kt:27 | ContentDisplayPreferencesUi.kt:92 单选；同上拦截器 | 上游带来 | 可选保留 | 仅影响打开大图时的质量 |
| 深色主题图片压暗 | `content_dark_image_dim_percent` | 0 | ContentDisplayPreferences.kt:28 | ContentDisplayPreferencesUi.kt:103 单选；A/core/ui/components/ContentDisplayLocals.kt:20 读取 | 上游带来 | 可选保留 | 深色观感 |
| 滚动反馈手感（标准/稳重/灵动） | `scroll_feedback_preset` | STANDARD(0) | ContentDisplayPreferences.kt:29 | ContentDisplayPreferencesUi.kt:162 单选；A/MainActivity.kt:1439 读取 | 上游带来 | 可选保留 | 手感 |
| 记住播放器临时调整 | `remember_player_adjustments` | true | ContentDisplayPreferences.kt:30 | ContentDisplayPreferencesUi.kt:214 开关；SettingsManager.kt:3666、9756 读取 | 上游带来 | 可选保留 | 倍速/比例/后台播放是否跨视频保留 |
| 播放器旋转灵敏度 | `player_rotation_sensitivity` | 0 | ContentDisplayPreferences.kt:31 | ContentDisplayPreferencesUi.kt:235 单选；A/feature/bangumi/BangumiPlayerScreen.kt:302 读取 | 上游带来 | 可选保留 | 手势灵敏度 |
| 播放器控件自动隐藏时长 | `player_controls_timeout_seconds` | 0 | ContentDisplayPreferences.kt:32 | ContentDisplayPreferencesUi.kt:179 单选；MainActivity.kt:1433 读取 | 上游带来 | 可选保留 | 覆盖视频、番剧、直播、小窗 |
| 发布后检查动态可见性 | `dynamic_auto_visibility_check` | false | ContentDisplayPreferences.kt:33 | ContentDisplayPreferencesUi.kt:197 开关；A/feature/dynamic/visibility/DynamicVisibilityCheck.kt:78 读取 | 上游带来 | 可选保留 | 发布 5 秒后检查游客可见性 |
| 刷新推荐保留旧内容 | `recommend_keep_old_content` | 由旧键推导（`resolveLegacyRecommendRetention`） | ContentDisplayPreferences.kt:34 | ContentDisplayPreferencesUi.kt:122 开关；A/feature/home/HomeViewModel.kt:422 读取 | 上游带来 | 可选保留 | 首页推荐刷新策略 |
| 首页后台自动刷新间隔 | `home_background_auto_refresh_minutes` | 30（0/15/30/60） | ContentDisplayPreferences.kt:35 | ContentDisplayPreferencesUi.kt:139 单选；HomeViewModel.kt:428 读取 | 上游带来 | 可选保留 | 后台返回时自动刷新 |
| 上次刷新提示（遗留） | `home_refresh_tip_visible` | true（SettingsManager 默认） | SettingsManager.kt:1715 | A/feature/settings/screen/AppearanceSettingsScreen.kt:2115 写入；SettingsManager.kt:4356 getter 仅被设置搜索索引 A/feature/settings/SettingsAdditionalDirectory.kt:103 读取；A/core/store/ContentDisplayPreferences.kt:38 仅作迁移输入 | 上游带来 | 冗余候选 ③+④ | 无任何功能读取点；位置提示已由 `refresh_locator_button_visible`（SettingsManager.kt:1716）实现 |
| 动态刷新保留当前列表（遗留输入） | `incremental_timeline_refresh` | false | SettingsManager.kt:6737 | A/feature/dynamic/DynamicViewModel.kt:258、A/feature/home/HomeViewModel.kt:380 读取；ContentDisplayPreferences.kt:37 作迁移输入 | 上游带来 | 可选保留 | 动态流仍有独立功能读取，迁移输入只是附带用途 |

## 13. 下载偏好、收藏交互与歌词

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 记住画质、弹幕和字幕选项 | `download_remember_selection` | false | A/core/store/DownloadPreferencesStore.kt:17 | A/feature/download/DownloadPreferenceControls.kt:96 开关；同文件:51 save | 上游带来 | 可选保留 | 下载弹窗记忆 |
| 记住的下载画质 | `download_preferred_quality` | 无（未记住时移除） | DownloadPreferencesStore.kt:18 | DownloadPreferenceControls.kt:72 读取 | 上游带来 | 可选保留 | 依赖上一项 |
| 同时缓存弹幕 | `download_include_danmaku` | true | DownloadPreferencesStore.kt:19 | DownloadPreferenceControls.kt:86 开关 | 上游带来 | 可选保留 | 下载内容范围 |
| 同时缓存字幕 | `download_include_subtitle` | true | DownloadPreferencesStore.kt:20 | DownloadPreferenceControls.kt:91 开关 | 上游带来 | 可选保留 | 下载内容范围 |
| 点按收藏进默认收藏夹 | `favorite_quick_save_default_folder` | false | A/core/store/FavoriteInteractionSettingsStore.kt:13 | A/feature/settings/screen/PlaybackSettingsScreen.kt:2561 写入；A/feature/video/ui/pager/PortraitVideoPager.kt:357 读取 | 上游带来 | 可选保留 | 高频交互 |
| 弧面倾斜强度 | `music_lyrics_arc_tilt_intensity` | STANDARD(1) | A/core/store/AudioLyricsSettingsStore.kt:85 | PlaybackSettingsScreen.kt:1333 写入；A/feature/audio/screen/MusicPlayerContent.kt:4652 读取 | 上游带来 | 可选保留 | 弧面歌词外观 |
| 弧面偏移方向 | `music_lyrics_arc_curve_direction` | LEFT(0) | AudioLyricsSettingsStore.kt:86 | PlaybackSettingsScreen.kt:1352 写入；MusicPlayerContent.kt:4657 读取 | 上游带来 | 可选保留 | 弧面歌词外观 |
| 译文字号 | `music_lyrics_translation_font_scale` | STANDARD(1) | AudioLyricsSettingsStore.kt:87 | MusicPlayerContent.kt:5081 写入、:4662 读取 | 上游带来 | 可选保留 | 歌词可读性 |
| 听视频背景主题色 | `music_theme_color_mode` | FOLLOW_COVER(0) | AudioLyricsSettingsStore.kt:88 | PlaybackSettingsScreen.kt:1238 读取、:1270 写入；MusicPlayerContent.kt:693 读取 | 上游带来 | 可选保留 | 听视频氛围 |
| 自定义主题色值 | `music_custom_theme_color_hex` | #2F7DFF | AudioLyricsSettingsStore.kt:90 | PlaybackSettingsScreen.kt:1243 读取、:1305 写入 | 上游带来 | 可选保留 | 仅 CUSTOM 模式生效 |
| 音乐歌词显示译文 | `music_lyrics_show_translations` | true | AudioLyricsSettingsStore.kt:92（`translationKey`） | MusicPlayerContent.kt:645 读取、:649 写入 | 上游带来 | 可选保留 | 歌词译文 |
| 听视频模式显示译文 | `audio_mode_subtitle_show_translations` | false | AudioLyricsSettingsStore.kt:92（`translationKey`） | MusicPlayerContent.kt:2594 写入 | 上游带来 | 可选保留 | 与上一项分场景独立 |

## 14. 其它内部状态与基础设施

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| AICU 免责声明已同意版本（仅内部） | `aicu_disclaimer_accepted_version` | 0 | A/core/store/AicuConsentStore.kt:15 | A/feature/aicu/AicuViewModel.kt:94 读取、:135 写入 | 上游带来 | 冗余候选 ⑦ | 同意状态，非设置项 |
| 首次启动推荐界面风格 | 无自有 key（直接写 `SettingsManager.setUiStyle`） | MATERIAL3 | A/core/store/OnboardingSettingsStore.kt:6 | A/feature/onboarding/OnboardingSettingsGuidePolicy.kt:117 调用 | 上游带来 | 冗余候选 ⑦ | 引导期一次性动作 |
| 多进程偏好基础设施 | 无 key | — | D/core/store/MultiProcessPreferences.kt:20 | A/feature/message/notification/MessageNotificationSettingsStore.kt:12 等 8 处取用 | 上游带来 | 冗余候选 ⑦ | 基础设施，非设置项 |

## 15. app-tv（SharedPreferences `tv_preferences`）

| 设置项名称（界面文案） | key | 默认值 | 定义位置（文件:行号） | 主要使用点 | 来源 | 档位 | 理由 |
|---|---|---|---|---|---|---|---|
| 默认画质 | `quality` | 64 | TV/TvPreferences.kt:16 | TV/ui/TvPages.kt:487 选择；TV/TvAppViewModel.kt:976 写入 | 上游带来 | 核心必需 | TV 端播放核心 |
| 播完自动播放下一 P | `auto_continue` | false | TvPreferences.kt:19 | TvPages.kt:490 开关；TvAppViewModel.kt:977 写入 | 上游带来 | 核心必需 | TV 端播放核心 |
| 弹幕显示 | `danmaku_enabled` | true | TvPreferences.kt:22 | TvPages.kt:491 开关；TvAppViewModel.kt:152 读取 | 上游带来 | 核心必需 | TV 端内容呈现 |
| 减少动画 | `reduce_motion` | false | TvPreferences.kt:10 | TvPages.kt:497 开关；TvAppViewModel.kt:962 写入 | 上游带来 | 可选保留 | 无障碍与性能 |
| 模糊效果（简化特效） | `simple_effects` | false | TvPreferences.kt:13 | TvPages.kt:499 开关；TvAppViewModel.kt:963 写入 | 上游带来 | 可选保留 | 低性能设备回退 |
| 动态取色 | `dynamic_color` | false | TvPreferences.kt:40 | TvPages.kt:500 开关；TvAppViewModel.kt:967 写入 | 上游带来 | 可选保留 | 视觉个性化 |
| 网格密度 | `grid_density` | 1.0f | TvPreferences.kt:37 | TvPages.kt:501 弹窗；TvAppViewModel.kt:1057 写入 | 上游带来 | 可选保留 | 遥控器浏览效率 |
| 暂停上报观看历史 | `privacy_mode` | false | TvPreferences.kt:46 | TvPages.kt:506 开关；TV/TvApplication.kt:12 供网络层读取 | 上游带来 | 核心必需 | 账号数据写入 |
| 弹幕字号 | `danmaku_text_size` | 20f | TvPreferences.kt:25 | TV/ui/TvPlayerScreen.kt:337 弹幕设置；TvAppViewModel.kt:984 写入 | 上游带来 | 可选保留 | 弹幕可读性 |
| 弹幕不透明度 | `danmaku_opacity` | 0.85f | TvPreferences.kt:28 | TvAppViewModel.kt:985 写入 | 上游带来 | 可选保留 | 弹幕观感 |
| 弹幕显示区域 | `danmaku_area` | 0.5f | TvPreferences.kt:31 | TvAppViewModel.kt:983 写入 | 上游带来 | 可选保留 | 弹幕观感 |
| 弹幕速度 | `danmaku_speed` | 1.0f | TvPreferences.kt:34 | TvAppViewModel.kt:986 写入 | 上游带来 | 可选保留 | 弹幕观感 |
| 搜索历史（仅内部数据） | `search_history` | 空数组 | TvPreferences.kt:48 | TvAppViewModel.kt:471 记录、:1060 清空；TvPages.kt:138 展示 | 上游带来 | 冗余候选 ⑦ | 用户数据，界面提供「清空搜索历史」 |
| 上次播放分 P（仅内部） | `last_parts` | 空数组 | TvPreferences.kt:53 | TvPreferences.kt:61 rememberPart；TvAppViewModel.kt:404 调用 | 上游带来 | 冗余候选 ⑦ | 播放进度状态 |
| 网格缩放提示已展示（仅内部） | `grid_zoom_hint_shown` | false | TvPreferences.kt:43 | TvAppViewModel.kt:185 读取、:186 写入 | 上游带来 | 冗余候选 ⑦ | 一次性提示标记 |

## 小结

**总数**：143 行。其中标注「仅内部」16 行，另有 7 行是「无持久化键」的会话状态或一次性动作。

**按档位统计**

| 档位 | 数量 |
|---|---|
| 核心必需 | 17 |
| 可选保留 | 100 |
| 冗余候选 | 26 |
| 未知 | 0 |

**来源统计**：上游带来 143，本项目新增 0，未知 0。抽查方式：132 个 key 字面量 `git grep -F` 全部命中上游；32 个文件 `git cat-file -e` 全部存在（含 `app-tv/.../TvPreferences.kt` 与 `app-wear/.../WearRemoteActivity.kt`）。本域未发现本项目新增的设置项。

**冗余候选按理由归类（共 26 项）**

- **⑦ 状态型内部键（18 项）**：`msg_center`、`up_instance_token`、`wrapped_secret`、`recent_event_ids`、`plugin_data_*`、`bilipai_js_plugin_params`、`github_mirror_prefs` 三键、`update_highlights_*` 三键、`last_auto_cache_clear_at`、`aicu_disclaimer_accepted_version`、`settings_search_history`、`OnboardingSettingsStore`、`MultiProcessPreferences`、TV 的 `search_history` / `last_parts` / `grid_zoom_hint_shown`。这些都不是用户可调项，单列标注即可，不建议按「设置项」口径计入删除收益。
- **③ 界面暴露但无效果（4 项）**：`home_refresh_tip_visible`（同时命中 ④）、WebDAV 备份范围三开关、设置导出「附带设备信息」、关于页头图高度。
- **⑥ 纯调试/诊断（4 项）**：`allow_plaintext`、`diagnostics_process_memory_overlay`、性能采集开关、折叠屏展开诊断。
- **④ 功能重叠（1 项，与 ③ 同时命中）**：`home_refresh_tip_visible` 与 `refresh_locator_button_visible`。

**「界面暴露但无效果 / 只写不读」疑点清单**

1. `home_refresh_tip_visible`（上次刷新提示）—— 写入点 `A/feature/settings/screen/AppearanceSettingsScreen.kt:2115`；读取点只有设置搜索索引 `A/feature/settings/SettingsAdditionalDirectory.kt:103`（仅用于显示「开启/关闭」摘要）与一次性迁移输入 `A/core/store/ContentDisplayPreferences.kt:38`。全仓 `getHomeRefreshTipVisible` 只有定义（`SettingsManager.kt:4356`），没有任何功能代码调用；`A/feature/settings/SettingsDescriptionIndex.kt:41` 的说明「仅在保留旧推荐时显示上次刷新位置」已由 `refresh_locator_button_visible`（`SettingsManager.kt:1716`）实现。
2. WebDAV 备份范围三开关 —— `A/feature/settings/webdav/WebDavBackupScreen.kt:174/183/192` 写入 `uiState.selectedScopes`，而该状态只存在于 `A/feature/settings/webdav/WebDavBackupViewModel.kt:21` 的内存默认值（三项全选），`WebDavBackupStore` 无对应键；重开页面即恢复全选。
3. 设置导出「附带设备信息」—— `A/feature/settings/share/SettingsShareScreen.kt:180` 写入 `A/feature/settings/share/SettingsShareViewModel.kt:24` 的内存字段，无持久化；仅本次导出有效。
4. 关于页头图高度 —— `A/feature/settings/ui/MiuixAboutContent.kt:262` 回调只写入 `A/feature/settings/screen/SettingsScreen.kt:1290` 的 `remember` 状态，用于滚动淡出（同文件:1303），不落盘、用户不可调。
5. 折叠屏展开诊断、性能采集 —— 均为会话内状态（`A/feature/settings/screen/FoldableUnfoldDiagnosticsSheet.kt:252/269`、`A/core/performance/PerformanceCapture.kt:41`），不落盘；归入 ⑥ 而非 ③。

**未发现的问题**：除上述 4 项界面状态外，本域所有持久化 key 都能追到至少一个功能读取点，没有「写进去完全没人读」的键。`search_history_recording_enabled` 有功能读取（`A/feature/search/SearchViewModel.kt:223`），其界面在搜索页，不在本域文件范围内。

## 5. 附录 A：机器抽取的全量 key 清单

# 附录 A：SettingsManager 全量 key 清单（机器抽取）

- 数据源：`app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt`（解析 `*PreferencesKey(...)` 定义、`it[KEY] ?: 默认值` 与 `readXxx(KEY, 默认值)` 调用）
- 上游对照：`git show 731b76b40:app/src/main/java/com/android/purebilibili/core/store/SettingsManager.kt`（上游尖端即 merge-base）
- 本地 key 总数：**465**，上游 key 总数：**477**
- 「访问器」= 该 key 实际被读取的 SettingsManager 成员；「外部引用数」= 该成员在 SettingsManager 之外的被引用次数（近似值，用于快速定位「只写不读」）。
- 本附录为机器抽取，访问器归属与引用计数是近似值；**逐项的名称、默认值、使用点、来源与档位以正文各功能域表格为准**（那些由子代理逐行读过代码确认）。

| key 字符串 | 常量 | 类型 | 默认值 | 定义位置 | 访问器 | 外部引用数 | 主要使用点 | 来源 |
|---|---|---|---|---|---|---|---|---|
| `show_detail_related_videos` | KEY_SHOW_DETAIL_RELATED_VIDEOS | boolean | true | core/store/SettingsManager.kt:1376 | getShowDetailRelatedVideos | 3 | feature/settings/PlaybackSettingDirectory.kt:94；feature/settings/screen/PlaybackSettingsScreen.kt:1901；feature/video/screen/DetailRelatedVisibility.kt:30 | 上游带来 |
| `next_watch_hint_enabled` | KEY_NEXT_WATCH_HINT_ENABLED | boolean | - | core/store/SettingsManager.kt:1377 | legacyFlags | 0 | （无外部调用） | 上游带来 |
| `end_screen_next_prompt_mode` | KEY_END_SCREEN_NEXT_PROMPT_MODE | int | EndScreenNextPromptMode.BOTTOM_RIGHT_COUNTDOWN.value | core/store/SettingsManager.kt:1378 | mode | 0 | （无外部调用） | 上游带来 |
| `completion_keepsake_prompt_enabled` | KEY_COMPLETION_KEEPSAKE_PROMPT_ENABLED | boolean | true | core/store/SettingsManager.kt:1379 | getCompletionKeepsakePromptEnabled | 2 | feature/settings/PlaybackSettingDirectory.kt:102；feature/settings/screen/PlaybackSettingsScreen.kt:1909 | 上游带来 |
| `auto_play` | KEY_AUTO_PLAY | boolean | true | core/store/SettingsManager.kt:1381 | getAutoPlay | 6 | feature/settings/PlaybackSettingDirectory.kt:105；feature/settings/SettingsSceneRecipesSection.kt:217；feature/settings/screen/PlaybackSettingsScreen.kt:1900 | 上游带来 |
| `playback_completion_behavior` | KEY_PLAYBACK_COMPLETION_BEHAVIOR | int | - | core/store/SettingsManager.kt:1382 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `hw_decode` | KEY_HW_DECODE | boolean | true | core/store/SettingsManager.kt:1383 | getHwDecode | 1 | feature/settings/SettingsViewModel.kt:376 | 上游带来 |
| `theme_mode_v2` | KEY_THEME_MODE | int | AppThemeMode.FOLLOW_SYSTEM.value | core/store/SettingsManager.kt:1384 | modeInt | 0 | （无外部调用） | 上游带来 |
| `dark_theme_schedule_enabled` | KEY_DARK_SCHEDULE_ENABLED | boolean | false | core/store/SettingsManager.kt:1385 | uiStyle | 0 | （无外部调用） | 上游带来 |
| `dark_theme_schedule_start_minute` | KEY_DARK_SCHEDULE_START | int | 22 * 60 | core/store/SettingsManager.kt:1386 | uiStyle | 0 | （无外部调用） | 上游带来 |
| `dark_theme_schedule_end_minute` | KEY_DARK_SCHEDULE_END | int | 7 * 60 | core/store/SettingsManager.kt:1387 | uiStyle | 0 | （无外部调用） | 上游带来 |
| `dark_theme_style_v1` | KEY_DARK_THEME_STYLE | int | - | core/store/SettingsManager.kt:1388 | syncSettingsCaches | 0 | （无外部调用） | 上游带来 |
| `app_language_v1` | KEY_APP_LANGUAGE | int | - | core/store/SettingsManager.kt:1389 | syncSettingsCaches | 0 | （无外部调用） | 上游带来 |
| `ui_preset` | KEY_UI_PRESET | int | - | core/store/SettingsManager.kt:1390 | setThemePresentation | 4 | feature/onboarding/FirstLaunchSetupScreen.kt:259；feature/settings/SettingsViewModel.kt:861；feature/settings/screen/AppearanceSettingsScreen.kt:664 | 上游带来 |
| `android_native_variant_v1` | KEY_ANDROID_NATIVE_VARIANT | int | - | core/store/SettingsManager.kt:1391 | setThemePresentation | 4 | feature/onboarding/FirstLaunchSetupScreen.kt:259；feature/settings/SettingsViewModel.kt:861；feature/settings/screen/AppearanceSettingsScreen.kt:664 | 上游带来 |
| `dynamic_color` | KEY_DYNAMIC_COLOR | boolean | - | core/store/SettingsManager.kt:1392 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `md3_color_source` | KEY_MD3_COLOR_SOURCE | string | - | core/store/SettingsManager.kt:1393 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `md3_custom_color_hex` | KEY_MD3_CUSTOM_COLOR_HEX | string | - | core/store/SettingsManager.kt:1394 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `theme_role_overrides_enabled` | KEY_THEME_ROLE_OVERRIDES_ENABLED | boolean | false | core/store/SettingsManager.kt:1395 | uiStyle | 0 | （无外部调用） | 上游带来 |
| `theme_light_background` | KEY_THEME_LIGHT_BACKGROUND | string | - | core/store/SettingsManager.kt:1397 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `theme_light_primary_text` | KEY_THEME_LIGHT_PRIMARY_TEXT | string | - | core/store/SettingsManager.kt:1398 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `theme_light_secondary_text` | KEY_THEME_LIGHT_SECONDARY_TEXT | string | - | core/store/SettingsManager.kt:1399 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `theme_light_control_accent` | KEY_THEME_LIGHT_CONTROL_ACCENT | string | - | core/store/SettingsManager.kt:1400 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `theme_dark_background` | KEY_THEME_DARK_BACKGROUND | string | - | core/store/SettingsManager.kt:1401 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `theme_dark_primary_text` | KEY_THEME_DARK_PRIMARY_TEXT | string | - | core/store/SettingsManager.kt:1402 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `theme_dark_secondary_text` | KEY_THEME_DARK_SECONDARY_TEXT | string | - | core/store/SettingsManager.kt:1403 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `theme_dark_control_accent` | KEY_THEME_DARK_CONTROL_ACCENT | string | - | core/store/SettingsManager.kt:1404 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `seed_palette_style` | KEY_SEED_PALETTE_STYLE | string | - | core/store/SettingsManager.kt:1405 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `theme_color_style` | KEY_THEME_COLOR_STYLE | string | - | core/store/SettingsManager.kt:1406 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `theme_color_spec` | KEY_THEME_COLOR_SPEC | string | - | core/store/SettingsManager.kt:1407 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `theme_color_contrast` | KEY_THEME_COLOR_CONTRAST | string | - | core/store/SettingsManager.kt:1408 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `single_choice_presentation` | KEY_SINGLE_CHOICE_PRESENTATION | string | - | core/store/SettingsManager.kt:1409 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `theme_switch_transition_style_v1` | KEY_THEME_SWITCH_TRANSITION_STYLE | string | - | core/store/SettingsManager.kt:1411 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `bg_play` | KEY_BG_PLAY | boolean | false | core/store/SettingsManager.kt:1413 | getBgPlay | 0 | （无外部调用） | 上游带来 |
| `haptic_scenes_disabled` | KEY_HAPTIC_SCENES_DISABLED | int | 0 | core/store/SettingsManager.kt:1415 | getHapticSettings | 2 | feature/settings/HapticScenePreference.kt:69；feature/settings/SettingsAdditionalDirectory.kt:416 | 上游带来 |
| `haptic_feedback_enabled` | KEY_HAPTIC_FEEDBACK_ENABLED | boolean | true | core/store/SettingsManager.kt:1416 | getHapticFeedbackEnabled | 2 | feature/settings/SettingsAdditionalDirectory.kt:415；feature/settings/SettingsViewModel.kt:449 | 上游带来 |
| `haptic_texture` | KEY_HAPTIC_TEXTURE | string | - | core/store/SettingsManager.kt:1417 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `global_text_tap_copy_enabled` | KEY_GLOBAL_TEXT_TAP_COPY_ENABLED | boolean | false | core/store/SettingsManager.kt:1418 | getGlobalTextTapCopyEnabled | 2 | feature/settings/SettingsAdditionalDirectory.kt:170；feature/settings/SettingsTextCopyPreference.kt:18 | 上游带来 |
| `show_continue_part_notice` | KEY_SHOW_CONTINUE_PART_NOTICE | boolean | true | core/store/SettingsManager.kt:1421 | getShowContinuePartNotice | 2 | feature/settings/PlaybackSettingDirectory.kt:91；feature/settings/screen/PlaybackSettingsScreen.kt:2033 | 上游带来 |
| `gesture_sensitivity` | KEY_GESTURE_SENSITIVITY | float | 1.0f | core/store/SettingsManager.kt:1423 | getGestureSensitivity | 1 | feature/settings/SettingsViewModel.kt:413 | 上游带来 |
| `slide_volume_brightness_enabled` | KEY_SLIDE_VOLUME_BRIGHTNESS_ENABLED | boolean | true | core/store/SettingsManager.kt:1424 | getSlideVolumeBrightnessEnabled | 1 | feature/settings/PlaybackSettingDirectory.kt:162 | 上游带来 |
| `set_system_brightness` | KEY_SET_SYSTEM_BRIGHTNESS | boolean | false | core/store/SettingsManager.kt:1425 | getSetSystemBrightnessEnabled | 1 | feature/settings/PlaybackSettingDirectory.kt:163 | 上游带来 |
| `pip_no_danmaku` | KEY_PIP_NO_DANMAKU | boolean | false | core/store/SettingsManager.kt:1426 | getPipNoDanmakuEnabled | 2 | feature/live/LivePlayerScreen.kt:544；feature/settings/PlaybackSettingDirectory.kt:78 | 上游带来 |
| `danmaku_cloud_sync_enabled` | KEY_LEGACY_DANMAKU_CLOUD_SYNC_ENABLED | boolean | - | core/store/SettingsManager.kt:1428 | hasLegacyCloudSyncKey | 0 | （无外部调用） | 上游带来 |
| `show_player_cast_button` | KEY_SHOW_PLAYER_CAST_BUTTON | boolean | true | core/store/SettingsManager.kt:1429 | getPlayerControlVisibilitySettings | 5 | feature/settings/PlaybackSettingDirectory.kt:170；feature/settings/PlaybackSettingDirectory.kt:171；feature/settings/PlaybackSettingDirectory.kt:172 | 上游带来 |
| `show_video_follow_button` | KEY_SHOW_VIDEO_FOLLOW_BUTTON | boolean | true | core/store/SettingsManager.kt:1430 | getPlayerControlVisibilitySettings | 5 | feature/settings/PlaybackSettingDirectory.kt:170；feature/settings/PlaybackSettingDirectory.kt:171；feature/settings/PlaybackSettingDirectory.kt:172 | 上游带来 |
| `player_progress_placement` | KEY_PLAYER_PROGRESS_PLACEMENT | int | PlayerProgressPlacement.ABOVE_CONTROLS.value | core/store/SettingsManager.kt:1431 | getPlayerOverlaySettings | 3 | feature/download/OfflineVideoPlayerScreen.kt:346；feature/video/ui/overlay/VideoPlayerOverlay.kt:1118；feature/video/ui/overlay/glass/VideoPlayerOverlay.kt:973 | 上游带来 |
| `compact_player_chrome` | KEY_COMPACT_PLAYER_CHROME | boolean | false | core/store/SettingsManager.kt:1432 | getPlayerControlVisibilitySettings | 5 | feature/settings/PlaybackSettingDirectory.kt:170；feature/settings/PlaybackSettingDirectory.kt:171；feature/settings/PlaybackSettingDirectory.kt:172 | 上游带来 |
| `search_hot_section_enabled` | KEY_SEARCH_HOT_SECTION_ENABLED | boolean | true | core/store/SettingsManager.kt:1433 | getSearchHotSectionEnabled | 1 | feature/search/SearchScreen.kt:778 | 上游带来 |
| `search_discover_section_enabled` | KEY_SEARCH_DISCOVER_SECTION_ENABLED | boolean | true | core/store/SettingsManager.kt:1434 | resolveSearchDiscoverSectionEnabled | 6 | app/src/test/java/com/android/bilix/app/core/store/SearchDiscoverSettingsMigrationTest.kt:14；app/src/test/java/com/android/bilix/app/core/store/SearchDiscoverSettingsMigrationTest.kt:23；app/src/test/java/com/android/bilix/app/core/store/SearchDiscoverSettingsMigrationTest.kt:26 | 上游带来 |
| `search_suggestions_enabled` | KEY_SEARCH_SUGGESTIONS_ENABLED | boolean | true | core/store/SettingsManager.kt:1435 | resolveSearchSuggestionsEnabled | 5 | app/src/test/java/com/android/bilix/app/core/store/SearchDiscoverSettingsMigrationTest.kt:15；app/src/test/java/com/android/bilix/app/core/store/SearchDiscoverSettingsMigrationTest.kt:38；app/src/test/java/com/android/bilix/app/core/store/SearchDiscoverSettingsMigrationTest.kt:42 | 上游带来 |
| `double_tap_seek_enabled` | KEY_DOUBLE_TAP_SEEK_ENABLED | boolean | false | core/store/SettingsManager.kt:1437 | getDoubleTapSeekEnabled | 2 | feature/video/ui/components/VideoSettingsPanel.kt:1383；feature/video/ui/components/glass/VideoSettingsPanel.kt:1576 | 上游带来 |
| `seek_forward_seconds` | KEY_SEEK_FORWARD_SECONDS | int | 10 | core/store/SettingsManager.kt:1438 | getSeekForwardSeconds | 3 | feature/settings/SettingsAdditionalDirectory.kt:351；feature/video/ui/components/VideoSettingsPanel.kt:427；feature/video/ui/components/glass/VideoSettingsPanel.kt:394 | 上游带来 |
| `live_quality` | KEY_LIVE_QUALITY | int | - | core/store/SettingsManager.kt:1439 | - | 0 | （无外部调用） | 上游带来 |
| `live_cdn_host` | KEY_LIVE_CDN_HOST | string | - | core/store/SettingsManager.kt:1440 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `live_wifi_quality` | KEY_LIVE_WIFI_QUALITY | int | - | core/store/SettingsManager.kt:1441 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `live_mobile_quality` | KEY_LIVE_MOBILE_QUALITY | int | - | core/store/SettingsManager.kt:1442 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `live_super_chat_enabled` | KEY_LIVE_SUPER_CHAT_ENABLED | boolean | true | core/store/SettingsManager.kt:1443 | getLiveSuperChatEnabled | 3 | feature/live/LivePlayerScreen.kt:497；feature/live/LivePlayerViewModel.kt:357；feature/live/components/LivePlaybackPreferencesDialog.kt:30 | 上游带来 |
| `live_preferred_stream` | KEY_LIVE_PREFERRED_STREAM | string | - | core/store/SettingsManager.kt:1444 | - | 0 | （无外部调用） | 上游带来 |
| `seek_backward_seconds` | KEY_SEEK_BACKWARD_SECONDS | int | 10 | core/store/SettingsManager.kt:1445 | getSeekBackwardSeconds | 3 | feature/settings/SettingsAdditionalDirectory.kt:352；feature/video/ui/components/VideoSettingsPanel.kt:431；feature/video/ui/components/glass/VideoSettingsPanel.kt:398 | 上游带来 |
| `long_press_speed_hint_close_enabled` | KEY_LONG_PRESS_SPEED_HINT_CLOSE_ENABLED | boolean | false | core/store/SettingsManager.kt:1446 | getLongPressSpeedHintCloseEnabled | 0 | （无外部调用） | 上游带来 |
| `long_press_speed_hint_hidden` | KEY_LONG_PRESS_SPEED_HINT_HIDDEN | boolean | false | core/store/SettingsManager.kt:1448 | getLongPressSpeedHintHidden | 1 | feature/settings/PlaybackSettingDirectory.kt:54 | 上游带来 |
| `long_press_speed_lock_enabled` | KEY_LONG_PRESS_SPEED_LOCK_ENABLED | boolean | false | core/store/SettingsManager.kt:1450 | getLongPressSpeedLockEnabled | 5 | feature/settings/PlaybackSettingDirectory.kt:56；feature/settings/SettingsSceneRecipesSection.kt:227；feature/settings/screen/PlaybackSettingsScreen.kt:496 | 上游带来 |
| `long_press_speed_lock_feedback_enabled` | KEY_LONG_PRESS_SPEED_LOCK_FEEDBACK_ENABLED | boolean | true | core/store/SettingsManager.kt:1452 | getLongPressSpeedLockFeedbackEnabled | 4 | feature/settings/PlaybackSettingDirectory.kt:57；feature/settings/screen/PlaybackSettingsScreen.kt:514；feature/video/ui/components/VideoSettingsPanel.kt:446 | 上游带来 |
| `long_press_speed_lock_hint_shown` | KEY_LONG_PRESS_SPEED_LOCK_HINT_SHOWN | boolean | false | core/store/SettingsManager.kt:1454 | getLongPressSpeedLockHintShown | 0 | （无外部调用） | 上游带来 |
| `long_press_speed_hint_scale` | KEY_LONG_PRESS_SPEED_HINT_SCALE | float | LONG_PRESS_SPEED_HINT_DEFAULT_SCALE = 1.0f | core/store/SettingsManager.kt:1456 | getLongPressSpeedHintScale | 1 | feature/video/screen/VideoDetailFeedbackOverlayAdapter.kt:235 | 上游带来 |
| `long_press_speed_hint_alpha` | KEY_LONG_PRESS_SPEED_HINT_ALPHA | float | LONG_PRESS_SPEED_HINT_DEFAULT_ALPHA = 0.5f | core/store/SettingsManager.kt:1458 | getLongPressSpeedHintAlpha | 1 | feature/video/screen/VideoDetailFeedbackOverlayAdapter.kt:241 | 上游带来 |
| `two_finger_vertical_speed_enabled` | KEY_TWO_FINGER_VERTICAL_SPEED_ENABLED | boolean | false | core/store/SettingsManager.kt:1460 | getTwoFingerVerticalSpeedEnabled | 5 | feature/settings/PlaybackSettingDirectory.kt:58；feature/settings/SettingsSceneRecipesSection.kt:229；feature/settings/screen/PlaybackSettingsScreen.kt:538 | 上游带来 |
| `two_finger_horizontal_speed_enabled` | KEY_TWO_FINGER_HORIZONTAL_SPEED_ENABLED | boolean | false | core/store/SettingsManager.kt:1462 | getTwoFingerHorizontalSpeedEnabled | 2 | feature/video/ui/components/VideoSettingsPanel.kt:454；feature/video/ui/components/glass/VideoSettingsPanel.kt:421 | 上游带来 |
| `hi_res_long_press_compat_hint_shown` | KEY_HI_RES_LONG_PRESS_COMPAT_HINT_SHOWN | boolean | false | core/store/SettingsManager.kt:1464 | getHiResLongPressCompatHintShown | 0 | （无外部调用） | 上游带来 |
| `subtitle_vertical_offset_fraction` | KEY_SUBTITLE_VERTICAL_OFFSET_FRACTION | float | 0.0f | core/store/SettingsManager.kt:1466 | getSubtitleVerticalOffsetFraction | 2 | feature/bangumi/ui/player/BangumiPlayerFeatures.kt:176；feature/video/subtitle/PiliSubtitleTools.kt:487 | 上游带来 |
| `subtitle_portrait_vertical_offset_fraction` | KEY_SUBTITLE_PORTRAIT_VERTICAL_OFFSET_FRACTION | float | 0.0f | core/store/SettingsManager.kt:1468 | getSubtitlePortraitVerticalOffsetFraction | 2 | feature/video/subtitle/PiliSubtitleTools.kt:486；feature/video/ui/overlay/PortraitSubtitleOverlay.kt:263 | 上游带来 |
| `subtitle_position_locked` | KEY_SUBTITLE_POSITION_LOCKED | boolean | true | core/store/SettingsManager.kt:1470 | getSubtitlePositionLocked | 3 | feature/bangumi/ui/player/BangumiPlayerFeatures.kt:74；feature/video/subtitle/PiliSubtitleTools.kt:92；feature/video/ui/overlay/PortraitSubtitleOverlay.kt:266 | 上游带来 |
| `default_playback_speed` | KEY_DEFAULT_PLAYBACK_SPEED | float | - | core/store/SettingsManager.kt:1473 | playbackSpeedKeys | 0 | （无外部调用） | 上游带来 |
| `remember_last_playback_speed` | KEY_REMEMBER_LAST_PLAYBACK_SPEED | boolean | - | core/store/SettingsManager.kt:1474 | playbackSpeedKeys | 0 | （无外部调用） | 上游带来 |
| `last_playback_speed` | KEY_LAST_PLAYBACK_SPEED | float | - | core/store/SettingsManager.kt:1475 | - | 0 | （无外部调用） | 上游带来 |
| `theme_color_index` | KEY_THEME_COLOR_INDEX | int | 0 | core/store/SettingsManager.kt:1476 | getThemeColorIndex | 2 | feature/onboarding/FirstLaunchSetupScreen.kt:202；feature/settings/SettingsViewModel.kt:414 | 上游带来 |
| `app_font_size_preset` | KEY_APP_FONT_SIZE_PRESET | int | AppFontSizePreset.DEFAULT.value | core/store/SettingsManager.kt:1477 | getAppFontSizePreset | 1 | feature/settings/SettingsViewModel.kt:418 | 上游带来 |
| `app_font_weight` | KEY_APP_FONT_WEIGHT | int | AppFontWeightPreset.FOLLOW_THEME.value | core/store/SettingsManager.kt:1478 | getAppFontWeightPreset | 1 | feature/settings/SettingsViewModel.kt:419 | 上游带来 |
| `app_font_file_name` | KEY_APP_FONT_FILE_NAME | string | - | core/store/SettingsManager.kt:1479 | clearAppFontFile | 2 | feature/settings/SettingsViewModel.kt:935；feature/settings/screen/AppearanceSettingsScreen.kt:1430 | 上游带来 |
| `app_font_display_name` | KEY_APP_FONT_DISPLAY_NAME | string | - | core/store/SettingsManager.kt:1480 | clearAppFontFile | 2 | feature/settings/SettingsViewModel.kt:935；feature/settings/screen/AppearanceSettingsScreen.kt:1430 | 上游带来 |
| `app_ui_scale_preset` | KEY_APP_UI_SCALE_PRESET | int | AppUiScalePreset.STANDARD.value | core/store/SettingsManager.kt:1481 | getAppUiScalePreset | 1 | feature/settings/SettingsViewModel.kt:422 | 上游带来 |
| `app_dpi_override_percent` | KEY_APP_DPI_OVERRIDE_PERCENT | int | 0 | core/store/SettingsManager.kt:1482 | rawValue | 0 | （无外部调用） | 上游带来 |
| `app_icon_key` | KEY_APP_ICON | string | - | core/store/SettingsManager.kt:1484 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `app_icon_appearance` | KEY_APP_ICON_APPEARANCE | int | 0 | core/store/SettingsManager.kt:1485 | getAppIconAppearance | 3 | app/PureApplication.kt:887；feature/settings/screen/IconSettingsScreen.kt:134；feature/settings/ui/SettingsSections.kt:2184 | 上游带来 |
| `app_icon_style` | KEY_APP_ICON_STYLE | string | - | core/store/SettingsManager.kt:1486 | syncSettingsCaches | 0 | （无外部调用） | 上游带来 |
| `settings_icon_glyphs` | KEY_SETTINGS_ICON_GLYPHS | string | - | core/store/SettingsManager.kt:1487 | syncSettingsCaches | 0 | （无外部调用） | 上游带来 |
| `app_line_icon_color` | KEY_APP_LINE_ICON_COLOR | int | - | core/store/SettingsManager.kt:1488 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `app_list_item_style` | KEY_APP_LIST_ITEM_STYLE | string | - | core/store/SettingsManager.kt:1489 | syncSettingsCaches | 0 | （无外部调用） | 上游带来 |
| `bottom_bar_floating` | KEY_BOTTOM_BAR_FLOATING | boolean | false | core/store/SettingsManager.kt:1491 | getBottomBarFloating | 3 | feature/onboarding/FirstLaunchSetupScreen.kt:204；feature/settings/SettingsAdditionalDirectory.kt:210；feature/settings/SettingsViewModel.kt:441 | 上游带来 |
| `navigation_icon_cross_scale_enabled` | KEY_NAVIGATION_ICON_CROSS_SCALE_ENABLED | boolean | false | core/store/SettingsManager.kt:1492 | getNavigationIconCrossScaleEnabled | 1 | feature/settings/SettingsAdditionalDirectory.kt:213 | 上游带来 |
| `bottom_bar_label_mode` | KEY_BOTTOM_BAR_LABEL_MODE | int | 0 | core/store/SettingsManager.kt:1495 | getBottomBarLabelMode | 2 | feature/onboarding/FirstLaunchSetupScreen.kt:205；feature/settings/SettingsViewModel.kt:442 | 上游带来 |
| `top_tab_label_mode` | KEY_TOP_TAB_LABEL_MODE | int | TopTabLabelMode.TEXT_ONLY | core/store/SettingsManager.kt:1497 | getTopTabLabelMode | 0 | （无外部调用） | 上游带来 |
| `partition_side_rail_on_right` | KEY_PARTITION_SIDE_RAIL_ON_RIGHT | boolean | false | core/store/SettingsManager.kt:1498 | getPartitionSideRailOnRight | 1 | feature/settings/SettingsAdditionalDirectory.kt:224 | 上游带来 |
| `hide_top_tabs` | KEY_HIDE_TOP_TABS | boolean | false | core/store/SettingsManager.kt:1499 | getHideTopTabs | 1 | feature/settings/SettingsAdditionalDirectory.kt:223 | 上游带来 |
| `home_top_right_action` | KEY_HOME_TOP_RIGHT_ACTION | int | HomeTopRightAction.SETTINGS.value | core/store/SettingsManager.kt:1500 | getHomeTopRightAction | 0 | （无外部调用） | 上游带来 |
| `home_avatar_drawer_enabled` | KEY_HOME_AVATAR_DRAWER_ENABLED | boolean | false | core/store/SettingsManager.kt:1501 | getHomeAvatarDrawerEnabled | 1 | feature/settings/SettingsAdditionalDirectory.kt:218 | 上游带来 |
| `home_top_tab_swipe_drawer_enabled` | KEY_HOME_TOP_TAB_SWIPE_DRAWER_ENABLED | boolean | true | core/store/SettingsManager.kt:1502 | getHomeTopTabSwipeDrawerEnabled | 1 | feature/settings/SettingsAdditionalDirectory.kt:219 | 上游带来 |
| `top_tab_order` | KEY_TOP_TAB_ORDER | string | DEFAULT_TOP_TAB_ORDER = "RECOMMEND | core/store/SettingsManager.kt:1504 | orderString | 0 | （无外部调用） | 上游带来 |
| `top_tab_visible_tabs` | KEY_TOP_TAB_VISIBLE_TABS | string | DEFAULT_TOP_TAB_VISIBLE = "RECOMMEND | core/store/SettingsManager.kt:1505 | tabsString | 0 | （无外部调用） | 上游带来 |
| `search_filter_tab_order` | KEY_SEARCH_FILTER_TAB_ORDER | string | DEFAULT_SEARCH_FILTER_TAB_ORDER = "video | core/store/SettingsManager.kt:1507 | orderString | 0 | （无外部调用） | 上游带来 |
| `dynamic_tab_visible_tabs` | KEY_DYNAMIC_TAB_VISIBLE_TABS | string | DEFAULT_DYNAMIC_TAB_VISIBLE = "all | core/store/SettingsManager.kt:1508 | tabsString | 0 | （无外部调用） | 上游带来 |
| `dynamic_tab_order` | KEY_DYNAMIC_TAB_ORDER | string | DEFAULT_DYNAMIC_TAB_ORDER = "all | core/store/SettingsManager.kt:1509 | orderString | 0 | （无外部调用） | 上游带来 |
| `loudness_normalization_enabled` | KEY_LOUDNESS_NORMALIZATION_ENABLED | boolean | false | core/store/SettingsManager.kt:1510 | getLoudnessNormalizationEnabled | 3 | feature/settings/PlaybackSettingDirectory.kt:68；feature/settings/SettingsSceneRecipesSection.kt:221；feature/settings/ui/SettingsSections.kt:254 | 上游带来 |
| `sleep_timer_fade_out_enabled` | KEY_SLEEP_TIMER_FADE_OUT_ENABLED | boolean | true | core/store/SettingsManager.kt:1511 | getSleepTimerFadeOutEnabled | 6 | feature/settings/PlaybackSettingDirectory.kt:69；feature/settings/SettingsSceneRecipesSection.kt:223；feature/settings/screen/PlaybackSettingsScreen.kt:980 | 上游带来 |
| `sleep_timer_fade_duration_sec` | KEY_SLEEP_TIMER_FADE_DURATION_SEC | int | - | core/store/SettingsManager.kt:1512 | - | 0 | （无外部调用） | 上游带来 |
| `settings_recipe_guides_enabled` | KEY_SETTINGS_RECIPE_GUIDES_ENABLED | boolean | true | core/store/SettingsManager.kt:1513 | getSettingsRecipeGuidesEnabled | 5 | feature/settings/SettingsSceneRecipesSection.kt:87；feature/settings/SettingsSceneRecipesSection.kt:211；feature/settings/SettingsSceneRecipesSection.kt:474 | 上游带来 |
| `focus_viewing_hide_stats_enabled` | KEY_FOCUS_VIEWING_HIDE_STATS_ENABLED | boolean | false | core/store/SettingsManager.kt:1514 | getFocusViewingHideStatsEnabled | 1 | feature/settings/ContentDisplayPreferences.kt:37 | 上游带来 |
| `audio_spectrum_enabled` | KEY_AUDIO_SPECTRUM_ENABLED | boolean | false | core/store/SettingsManager.kt:1515 | getAudioSpectrumEnabled | 2 | feature/audio/screen/MusicPlayerContent.kt:771；feature/settings/PlaybackSettingDirectory.kt:71 | 上游带来 |
| `startup_auto_play_enabled` | KEY_STARTUP_AUTO_PLAY_ENABLED | boolean | false | core/store/SettingsManager.kt:1516 | getStartupAutoPlayEnabled | 2 | feature/settings/PlaybackSettingDirectory.kt:77；feature/video/screen/AudioModeMusicPlayer.kt:435 | 上游带来 |
| `dynamic_image_preview_text_visible` | KEY_DYNAMIC_IMAGE_PREVIEW_TEXT_VISIBLE | boolean | true | core/store/SettingsManager.kt:1517 | getDynamicImagePreviewTextVisible | 4 | feature/settings/HomeFeedSettingsSection.kt:27；feature/settings/SettingsAdditionalDirectory.kt:260；feature/settings/screen/SettingsScreen.kt:157 | 上游带来 |
| `dynamic_detail_image_layout` | KEY_DYNAMIC_DETAIL_IMAGE_LAYOUT | int | 0 | core/store/SettingsManager.kt:1519 | getDynamicDetailImageLayout | 3 | feature/dynamic/DynamicDetailScreen.kt:229；feature/settings/HomeFeedSettingsSection.kt:31；feature/settings/screen/SettingsScreen.kt:161 | 上游带来 |
| `dynamic_top_bar_collapse_on_scroll` | KEY_DYNAMIC_TOP_BAR_COLLAPSE_ON_SCROLL | boolean | false | core/store/SettingsManager.kt:1520 | getDynamicTopBarCollapseOnScroll | 4 | feature/dynamic/DynamicScreen.kt:428；feature/settings/HomeFeedSettingsSection.kt:34；feature/settings/SettingsAdditionalDirectory.kt:263 | 上游带来 |
| `dynamic_top_actions_collapsed` | KEY_DYNAMIC_TOP_ACTIONS_COLLAPSED | boolean | false | core/store/SettingsManager.kt:1522 | getDynamicTopActionsCollapsed | 1 | feature/dynamic/DynamicScreen.kt:432 | 上游带来 |
| `live_favorite_tags` | KEY_LIVE_FAVORITE_TAGS | string | - | core/store/SettingsManager.kt:1524 | liveFavoriteTagsKey | 0 | （无外部调用） | 上游带来 |
| `splash_wallpaper_uri` | KEY_SPLASH_WALLPAPER_URI | string | "" | core/store/SettingsManager.kt:1527 | getSplashWallpaperUri | 5 | feature/home/HomeScreen.kt:1009；feature/home/subscription/SubscriptionFeedPage.kt:2030；feature/message/ChatScreen.kt:689 | 上游带来 |
| `splash_wallpaper_history` | KEY_SPLASH_WALLPAPER_HISTORY | string | "" | core/store/SettingsManager.kt:1528 | getSplashWallpaperHistory | 0 | （无外部调用） | 上游带来 |
| `splash_random_pool_uris` | KEY_SPLASH_RANDOM_POOL_URIS | string | "" | core/store/SettingsManager.kt:1529 | getSplashRandomPoolUris | 1 | feature/settings/screen/AppearanceSettingsScreen.kt:1524 | 上游带来 |
| `splash_enabled` | KEY_SPLASH_ENABLED | boolean | false | core/store/SettingsManager.kt:1530 | isSplashEnabled | 2 | feature/settings/SettingsAdditionalDirectory.kt:244；feature/settings/screen/AppearanceSettingsScreen.kt:1522 | 上游带来 |
| `splash_random_enabled` | KEY_SPLASH_RANDOM_ENABLED | boolean | false | core/store/SettingsManager.kt:1531 | getSplashRandomEnabled | 2 | feature/settings/SettingsAdditionalDirectory.kt:92；feature/settings/screen/AppearanceSettingsScreen.kt:1523 | 上游带来 |
| `splash_icon_animation_enabled` | KEY_SPLASH_ICON_ANIMATION_ENABLED | boolean | true | core/store/SettingsManager.kt:1532 | getSplashIconAnimationEnabled | 3 | core/theme/AppThemeLauncherIcon.kt:43；feature/settings/SettingsAdditionalDirectory.kt:93；feature/settings/screen/AppearanceSettingsScreen.kt:1525 | 上游带来 |
| `splash_alignment_mobile` | KEY_SPLASH_ALIGNMENT_MOBILE | float | 0f | core/store/SettingsManager.kt:1533 | getSplashAlignment | 5 | feature/profile/OfficialWallpaperSheet.kt:306；feature/profile/OfficialWallpaperSheet.kt:308；feature/profile/ProfileViewModel.kt:1248 | 上游带来 |
| `splash_alignment_tablet` | KEY_SPLASH_ALIGNMENT_TABLET | float | 0f | core/store/SettingsManager.kt:1534 | getSplashAlignment | 5 | feature/profile/OfficialWallpaperSheet.kt:306；feature/profile/OfficialWallpaperSheet.kt:308；feature/profile/ProfileViewModel.kt:1248 | 上游带来 |
| `splash_scale_mobile` | KEY_SPLASH_SCALE_MOBILE | float | - | core/store/SettingsManager.kt:1535 | - | 0 | （无外部调用） | 上游带来 |
| `splash_scale_tablet` | KEY_SPLASH_SCALE_TABLET | float | - | core/store/SettingsManager.kt:1536 | - | 0 | （无外部调用） | 上游带来 |
| `unlock_high_quality` | KEY_UNLOCK_HIGH_QUALITY | boolean | - | core/store/SettingsManager.kt:1550 | SPLASH_PREFS_KEY_SCALE_TABLET | 0 | （无外部调用） | 上游带来 |
| `header_blur_enabled` | KEY_HEADER_BLUR_ENABLED | boolean | - | core/store/SettingsManager.kt:1574 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `home_header_blur_mode` | KEY_HOME_HEADER_BLUR_MODE | int | - | core/store/SettingsManager.kt:1575 | - | 0 | （无外部调用） | 上游带来 |
| `header_collapse_enabled` | KEY_HEADER_COLLAPSE_ENABLED | boolean | true | core/store/SettingsManager.kt:1576 | getHomeHeaderCollapseMode | 1 | feature/settings/SettingsAdditionalDirectory.kt:120 | 上游带来 |
| `home_header_collapse_mode` | KEY_HOME_HEADER_COLLAPSE_MODE | int | - | core/store/SettingsManager.kt:1577 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `home_bar_hide_type` | KEY_HOME_BAR_HIDE_TYPE | int | HomeBarHideType.SYNC.value | core/store/SettingsManager.kt:1578 | getHomeBarHideType | 0 | （无外部调用） | 上游带来 |
| `show_pgc_timeline` | KEY_SHOW_PGC_TIMELINE | boolean | true | core/store/SettingsManager.kt:1579 | getShowPgcTimeline | 3 | feature/bangumi/BangumiScreen.kt:139；feature/bangumi/HomeBangumiTabPage.kt:85；feature/settings/SettingsAdditionalDirectory.kt:118 | 上游带来 |
| `common_list_header_collapse_mode` | KEY_COMMON_LIST_HEADER_COLLAPSE_MODE | int | - | core/store/SettingsManager.kt:1580 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `home_top_layout_order` | KEY_HOME_TOP_LAYOUT_ORDER | int | HomeTopLayoutOrder.SEARCH_THEN_TABS.value | core/store/SettingsManager.kt:1582 | getHomeTopLayoutOrder | 0 | （无外部调用） | 上游带来 |
| `bottom_bar_blur_enabled` | KEY_BOTTOM_BAR_BLUR_ENABLED | boolean | false | core/store/SettingsManager.kt:1583 | getBottomBarBlurEnabled | 1 | feature/settings/SettingsViewModel.kt:592 | 上游带来 |
| `top_bar_liquid_glass_enabled` | KEY_TOP_BAR_LIQUID_GLASS_ENABLED | boolean | false | core/store/SettingsManager.kt:1584 | getTopBarLiquidGlassEnabled | 1 | feature/settings/SettingsViewModel.kt:450 | 上游带来 |
| `home_search_liquid_glass_enabled` | KEY_HOME_SEARCH_LIQUID_GLASS_ENABLED | boolean | - | core/store/SettingsManager.kt:1585 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `bottom_bar_liquid_glass_enabled` | KEY_BOTTOM_BAR_LIQUID_GLASS_ENABLED | boolean | (preferences[KEY_LIQUID_GLASS_ENABLED] ?: false) | core/store/SettingsManager.kt:1587 | getBottomBarLiquidGlassEnabled | 1 | feature/settings/SettingsViewModel.kt:452 | 上游带来 |
| `bottom_bar_search_enabled` | KEY_BOTTOM_BAR_SEARCH_ENABLED | boolean | preferences.usesSideDockSearchDefaults() | core/store/SettingsManager.kt:1588 | getBottomBarSearchEnabled | 2 | feature/settings/SettingsAdditionalDirectory.kt:214；feature/settings/SettingsViewModel.kt:453 | 上游带来 |
| `bottom_bar_search_panel_enabled` | KEY_BOTTOM_BAR_SEARCH_PANEL_ENABLED | boolean | false | core/store/SettingsManager.kt:1590 | resolveBottomBarSearchPanelEnabled | 3 | app/src/test/java/com/android/bilix/app/core/store/BottomBarSearchPanelPreferenceTest.kt:14；app/src/test/java/com/android/bilix/app/core/store/BottomBarSearchPanelPreferenceTest.kt:23；app/src/test/java/com/android/bilix/app/core/store/BottomBarSearchPanelPreferenceTest.kt:26 | 上游带来 |
| `bottom_bar_search_inside_dock` | KEY_BOTTOM_BAR_SEARCH_INSIDE_DOCK | boolean | false | core/store/SettingsManager.kt:1592 | getBottomBarSearchInsideDock | 1 | feature/settings/SettingsAdditionalDirectory.kt:216 | 上游带来 |
| `keep_home_top_search_with_bottom_search` | KEY_KEEP_HOME_TOP_SEARCH | boolean | preferences.usesSideDockSearchDefaults() | core/store/SettingsManager.kt:1593 | getKeepHomeTopSearchWithBottomSearch | 1 | feature/settings/SettingsAdditionalDirectory.kt:217 | 上游带来 |
| `bottom_bar_scroll_compact_enabled` | KEY_BOTTOM_BAR_SCROLL_COMPACT_ENABLED | boolean | true | core/store/SettingsManager.kt:1594 | getBottomBarScrollCompactEnabled | 1 | feature/settings/SettingsAdditionalDirectory.kt:220 | 上游带来 |
| `linked_dock_merge_on_scroll_enabled` | KEY_LINKED_DOCK_MERGE_ON_SCROLL_ENABLED | boolean | true | core/store/SettingsManager.kt:1595 | getLinkedDockMergeOnScrollEnabled | 1 | feature/settings/SettingsAdditionalDirectory.kt:221 | 上游带来 |
| `list_scoped_search_enabled` | KEY_LIST_SCOPED_SEARCH_ENABLED | boolean | false | core/store/SettingsManager.kt:1597 | getListScopedSearchEnabled | 1 | feature/settings/SettingsAdditionalDirectory.kt:222 | 上游带来 |
| `bottom_bar_search_auto_expand_mode` | KEY_BOTTOM_BAR_SEARCH_AUTO_EXPAND_MODE | int | - | core/store/SettingsManager.kt:1598 | - | 0 | （无外部调用） | 上游带来 |
| `bottom_bar_search_layout_mode` | KEY_BOTTOM_BAR_SEARCH_LAYOUT_MODE | int | - | core/store/SettingsManager.kt:1600 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `android_native_liquid_glass_enabled` | KEY_ANDROID_NATIVE_LIQUID_GLASS_ENABLED | boolean | true | core/store/SettingsManager.kt:1602 | liquidGlassMasterEnabled | 0 | （无外部调用） | 上游带来 |
| `android_native_top_tab_liquid_glass_enabled` | KEY_LEGACY_ANDROID_NATIVE_TOP_TAB_LIQUID_GLASS_ENABLED | boolean | - | core/store/SettingsManager.kt:1604 | - | 0 | （无外部调用） | 上游带来 |
| `liquid_glass_enabled` | KEY_LIQUID_GLASS_ENABLED | boolean | false | core/store/SettingsManager.kt:1607 | getBottomBarLiquidGlassEnabled | 1 | feature/settings/SettingsViewModel.kt:452 | 上游带来 |
| `blur_intensity` | KEY_BLUR_INTENSITY | string | - | core/store/SettingsManager.kt:1614 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `display_mode` | KEY_DISPLAY_MODE | int | 0 | core/store/SettingsManager.kt:1616 | getDisplayMode | 2 | feature/onboarding/FirstLaunchSetupScreen.kt:203；feature/settings/SettingsViewModel.kt:443 | 上游带来 |
| `screen_display_mode_id` | KEY_SCREEN_DISPLAY_MODE_ID | int | 0 | core/store/SettingsManager.kt:1618 | getScreenDisplayModeId | 3 | MainActivity.kt:1149；feature/settings/screen/AppearanceSettingsScreen.kt:263；feature/video/VideoActivity.kt:164 | 上游带来 |
| `grid_column_count` | KEY_GRID_COLUMN_COUNT | int | 0 | core/store/SettingsManager.kt:1620 | getGridColumnCount | 1 | feature/settings/SettingsViewModel.kt:462 | 上游带来 |
| `grid_column_count_wide_portrait` | KEY_GRID_COLUMN_COUNT_WIDE_PORTRAIT | int | - | core/store/SettingsManager.kt:1621 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `grid_column_count_compact` | KEY_GRID_COLUMN_COUNT_COMPACT | int | 0 | core/store/SettingsManager.kt:1624 | liquidGlassStrength | 4 | feature/settings/SettingsViewModel.kt:680；feature/settings/SettingsViewModel.kt:750 | 上游带来 |
| `grid_column_customization_enabled` | KEY_GRID_COLUMN_CUSTOMIZATION_ENABLED | boolean | true | core/store/SettingsManager.kt:1625 | liquidGlassStrength | 4 | feature/settings/SettingsViewModel.kt:680；feature/settings/SettingsViewModel.kt:750 | 上游带来 |
| `grid_columns_shared_across_pages` | KEY_GRID_COLUMNS_SHARED_ACROSS_PAGES | boolean | true | core/store/SettingsManager.kt:1627 | liquidGlassStrength | 4 | feature/settings/SettingsViewModel.kt:680；feature/settings/SettingsViewModel.kt:750 | 上游带来 |
| `pinch_to_change_grid_columns_enabled` | KEY_PINCH_TO_CHANGE_GRID_COLUMNS_ENABLED | boolean | true | core/store/SettingsManager.kt:1629 | getPinchToChangeGridColumnsEnabled | 1 | feature/settings/SettingsAdditionalDirectory.kt:97 | 上游带来 |
| `home_feed_card_width_preset` | KEY_HOME_FEED_CARD_WIDTH_PRESET | int | HomeFeedCardWidthPreset.AUTO.value | core/store/SettingsManager.kt:1631 | liquidGlassStrength | 4 | feature/settings/SettingsViewModel.kt:680；feature/settings/SettingsViewModel.kt:750 | 上游带来 |
| `home_feed_card_style` | KEY_HOME_FEED_CARD_STYLE | int | HomeFeedCardStyle.CURRENT.value | core/store/SettingsManager.kt:1633 | getHomeFeedCardStyle | 8 | data/repository/VideoRepository.kt:445；feature/category/CategoryScreen.kt:206；feature/home/HomeScreen.kt:818 | 上游带来 |
| `home_hero_carousel_enabled` | KEY_HOME_HERO_CAROUSEL_ENABLED | boolean | false | core/store/SettingsManager.kt:1634 | getHomeHeroCarouselEnabled | 1 | feature/settings/SettingsAdditionalDirectory.kt:116 | 上游带来 |
| `home_hero_carousel_autoplay_enabled` | KEY_HOME_HERO_CAROUSEL_AUTOPLAY_ENABLED | boolean | false | core/store/SettingsManager.kt:1636 | getHomeHeroCarouselAutoplayEnabled | 1 | feature/settings/SettingsAdditionalDirectory.kt:117 | 上游带来 |
| `card_animation_enabled` | KEY_CARD_ANIMATION_ENABLED | boolean | false | core/store/SettingsManager.kt:1639 | getCardAnimationEnabled | 4 | feature/search/SearchScreen.kt:770；feature/settings/SettingsViewModel.kt:444；feature/video/ui/overlay/VideoPlayerOverlay.kt:3481 | 上游带来 |
| `card_transition_enabled` | KEY_CARD_TRANSITION_ENABLED | boolean | false | core/store/SettingsManager.kt:1641 | getCardTransitionEnabled | 2 | feature/search/SearchScreen.kt:824；feature/settings/SettingsViewModel.kt:445 | 上游带来 |
| `card_transition_method` | KEY_CARD_TRANSITION_METHOD | string | - | core/store/SettingsManager.kt:1642 | - | 0 | （无外部调用） | 上游带来 |
| `card_removal_dissolve_enabled` | KEY_CARD_REMOVAL_DISSOLVE_ENABLED | boolean | - | core/store/SettingsManager.kt:1643 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `card_removal_dissolve_quick` | KEY_CARD_REMOVAL_DISSOLVE_QUICK | boolean | - | core/store/SettingsManager.kt:1644 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `live_surface_card_transition_enabled` | KEY_LIVE_SURFACE_CARD_TRANSITION_ENABLED | boolean | false | core/store/SettingsManager.kt:1646 | getLiveSurfaceCardTransitionEnabled | 1 | feature/video/screen/VideoDetailScreenStateHolder.kt:550 | 上游带来 |
| `live_super_chat_panel_enabled` | KEY_LIVE_SUPER_CHAT_PANEL_ENABLED | boolean | true | core/store/SettingsManager.kt:1649 | getLiveSuperChatPanelEnabled | 1 | feature/live/LivePlayerScreen.kt:501 | 上游带来 |
| `live_super_chat_flash_enabled` | KEY_LIVE_SUPER_CHAT_FLASH_ENABLED | boolean | true | core/store/SettingsManager.kt:1650 | getLiveSuperChatFlashEnabled | 1 | feature/live/LivePlayerScreen.kt:504 | 上游带来 |
| `live_danmaku_enabled` | KEY_LIVE_DANMAKU_ENABLED | boolean | true | core/store/SettingsManager.kt:1652 | getLiveDanmakuEnabled | 2 | feature/live/LivePlayerScreen.kt:541；feature/nearby/NearbyHandoffHost.kt:228 | 上游带来 |
| `live_auto_wear_medal` | KEY_LIVE_AUTO_WEAR_MEDAL | boolean | false | core/store/SettingsManager.kt:1653 | getLiveAutoWearMedal | 2 | feature/live/components/LivePlaybackPreferencesDialog.kt:32；feature/live/components/LiveRoomMedalPanel.kt:69 | 上游带来 |
| `live_auto_mini_player_enabled` | KEY_LIVE_AUTO_MINI_PLAYER_ENABLED | boolean | true | core/store/SettingsManager.kt:1654 | getLiveAutoMiniPlayerEnabled | 2 | feature/live/components/LivePlaybackPreferencesDialog.kt:31；navigation/AppNavigation.kt:3677 | 上游带来 |
| `live_super_chat_persistent` | KEY_LIVE_SUPER_CHAT_PERSISTENT | boolean | false | core/store/SettingsManager.kt:1655 | getLiveSuperChatPersistent | 2 | feature/live/LivePlayerScreen.kt:507；feature/live/LivePlayerViewModel.kt:356 | 上游带来 |
| `live_super_chat_max_width_dp` | KEY_LIVE_SUPER_CHAT_MAX_WIDTH_DP | int | 360 | core/store/SettingsManager.kt:1657 | getLiveSuperChatMaxWidthDp | 1 | feature/live/LivePlayerScreen.kt:510 | 上游带来 |
| `live_super_chat_flash_opacity` | KEY_LIVE_SUPER_CHAT_FLASH_OPACITY | float | 1f | core/store/SettingsManager.kt:1659 | getLiveSuperChatFlashOpacity | 1 | feature/live/LivePlayerScreen.kt:513 | 上游带来 |
| `live_super_chat_flash_scale` | KEY_LIVE_SUPER_CHAT_FLASH_SCALE | float | 1f | core/store/SettingsManager.kt:1660 | getLiveSuperChatFlashScale | 1 | feature/live/LivePlayerScreen.kt:516 | 上游带来 |
| `live_portrait_expand_enabled` | KEY_LIVE_PORTRAIT_EXPAND_ENABLED | boolean | false | core/store/SettingsManager.kt:1661 | getLivePortraitExpandEnabled | 0 | （无外部调用） | 上游带来 |
| `live_keyboard_controls_enabled` | KEY_LIVE_KEYBOARD_CONTROLS_ENABLED | boolean | true | core/store/SettingsManager.kt:1663 | getLiveKeyboardControlsEnabled | 1 | feature/live/LivePlayerScreen.kt:535 | 上游带来 |
| `video_transition_realtime_blur_enabled` | KEY_VIDEO_TRANSITION_REALTIME_BLUR_ENABLED | boolean | false | core/store/SettingsManager.kt:1665 | getVideoTransitionRealtimeBlurEnabled | 3 | feature/settings/SettingsAdditionalDirectory.kt:198；feature/settings/screen/AnimationSettingsScreen.kt:438；navigation/AppNavigation.kt:633 | 上游带来 |
| `video_shared_transition_speed` | KEY_VIDEO_SHARED_TRANSITION_SPEED | int | - | core/store/SettingsManager.kt:1667 | - | 0 | （无外部调用） | 上游带来 |
| `video_shared_transition_custom_duration_millis` | KEY_VIDEO_SHARED_TRANSITION_CUSTOM_DURATION_MILLIS | int | - | core/store/SettingsManager.kt:1669 | - | 0 | （无外部调用） | 上游带来 |
| `global_drag_feedback_enabled` | KEY_GLOBAL_DRAG_FEEDBACK_ENABLED | boolean | true | core/store/SettingsManager.kt:1672 | getGlobalDragFeedbackEnabled | 2 | feature/settings/SettingsAdditionalDirectory.kt:135；feature/settings/screen/AnimationSettingsScreen.kt:198 | 上游带来 |
| `external_drag_share_enabled` | KEY_EXTERNAL_DRAG_SHARE_ENABLED | boolean | true | core/store/SettingsManager.kt:1673 | getExternalDragShareEnabled | 3 | MainActivity.kt:1587；feature/settings/SettingsAdditionalDirectory.kt:136；feature/settings/screen/AnimationSettingsScreen.kt:200 | 上游带来 |
| `ui_entrance_animation_enabled` | KEY_UI_ENTRANCE_ANIMATION_ENABLED | boolean | true | core/store/SettingsManager.kt:1674 | getUiEntranceAnimationEnabled | 2 | feature/settings/SettingsAdditionalDirectory.kt:137；feature/settings/screen/AnimationSettingsScreen.kt:181 | 上游带来 |
| `foldable_unfold_effect_enabled` | KEY_FOLDABLE_UNFOLD_EFFECT_ENABLED | boolean | true | core/store/SettingsManager.kt:1676 | getFoldableUnfoldEffectEnabled | 3 | core/ui/foldable/FoldableUnfoldFrostedEffect.kt:459；feature/settings/SettingsAdditionalDirectory.kt:138；feature/settings/screen/AnimationSettingsScreen.kt:187 | 上游带来 |
| `foldable_unfold_effect_intensity` | KEY_FOLDABLE_UNFOLD_EFFECT_INTENSITY | string | - | core/store/SettingsManager.kt:1678 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `foldable_unfold_effect_mode` | KEY_FOLDABLE_UNFOLD_EFFECT_MODE | string | - | core/store/SettingsManager.kt:1680 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `foldable_learned_swap_degrees` | KEY_FOLDABLE_LEARNED_SWAP_DEGREES | float | - | core/store/SettingsManager.kt:1682 | - | 0 | （无外部调用） | 上游带来 |
| `foldable_learned_swap_samples` | KEY_FOLDABLE_LEARNED_SWAP_SAMPLES | int | 0 | core/store/SettingsManager.kt:1684 | getFoldableLearnedHingeProfile | 3 | core/ui/foldable/FoldableUnfoldFrostedEffect.kt:260；core/ui/foldable/FoldableUnfoldFrostedEffect.kt:284；core/ui/foldable/FoldableUnfoldFrostedEffect.kt:1105 | 上游带来 |
| `foldable_splits_long` | KEY_FOLDABLE_SPLITS_LONG | boolean | - | core/store/SettingsManager.kt:1686 | - | 0 | （无外部调用） | 上游带来 |
| `foldable_form_factor` | KEY_FOLDABLE_FORM_FACTOR | string | - | core/store/SettingsManager.kt:1688 | - | 0 | （无外部调用） | 上游带来 |
| `foldable_imu_physical_side` | KEY_FOLDABLE_IMU_PHYSICAL_SIDE | int | 0 | core/store/SettingsManager.kt:1690 | getFoldableLearnedHingeProfile | 3 | core/ui/foldable/FoldableUnfoldFrostedEffect.kt:260；core/ui/foldable/FoldableUnfoldFrostedEffect.kt:284；core/ui/foldable/FoldableUnfoldFrostedEffect.kt:1105 | 上游带来 |
| `smart_visual_guard_enabled` | KEY_SMART_VISUAL_GUARD_ENABLED | boolean | - | core/store/SettingsManager.kt:1693 | - | 0 | （无外部调用） | 上游带来 |
| `runtime_visual_guard_enabled` | KEY_RUNTIME_VISUAL_GUARD_ENABLED | boolean | true | core/store/SettingsManager.kt:1695 | getRuntimeVisualGuardEnabled | 0 | （无外部调用） | 上游带来 |
| `compact_video_stats_on_cover` | KEY_COMPACT_VIDEO_STATS_ON_COVER | boolean | false | core/store/SettingsManager.kt:1698 | liquidGlassStrength | 4 | feature/settings/SettingsViewModel.kt:680；feature/settings/SettingsViewModel.kt:750 | 上游带来 |
| `low_quality_home_cover_in_data_saver` | KEY_LOW_QUALITY_HOME_COVER_IN_DATA_SAVER | boolean | false | core/store/SettingsManager.kt:1699 | getLowQualityHomeCoverInDataSaver | 0 | （无外部调用） | 上游带来 |
| `home_cover_glass_badges_visible` | KEY_HOME_COVER_GLASS_BADGES_VISIBLE | boolean | - | core/store/SettingsManager.kt:1701 | - | 0 | （无外部调用） | 上游带来 |
| `home_info_glass_badges_visible` | KEY_HOME_INFO_GLASS_BADGES_VISIBLE | boolean | - | core/store/SettingsManager.kt:1702 | - | 0 | （无外部调用） | 上游带来 |
| `home_card_badge_effect_mode` | KEY_HOME_CARD_BADGE_EFFECT_MODE | int | - | core/store/SettingsManager.kt:1703 | - | 0 | （无外部调用） | 上游带来 |
| `home_card_info_glass_mode` | KEY_HOME_CARD_INFO_GLASS_MODE | int | - | core/store/SettingsManager.kt:1704 | - | 0 | （无外部调用） | 上游带来 |
| `home_wallpaper_uri` | KEY_HOME_WALLPAPER_URI | string | "" | core/store/SettingsManager.kt:1705 | getHomeWallpaperUri | 1 | feature/home/subscription/SubscriptionFeedPage.kt:2028 | 上游带来 |
| `home_wallpaper_scale_mobile` | KEY_HOME_WALLPAPER_SCALE_MOBILE | float | 1f | core/store/SettingsManager.kt:1706 | getHomeWallpaperSelection | 3 | feature/profile/SplashWallpaperPickerSheet.kt:98；feature/settings/screen/AppearanceSettingsScreen.kt:476；navigation/AppNavigation.kt:891 | 上游带来 |
| `home_wallpaper_offset_x_mobile` | KEY_HOME_WALLPAPER_OFFSET_X_MOBILE | float | 0f | core/store/SettingsManager.kt:1707 | getHomeWallpaperSelection | 3 | feature/profile/SplashWallpaperPickerSheet.kt:98；feature/settings/screen/AppearanceSettingsScreen.kt:476；navigation/AppNavigation.kt:891 | 上游带来 |
| `home_wallpaper_offset_y_mobile` | KEY_HOME_WALLPAPER_OFFSET_Y_MOBILE | float | 0f | core/store/SettingsManager.kt:1708 | getHomeWallpaperSelection | 3 | feature/profile/SplashWallpaperPickerSheet.kt:98；feature/settings/screen/AppearanceSettingsScreen.kt:476；navigation/AppNavigation.kt:891 | 上游带来 |
| `home_wallpaper_scale_tablet` | KEY_HOME_WALLPAPER_SCALE_TABLET | float | 1f | core/store/SettingsManager.kt:1709 | getHomeWallpaperSelection | 3 | feature/profile/SplashWallpaperPickerSheet.kt:98；feature/settings/screen/AppearanceSettingsScreen.kt:476；navigation/AppNavigation.kt:891 | 上游带来 |
| `home_wallpaper_offset_x_tablet` | KEY_HOME_WALLPAPER_OFFSET_X_TABLET | float | 0f | core/store/SettingsManager.kt:1710 | getHomeWallpaperSelection | 3 | feature/profile/SplashWallpaperPickerSheet.kt:98；feature/settings/screen/AppearanceSettingsScreen.kt:476；navigation/AppNavigation.kt:891 | 上游带来 |
| `home_wallpaper_offset_y_tablet` | KEY_HOME_WALLPAPER_OFFSET_Y_TABLET | float | 0f | core/store/SettingsManager.kt:1711 | getHomeWallpaperSelection | 3 | feature/profile/SplashWallpaperPickerSheet.kt:98；feature/settings/screen/AppearanceSettingsScreen.kt:476；navigation/AppNavigation.kt:891 | 上游带来 |
| `home_wallpaper_effect_mode` | KEY_HOME_WALLPAPER_EFFECT_MODE | int | HomeWallpaperEffectMode.OFF.value | core/store/SettingsManager.kt:1712 | getHomeWallpaperEffectMode | 4 | feature/home/subscription/SubscriptionFeedPage.kt:2035；feature/message/ChatScreen.kt:691；feature/profile/SplashWallpaperPickerSheet.kt:100 | 上游带来 |
| `home_wallpaper_effect_scope` | KEY_HOME_WALLPAPER_EFFECT_SCOPE | int | HomeWallpaperEffectScope.DEFAULT.value | core/store/SettingsManager.kt:1713 | getHomeWallpaperEffectScope | 1 | feature/settings/SettingsAdditionalDirectory.kt:407 | 上游带来 |
| `home_up_badges_visible` | KEY_HOME_UP_BADGES_VISIBLE | boolean | false | core/store/SettingsManager.kt:1714 | getHomeUpBadgesVisible | 4 | feature/partition/PartitionScreen.kt:1713；feature/settings/SettingsAdditionalDirectory.kt:102；feature/video/screen/VideoDetailScreenStateHolder.kt:544 | 上游带来 |
| `home_refresh_tip_visible` | KEY_HOME_REFRESH_TIP_VISIBLE | boolean | true | core/store/SettingsManager.kt:1715 | getHomeRefreshTipVisible | 1 | feature/settings/SettingsAdditionalDirectory.kt:103 | 上游带来 |
| `refresh_locator_button_visible` | KEY_REFRESH_LOCATOR_BUTTON_VISIBLE | boolean | true | core/store/SettingsManager.kt:1716 | getRefreshLocatorButtonVisible | 2 | feature/dynamic/DynamicScreen.kt:419；feature/settings/SettingsAdditionalDirectory.kt:105 | 上游带来 |
| `refresh_locator_duration_seconds` | KEY_REFRESH_LOCATOR_DURATION | int | 3 | core/store/SettingsManager.kt:1717 | liquidGlassStrength | 4 | feature/settings/SettingsViewModel.kt:680；feature/settings/SettingsViewModel.kt:750 | 上游带来 |
| `refresh_locator_position_x` | KEY_REFRESH_LOCATOR_POSITION_X | float | 1f | core/store/SettingsManager.kt:1718 | liquidGlassStrength | 4 | feature/settings/SettingsViewModel.kt:680；feature/settings/SettingsViewModel.kt:750 | 上游带来 |
| `refresh_locator_position_y` | KEY_REFRESH_LOCATOR_POSITION_Y | float | 1f | core/store/SettingsManager.kt:1719 | liquidGlassStrength | 4 | feature/settings/SettingsViewModel.kt:680；feature/settings/SettingsViewModel.kt:750 | 上游带来 |
| `home_refresh_undo_visible` | KEY_HOME_REFRESH_UNDO_VISIBLE | boolean | true | core/store/SettingsManager.kt:1720 | getHomeRefreshUndoVisible | 1 | feature/settings/SettingsAdditionalDirectory.kt:107 | 上游带来 |
| `home_up_avatars_visible` | KEY_HOME_UP_AVATARS_VISIBLE | boolean | false | core/store/SettingsManager.kt:1721 | getHomeUpAvatarsVisible | 3 | feature/home/HomeViewModel.kt:390；feature/settings/SettingsAdditionalDirectory.kt:101；navigation/AppNavigation.kt:640 | 上游带来 |
| `home_publish_time_visible` | KEY_HOME_PUBLISH_TIME_VISIBLE | boolean | true | core/store/SettingsManager.kt:1722 | getHomePublishTimeVisible | 2 | feature/partition/PartitionScreen.kt:1719；feature/settings/SettingsAdditionalDirectory.kt:100 | 上游带来 |
| `full_video_card_content_visible` | KEY_FULL_VIDEO_CARD_CONTENT_VISIBLE | boolean | false | core/store/SettingsManager.kt:1723 | getFullVideoCardContentVisible | 1 | feature/settings/SettingsAdditionalDirectory.kt:98 | 上游带来 |
| `video_card_long_press_action_enabled` | KEY_VIDEO_CARD_LONG_PRESS_ACTION_ENABLED | boolean | false | core/store/SettingsManager.kt:1725 | getVideoCardLongPressActionEnabled | 1 | feature/settings/SettingsAdditionalDirectory.kt:124 | 上游带来 |
| `video_card_open_up_space` | KEY_VIDEO_CARD_OPEN_UP_SPACE | boolean | true | core/store/SettingsManager.kt:1727 | getVideoCardOpenUpSpace | 1 | feature/settings/SettingsAdditionalDirectory.kt:130 | 上游带来 |
| `home_card_dynamic_tint_enabled` | KEY_HOME_CARD_DYNAMIC_TINT_ENABLED | boolean | false | core/store/SettingsManager.kt:1728 | getHomeCardDynamicTintEnabled | 1 | feature/video/VideoActivity.kt:267 | 上游带来 |
| `home_card_fixed_blur_enabled` | KEY_HOME_CARD_FIXED_BLUR_ENABLED | boolean | false | core/store/SettingsManager.kt:1730 | getHomeCardBackgroundMode | 2 | feature/settings/SettingsAdditionalDirectory.kt:112；feature/video/VideoActivity.kt:270 | 上游带来 |
| `home_card_frosted_glass_enabled` | KEY_HOME_CARD_FROSTED_GLASS_ENABLED | boolean | - | core/store/SettingsManager.kt:1732 | - | 0 | （无外部调用） | 上游带来 |
| `home_video_duration_badges_visible` | KEY_HOME_VIDEO_DURATION_BADGES_VISIBLE | boolean | true | core/store/SettingsManager.kt:1734 | getHomeDurationStyle | 3 | feature/partition/PartitionScreen.kt:1716；feature/search/SearchScreen.kt:771；feature/settings/SettingsAdditionalDirectory.kt:405 | 上游带来 |
| `home_duration_style` | KEY_HOME_DURATION_STYLE | int | - | core/store/SettingsManager.kt:1736 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `crash_tracking_consent_shown` | KEY_CRASH_TRACKING_CONSENT_SHOWN | boolean | false | core/store/SettingsManager.kt:1738 | getCrashTrackingConsentShown | 0 | （无外部调用） | 上游带来 |
| `liquid_glass_mode` | KEY_LIQUID_GLASS_MODE | int | - | core/store/SettingsManager.kt:1739 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `liquid_glass_strength` | KEY_LIQUID_GLASS_STRENGTH | float | resolveDefaultLiquidGlassStrength(mode) | core/store/SettingsManager.kt:1740 | strength | 19 | feature/home/components/LiquidIndicator.kt:467；feature/home/components/LiquidIndicator.kt:468；feature/home/components/LiquidIndicator.kt:469 | 上游带来 |
| `progressive_top_blur_enabled` | KEY_PROGRESSIVE_TOP_BLUR_ENABLED | boolean | false | core/store/SettingsManager.kt:1741 | getProgressiveTopBlurEnabled | 1 | feature/settings/SettingsViewModel.kt:590 | 上游带来 |
| `progressive_top_fade_enabled` | KEY_PROGRESSIVE_TOP_FADE_ENABLED | boolean | true | core/store/SettingsManager.kt:1743 | getProgressiveTopFadeEnabled | 1 | feature/settings/SettingsViewModel.kt:591 | 上游带来 |
| `bottom_bar_order` | KEY_BOTTOM_BAR_ORDER | string | DEFAULT_BOTTOM_BAR_ORDER = "HOME | core/store/SettingsManager.kt:1746 | orderString | 0 | （无外部调用） | 上游带来 |
| `bottom_bar_visible_tabs` | KEY_BOTTOM_BAR_VISIBLE_TABS | string | DEFAULT_BOTTOM_BAR_VISIBLE_TABS = "HOME | core/store/SettingsManager.kt:1747 | tabsString | 0 | （无外部调用） | 上游带来 |
| `bottom_bar_item_colors` | KEY_BOTTOM_BAR_ITEM_COLORS | string | "" | core/store/SettingsManager.kt:1748 | getBottomBarItemColors | 0 | （无外部调用） | 上游带来 |
| `comment_default_sort_mode` | KEY_COMMENT_DEFAULT_SORT_MODE | int | 3 | core/store/SettingsManager.kt:1752 | value | 0 | （无外部调用） | 上游带来 |
| `comment_fraud_detection_enabled` | KEY_COMMENT_FRAUD_DETECTION_ENABLED | boolean | false | core/store/SettingsManager.kt:1753 | getCommentFraudDetectionEnabled | 3 | feature/comment/visibility/PostedCommentVisibility.kt:49；feature/settings/PlaybackSettingDirectory.kt:148；feature/settings/screen/PlaybackSettingsScreen.kt:1949 | 上游带来 |
| `auto_cache_clear_interval_days` | KEY_AUTO_CACHE_CLEAR_INTERVAL | int | AutoCacheClearInterval.NEVER.days | core/store/SettingsManager.kt:1755 | days | 0 | （无外部调用） | 上游带来 |
| `auto_cache_clear_threshold_gb` | KEY_AUTO_CACHE_CLEAR_THRESHOLD_GB | int | - | core/store/SettingsManager.kt:1756 | - | 0 | （无外部调用） | 上游带来 |
| `last_auto_cache_clear_at` | KEY_LAST_AUTO_CACHE_CLEAR_AT | long | 0L | core/store/SettingsManager.kt:1757 | getLastAutoCacheClearAt | 2 | core/util/CacheUtils.kt:90；feature/settings/screen/SettingsScreen.kt:468 | 上游带来 |
| `comment_avatar_push_enabled` | KEY_COMMENT_AVATAR_PUSH_ENABLED | boolean | false | core/store/SettingsManager.kt:1758 | getCommentAvatarPushEnabled | 3 | feature/settings/PlaybackSettingDirectory.kt:149；feature/settings/screen/PlaybackSettingsScreen.kt:1951；feature/video/ui/components/CommentAvatarPush.kt:157 | 上游带来 |
| `comment_member_decorations_enabled` | KEY_COMMENT_MEMBER_DECORATIONS_ENABLED | boolean | false | core/store/SettingsManager.kt:1760 | getCommentMemberDecorationsEnabled | 5 | feature/bangumi/ui/player/BangumiPlayerContent.kt:170；feature/settings/PlaybackSettingDirectory.kt:151；feature/settings/screen/PlaybackSettingsScreen.kt:1955 | 上游带来 |
| `sub_reply_preview_likes_enabled` | KEY_SUB_REPLY_PREVIEW_LIKES_ENABLED | boolean | true | core/store/SettingsManager.kt:1762 | getCommentDisplaySettings | 2 | MainActivity.kt:1475；feature/video/VideoActivity.kt:264 | 上游带来 |
| `comment_ip_location_enabled` | KEY_COMMENT_IP_LOCATION_ENABLED | boolean | true | core/store/SettingsManager.kt:1764 | getCommentDisplaySettings | 2 | MainActivity.kt:1475；feature/video/VideoActivity.kt:264 | 上游带来 |
| `comment_sex_enabled` | KEY_COMMENT_SEX_ENABLED | boolean | false | core/store/SettingsManager.kt:1765 | getCommentDisplaySettings | 2 | MainActivity.kt:1475；feature/video/VideoActivity.kt:264 | 上游带来 |
| `detailed_comment_time_enabled` | KEY_DETAILED_COMMENT_TIME_ENABLED | boolean | false | core/store/SettingsManager.kt:1766 | getCommentDisplaySettings | 2 | MainActivity.kt:1475；feature/video/VideoActivity.kt:264 | 上游带来 |
| `comment_reply_preview_visible` | KEY_COMMENT_REPLY_PREVIEW_VISIBLE | boolean | true | core/store/SettingsManager.kt:1768 | getCommentDisplaySettings | 2 | MainActivity.kt:1475；feature/video/VideoActivity.kt:264 | 上游带来 |
| `comment_hide_search_keywords` | KEY_COMMENT_HIDE_SEARCH_KEYWORDS | boolean | true | core/store/SettingsManager.kt:1770 | getCommentDisplaySettings | 2 | MainActivity.kt:1475；feature/video/VideoActivity.kt:264 | 上游带来 |
| `sub_reply_threaded_enabled` | KEY_SUB_REPLY_THREADED_ENABLED | boolean | false | core/store/SettingsManager.kt:1776 | getSubReplyThreadedEnabled | 3 | feature/settings/PlaybackSettingDirectory.kt:141；feature/settings/screen/PlaybackSettingsScreen.kt:1965；feature/video/ui/components/SubReplyDetailComponents.kt:516 | 上游带来 |
| `sub_reply_loaded_count_enabled` | KEY_SUB_REPLY_LOADED_COUNT_ENABLED | boolean | false | core/store/SettingsManager.kt:1777 | getSubReplyLoadedCountEnabled | 3 | feature/settings/PlaybackSettingDirectory.kt:147；feature/settings/screen/PlaybackSettingsScreen.kt:1967；feature/video/ui/components/SubReplyDetailComponents.kt:514 | 上游带来 |
| `image_preview_long_press_save_enabled` | KEY_IMAGE_PREVIEW_LONG_PRESS_SAVE_ENABLED | boolean | true | core/store/SettingsManager.kt:1779 | getImagePreviewLongPressSaveEnabled | 3 | feature/dynamic/components/ImagePreviewDialog.kt:566；feature/settings/PlaybackSettingDirectory.kt:153；feature/settings/screen/PlaybackSettingsScreen.kt:1969 | 上游带来 |
| `image_preview_3d_page_enabled` | KEY_IMAGE_PREVIEW_3D_PAGE_ENABLED | boolean | false | core/store/SettingsManager.kt:1781 | getImagePreview3dPageEnabled | 3 | feature/dynamic/components/ImagePreviewDialog.kt:568；feature/settings/PlaybackSettingDirectory.kt:154；feature/settings/screen/PlaybackSettingsScreen.kt:1971 | 上游带来 |
| `stop_playback_on_exit` | KEY_STOP_PLAYBACK_ON_EXIT | boolean | false | core/store/SettingsManager.kt:1784 | getStopPlaybackOnExit | 2 | feature/settings/PlaybackSettingDirectory.kt:59；feature/settings/share/SettingsShareService.kt:95 | 上游带来 |
| `background_playback_enabled` | KEY_BACKGROUND_PLAYBACK_ENABLED | boolean | true | core/store/SettingsManager.kt:1785 | getBackgroundPlaybackEnabled | 6 | feature/live/LivePlayerScreen.kt:371；feature/settings/PlaybackSettingDirectory.kt:60；feature/settings/SettingsSceneRecipesSection.kt:219 | 上游带来 |
| `super_island_media_share_enabled` | KEY_SUPER_ISLAND_MEDIA_SHARE_ENABLED | boolean | true | core/store/SettingsManager.kt:1786 | getSuperIslandMediaShareEnabled | 3 | feature/audio/player/SystemMediaPreferences.kt:61；feature/settings/PlaybackSettingDirectory.kt:62；feature/video/player/MiniPlayerManager.kt:4270 | 上游带来 |
| `audio_focus_enabled` | KEY_AUDIO_FOCUS_ENABLED | boolean | true | core/store/SettingsManager.kt:1787 | getAudioFocusEnabled | 1 | feature/settings/PlaybackSettingDirectory.kt:61 | 上游带来 |
| `audio_mode_auto_pip_enabled` | KEY_AUDIO_MODE_AUTO_PIP_ENABLED | boolean | false | core/store/SettingsManager.kt:1788 | getAudioModeAutoPipEnabled | 1 | feature/settings/PlaybackSettingDirectory.kt:79 | 上游带来 |
| `audio_now_playing_bar_enabled` | KEY_AUDIO_NOW_PLAYING_BAR_ENABLED | boolean | true | core/store/SettingsManager.kt:1789 | getAudioNowPlayingBarEnabled | 4 | MainActivity.kt:2039；feature/settings/PlaybackSettingDirectory.kt:63；feature/video/screen/AudioModeMusicPlayer.kt:510 | 上游带来 |
| `audio_now_playing_bar_delete_button` | KEY_AUDIO_NOW_PLAYING_BAR_DELETE_BUTTON | boolean | true | core/store/SettingsManager.kt:1790 | getAudioNowPlayingBarDeleteButton | 3 | feature/settings/PlaybackSettingDirectory.kt:66；feature/settings/screen/PlaybackSettingsScreen.kt:205；navigation/AppNavigation.kt:2724 | 上游带来 |
| `audio_now_playing_bar_immersive_enabled` | KEY_AUDIO_NOW_PLAYING_BAR_IMMERSIVE_ENABLED | boolean | true | core/store/SettingsManager.kt:1791 | getAudioNowPlayingBarImmersiveEnabled | 2 | feature/settings/PlaybackSettingDirectory.kt:67；navigation/AppNavigationBottomChrome.kt:553 | 上游带来 |
| `audio_now_playing_bar_opens_audio_mode` | KEY_AUDIO_NOW_PLAYING_BAR_OPENS_AUDIO_MODE | boolean | false | core/store/SettingsManager.kt:1793 | getAudioNowPlayingBarOpensAudioMode | 2 | feature/settings/PlaybackSettingDirectory.kt:65；navigation/AppNavigation.kt:2721 | 上游带来 |
| `music_lyrics_ui_style` | KEY_MUSIC_LYRICS_UI_STYLE | int | MusicLyricsUiStyle.ARC.value | core/store/SettingsManager.kt:1795 | getMusicLyricsUiStyle | 3 | feature/audio/screen/MusicPlayerContent.kt:689；feature/audio/screen/MusicPlayerContent.kt:3408；feature/settings/SettingsAdditionalDirectory.kt:337 | 上游带来 |
| `music_player_ui_style` | KEY_MUSIC_PLAYER_UI_STYLE | int | MusicPlayerUiStyle.ALBUM.value | core/store/SettingsManager.kt:1796 | getMusicPlayerUiStyle | 3 | feature/audio/screen/MusicPlayerContent.kt:685；feature/settings/SettingsAdditionalDirectory.kt:336；feature/video/screen/AudioModeScreen.kt:417 | 上游带来 |
| `video_ai_summary_entry_enabled` | KEY_VIDEO_AI_SUMMARY_ENTRY_ENABLED | boolean | true | core/store/SettingsManager.kt:1797 | getVideoAiSummaryEntryEnabled | 4 | feature/settings/PlaybackSettingDirectory.kt:116；feature/settings/screen/PlaybackSettingsScreen.kt:1935；feature/video/screen/VideoContentSection.kt:2306 | 上游带来 |
| `video_note_enabled` | KEY_VIDEO_NOTE_ENABLED | boolean | true | core/store/SettingsManager.kt:1798 | getVideoNoteEnabled | 4 | feature/settings/PlaybackSettingDirectory.kt:118；feature/settings/screen/PlaybackSettingsScreen.kt:1939；feature/video/screen/VideoContentSection.kt:2310 | 上游带来 |
| `video_note_default_collapsed` | KEY_VIDEO_NOTE_DEFAULT_COLLAPSED | boolean | true | core/store/SettingsManager.kt:1799 | getVideoNoteDefaultCollapsed | 3 | feature/settings/PlaybackSettingDirectory.kt:119；feature/settings/screen/PlaybackSettingsScreen.kt:1941；feature/video/screen/VideoDetailScreenStateHolder.kt:1419 | 上游带来 |
| `video_info_default_expanded` | KEY_VIDEO_INFO_DEFAULT_EXPANDED | boolean | false | core/store/SettingsManager.kt:1800 | getVideoInfoDefaultExpanded | 4 | feature/settings/PlaybackSettingDirectory.kt:110；feature/settings/screen/PlaybackSettingsScreen.kt:1943；feature/video/screen/TabletVideoLayout.kt:1971 | 上游带来 |
| `video_argue_msg_shown` | KEY_VIDEO_ARGUE_MSG_SHOWN | boolean | true | core/store/SettingsManager.kt:1801 | getVideoArgueMsgShown | 4 | feature/settings/PlaybackSettingDirectory.kt:111；feature/settings/screen/PlaybackSettingsScreen.kt:1945；feature/video/ui/overlay/glass/PortraitPagerControls.kt:56 | 上游带来 |
| `video_tag_size_preset` | KEY_VIDEO_TAG_SIZE_PRESET | int | AppTagChipSize.STANDARD.value | core/store/SettingsManager.kt:1802 | getVideoTagSizePreset | 3 | feature/settings/SettingsAdditionalDirectory.kt:349；feature/settings/screen/PlaybackSettingsScreen.kt:2428；feature/video/ui/section/VideoInfoSection.kt:1079 | 上游带来 |
| `video_detail_bgm_visible` | KEY_VIDEO_DETAIL_BGM_VISIBLE | boolean | true | core/store/SettingsManager.kt:1803 | getVideoDetailBgmVisible | 4 | feature/settings/PlaybackSettingDirectory.kt:117；feature/settings/screen/PlaybackSettingsScreen.kt:1937；feature/video/ui/section/VideoInfoSection.kt:546 | 上游带来 |
| `video_detail_chrome_scroll_hide_enabled` | KEY_VIDEO_DETAIL_CHROME_SCROLL_HIDE_ENABLED | boolean | false | core/store/SettingsManager.kt:1804 | getVideoDetailChromeScrollHideEnabled | 5 | feature/bangumi/ui/player/BangumiCommentPanel.kt:121；feature/settings/PlaybackSettingDirectory.kt:155；feature/settings/screen/PlaybackSettingsScreen.kt:3209 | 上游带来 |
| `click_to_play` | KEY_CLICK_TO_PLAY | boolean | true | core/store/SettingsManager.kt:2147 | getClickToPlay | 7 | feature/download/OfflineVideoPlayerScreen.kt:1197；feature/settings/PlaybackSettingDirectory.kt:89；feature/settings/screen/PlaybackSettingsScreen.kt:1987 | 上游带来 |
| `resume_playback_prompt_enabled` | KEY_RESUME_PLAYBACK_PROMPT_ENABLED | boolean | true | core/store/SettingsManager.kt:2148 | getResumePlaybackPromptEnabled | 3 | feature/settings/PlaybackSettingDirectory.kt:90；feature/settings/screen/PlaybackSettingsScreen.kt:1915；feature/settings/share/SettingsShareService.kt:92 | 上游带来 |
| `space_played_video_locate_prompt_enabled` | KEY_SPACE_PLAYED_VIDEO_LOCATE_PROMPT_ENABLED | boolean | true | core/store/SettingsManager.kt:2149 | getSpacePlayedVideoLocatePromptEnabled | 3 | feature/settings/PlaybackSettingDirectory.kt:92；feature/settings/screen/PlaybackSettingsScreen.kt:1916；feature/space/SpaceScreen.kt:535 | 上游带来 |
| `resilient_video_buffer` | KEY_RESILIENT_VIDEO_BUFFER | boolean | false | core/store/SettingsManager.kt:2237 | getResilientVideoBuffer | 2 | feature/settings/PlaybackSettingDirectory.kt:85；feature/settings/screen/PlaybackSettingsScreen.kt:1521 | 上游带来 |
| `weak_network_degrade_prompt_enabled` | KEY_WEAK_NETWORK_DEGRADE_PROMPT_ENABLED | boolean | true | core/store/SettingsManager.kt:2260 | getWeakNetworkDegradePromptEnabled | 3 | feature/settings/PlaybackSettingDirectory.kt:86；feature/settings/screen/PlaybackSettingsScreen.kt:1526；feature/video/ui/overlay/WeakNetworkQualityDegradeBanner.kt:387 | 上游带来 |
| `weak_network_prompt_strictness` | KEY_WEAK_NETWORK_PROMPT_STRICTNESS | int | 0 | core/store/SettingsManager.kt:2262 | getWeakNetworkAdaptiveLearningState | 2 | feature/settings/screen/PlaybackSettingsScreen.kt:1529；feature/video/ui/overlay/WeakNetworkQualityDegradeBanner.kt:396 | 上游带来 |
| `weak_network_prompt_consecutive_negative` | KEY_WEAK_NETWORK_PROMPT_CONSECUTIVE_NEGATIVE | int | 0 | core/store/SettingsManager.kt:2264 | getWeakNetworkAdaptiveLearningState | 2 | feature/settings/screen/PlaybackSettingsScreen.kt:1529；feature/video/ui/overlay/WeakNetworkQualityDegradeBanner.kt:396 | 上游带来 |
| `weak_network_prompt_accepted_count` | KEY_WEAK_NETWORK_PROMPT_ACCEPTED_COUNT | int | 0 | core/store/SettingsManager.kt:2266 | getWeakNetworkAdaptiveLearningState | 2 | feature/settings/screen/PlaybackSettingsScreen.kt:1529；feature/video/ui/overlay/WeakNetworkQualityDegradeBanner.kt:396 | 上游带来 |
| `weak_network_prompt_dismissed_count` | KEY_WEAK_NETWORK_PROMPT_DISMISSED_COUNT | int | 0 | core/store/SettingsManager.kt:2268 | getWeakNetworkAdaptiveLearningState | 2 | feature/settings/screen/PlaybackSettingsScreen.kt:1529；feature/video/ui/overlay/WeakNetworkQualityDegradeBanner.kt:396 | 上游带来 |
| `weak_network_prompt_ignored_count` | KEY_WEAK_NETWORK_PROMPT_IGNORED_COUNT | int | 0 | core/store/SettingsManager.kt:2270 | getWeakNetworkAdaptiveLearningState | 2 | feature/settings/screen/PlaybackSettingsScreen.kt:1529；feature/video/ui/overlay/WeakNetworkQualityDegradeBanner.kt:396 | 上游带来 |
| `weak_network_prompt_cooldown_until` | KEY_WEAK_NETWORK_PROMPT_COOLDOWN_UNTIL | long | 0L | core/store/SettingsManager.kt:2272 | getWeakNetworkAdaptiveLearningState | 2 | feature/settings/screen/PlaybackSettingsScreen.kt:1529；feature/video/ui/overlay/WeakNetworkQualityDegradeBanner.kt:396 | 上游带来 |
| `weak_network_prompt_mobile_strictness` | KEY_WEAK_NETWORK_PROMPT_MOBILE_STRICTNESS | int | 0 | core/store/SettingsManager.kt:2274 | getWeakNetworkAdaptiveLearningState | 2 | feature/settings/screen/PlaybackSettingsScreen.kt:1529；feature/video/ui/overlay/WeakNetworkQualityDegradeBanner.kt:396 | 上游带来 |
| `weak_network_prompt_mobile_consecutive_negative` | KEY_WEAK_NETWORK_PROMPT_MOBILE_CONSECUTIVE_NEGATIVE | int | 0 | core/store/SettingsManager.kt:2276 | getWeakNetworkAdaptiveLearningState | 2 | feature/settings/screen/PlaybackSettingsScreen.kt:1529；feature/video/ui/overlay/WeakNetworkQualityDegradeBanner.kt:396 | 上游带来 |
| `weak_network_prompt_mobile_accepted_count` | KEY_WEAK_NETWORK_PROMPT_MOBILE_ACCEPTED_COUNT | int | 0 | core/store/SettingsManager.kt:2278 | getWeakNetworkAdaptiveLearningState | 2 | feature/settings/screen/PlaybackSettingsScreen.kt:1529；feature/video/ui/overlay/WeakNetworkQualityDegradeBanner.kt:396 | 上游带来 |
| `weak_network_prompt_mobile_dismissed_count` | KEY_WEAK_NETWORK_PROMPT_MOBILE_DISMISSED_COUNT | int | 0 | core/store/SettingsManager.kt:2280 | getWeakNetworkAdaptiveLearningState | 2 | feature/settings/screen/PlaybackSettingsScreen.kt:1529；feature/video/ui/overlay/WeakNetworkQualityDegradeBanner.kt:396 | 上游带来 |
| `weak_network_prompt_mobile_ignored_count` | KEY_WEAK_NETWORK_PROMPT_MOBILE_IGNORED_COUNT | int | 0 | core/store/SettingsManager.kt:2282 | getWeakNetworkAdaptiveLearningState | 2 | feature/settings/screen/PlaybackSettingsScreen.kt:1529；feature/video/ui/overlay/WeakNetworkQualityDegradeBanner.kt:396 | 上游带来 |
| `weak_network_prompt_mobile_cooldown_until` | KEY_WEAK_NETWORK_PROMPT_MOBILE_COOLDOWN_UNTIL | long | 0L | core/store/SettingsManager.kt:2284 | getWeakNetworkAdaptiveLearningState | 2 | feature/settings/screen/PlaybackSettingsScreen.kt:1529；feature/video/ui/overlay/WeakNetworkQualityDegradeBanner.kt:396 | 上游带来 |
| `external_playlist_auto_continue` | KEY_EXTERNAL_PLAYLIST_AUTO_CONTINUE | boolean | true | core/store/SettingsManager.kt:2397 | getExternalPlaylistAutoContinue | 3 | feature/settings/PlaybackSettingDirectory.kt:106；feature/settings/screen/PlaybackSettingsScreen.kt:1911；feature/video/ui/pager/PortraitVideoPager.kt:537 | 上游带来 |
| `space_collection_continue_to_uploads` | KEY_SPACE_COLLECTION_CONTINUE_TO_UPLOADS | boolean | false | core/store/SettingsManager.kt:2400 | getSpaceCollectionContinueToUploads | 2 | feature/settings/PlaybackSettingDirectory.kt:107；feature/settings/screen/PlaybackSettingsScreen.kt:1913 | 上游带来 |
| `liquid_glass_style` | KEY_LIQUID_GLASS_STYLE | int | LiquidGlassStyle.SUKISU.value | core/store/SettingsManager.kt:5232 | getLiquidGlassStyle | 1 | feature/settings/SettingsViewModel.kt:457 | 上游带来 |
| `danmaku_enabled` | KEY_DANMAKU_ENABLED | boolean | - | core/store/SettingsManager.kt:5612 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `danmaku_opacity` | KEY_DANMAKU_OPACITY | float | - | core/store/SettingsManager.kt:5613 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `danmaku_font_scale` | KEY_DANMAKU_FONT_SCALE | float | - | core/store/SettingsManager.kt:5614 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `danmaku_speed` | KEY_DANMAKU_SPEED | float | - | core/store/SettingsManager.kt:5615 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `danmaku_area` | KEY_DANMAKU_AREA | float | - | core/store/SettingsManager.kt:5616 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `danmaku_font_weight` | KEY_DANMAKU_FONT_WEIGHT | int | - | core/store/SettingsManager.kt:5617 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `danmaku_stroke_width` | KEY_DANMAKU_STROKE_WIDTH | float | - | core/store/SettingsManager.kt:5618 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `danmaku_text_color` | KEY_DANMAKU_TEXT_COLOR | int | - | core/store/SettingsManager.kt:5619 | getDanmakuTextColor | 0 | （无外部调用） | 上游带来 |
| `danmaku_line_height` | KEY_DANMAKU_LINE_HEIGHT | float | - | core/store/SettingsManager.kt:5620 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `danmaku_scroll_duration_seconds` | KEY_DANMAKU_SCROLL_DURATION_SECONDS | float | - | core/store/SettingsManager.kt:5621 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `danmaku_static_duration_seconds` | KEY_DANMAKU_STATIC_DURATION_SECONDS | float | - | core/store/SettingsManager.kt:5623 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `danmaku_scroll_fixed_velocity` | KEY_DANMAKU_SCROLL_FIXED_VELOCITY | boolean | - | core/store/SettingsManager.kt:5625 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `danmaku_static_to_scroll` | KEY_DANMAKU_STATIC_TO_SCROLL | boolean | - | core/store/SettingsManager.kt:5627 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `danmaku_massive_mode` | KEY_DANMAKU_MASSIVE_MODE | boolean | - | core/store/SettingsManager.kt:5629 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `danmaku_allow_scroll` | KEY_DANMAKU_ALLOW_SCROLL | boolean | - | core/store/SettingsManager.kt:5630 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `danmaku_allow_top` | KEY_DANMAKU_ALLOW_TOP | boolean | - | core/store/SettingsManager.kt:5631 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `danmaku_allow_bottom` | KEY_DANMAKU_ALLOW_BOTTOM | boolean | - | core/store/SettingsManager.kt:5632 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `danmaku_allow_colorful` | KEY_DANMAKU_ALLOW_COLORFUL | boolean | - | core/store/SettingsManager.kt:5633 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `danmaku_allow_special` | KEY_DANMAKU_ALLOW_SPECIAL | boolean | - | core/store/SettingsManager.kt:5634 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `danmaku_tap_interaction_enabled` | KEY_DANMAKU_TAP_INTERACTION_ENABLED | boolean | true | core/store/SettingsManager.kt:5635 | getDanmakuTapInteractionEnabled | 2 | feature/settings/PlaybackSettingDirectory.kt:108；feature/settings/screen/PlaybackSettingsScreen.kt:1895 | 上游带来 |
| `danmaku_block_attention_commands` | KEY_DANMAKU_BLOCK_ATTENTION_COMMANDS | boolean | false | core/store/SettingsManager.kt:5636 | getDanmakuHideInteractiveCommands | 2 | feature/settings/PlaybackSettingDirectory.kt:109；feature/settings/screen/PlaybackSettingsScreen.kt:1897 | 上游带来 |
| `danmaku_smart_occlusion` | KEY_DANMAKU_SMART_OCCLUSION | boolean | false | core/store/SettingsManager.kt:5638 | shared | 0 | （无外部调用） | 上游带来 |
| `danmaku_weight_filter_level` | KEY_DANMAKU_WEIGHT_FILTER_LEVEL | int | 0 | core/store/SettingsManager.kt:5639 | getDanmakuWeightFilterLevel | 0 | （无外部调用） | 上游带来 |
| `danmaku_fullscreen_panel_width_mode` | KEY_DANMAKU_FULLSCREEN_PANEL_WIDTH_MODE | int | - | core/store/SettingsManager.kt:5640 | - | 0 | （无外部调用） | 上游带来 |
| `danmaku_block_rules` | KEY_DANMAKU_BLOCK_RULES | string | - | core/store/SettingsManager.kt:5642 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `danmaku_merge_duplicates` | KEY_DANMAKU_MERGE_DUPLICATES | boolean | - | core/store/SettingsManager.kt:5643 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `danmaku_duplicate_merge_window_ms` | KEY_DANMAKU_DUPLICATE_MERGE_WINDOW_MS | int | - | core/store/SettingsManager.kt:5644 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `danmaku_duplicate_merge_count_threshold` | KEY_DANMAKU_DUPLICATE_MERGE_COUNT_THRESHOLD | int | - | core/store/SettingsManager.kt:5646 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `danmaku_send_color` | KEY_DANMAKU_SEND_COLOR | int | 16777215 | core/store/SettingsManager.kt:5648 | getDanmakuSendColor | 2 | feature/video/screen/VideoDetailInputOverlayAdapter.kt:103；feature/video/screen/VideoDetailScreenStateHolder.kt:3864 | 上游带来 |
| `danmaku_send_mode` | KEY_DANMAKU_SEND_MODE | int | 1 | core/store/SettingsManager.kt:5649 | getDanmakuSendMode | 2 | feature/video/screen/VideoDetailInputOverlayAdapter.kt:105；feature/video/screen/VideoDetailScreenStateHolder.kt:3867 | 上游带来 |
| `danmaku_send_font_size` | KEY_DANMAKU_SEND_FONT_SIZE | int | 25 | core/store/SettingsManager.kt:5650 | getDanmakuSendFontSize | 2 | feature/video/screen/VideoDetailInputOverlayAdapter.kt:107；feature/video/screen/VideoDetailScreenStateHolder.kt:3870 | 上游带来 |
| `danmaku_defaults_version` | KEY_DANMAKU_DEFAULTS_VERSION | int | 0 | core/store/SettingsManager.kt:5651 | currentVersion | 3 | MainActivity.kt:2556；feature/settings/update/Material3AppUpdateDialog.kt:181；feature/settings/update/MiuixAppUpdateDialog.kt:167 | 上游带来 |
| `home_visual_defaults_version` | KEY_HOME_VISUAL_DEFAULTS_VERSION | int | 0 | core/store/SettingsManager.kt:5652 | currentVersion | 3 | MainActivity.kt:2556；feature/settings/update/Material3AppUpdateDialog.kt:181；feature/settings/update/MiuixAppUpdateDialog.kt:167 | 上游带来 |
| `feed_api_type` | KEY_FEED_API_TYPE | int | FeedApiType.WEB.value | core/store/SettingsManager.kt:6735 | legacy | 0 | （无外部调用） | 上游带来 |
| `feed_sources` | KEY_FEED_SOURCES | string | - | core/store/SettingsManager.kt:6736 | derivedLegacy | 0 | （无外部调用） | 上游带来 |
| `incremental_timeline_refresh` | KEY_INCREMENTAL_TIMELINE_REFRESH | boolean | false | core/store/SettingsManager.kt:6737 | getIncrementalTimelineRefresh | 6 | feature/dynamic/DynamicViewModel.kt:258；feature/home/HomeViewModel.kt:380；feature/settings/HomeFeedSettingsSection.kt:21 | 上游带来 |
| `home_refresh_count` | KEY_HOME_REFRESH_COUNT | int | DEFAULT_HOME_REFRESH_COUNT = 20 | core/store/SettingsManager.kt:6738 | getHomeRefreshCount | 2 | feature/home/HomeViewModel.kt:385；feature/settings/SettingsAdditionalDirectory.kt:104 | 上游带来 |
| `exp_auto_1080p` | KEY_AUTO_1080P | boolean | true | core/store/SettingsManager.kt:6878 | getAuto1080p | 2 | data/repository/VideoRepository.kt:1709；feature/settings/SettingsViewModel.kt:611 | 上游带来 |
| `exp_auto_skip_op_ed` | KEY_AUTO_SKIP_OP_ED | boolean | false | core/store/SettingsManager.kt:6879 | getAutoSkipOpEd | 2 | feature/bangumi/BangumiPlayerScreen.kt:212；feature/settings/SettingsViewModel.kt:612 | 上游带来 |
| `exp_prefetch_video` | KEY_PREFETCH_VIDEO | boolean | false | core/store/SettingsManager.kt:6880 | getPrefetchVideo | 2 | feature/settings/SettingsViewModel.kt:613；feature/video/ui/pager/PortraitVideoPager.kt:543 | 上游带来 |
| `exp_double_tap_like` | KEY_DOUBLE_TAP_LIKE | boolean | true | core/store/SettingsManager.kt:6881 | getDoubleTapLike | 2 | feature/settings/SettingsViewModel.kt:614；feature/video/ui/components/VideoSettingsPanel.kt:788 | 上游带来 |
| `portrait_fullscreen_enabled` | KEY_PORTRAIT_FULLSCREEN_ENABLED | boolean | true | core/store/SettingsManager.kt:6917 | getPortraitFullscreenEnabled | 0 | （无外部调用） | 上游带来 |
| `auto_portrait_fullscreen` | KEY_AUTO_PORTRAIT_FULLSCREEN | boolean | false | core/store/SettingsManager.kt:6918 | getAutoPortraitFullscreen | 3 | feature/settings/PlaybackSettingDirectory.kt:158；feature/video/SystemVideoCardTransition.kt:305；feature/video/screen/VideoDetailScreenStateHolder.kt:541 | 上游带来 |
| `launch_to_portrait_feed_on_startup` | KEY_LAUNCH_TO_PORTRAIT_FEED_ON_STARTUP | boolean | false | core/store/SettingsManager.kt:6919 | getLaunchToPortraitFeedOnStartup | 1 | feature/settings/PlaybackSettingDirectory.kt:160 | 上游带来 |
| `portrait_only_vertical_recommendations` | KEY_PORTRAIT_ONLY_VERTICAL_RECOMMENDATIONS | boolean | false | core/store/SettingsManager.kt:6920 | getPortraitOnlyVerticalRecommendations | 4 | feature/settings/PlaybackSettingDirectory.kt:159；feature/settings/screen/PlaybackSettingsScreen.kt:3213；feature/story/StoryScreen.kt:71 | 上游带来 |
| `vertical_video_ratio` | KEY_VERTICAL_VIDEO_RATIO | float | 1.0f | core/store/SettingsManager.kt:6926 | getVerticalVideoRatio | 2 | feature/story/StoryScreen.kt:80；feature/video/ui/pager/PortraitVideoPager.kt:461 | 上游带来 |
| `triple_jump_enabled` | KEY_TRIPLE_JUMP_ENABLED | boolean | false | core/store/SettingsManager.kt:6932 | getTripleJumpEnabled | 2 | feature/profile/ProfileViewModel.kt:1550；feature/video/viewmodel/VideoEngagementViewModel.kt:210 | 上游带来 |
| `subscription_article_font_scale` | KEY_SUBSCRIPTION_ARTICLE_FONT_SCALE | int | 1 | core/store/SettingsManager.kt:6942 | getSubscriptionArticleFontScale | 1 | feature/home/subscription/SubscriptionFeedPage.kt:2108 | 上游带来 |
| `subscription_article_wallpaper_enabled` | KEY_SUBSCRIPTION_ARTICLE_WALLPAPER_ENABLED | boolean | false | core/store/SettingsManager.kt:6944 | getSubscriptionArticleWallpaperEnabled | 1 | feature/home/subscription/SubscriptionFeedPage.kt:2026 | 上游带来 |
| `subscription_article_wallpaper_uri` | KEY_SUBSCRIPTION_ARTICLE_WALLPAPER_URI | string | "" | core/store/SettingsManager.kt:6957 | getSubscriptionArticleWallpaperUri | 1 | feature/home/subscription/SubscriptionFeedPage.kt:2033 | 上游带来 |
| `subscription_recap_enabled` | KEY_SUBSCRIPTION_RECAP_ENABLED | boolean | false | core/store/SettingsManager.kt:6959 | getSubscriptionRecapEnabled | 2 | feature/list/CommonListScreen.kt:397；feature/settings/ui/SettingsSections.kt:1654 | 上游带来 |
| `auto_rotate_enabled` | KEY_AUTO_ROTATE_ENABLED | boolean | false | core/store/SettingsManager.kt:7085 | getAutoRotateEnabled | 8 | feature/bangumi/BangumiPlayerScreen.kt:295；feature/download/OfflineVideoPlayerScreen.kt:334；feature/live/LivePlayerScreen.kt:346 | 上游带来 |
| `landscape_hold_enabled` | KEY_LANDSCAPE_HOLD_ENABLED | boolean | false | core/store/SettingsManager.kt:7099 | getLandscapeHoldEnabled | 6 | feature/bangumi/BangumiPlayerScreen.kt:304；feature/download/OfflineVideoPlayerScreen.kt:339；feature/live/LivePlayerScreen.kt:351 | 上游带来 |
| `wifi_default_quality` | KEY_WIFI_QUALITY | int | 80 | core/store/SettingsManager.kt:7115 | getWifiQuality | 1 | feature/settings/SettingsAdditionalDirectory.kt:339 | 上游带来 |
| `mobile_default_quality` | KEY_MOBILE_QUALITY | int | 64 | core/store/SettingsManager.kt:7117 | getMobileQuality | 1 | feature/settings/SettingsAdditionalDirectory.kt:340 | 上游带来 |
| `video_codec_preference` | KEY_VIDEO_CODEC | string | "hev1" | core/store/SettingsManager.kt:7119 | getVideoCodec | 2 | feature/settings/SettingsAdditionalDirectory.kt:333；feature/video/viewmodel/VideoPlaybackViewModel.kt:2709 | 上游带来 |
| `video_second_codec_preference` | KEY_VIDEO_SECOND_CODEC | string | "avc1" | core/store/SettingsManager.kt:7120 | getVideoSecondCodec | 2 | feature/settings/SettingsAdditionalDirectory.kt:334；feature/video/viewmodel/VideoPlaybackViewModel.kt:2714 | 上游带来 |
| `audio_quality_preference` | KEY_AUDIO_QUALITY | int | -1 | core/store/SettingsManager.kt:7121 | value | 0 | （无外部调用） | 上游带来 |
| `subscribed_collection_ids` | KEY_SUBSCRIBED_COLLECTION_IDS | string | - | core/store/SettingsManager.kt:7122 | - | 0 | （无外部调用） | 上游带来 |
| `known_collection_subscription_ids` | KEY_KNOWN_COLLECTION_SUBSCRIPTION_IDS | string | - | core/store/SettingsManager.kt:7123 | - | 0 | （无外部调用） | 上游带来 |
| `collection_sort_preferences` | KEY_COLLECTION_SORT_PREFERENCES | string | - | core/store/SettingsManager.kt:7124 | - | 0 | （无外部调用） | 上游带来 |
| `auto_highest_quality` | KEY_AUTO_HIGHEST_QUALITY | boolean | false | core/store/SettingsManager.kt:7268 | getAutoHighestQuality | 1 | feature/settings/PlaybackSettingDirectory.kt:87 | 上游带来 |
| `bili_directed_traffic` | KEY_BILI_DIRECTED_TRAFFIC | boolean | false | core/store/SettingsManager.kt:7269 | getBiliDirectedTrafficEnabled | 1 | feature/settings/PlaybackSettingDirectory.kt:84 | 上游带来 |
| `sponsor_block_enabled` | KEY_SPONSOR_BLOCK_ENABLED | boolean | false | core/store/SettingsManager.kt:7760 | getSponsorBlockEnabled | 4 | core/plugin/PluginStore.kt:37；feature/bangumi/BangumiPlayerScreen.kt:209；feature/settings/SettingsViewModel.kt:615 | 上游带来 |
| `sponsor_block_auto_skip` | KEY_SPONSOR_BLOCK_AUTO_SKIP | boolean | true | core/store/SettingsManager.kt:7761 | getSponsorBlockAutoSkip | 3 | domain/usecase/SponsorBlockUseCase.kt:70；feature/settings/SettingsViewModel.kt:616；feature/video/usecase/SponsorBlockUseCase.kt:79 | 上游带来 |
| `crash_tracking_enabled` | KEY_CRASH_TRACKING_ENABLED | boolean | DEFAULT_CRASH_TRACKING_ENABLED = true | core/store/SettingsManager.kt:7787 | getCrashTrackingEnabled | 3 | feature/settings/SettingsAdditionalDirectory.kt:290；feature/settings/SettingsAdditionalDirectory.kt:305；feature/settings/screen/SettingsScreen.kt:128 | 上游带来 |
| `enhanced_diagnostic_logging_enabled` | KEY_ENHANCED_DIAGNOSTIC_LOGGING_ENABLED | boolean | false | core/store/SettingsManager.kt:7788 | getEnhancedDiagnosticLoggingEnabled | 2 | feature/settings/SettingsAdditionalDirectory.kt:307；feature/settings/screen/SettingsScreen.kt:132 | 上游带来 |
| `analytics_enabled` | KEY_ANALYTICS_ENABLED | boolean | DEFAULT_ANALYTICS_ENABLED = true | core/store/SettingsManager.kt:7847 | getAnalyticsEnabled | 3 | feature/settings/SettingsAdditionalDirectory.kt:291；feature/settings/SettingsAdditionalDirectory.kt:306；feature/settings/screen/SettingsScreen.kt:130 | 上游带来 |
| `auto_check_app_update` | KEY_AUTO_CHECK_APP_UPDATE | boolean | true | core/store/SettingsManager.kt:7848 | getAutoCheckAppUpdate | 3 | MainActivity.kt:1409；feature/settings/SettingsAdditionalDirectory.kt:318；feature/settings/screen/SettingsScreen.kt:147 | 上游带来 |
| `app_update_channel` | KEY_APP_UPDATE_CHANNEL | int | AppUpdateChannel.STABLE.value | core/store/SettingsManager.kt:7862 | getAppUpdateChannel | 2 | MainActivity.kt:1410；feature/settings/screen/SettingsScreen.kt:149 | 上游带来 |
| `app_update_mirror_enabled` | KEY_APP_UPDATE_MIRROR_ENABLED | boolean | false | core/store/SettingsManager.kt:7863 | Preferences | 0 | （无外部调用） | 上游带来 |
| `app_update_mirror` | KEY_APP_UPDATE_MIRROR | string | - | core/store/SettingsManager.kt:7864 | - | 0 | （无外部调用） | 上游带来 |
| `app_update_custom_mirror` | KEY_APP_UPDATE_CUSTOM_MIRROR | string | - | core/store/SettingsManager.kt:7865 | - | 0 | （无外部调用） | 上游带来 |
| `privacy_mode_enabled` | KEY_PRIVACY_MODE_ENABLED | boolean | false | core/store/SettingsManager.kt:7935 | getPrivacyModeEnabled | 7 | feature/audio/player/SystemMediaPreferences.kt:52；feature/profile/ProfileScreen.kt:561；feature/search/SearchViewModel.kt:250 | 上游带来 |
| `privacy_content_authentication_enabled` | KEY_PRIVACY_CONTENT_AUTHENTICATION_ENABLED | boolean | false | core/store/SettingsManager.kt:7936 | getPrivacyContentAuthenticationEnabled | 5 | feature/audio/player/SystemMediaPreferences.kt:51；feature/settings/SettingsAdditionalDirectory.kt:282；feature/settings/screen/SettingsScreen.kt:126 | 上游带来 |
| `link_preview_enabled` | KEY_LINK_PREVIEW_ENABLED | boolean | true | core/store/SettingsManager.kt:7939 | getLinkPreviewEnabled | 3 | feature/settings/SettingsAdditionalDirectory.kt:274；feature/settings/ui/SettingsSections.kt:1651；navigation/AppNavigation.kt:777 | 上游带来 |
| `search_history_recording_enabled` | KEY_SEARCH_HISTORY_RECORDING_ENABLED | boolean | true | core/store/SettingsManager.kt:7962 | getSearchHistoryRecordingEnabled | 1 | feature/search/SearchViewModel.kt:249 | 上游带来 |
| `mini_player_mode` | KEY_MINI_PLAYER_MODE | int | MiniPlayerMode.OFF.value | core/store/SettingsManager.kt:7995 | getMiniPlayerMode | 2 | feature/settings/SettingsAdditionalDirectory.kt:335；feature/settings/SettingsViewModel.kt:385 | 上游带来 |
| `bottom_bar_visibility_mode` | KEY_BOTTOM_BAR_VISIBILITY_MODE | int | BottomBarVisibilityMode.ALWAYS_VISIBLE.value | core/store/SettingsManager.kt:8529 | getBottomBarVisibilityMode | 1 | feature/settings/SettingsAdditionalDirectory.kt:409 | 上游带来 |
| `download_path` | KEY_DOWNLOAD_PATH | string | - | core/store/SettingsManager.kt:8561 | setDownloadPath | 1 | feature/settings/screen/SettingsScreen.kt:643 | 上游带来 |
| `download_export_tree_uri` | KEY_DOWNLOAD_EXPORT_TREE_URI | string | - | core/store/SettingsManager.kt:8562 | setDownloadExportTreeUri | 3 | feature/download/DownloadListScreen.kt:519；feature/download/DownloadManager.kt:526；feature/settings/screen/SettingsScreen.kt:644 | 上游带来 |
| `download_list_sort_order` | KEY_DOWNLOAD_LIST_SORT_ORDER | string | - | core/store/SettingsManager.kt:8563 | - | 0 | （无外部调用） | 上游带来 |
| `favorite_detail_sort_order` | KEY_FAVORITE_DETAIL_SORT_ORDER | string | - | core/store/SettingsManager.kt:8564 | - | 0 | （无外部调用） | 上游带来 |
| `download_list_group_multipart` | KEY_DOWNLOAD_LIST_GROUP_MULTIPART | boolean | true | core/store/SettingsManager.kt:8565 | getDownloadListGroupMultiPart | 1 | feature/download/DownloadListScreen.kt:136 | 上游带来 |
| `download_wifi_only` | KEY_DOWNLOAD_WIFI_ONLY | boolean | false | core/store/SettingsManager.kt:8566 | getDownloadWifiOnly | 1 | feature/download/DownloadListScreen.kt:139 | 上游带来 |
| `download_max_concurrent` | KEY_DOWNLOAD_MAX_CONCURRENT | int | 2 | core/store/SettingsManager.kt:8567 | getDownloadMaxConcurrent | 1 | feature/download/DownloadListScreen.kt:142 | 上游带来 |
| `download_speed_limit_kbps` | KEY_DOWNLOAD_SPEED_LIMIT_KBPS | int | 0 | core/store/SettingsManager.kt:8568 | getDownloadSpeedLimitKbps | 1 | feature/download/DownloadListScreen.kt:145 | 上游带来 |
| `image_save_tree_uri` | KEY_IMAGE_SAVE_TREE_URI | string | - | core/store/SettingsManager.kt:8569 | setImageSaveTreeUri | 2 | feature/settings/screen/SettingsScreen.kt:293；feature/settings/screen/SettingsScreen.kt:688 | 上游带来 |
| `data_saver_mode` | KEY_DATA_SAVER_MODE | int | DataSaverMode.MOBILE_ONLY.value | core/store/SettingsManager.kt:8752 | getDataSaverMode | 3 | feature/settings/SettingsAdditionalDirectory.kt:341；feature/video/playback/loader/PlaybackLoadPreferences.kt:35；navigation/AppNavigation.kt:955 | 上游带来 |
| `easter_egg_enabled` | KEY_EASTER_EGG_ENABLED | boolean | false | core/store/SettingsManager.kt:8876 | getEasterEggEnabled | 2 | feature/settings/SettingsAdditionalDirectory.kt:332；feature/settings/screen/SettingsScreen.kt:134 | 上游带来 |
| `swipe_hide_player` | KEY_SWIPE_HIDE_PLAYER | boolean | - | core/store/SettingsManager.kt:8897 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `portrait_player_collapse_mode` | KEY_PORTRAIT_PLAYER_COLLAPSE_MODE | int | - | core/store/SettingsManager.kt:8898 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `pause_on_player_collapse` | KEY_PAUSE_ON_PLAYER_COLLAPSE | boolean | true | core/store/SettingsManager.kt:8900 | getPauseOnPlayerCollapseEnabled | 4 | feature/bangumi/BangumiPlayerScreen.kt:1194；feature/settings/PlaybackSettingDirectory.kt:156；feature/settings/screen/PlaybackSettingsScreen.kt:3255 | 上游带来 |
| `portrait_swipe_to_fullscreen` | KEY_PORTRAIT_SWIPE_TO_FULLSCREEN | boolean | true | core/store/SettingsManager.kt:8901 | getPortraitSwipeToFullscreenEnabled | 1 | feature/settings/PlaybackSettingDirectory.kt:157 | 上游带来 |
| `center_swipe_to_fullscreen` | KEY_CENTER_SWIPE_TO_FULLSCREEN | boolean | true | core/store/SettingsManager.kt:8902 | getCenterSwipeToFullscreenEnabled | 1 | feature/settings/PlaybackSettingDirectory.kt:161 | 上游带来 |
| `fullscreen_swipe_seek_enabled` | KEY_FULLSCREEN_SWIPE_SEEK_ENABLED | boolean | true | core/store/SettingsManager.kt:8903 | getFullscreenSwipeSeekEnabled | 1 | feature/settings/PlaybackSettingDirectory.kt:164 | 上游带来 |
| `swipe_seek_seconds` | KEY_SWIPE_SEEK_SECONDS | int | 30 | core/store/SettingsManager.kt:8904 | getSwipeSeekSeconds | 1 | feature/settings/PlaybackSettingDirectory.kt:165 | 上游带来 |
| `fullscreen_gesture_reverse` | KEY_FULLSCREEN_GESTURE_REVERSE | boolean | false | core/store/SettingsManager.kt:8905 | getFullscreenGestureReverse | 2 | feature/live/LivePlayerScreen.kt:380；feature/settings/PlaybackSettingDirectory.kt:173 | 上游带来 |
| `hide_video_page_status_bar` | KEY_HIDE_VIDEO_PAGE_STATUS_BAR | boolean | false | core/store/SettingsManager.kt:8906 | getPlayerOverlaySettings | 3 | feature/download/OfflineVideoPlayerScreen.kt:346；feature/video/ui/overlay/VideoPlayerOverlay.kt:1118；feature/video/ui/overlay/glass/VideoPlayerOverlay.kt:973 | 上游带来 |
| `portrait_letterbox_ambient_haze` | KEY_PORTRAIT_LETTERBOX_AMBIENT_HAZE | boolean | true | core/store/SettingsManager.kt:8907 | getPortraitLetterboxAmbientHaze | 1 | feature/settings/PlaybackSettingDirectory.kt:176 | 上游带来 |
| `tablet_comment_panel_width_preset` | KEY_TABLET_COMMENT_PANEL_WIDTH_PRESET | int | - | core/store/SettingsManager.kt:8909 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `tablet_secondary_default_tab` | KEY_TABLET_SECONDARY_DEFAULT_TAB | int | TabletSecondaryDefaultTab.RELATED.value | core/store/SettingsManager.kt:8911 | getTabletSecondaryDefaultTab | 5 | feature/settings/SettingsAdditionalDirectory.kt:355；feature/settings/screen/PlaybackSettingsScreen.kt:3685；feature/video/screen/LargeScreenVideoLayout.kt:161 | 上游带来 |
| `tablet_secondary_danmaku_actions_enabled` | KEY_TABLET_SECONDARY_DANMAKU_ACTIONS_ENABLED | boolean | true | core/store/SettingsManager.kt:8912 | getTabletSecondaryDanmakuActionsEnabled | 3 | feature/settings/SettingsAdditionalDirectory.kt:363；feature/settings/screen/PlaybackSettingsScreen.kt:3688；feature/video/screen/TabletVideoLayout.kt:368 | 上游带来 |
| `auto_enter_fullscreen` | KEY_AUTO_ENTER_FULLSCREEN | boolean | false | core/store/SettingsManager.kt:8914 | getAutoEnterFullscreen | 2 | feature/live/LivePlayerScreen.kt:374；feature/settings/PlaybackSettingDirectory.kt:177 | 上游带来 |
| `auto_exit_fullscreen` | KEY_AUTO_EXIT_FULLSCREEN | boolean | true | core/store/SettingsManager.kt:8915 | mapPlayerInteractionSettingsFromPreferences | 0 | （无外部调用） | 上游带来 |
| `auto_exit_fullscreen_mode` | KEY_AUTO_EXIT_FULLSCREEN_MODE | int | - | core/store/SettingsManager.kt:8916 | - | 0 | （无外部调用） | 上游带来 |
| `show_fullscreen_lock_button` | KEY_SHOW_FULLSCREEN_LOCK_BUTTON | boolean | true | core/store/SettingsManager.kt:8917 | getPlayerOverlaySettings | 3 | feature/download/OfflineVideoPlayerScreen.kt:346；feature/video/ui/overlay/VideoPlayerOverlay.kt:1118；feature/video/ui/overlay/glass/VideoPlayerOverlay.kt:973 | 上游带来 |
| `show_fullscreen_screenshot_button` | KEY_SHOW_FULLSCREEN_SCREENSHOT_BUTTON | boolean | true | core/store/SettingsManager.kt:8918 | getPlayerOverlaySettings | 3 | feature/download/OfflineVideoPlayerScreen.kt:346；feature/video/ui/overlay/VideoPlayerOverlay.kt:1118；feature/video/ui/overlay/glass/VideoPlayerOverlay.kt:973 | 上游带来 |
| `app_gesture_screenshot_enabled` | KEY_APP_GESTURE_SCREENSHOT_ENABLED | boolean | false | core/store/SettingsManager.kt:8919 | getAppGestureScreenshotEnabled | 2 | feature/settings/PlaybackSettingDirectory.kt:182；feature/settings/screen/PlaybackSettingsScreen.kt:3992 | 上游带来 |
| `app_screenshot_gesture_mode` | KEY_APP_SCREENSHOT_GESTURE_MODE | int | - | core/store/SettingsManager.kt:8921 | - | 0 | （无外部调用） | 上游带来 |
| `app_screenshot_capture_mode` | KEY_APP_SCREENSHOT_CAPTURE_MODE | int | - | core/store/SettingsManager.kt:8923 | - | 0 | （无外部调用） | 上游带来 |
| `app_screenshot_watermark_enabled` | KEY_APP_SCREENSHOT_WATERMARK_ENABLED | boolean | false | core/store/SettingsManager.kt:8925 | getAppScreenshotWatermarkEnabled | 2 | feature/settings/PlaybackSettingDirectory.kt:183；feature/settings/screen/PlaybackSettingsScreen.kt:3998 | 上游带来 |
| `global_screenshot_share_overlay_enabled` | KEY_GLOBAL_SCREENSHOT_SHARE_OVERLAY_ENABLED | boolean | true | core/store/SettingsManager.kt:8927 | getGlobalScreenshotShareOverlayEnabled | 2 | feature/settings/PlaybackSettingDirectory.kt:184；feature/settings/screen/PlaybackSettingsScreen.kt:4001 | 上游带来 |
| `show_fullscreen_battery_level` | KEY_SHOW_FULLSCREEN_BATTERY_LEVEL | boolean | true | core/store/SettingsManager.kt:8929 | getPlayerOverlaySettings | 3 | feature/download/OfflineVideoPlayerScreen.kt:346；feature/video/ui/overlay/VideoPlayerOverlay.kt:1118；feature/video/ui/overlay/glass/VideoPlayerOverlay.kt:973 | 上游带来 |
| `show_fullscreen_time` | KEY_SHOW_FULLSCREEN_TIME | boolean | true | core/store/SettingsManager.kt:8930 | getPlayerOverlaySettings | 3 | feature/download/OfflineVideoPlayerScreen.kt:346；feature/video/ui/overlay/VideoPlayerOverlay.kt:1118；feature/video/ui/overlay/glass/VideoPlayerOverlay.kt:973 | 上游带来 |
| `show_fullscreen_action_items` | KEY_SHOW_FULLSCREEN_ACTION_ITEMS | boolean | true | core/store/SettingsManager.kt:8931 | getPlayerOverlaySettings | 3 | feature/download/OfflineVideoPlayerScreen.kt:346；feature/video/ui/overlay/VideoPlayerOverlay.kt:1118；feature/video/ui/overlay/glass/VideoPlayerOverlay.kt:973 | 上游带来 |
| `long_press_speed_slide_adjust_enabled` | KEY_LONG_PRESS_SPEED_SLIDE_ADJUST_ENABLED | boolean | true | core/store/SettingsManager.kt:8932 | getLongPressSpeedSlideMode | 3 | feature/settings/PlaybackSettingDirectory.kt:55；feature/settings/screen/PlaybackSettingsScreen.kt:456；feature/video/ui/components/VideoSettingsPanel.kt:791 | 上游带来 |
| `long_press_speed_slide_mode` | KEY_LONG_PRESS_SPEED_SLIDE_MODE | string | - | core/store/SettingsManager.kt:8934 | - | 0 | （无外部调用） | 上游带来 |
| `double_tap_jump_ahead_enabled` | KEY_DOUBLE_TAP_JUMP_AHEAD_ENABLED | boolean | true | core/store/SettingsManager.kt:8936 | getDoubleTapJumpAheadEnabled | 2 | feature/settings/PlaybackSettingDirectory.kt:195；feature/settings/screen/PlaybackSettingsScreen.kt:3158 | 上游带来 |
| `progress_fine_scrubbing_enabled` | KEY_PROGRESS_FINE_SCRUBBING_ENABLED | boolean | true | core/store/SettingsManager.kt:8938 | getPlayerOverlaySettings | 3 | feature/download/OfflineVideoPlayerScreen.kt:346；feature/video/ui/overlay/VideoPlayerOverlay.kt:1118；feature/video/ui/overlay/glass/VideoPlayerOverlay.kt:973 | 上游带来 |
| `progress_snap_and_origin_cancel_enabled` | KEY_PROGRESS_SNAP_AND_ORIGIN_CANCEL_ENABLED | boolean | true | core/store/SettingsManager.kt:8940 | getPlayerOverlaySettings | 3 | feature/download/OfflineVideoPlayerScreen.kt:346；feature/video/ui/overlay/VideoPlayerOverlay.kt:1118；feature/video/ui/overlay/glass/VideoPlayerOverlay.kt:973 | 上游带来 |
| `progress_relative_drag_enabled` | KEY_PROGRESS_RELATIVE_DRAG_ENABLED | boolean | false | core/store/SettingsManager.kt:8942 | getPlayerOverlaySettings | 3 | feature/download/OfflineVideoPlayerScreen.kt:346；feature/video/ui/overlay/VideoPlayerOverlay.kt:1118；feature/video/ui/overlay/glass/VideoPlayerOverlay.kt:973 | 上游带来 |
| `fullscreen_swipe_up_more_enabled` | KEY_FULLSCREEN_SWIPE_UP_MORE_ENABLED | boolean | true | core/store/SettingsManager.kt:8944 | getFullscreenSwipeUpMoreEnabled | 2 | feature/settings/PlaybackSettingDirectory.kt:196；feature/settings/screen/PlaybackSettingsScreen.kt:3486 | 上游带来 |
| `end_screen_next_countdown_enabled` | KEY_END_SCREEN_NEXT_COUNTDOWN_ENABLED | boolean | - | core/store/SettingsManager.kt:8946 | legacyFlags | 0 | （无外部调用） | 上游带来 |
| `pinch_zoom_snap_and_badge_enabled` | KEY_PINCH_ZOOM_SNAP_AND_BADGE_ENABLED | boolean | true | core/store/SettingsManager.kt:8948 | getPinchZoomSnapAndBadgeEnabled | 2 | feature/settings/PlaybackSettingDirectory.kt:197；feature/settings/screen/PlaybackSettingsScreen.kt:3506 | 上游带来 |
| `two_finger_chapter_skip_enabled` | KEY_TWO_FINGER_CHAPTER_SKIP_ENABLED | boolean | true | core/store/SettingsManager.kt:8950 | getTwoFingerChapterSkipEnabled | 2 | feature/settings/PlaybackSettingDirectory.kt:198；feature/settings/screen/PlaybackSettingsScreen.kt:3181 | 上游带来 |
| `portrait_swipe_down_minimize_enabled` | KEY_PORTRAIT_SWIPE_DOWN_MINIMIZE_ENABLED | boolean | true | core/store/SettingsManager.kt:8952 | getPortraitSwipeDownMinimizeEnabled | 2 | feature/settings/PlaybackSettingDirectory.kt:199；feature/settings/screen/PlaybackSettingsScreen.kt:3362 | 上游带来 |
| `show_card_online_count` | KEY_SHOW_CARD_ONLINE_COUNT | boolean | preferences[KEY_SHOW_ONLINE_COUNT] ?: false | core/store/SettingsManager.kt:8954 | getShowCardOnlineCount | 7 | feature/category/CategoryScreen.kt:211；feature/home/HomeScreen.kt:815；feature/list/CommonListScreen.kt:329 | 上游带来 |
| `show_online_count` | KEY_SHOW_ONLINE_COUNT | boolean | false | core/store/SettingsManager.kt:8955 | getPlayerOverlaySettings | 3 | feature/download/OfflineVideoPlayerScreen.kt:346；feature/video/ui/overlay/VideoPlayerOverlay.kt:1118；feature/video/ui/overlay/glass/VideoPlayerOverlay.kt:973 | 上游带来 |
| `show_video_detail_comment_count` | KEY_SHOW_VIDEO_DETAIL_COMMENT_COUNT | boolean | true | core/store/SettingsManager.kt:8956 | getShowVideoDetailCommentCount | 5 | feature/bangumi/ui/player/BangumiPlayerContent.kt:200；feature/settings/PlaybackSettingDirectory.kt:115；feature/settings/screen/PlaybackSettingsScreen.kt:1947 | 上游带来 |
| `show_profile_edit_button` | KEY_SHOW_PROFILE_EDIT_BUTTON | boolean | true | core/store/SettingsManager.kt:8958 | getShowProfileEditButton | 3 | feature/profile/ProfileScreen.kt:1485；feature/settings/SettingsAdditionalDirectory.kt:134；feature/settings/screen/AppearanceSettingsScreen.kt:545 | 上游带来 |
| `comment_collapsed_reply_preview_limit` | KEY_COMMENT_COLLAPSED_REPLY_PREVIEW_LIMIT | int | - | core/store/SettingsManager.kt:8959 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `player_diagnostic_logging_enabled` | KEY_PLAYER_DIAGNOSTIC_LOGGING_ENABLED | boolean | - | core/store/SettingsManager.kt:8961 | - | 0 | （无外部调用） | 上游带来 |
| `dash_segment_requests_enabled` | KEY_DASH_SEGMENT_REQUESTS_ENABLED | boolean | - | core/store/SettingsManager.kt:8963 | - | 0 | （无外部调用） | 上游带来 |
| `playback_cdn_preference` | KEY_PLAYBACK_CDN_PREFERENCE | string | - | core/store/SettingsManager.kt:8965 | - | 0 | （无外部调用） | 上游带来 |
| `quality_switch_failure_dialog_enabled` | KEY_QUALITY_SWITCH_FAILURE_DIALOG_ENABLED | boolean | - | core/store/SettingsManager.kt:8966 | - | 0 | （无外部调用） | 上游带来 |
| `quality_switch_failure_dialog_once_enabled` | KEY_QUALITY_SWITCH_FAILURE_DIALOG_ONCE_ENABLED | boolean | - | core/store/SettingsManager.kt:8968 | - | 0 | （无外部调用） | 上游带来 |
| `quality_switch_failure_dialog_shown` | KEY_QUALITY_SWITCH_FAILURE_DIALOG_SHOWN | boolean | false | core/store/SettingsManager.kt:8970 | getQualitySwitchFailureDialogShown | 1 | feature/video/screen/VideoDetailPlayerSettingsOverlayAdapter.kt:38 | 上游带来 |
| `subtitle_auto_preference` | KEY_SUBTITLE_AUTO_PREFERENCE | int | SubtitleAutoPreference.OFF.ordinal | core/store/SettingsManager.kt:8972 | raw | 0 | （无外部调用） | 上游带来 |
| `chapter_display_mode` | KEY_CHAPTER_DISPLAY_MODE | int | ChapterDisplayMode.WITH_CONTROLS.value | core/store/SettingsManager.kt:8973 | getPlayerOverlaySettings | 3 | feature/download/OfflineVideoPlayerScreen.kt:346；feature/video/ui/overlay/VideoPlayerOverlay.kt:1118；feature/video/ui/overlay/glass/VideoPlayerOverlay.kt:973 | 上游带来 |
| `bottom_progress_behavior` | KEY_BOTTOM_PROGRESS_BEHAVIOR | int | BottomProgressBehavior.ALWAYS_HIDE.value | core/store/SettingsManager.kt:8974 | getPlayerOverlaySettings | 3 | feature/download/OfflineVideoPlayerScreen.kt:346；feature/video/ui/overlay/VideoPlayerOverlay.kt:1118；feature/video/ui/overlay/glass/VideoPlayerOverlay.kt:973 | 上游带来 |
| `progress_peak_danmaku_enabled` | KEY_PROGRESS_PEAK_DANMAKU_ENABLED | boolean | false | core/store/SettingsManager.kt:8975 | getProgressPeakDanmakuEnabled | 6 | feature/settings/PlaybackSettingDirectory.kt:191；feature/settings/screen/PlaybackSettingsScreen.kt:4226；feature/video/screen/VideoDetailScreenStateHolder.kt:1691 | 上游带来 |
| `danmaku_hot_bar_enabled` | KEY_DANMAKU_HOT_BAR_ENABLED | boolean | true | core/store/SettingsManager.kt:8977 | getDanmakuHotBarEnabled | 4 | feature/video/ui/components/DanmakuSettingsPanel.kt:334；feature/video/ui/components/VideoSettingsPanel.kt:470；feature/video/ui/components/glass/VideoSettingsPanel.kt:437 | 上游带来 |
| `horizontal_adaptation_enabled` | KEY_HORIZONTAL_ADAPTATION | boolean | isLargeScreenOrFoldableConfiguration(context) | core/store/SettingsManager.kt:8979 | getHorizontalAdaptationEnabled | 5 | feature/bangumi/BangumiPlayerScreen.kt:220；feature/settings/PlaybackSettingDirectory.kt:168；feature/settings/screen/PlaybackSettingsScreen.kt:3534 | 上游带来 |
| `landscape_back_shows_comments` | KEY_LANDSCAPE_BACK_COMMENTS | boolean | false | core/store/SettingsManager.kt:8980 | getLandscapeBackShowsComments | 3 | feature/settings/PlaybackSettingDirectory.kt:169；feature/settings/screen/PlaybackSettingsScreen.kt:3536；feature/video/screen/VideoDetailScreenStateHolder.kt:1466 | 上游带来 |
| `fullscreen_mode` | KEY_FULLSCREEN_MODE | int | FullscreenMode.AUTO.value | core/store/SettingsManager.kt:8981 | getFullscreenMode | 4 | feature/download/OfflineVideoPlayerScreen.kt:302；feature/settings/SettingsAdditionalDirectory.kt:369；feature/settings/screen/PlaybackSettingsScreen.kt:3690 | 上游带来 |
| `fullscreen_aspect_ratio` | KEY_FULLSCREEN_ASPECT_RATIO | int | FullscreenAspectRatio.FIT.value | core/store/SettingsManager.kt:8982 | getFullscreenAspectRatio | 3 | feature/settings/SettingsAdditionalDirectory.kt:370；feature/video/ui/overlay/FullscreenPlayerOverlay.kt:276 | 上游带来 |
| `video_ambient_enabled` | KEY_VIDEO_AMBIENT_ENABLED | boolean | false | core/store/SettingsManager.kt:9097 | getVideoAmbientSettings | 5 | feature/settings/PlaybackSettingDirectory.kt:174；feature/settings/SettingsAdditionalDirectory.kt:371；feature/settings/SettingsAdditionalDirectory.kt:372 | 上游带来 |
| `video_ambient_strength` | KEY_VIDEO_AMBIENT_STRENGTH | int | 1 | core/store/SettingsManager.kt:9098 | getVideoAmbientSettings | 5 | feature/settings/PlaybackSettingDirectory.kt:174；feature/settings/SettingsAdditionalDirectory.kt:371；feature/settings/SettingsAdditionalDirectory.kt:372 | 上游带来 |
| `video_ambient_saving` | KEY_VIDEO_AMBIENT_SAVING | boolean | false | core/store/SettingsManager.kt:9099 | getVideoAmbientSettings | 5 | feature/settings/PlaybackSettingDirectory.kt:174；feature/settings/SettingsAdditionalDirectory.kt:371；feature/settings/SettingsAdditionalDirectory.kt:372 | 上游带来 |
| `danmaku_duplicate_suppress_threshold` | KEY_DANMAKU_DUPLICATE_SUPPRESS_THRESHOLD | int | 0 | core/store/SettingsManager.kt:9182 | getDanmakuDuplicateSuppressThreshold | 2 | feature/video/ui/components/DanmakuSettingsPanel.kt:510；feature/video/ui/components/DanmakuSettingsPanel.kt:969 | 上游带来 |
| `tablet_theater_mode_enabled` | KEY_TABLET_THEATER_MODE_ENABLED | boolean | false | core/store/SettingsManager.kt:9194 | getTabletTheaterModeEnabled | 2 | feature/video/screen/LargeScreenVideoLayout.kt:191；feature/video/screen/TabletVideoLayout.kt:371 | 上游带来 |
| `phone_theater_mode_enabled` | KEY_PHONE_THEATER_MODE_ENABLED | boolean | false | core/store/SettingsManager.kt:9195 | getPhoneTheaterModeEnabled | 1 | feature/video/screen/VideoDetailScreenStateHolder.kt:4803 | 上游带来 |
| `tablet_use_sidebar` | KEY_TABLET_NAVIGATION_MODE | boolean | defaultTabletUseSidebar | core/store/SettingsManager.kt:9777 | savedVisibility | 0 | （无外部调用） | 上游带来 |
| `video_companion_enabled` | KEY_VIDEO_COMPANION_ENABLED | boolean | - | core/store/SettingsManager.kt:9778 | shareableSettingDefinitions | 0 | （无外部调用） | 上游带来 |
| `sidebar_expanded` | KEY_SIDEBAR_EXPANDED | boolean | true | core/store/SettingsManager.kt:9791 | savedVisibility | 0 | （无外部调用） | 上游带来 |
| `sidebar_account_switcher_enabled` | KEY_SIDEBAR_ACCOUNT_SWITCHER_ENABLED | boolean | true | core/store/SettingsManager.kt:9792 | getSidebarAccountSwitcherEnabled | 1 | feature/settings/SettingsAdditionalDirectory.kt:228 | 上游带来 |
| `predictive_back_enabled` | KEY_PREDICTIVE_BACK_ENABLED | boolean | true | core/store/SettingsManager.kt:9794 | savedVisibility | 0 | （无外部调用） | 上游带来 |
| `predictive_back_animation_style` | KEY_PREDICTIVE_BACK_ANIMATION_STYLE | string | "miuix" | core/store/SettingsManager.kt:9795 | savedVisibility | 0 | （无外部调用） | 上游带来 |
| `predictive_back_exit_direction` | KEY_PREDICTIVE_BACK_EXIT_DIRECTION | string | "always_right" | core/store/SettingsManager.kt:9796 | savedVisibility | 0 | （无外部调用） | 上游带来 |
| `miuix_transition_blur_enabled` | KEY_MIUIX_TRANSITION_BLUR_ENABLED | boolean | true | core/store/SettingsManager.kt:9797 | savedVisibility | 0 | （无外部调用） | 上游带来 |
| `hide_triple_button` | KEY_HIDE_TRIPLE_BUTTON | boolean | false | core/store/SettingsManager.kt:9932 | getHideTripleButton | 0 | （无外部调用） | 上游带来 |
| `hide_cache_button` | KEY_HIDE_CACHE_BUTTON | boolean | false | core/store/SettingsManager.kt:9933 | getHideCacheButton | 0 | （无外部调用） | 上游带来 |
| `dynamic_page_layout_direction` | KEY_DYNAMIC_PAGE_LAYOUT_DIRECTION | int | 0 | core/store/SettingsManager.kt:9965 | getDynamicLayoutDirection | 0 | （无外部调用） | 上游带来 |
| `dynamic_feed_layout_mode` | KEY_DYNAMIC_FEED_LAYOUT_MODE | int | 0 | core/store/SettingsManager.kt:9994 | getDynamicFeedLayoutMode | 3 | feature/dynamic/DynamicScreen.kt:421；feature/settings/HomeFeedSettingsSection.kt:37；feature/settings/screen/SettingsScreen.kt:165 | 上游带来 |
| `profile_bg_uri` | KEY_PROFILE_BG_URI | string | - | core/store/SettingsManager.kt:10023 | setProfileBgUri | 3 | feature/profile/ProfileViewModel.kt:949；feature/profile/ProfileViewModel.kt:1156；feature/profile/ProfileViewModel.kt:1211 | 上游带来 |
| `profile_bg_use_skin` | KEY_PROFILE_BG_USE_SKIN | boolean | false | core/store/SettingsManager.kt:10024 | getProfileBgUseSkin | 1 | feature/profile/ProfileScreen.kt:541 | 上游带来 |
| `profile_bg_scale_mobile` | KEY_PROFILE_BG_SCALE_MOBILE | float | 1f | core/store/SettingsManager.kt:10025 | getProfileBgTransform | 2 | feature/profile/ProfileScreen.kt:1200；feature/profile/ProfileViewModel.kt:1150 | 上游带来 |
| `profile_bg_scale_tablet` | KEY_PROFILE_BG_SCALE_TABLET | float | 1f | core/store/SettingsManager.kt:10026 | getProfileBgTransform | 2 | feature/profile/ProfileScreen.kt:1200；feature/profile/ProfileViewModel.kt:1150 | 上游带来 |
| `profile_bg_offset_x_mobile` | KEY_PROFILE_BG_OFFSET_X_MOBILE | float | 0f | core/store/SettingsManager.kt:10027 | getProfileBgTransform | 2 | feature/profile/ProfileScreen.kt:1200；feature/profile/ProfileViewModel.kt:1150 | 上游带来 |
| `profile_bg_offset_x_tablet` | KEY_PROFILE_BG_OFFSET_X_TABLET | float | 0f | core/store/SettingsManager.kt:10028 | getProfileBgTransform | 2 | feature/profile/ProfileScreen.kt:1200；feature/profile/ProfileViewModel.kt:1150 | 上游带来 |
| `profile_bg_alignment_mobile` | KEY_PROFILE_BG_ALIGNMENT_MOBILE | float | 0f | core/store/SettingsManager.kt:10063 | getProfileBgTransform | 2 | feature/profile/ProfileScreen.kt:1200；feature/profile/ProfileViewModel.kt:1150 | 上游带来 |
| `profile_bg_alignment_tablet` | KEY_PROFILE_BG_ALIGNMENT_TABLET | float | 0f | core/store/SettingsManager.kt:10064 | getProfileBgTransform | 2 | feature/profile/ProfileScreen.kt:1200；feature/profile/ProfileViewModel.kt:1150 | 上游带来 |

## A.1 外部零读取（冗余候选强信号）

| key 字符串 | 常量 | 默认值 | 访问器 | 写入函数 | 写入调用点 | 外部读取引用数 | 外部写入引用数 |
|---|---|---|---|---|---|---|---|
| `next_watch_hint_enabled` | KEY_NEXT_WATCH_HINT_ENABLED | - | legacyFlags | - | - | 0 | 0 |
| `end_screen_next_prompt_mode` | KEY_END_SCREEN_NEXT_PROMPT_MODE | EndScreenNextPromptMode.BOTTOM_RIGHT_COUNTDOWN.value | mode | - | - | 0 | 0 |
| `playback_completion_behavior` | KEY_PLAYBACK_COMPLETION_BEHAVIOR | - | shareableSettingDefinitions | setPlaybackCompletionBehavior | feature/settings/screen/PlaybackSettingsScreen.kt:2163；feature/settings/share/SettingsShareService.kt:100 | 0 | 4 |
| `theme_mode_v2` | KEY_THEME_MODE | AppThemeMode.FOLLOW_SYSTEM.value | modeInt | - | - | 0 | 0 |
| `dark_theme_schedule_enabled` | KEY_DARK_SCHEDULE_ENABLED | false | uiStyle | setDarkThemeSchedule | feature/settings/SettingsViewModel.kt:872 | 0 | 1 |
| `dark_theme_schedule_start_minute` | KEY_DARK_SCHEDULE_START | 22 * 60 | uiStyle | setDarkThemeSchedule | feature/settings/SettingsViewModel.kt:872 | 0 | 1 |
| `dark_theme_schedule_end_minute` | KEY_DARK_SCHEDULE_END | 7 * 60 | uiStyle | setDarkThemeSchedule | feature/settings/SettingsViewModel.kt:872 | 0 | 1 |
| `dark_theme_style_v1` | KEY_DARK_THEME_STYLE | - | syncSettingsCaches | - | - | 0 | 0 |
| `app_language_v1` | KEY_APP_LANGUAGE | - | syncSettingsCaches | setAppLanguage | feature/settings/SettingsViewModel.kt:889；feature/settings/screen/AppearanceSettingsScreen.kt:217 | 0 | 2 |
| `dynamic_color` | KEY_DYNAMIC_COLOR | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `md3_color_source` | KEY_MD3_COLOR_SOURCE | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `md3_custom_color_hex` | KEY_MD3_CUSTOM_COLOR_HEX | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `theme_role_overrides_enabled` | KEY_THEME_ROLE_OVERRIDES_ENABLED | false | uiStyle | - | - | 0 | 0 |
| `theme_light_background` | KEY_THEME_LIGHT_BACKGROUND | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `theme_light_primary_text` | KEY_THEME_LIGHT_PRIMARY_TEXT | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `theme_light_secondary_text` | KEY_THEME_LIGHT_SECONDARY_TEXT | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `theme_light_control_accent` | KEY_THEME_LIGHT_CONTROL_ACCENT | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `theme_dark_background` | KEY_THEME_DARK_BACKGROUND | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `theme_dark_primary_text` | KEY_THEME_DARK_PRIMARY_TEXT | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `theme_dark_secondary_text` | KEY_THEME_DARK_SECONDARY_TEXT | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `theme_dark_control_accent` | KEY_THEME_DARK_CONTROL_ACCENT | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `seed_palette_style` | KEY_SEED_PALETTE_STYLE | - | shareableSettingDefinitions | setSeedPaletteStyle | feature/settings/SettingsViewModel.kt:913 | 0 | 1 |
| `theme_color_style` | KEY_THEME_COLOR_STYLE | - | shareableSettingDefinitions | setThemeColorStyle | feature/settings/SettingsViewModel.kt:917 | 0 | 1 |
| `theme_color_spec` | KEY_THEME_COLOR_SPEC | - | shareableSettingDefinitions | setThemeColorSpec | feature/settings/SettingsViewModel.kt:920 | 0 | 1 |
| `theme_color_contrast` | KEY_THEME_COLOR_CONTRAST | - | shareableSettingDefinitions | setThemeColorContrast | feature/settings/SettingsViewModel.kt:923 | 0 | 1 |
| `single_choice_presentation` | KEY_SINGLE_CHOICE_PRESENTATION | - | shareableSettingDefinitions | setSingleChoicePresentation | feature/settings/screen/AppearanceSettingsScreen.kt:795 | 0 | 1 |
| `theme_switch_transition_style_v1` | KEY_THEME_SWITCH_TRANSITION_STYLE | - | shareableSettingDefinitions | setThemeSwitchTransitionStyle | feature/settings/SettingsViewModel.kt:868 | 0 | 1 |
| `bg_play` | KEY_BG_PLAY | false | getBgPlay | setBgPlay | - | 0 | 0 |
| `haptic_texture` | KEY_HAPTIC_TEXTURE | - | shareableSettingDefinitions | setHapticTexture | feature/settings/screen/AnimationSettingsScreen.kt:959 | 0 | 1 |
| `danmaku_cloud_sync_enabled` | KEY_LEGACY_DANMAKU_CLOUD_SYNC_ENABLED | - | hasLegacyCloudSyncKey | - | - | 0 | 0 |
| `live_quality` | KEY_LIVE_QUALITY | - | - | - | - | 0 | 0 |
| `live_cdn_host` | KEY_LIVE_CDN_HOST | - | shareableSettingDefinitions | setLiveCdnHost | feature/live/components/LivePlaybackPreferencesDialog.kt:72 | 0 | 1 |
| `live_wifi_quality` | KEY_LIVE_WIFI_QUALITY | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `live_mobile_quality` | KEY_LIVE_MOBILE_QUALITY | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `live_preferred_stream` | KEY_LIVE_PREFERRED_STREAM | - | - | setLivePreferredStream | feature/live/LivePlayerViewModel.kt:867 | 0 | 1 |
| `long_press_speed_hint_close_enabled` | KEY_LONG_PRESS_SPEED_HINT_CLOSE_ENABLED | false | getLongPressSpeedHintCloseEnabled | setLongPressSpeedHintCloseEnabled | - | 0 | 0 |
| `long_press_speed_lock_hint_shown` | KEY_LONG_PRESS_SPEED_LOCK_HINT_SHOWN | false | getLongPressSpeedLockHintShown | setLongPressSpeedLockHintShown | feature/video/ui/components/VideoSettingsPanel.kt:1514；feature/video/ui/components/glass/VideoSettingsPanel.kt:1707 | 0 | 5 |
| `hi_res_long_press_compat_hint_shown` | KEY_HI_RES_LONG_PRESS_COMPAT_HINT_SHOWN | false | getHiResLongPressCompatHintShown | setHiResLongPressCompatHintShown | feature/video/ui/section/VideoPlayerSection.kt:2184 | 0 | 1 |
| `default_playback_speed` | KEY_DEFAULT_PLAYBACK_SPEED | - | playbackSpeedKeys | - | - | 0 | 0 |
| `remember_last_playback_speed` | KEY_REMEMBER_LAST_PLAYBACK_SPEED | - | playbackSpeedKeys | - | - | 0 | 0 |
| `last_playback_speed` | KEY_LAST_PLAYBACK_SPEED | - | - | - | - | 0 | 0 |
| `app_dpi_override_percent` | KEY_APP_DPI_OVERRIDE_PERCENT | 0 | rawValue | setAppDpiOverridePercent | feature/settings/SettingsViewModel.kt:941；feature/settings/screen/AppearanceSettingsScreen.kt:1473 | 0 | 3 |
| `app_icon_key` | KEY_APP_ICON | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `app_icon_style` | KEY_APP_ICON_STYLE | - | syncSettingsCaches | setAppIconStyle | feature/settings/SettingsViewModel.kt:894；feature/settings/screen/AppearanceSettingsScreen.kt:745 | 0 | 2 |
| `settings_icon_glyphs` | KEY_SETTINGS_ICON_GLYPHS | - | syncSettingsCaches | setSettingsIconGlyphs | feature/settings/screen/AppearanceSettingsScreen.kt:775 | 0 | 1 |
| `app_line_icon_color` | KEY_APP_LINE_ICON_COLOR | - | shareableSettingDefinitions | setAppLineIconColor | feature/settings/LineIconColorPreference.kt:72 | 0 | 1 |
| `app_list_item_style` | KEY_APP_LIST_ITEM_STYLE | - | syncSettingsCaches | setAppListItemStyle | feature/settings/SettingsViewModel.kt:899；feature/settings/screen/AppearanceSettingsScreen.kt:721 | 0 | 2 |
| `top_tab_label_mode` | KEY_TOP_TAB_LABEL_MODE | TopTabLabelMode.TEXT_ONLY | getTopTabLabelMode | setTopTabLabelMode | feature/onboarding/OnboardingSettingsGuidePolicy.kt:125；feature/settings/screen/BottomBarSettingsScreen.kt:643 | 0 | 2 |
| `home_top_right_action` | KEY_HOME_TOP_RIGHT_ACTION | HomeTopRightAction.SETTINGS.value | getHomeTopRightAction | setHomeTopRightAction | feature/settings/screen/BottomBarSettingsScreen.kt:661 | 0 | 1 |
| `top_tab_order` | KEY_TOP_TAB_ORDER | DEFAULT_TOP_TAB_ORDER = "RECOMMEND | orderString | setTopTabConfiguration, setTopTabOrder | feature/settings/SettingsViewModel.kt:327；feature/onboarding/OnboardingSettingsGuidePolicy.kt:126 | 0 | 2 |
| `top_tab_visible_tabs` | KEY_TOP_TAB_VISIBLE_TABS | DEFAULT_TOP_TAB_VISIBLE = "RECOMMEND | tabsString | setTopTabConfiguration, setTopTabVisibleTabs | feature/settings/SettingsViewModel.kt:327；feature/onboarding/OnboardingSettingsGuidePolicy.kt:127 | 0 | 2 |
| `search_filter_tab_order` | KEY_SEARCH_FILTER_TAB_ORDER | DEFAULT_SEARCH_FILTER_TAB_ORDER = "video | orderString | setSearchFilterTabOrder | feature/settings/SettingsViewModel.kt:336 | 0 | 1 |
| `dynamic_tab_visible_tabs` | KEY_DYNAMIC_TAB_VISIBLE_TABS | DEFAULT_DYNAMIC_TAB_VISIBLE = "all | tabsString | setDynamicTabVisibleTabs | feature/settings/HomeFeedSettingsSection.kt:71；feature/settings/screen/SettingsScreen.kt:948 | 0 | 2 |
| `dynamic_tab_order` | KEY_DYNAMIC_TAB_ORDER | DEFAULT_DYNAMIC_TAB_ORDER = "all | orderString | setDynamicTabOrder | feature/settings/HomeFeedSettingsSection.kt:69；feature/settings/screen/SettingsScreen.kt:957 | 0 | 2 |
| `sleep_timer_fade_duration_sec` | KEY_SLEEP_TIMER_FADE_DURATION_SEC | - | - | - | - | 0 | 0 |
| `live_favorite_tags` | KEY_LIVE_FAVORITE_TAGS | - | liveFavoriteTagsKey | - | - | 0 | 0 |
| `splash_wallpaper_history` | KEY_SPLASH_WALLPAPER_HISTORY | "" | getSplashWallpaperHistory | - | - | 0 | 0 |
| `splash_scale_mobile` | KEY_SPLASH_SCALE_MOBILE | - | - | - | - | 0 | 0 |
| `splash_scale_tablet` | KEY_SPLASH_SCALE_TABLET | - | - | - | - | 0 | 0 |
| `unlock_high_quality` | KEY_UNLOCK_HIGH_QUALITY | - | SPLASH_PREFS_KEY_SCALE_TABLET | - | - | 0 | 0 |
| `header_blur_enabled` | KEY_HEADER_BLUR_ENABLED | - | shareableSettingDefinitions | setAndroidNativeLiquidGlassEnabled, setHeaderBlurEnabled, setHomeHeaderBlurMode, setProgressiveTopBlurEnabled, setThemePresentation, setTopBarVisualEffects | feature/onboarding/OnboardingSettingsGuidePolicy.kt:120；feature/settings/SettingsSceneRecipesSection.kt:146 | 0 | 13 |
| `home_header_blur_mode` | KEY_HOME_HEADER_BLUR_MODE | - | - | setAndroidNativeLiquidGlassEnabled, setHeaderBlurEnabled, setHomeHeaderBlurMode, setProgressiveTopBlurEnabled, setThemePresentation, setTopBarVisualEffects | feature/onboarding/OnboardingSettingsGuidePolicy.kt:120；feature/settings/SettingsSceneRecipesSection.kt:146 | 0 | 13 |
| `home_header_collapse_mode` | KEY_HOME_HEADER_COLLAPSE_MODE | - | shareableSettingDefinitions | setHomeHeaderCollapseMode | feature/settings/screen/BottomBarSettingsScreen.kt:727 | 0 | 1 |
| `home_bar_hide_type` | KEY_HOME_BAR_HIDE_TYPE | HomeBarHideType.SYNC.value | getHomeBarHideType | setHomeBarHideType | - | 0 | 0 |
| `common_list_header_collapse_mode` | KEY_COMMON_LIST_HEADER_COLLAPSE_MODE | - | shareableSettingDefinitions | setCommonListHeaderCollapseMode | feature/settings/screen/AppearanceSettingsScreen.kt:2501 | 0 | 1 |
| `home_top_layout_order` | KEY_HOME_TOP_LAYOUT_ORDER | HomeTopLayoutOrder.SEARCH_THEN_TABS.value | getHomeTopLayoutOrder | setHomeTopLayoutOrder | feature/onboarding/OnboardingSettingsGuidePolicy.kt:128；feature/settings/screen/BottomBarSettingsScreen.kt:704 | 0 | 2 |
| `home_search_liquid_glass_enabled` | KEY_HOME_SEARCH_LIQUID_GLASS_ENABLED | - | shareableSettingDefinitions | setHomeSearchLiquidGlassEnabled | - | 0 | 0 |
| `bottom_bar_search_auto_expand_mode` | KEY_BOTTOM_BAR_SEARCH_AUTO_EXPAND_MODE | - | - | setBottomBarSearchAutoExpandMode | feature/settings/SettingsViewModel.kt:1130 | 0 | 1 |
| `bottom_bar_search_layout_mode` | KEY_BOTTOM_BAR_SEARCH_LAYOUT_MODE | - | shareableSettingDefinitions | setBottomBarSearchLayoutMode | feature/settings/SettingsViewModel.kt:1136 | 0 | 1 |
| `android_native_liquid_glass_enabled` | KEY_ANDROID_NATIVE_LIQUID_GLASS_ENABLED | true | liquidGlassMasterEnabled | setAndroidNativeLiquidGlassEnabled, setThemePresentation | feature/onboarding/OnboardingSettingsGuidePolicy.kt:120；feature/settings/SettingsSceneRecipesSection.kt:146 | 0 | 10 |
| `android_native_top_tab_liquid_glass_enabled` | KEY_LEGACY_ANDROID_NATIVE_TOP_TAB_LIQUID_GLASS_ENABLED | - | - | - | - | 0 | 0 |
| `blur_intensity` | KEY_BLUR_INTENSITY | - | shareableSettingDefinitions | setBlurIntensity | feature/settings/SettingsViewModel.kt:1042；feature/settings/screen/AnimationSettingsScreen.kt:491 | 0 | 2 |
| `grid_column_count_wide_portrait` | KEY_GRID_COLUMN_COUNT_WIDE_PORTRAIT | - | shareableSettingDefinitions | setGridColumnCount, setGridColumnCountWidePortrait | feature/home/FeedGridColumnPreference.kt:103；feature/settings/SettingsViewModel.kt:1175 | 0 | 5 |
| `card_transition_method` | KEY_CARD_TRANSITION_METHOD | - | - | setCardTransitionMethod | feature/settings/screen/AnimationSettingsScreen.kt:553 | 0 | 1 |
| `card_removal_dissolve_enabled` | KEY_CARD_REMOVAL_DISSOLVE_ENABLED | - | shareableSettingDefinitions | setCardRemovalDissolveMode | feature/settings/screen/AnimationSettingsScreen.kt:571 | 0 | 1 |
| `card_removal_dissolve_quick` | KEY_CARD_REMOVAL_DISSOLVE_QUICK | - | shareableSettingDefinitions | setCardRemovalDissolveMode | feature/settings/screen/AnimationSettingsScreen.kt:571 | 0 | 1 |
| `live_portrait_expand_enabled` | KEY_LIVE_PORTRAIT_EXPAND_ENABLED | false | getLivePortraitExpandEnabled | setLivePortraitExpandEnabled | - | 0 | 0 |
| `video_shared_transition_speed` | KEY_VIDEO_SHARED_TRANSITION_SPEED | - | - | setVideoSharedTransitionSpeed | feature/settings/SettingsViewModel.kt:1064 | 0 | 1 |
| `video_shared_transition_custom_duration_millis` | KEY_VIDEO_SHARED_TRANSITION_CUSTOM_DURATION_MILLIS | - | - | setVideoSharedTransitionCustomDurationMillis | feature/settings/SettingsViewModel.kt:1070 | 0 | 1 |
| `foldable_unfold_effect_intensity` | KEY_FOLDABLE_UNFOLD_EFFECT_INTENSITY | - | shareableSettingDefinitions | setFoldableUnfoldEffectIntensity | feature/settings/screen/AnimationSettingsScreen.kt:825 | 0 | 1 |
| `foldable_unfold_effect_mode` | KEY_FOLDABLE_UNFOLD_EFFECT_MODE | - | shareableSettingDefinitions | setFoldableUnfoldEffectMode | feature/settings/screen/AnimationSettingsScreen.kt:871 | 0 | 1 |
| `foldable_learned_swap_degrees` | KEY_FOLDABLE_LEARNED_SWAP_DEGREES | - | - | - | - | 0 | 0 |
| `foldable_splits_long` | KEY_FOLDABLE_SPLITS_LONG | - | - | - | - | 0 | 0 |
| `foldable_form_factor` | KEY_FOLDABLE_FORM_FACTOR | - | - | - | - | 0 | 0 |
| `smart_visual_guard_enabled` | KEY_SMART_VISUAL_GUARD_ENABLED | - | - | setSmartVisualGuardEnabled | feature/settings/SettingsViewModel.kt:1076 | 0 | 1 |
| `runtime_visual_guard_enabled` | KEY_RUNTIME_VISUAL_GUARD_ENABLED | true | getRuntimeVisualGuardEnabled | setRuntimeVisualGuardEnabled | - | 0 | 0 |
| `low_quality_home_cover_in_data_saver` | KEY_LOW_QUALITY_HOME_COVER_IN_DATA_SAVER | false | getLowQualityHomeCoverInDataSaver | setLowQualityHomeCoverInDataSaver | feature/onboarding/OnboardingSettingsGuidePolicy.kt:130；feature/settings/screen/PlaybackSettingsScreen.kt:1833 | 0 | 2 |
| `home_cover_glass_badges_visible` | KEY_HOME_COVER_GLASS_BADGES_VISIBLE | - | - | - | - | 0 | 0 |
| `home_info_glass_badges_visible` | KEY_HOME_INFO_GLASS_BADGES_VISIBLE | - | - | - | - | 0 | 0 |
| `home_card_badge_effect_mode` | KEY_HOME_CARD_BADGE_EFFECT_MODE | - | - | setHomeCardBadgeEffectMode | - | 0 | 0 |
| `home_card_info_glass_mode` | KEY_HOME_CARD_INFO_GLASS_MODE | - | - | setHomeCardInfoGlassMode | - | 0 | 0 |
| `home_card_frosted_glass_enabled` | KEY_HOME_CARD_FROSTED_GLASS_ENABLED | - | - | setHomeCardBackgroundMode, setHomeCardFrostedGlassEnabled | feature/settings/screen/AppearanceSettingsScreen.kt:2397；feature/settings/screen/AnimationSettingsScreen.kt:466 | 0 | 2 |
| `home_duration_style` | KEY_HOME_DURATION_STYLE | - | shareableSettingDefinitions | setHomeDurationStyle | feature/settings/screen/AppearanceSettingsScreen.kt:2013 | 0 | 1 |
| `crash_tracking_consent_shown` | KEY_CRASH_TRACKING_CONSENT_SHOWN | false | getCrashTrackingConsentShown | setCrashTrackingConsentShown | feature/agreement/UserAgreementGate.kt:115 | 0 | 1 |
| `liquid_glass_mode` | KEY_LIQUID_GLASS_MODE | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `bottom_bar_order` | KEY_BOTTOM_BAR_ORDER | DEFAULT_BOTTOM_BAR_ORDER = "HOME | orderString | setBottomBarConfiguration, setBottomBarOrder | feature/settings/SettingsViewModel.kt:317 | 0 | 1 |
| `bottom_bar_visible_tabs` | KEY_BOTTOM_BAR_VISIBLE_TABS | DEFAULT_BOTTOM_BAR_VISIBLE_TABS = "HOME | tabsString | setBottomBarConfiguration, setBottomBarVisibleTabs | feature/settings/SettingsViewModel.kt:317 | 0 | 1 |
| `bottom_bar_item_colors` | KEY_BOTTOM_BAR_ITEM_COLORS | "" | getBottomBarItemColors | - | - | 0 | 0 |
| `comment_default_sort_mode` | KEY_COMMENT_DEFAULT_SORT_MODE | 3 | value | - | - | 0 | 0 |
| `auto_cache_clear_interval_days` | KEY_AUTO_CACHE_CLEAR_INTERVAL | AutoCacheClearInterval.NEVER.days | days | setAutoCacheClearInterval | feature/settings/screen/SettingsScreen.kt:843 | 0 | 1 |
| `auto_cache_clear_threshold_gb` | KEY_AUTO_CACHE_CLEAR_THRESHOLD_GB | - | - | setAutoCacheClearThresholdGb | feature/settings/screen/SettingsScreen.kt:847 | 0 | 1 |
| `danmaku_enabled` | KEY_DANMAKU_ENABLED | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `danmaku_opacity` | KEY_DANMAKU_OPACITY | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `danmaku_font_scale` | KEY_DANMAKU_FONT_SCALE | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `danmaku_speed` | KEY_DANMAKU_SPEED | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `danmaku_area` | KEY_DANMAKU_AREA | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `danmaku_font_weight` | KEY_DANMAKU_FONT_WEIGHT | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `danmaku_stroke_width` | KEY_DANMAKU_STROKE_WIDTH | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `danmaku_text_color` | KEY_DANMAKU_TEXT_COLOR | - | getDanmakuTextColor | - | - | 0 | 0 |
| `danmaku_line_height` | KEY_DANMAKU_LINE_HEIGHT | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `danmaku_scroll_duration_seconds` | KEY_DANMAKU_SCROLL_DURATION_SECONDS | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `danmaku_static_duration_seconds` | KEY_DANMAKU_STATIC_DURATION_SECONDS | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `danmaku_scroll_fixed_velocity` | KEY_DANMAKU_SCROLL_FIXED_VELOCITY | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `danmaku_static_to_scroll` | KEY_DANMAKU_STATIC_TO_SCROLL | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `danmaku_massive_mode` | KEY_DANMAKU_MASSIVE_MODE | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `danmaku_allow_scroll` | KEY_DANMAKU_ALLOW_SCROLL | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `danmaku_allow_top` | KEY_DANMAKU_ALLOW_TOP | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `danmaku_allow_bottom` | KEY_DANMAKU_ALLOW_BOTTOM | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `danmaku_allow_colorful` | KEY_DANMAKU_ALLOW_COLORFUL | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `danmaku_allow_special` | KEY_DANMAKU_ALLOW_SPECIAL | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `danmaku_smart_occlusion` | KEY_DANMAKU_SMART_OCCLUSION | false | shared | setDanmakuSmartOcclusion | feature/bangumi/ui/player/BangumiPlayerOverlayHost.kt:371；feature/video/ui/overlay/FullscreenPlayerOverlay.kt:1823 | 0 | 4 |
| `danmaku_weight_filter_level` | KEY_DANMAKU_WEIGHT_FILTER_LEVEL | 0 | getDanmakuWeightFilterLevel | setDanmakuWeightFilterLevel | feature/bangumi/ui/player/BangumiPlayerOverlayHost.kt:368；feature/video/ui/overlay/FullscreenPlayerOverlay.kt:1815 | 0 | 4 |
| `danmaku_fullscreen_panel_width_mode` | KEY_DANMAKU_FULLSCREEN_PANEL_WIDTH_MODE | - | - | setDanmakuFullscreenPanelWidthMode | feature/bangumi/ui/player/BangumiPlayerOverlayHost.kt:372；feature/video/ui/overlay/FullscreenPlayerOverlay.kt:1831 | 0 | 4 |
| `danmaku_block_rules` | KEY_DANMAKU_BLOCK_RULES | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `danmaku_merge_duplicates` | KEY_DANMAKU_MERGE_DUPLICATES | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `danmaku_duplicate_merge_window_ms` | KEY_DANMAKU_DUPLICATE_MERGE_WINDOW_MS | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `danmaku_duplicate_merge_count_threshold` | KEY_DANMAKU_DUPLICATE_MERGE_COUNT_THRESHOLD | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `feed_api_type` | KEY_FEED_API_TYPE | FeedApiType.WEB.value | legacy | - | - | 0 | 0 |
| `feed_sources` | KEY_FEED_SOURCES | - | derivedLegacy | - | - | 0 | 0 |
| `portrait_fullscreen_enabled` | KEY_PORTRAIT_FULLSCREEN_ENABLED | true | getPortraitFullscreenEnabled | setPortraitFullscreenEnabled | - | 0 | 0 |
| `audio_quality_preference` | KEY_AUDIO_QUALITY | -1 | value | - | - | 0 | 0 |
| `subscribed_collection_ids` | KEY_SUBSCRIBED_COLLECTION_IDS | - | - | - | - | 0 | 0 |
| `known_collection_subscription_ids` | KEY_KNOWN_COLLECTION_SUBSCRIPTION_IDS | - | - | - | - | 0 | 0 |
| `collection_sort_preferences` | KEY_COLLECTION_SORT_PREFERENCES | - | - | - | - | 0 | 0 |
| `app_update_mirror_enabled` | KEY_APP_UPDATE_MIRROR_ENABLED | false | Preferences | - | - | 0 | 0 |
| `app_update_mirror` | KEY_APP_UPDATE_MIRROR | - | - | - | - | 0 | 0 |
| `app_update_custom_mirror` | KEY_APP_UPDATE_CUSTOM_MIRROR | - | - | - | - | 0 | 0 |
| `download_list_sort_order` | KEY_DOWNLOAD_LIST_SORT_ORDER | - | - | setDownloadListSortOrder | feature/download/DownloadListScreen.kt:396；feature/download/DownloadListScreen.kt:891 | 0 | 2 |
| `favorite_detail_sort_order` | KEY_FAVORITE_DETAIL_SORT_ORDER | - | - | setFavoriteDetailSortOrder | feature/list/CommonListScreen.kt:2273 | 0 | 1 |
| `swipe_hide_player` | KEY_SWIPE_HIDE_PLAYER | - | shareableSettingDefinitions | setPortraitPlayerCollapseMode, setSwipeHidePlayerEnabled | feature/settings/screen/PlaybackSettingsScreen.kt:3228 | 0 | 1 |
| `portrait_player_collapse_mode` | KEY_PORTRAIT_PLAYER_COLLAPSE_MODE | - | shareableSettingDefinitions | setPortraitPlayerCollapseMode, setSwipeHidePlayerEnabled | feature/settings/screen/PlaybackSettingsScreen.kt:3228 | 0 | 1 |
| `tablet_comment_panel_width_preset` | KEY_TABLET_COMMENT_PANEL_WIDTH_PRESET | - | shareableSettingDefinitions | setTabletCommentPanelWidthPreset | feature/settings/screen/PlaybackSettingsScreen.kt:3717 | 0 | 1 |
| `auto_exit_fullscreen` | KEY_AUTO_EXIT_FULLSCREEN | true | mapPlayerInteractionSettingsFromPreferences | setAutoExitFullscreenMode | feature/settings/screen/PlaybackSettingsScreen.kt:3943；feature/settings/screen/PlaybackSettingsScreen.kt:3979 | 0 | 2 |
| `auto_exit_fullscreen_mode` | KEY_AUTO_EXIT_FULLSCREEN_MODE | - | - | setAutoExitFullscreenMode | feature/settings/screen/PlaybackSettingsScreen.kt:3943；feature/settings/screen/PlaybackSettingsScreen.kt:3979 | 0 | 2 |
| `app_screenshot_gesture_mode` | KEY_APP_SCREENSHOT_GESTURE_MODE | - | - | setAppScreenshotGestureMode | feature/settings/screen/PlaybackSettingsScreen.kt:4082 | 0 | 1 |
| `app_screenshot_capture_mode` | KEY_APP_SCREENSHOT_CAPTURE_MODE | - | - | setAppScreenshotCaptureMode | feature/settings/screen/PlaybackSettingsScreen.kt:4102 | 0 | 1 |
| `long_press_speed_slide_mode` | KEY_LONG_PRESS_SPEED_SLIDE_MODE | - | - | setLongPressSpeedSlideAdjustEnabled, setLongPressSpeedSlideMode | feature/settings/screen/PlaybackSettingsScreen.kt:487；feature/video/ui/components/VideoSettingsPanel.kt:834 | 0 | 2 |
| `end_screen_next_countdown_enabled` | KEY_END_SCREEN_NEXT_COUNTDOWN_ENABLED | - | legacyFlags | - | - | 0 | 0 |
| `comment_collapsed_reply_preview_limit` | KEY_COMMENT_COLLAPSED_REPLY_PREVIEW_LIMIT | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `player_diagnostic_logging_enabled` | KEY_PLAYER_DIAGNOSTIC_LOGGING_ENABLED | - | - | setPlayerDiagnosticLoggingEnabled | feature/settings/screen/PlaybackSettingsScreen.kt:4437；feature/video/screen/VideoDetailOverlayHost.kt:432 | 0 | 2 |
| `dash_segment_requests_enabled` | KEY_DASH_SEGMENT_REQUESTS_ENABLED | - | - | setDashSegmentRequestsEnabled | feature/settings/screen/PlaybackSettingsScreen.kt:4456 | 0 | 2 |
| `playback_cdn_preference` | KEY_PLAYBACK_CDN_PREFERENCE | - | - | setPlaybackCdnPreference | feature/settings/screen/PlaybackSettingsScreen.kt:1561 | 0 | 1 |
| `quality_switch_failure_dialog_enabled` | KEY_QUALITY_SWITCH_FAILURE_DIALOG_ENABLED | - | - | setQualitySwitchFailureDialogEnabled | feature/settings/screen/PlaybackSettingsScreen.kt:4471 | 0 | 1 |
| `quality_switch_failure_dialog_once_enabled` | KEY_QUALITY_SWITCH_FAILURE_DIALOG_ONCE_ENABLED | - | - | setQualitySwitchFailureDialogOnceEnabled | feature/settings/screen/PlaybackSettingsScreen.kt:4491；feature/video/screen/VideoDetailOverlayHost.kt:457 | 0 | 3 |
| `subtitle_auto_preference` | KEY_SUBTITLE_AUTO_PREFERENCE | SubtitleAutoPreference.OFF.ordinal | raw | setSubtitleAutoPreference | feature/settings/screen/PlaybackSettingsScreen.kt:2257 | 0 | 1 |
| `tablet_use_sidebar` | KEY_TABLET_NAVIGATION_MODE | defaultTabletUseSidebar | savedVisibility | - | - | 0 | 0 |
| `video_companion_enabled` | KEY_VIDEO_COMPANION_ENABLED | - | shareableSettingDefinitions | - | - | 0 | 0 |
| `sidebar_expanded` | KEY_SIDEBAR_EXPANDED | true | savedVisibility | - | - | 0 | 0 |
| `predictive_back_enabled` | KEY_PREDICTIVE_BACK_ENABLED | true | savedVisibility | - | - | 0 | 0 |
| `predictive_back_animation_style` | KEY_PREDICTIVE_BACK_ANIMATION_STYLE | "miuix" | savedVisibility | - | - | 0 | 0 |
| `predictive_back_exit_direction` | KEY_PREDICTIVE_BACK_EXIT_DIRECTION | "always_right" | savedVisibility | - | - | 0 | 0 |
| `miuix_transition_blur_enabled` | KEY_MIUIX_TRANSITION_BLUR_ENABLED | true | savedVisibility | - | - | 0 | 0 |
| `hide_triple_button` | KEY_HIDE_TRIPLE_BUTTON | false | getHideTripleButton | setHideTripleButton | - | 0 | 0 |
| `hide_cache_button` | KEY_HIDE_CACHE_BUTTON | false | getHideCacheButton | setHideCacheButton | - | 0 | 0 |
| `dynamic_page_layout_direction` | KEY_DYNAMIC_PAGE_LAYOUT_DIRECTION | 0 | getDynamicLayoutDirection | setDynamicLayoutDirection | - | 0 | 0 |

共 165 个 key 外部零读取；其中「外部写入引用数 > 0 但读取为 0」（写了但没人读）共 73 个；「读写都找不到」共 92 个。

## A.2 其它 store / SharedPreferences 的 key

| 文件 | 行号 | 类型 | key |
|---|---|---|---|
| app-tv/src/main/java/com/android/bilix/app/tv/TvPreferences.kt | 8 | SharedPreferences | `tv_preferences` |
| app/src/main/java/com/android/bilix/app/app/PureApplication.kt | 844 | SharedPreferences | `theme_cache` |
| app/src/main/java/com/android/bilix/app/app/PureApplication.kt | 890 | SharedPreferences | `app_icon_cache` |
| app/src/main/java/com/android/bilix/app/core/notification/AppNotificationIconPolicy.kt | 13 | string | `current_icon` |
| app/src/main/java/com/android/bilix/app/core/plugin/feed/FeedSourceCatalog.kt | 87 | SharedPreferences | `bilipai_js_plugin_params` |
| app/src/main/java/com/android/bilix/app/core/push/PushConfigStore.kt | 41 | string | `mode` |
| app/src/main/java/com/android/bilix/app/core/push/PushConfigStore.kt | 42 | boolean | `allow_plaintext` |
| app/src/main/java/com/android/bilix/app/core/push/PushConfigStore.kt | 43 | string | `up_distributor` |
| app/src/main/java/com/android/bilix/app/core/push/PushConfigStore.kt | 44 | string | `up_instance_token` |
| app/src/main/java/com/android/bilix/app/core/push/PushConfigStore.kt | 45 | string | `up_endpoint` |
| app/src/main/java/com/android/bilix/app/core/push/PushConfigStore.kt | 46 | string | `fcm_token` |
| app/src/main/java/com/android/bilix/app/core/push/PushConfigStore.kt | 47 | string | `fcm_relay_url` |
| app/src/main/java/com/android/bilix/app/core/push/PushConfigStore.kt | 48 | string | `wrapped_secret` |
| app/src/main/java/com/android/bilix/app/core/push/PushConfigStore.kt | 49 | string | `recent_event_ids` |
| app/src/main/java/com/android/bilix/app/core/push/PushConfigStore.kt | 50 | string | `delivery_logs` |
| app/src/main/java/com/android/bilix/app/core/store/AppLauncherIconSync.kt | 17 | SharedPreferences | `app_icon_cache` |
| app/src/main/java/com/android/bilix/app/core/store/AppLauncherIconSync.kt | 27 | SharedPreferences | `app_icon_cache` |
| app/src/main/java/com/android/bilix/app/core/store/AudioLyricsSettingsStore.kt | 85 | int | `music_lyrics_arc_tilt_intensity` |
| app/src/main/java/com/android/bilix/app/core/store/AudioLyricsSettingsStore.kt | 86 | int | `music_lyrics_arc_curve_direction` |
| app/src/main/java/com/android/bilix/app/core/store/AudioLyricsSettingsStore.kt | 87 | int | `music_lyrics_translation_font_scale` |
| app/src/main/java/com/android/bilix/app/core/store/AudioLyricsSettingsStore.kt | 88 | int | `music_theme_color_mode` |
| app/src/main/java/com/android/bilix/app/core/store/AudioLyricsSettingsStore.kt | 89 | string | `music_custom_theme_color_hex` |
| app/src/main/java/com/android/bilix/app/core/store/BiliPaiThemeIconColorStore.kt | 25 | SharedPreferences | `app_icon_cache` |
| app/src/main/java/com/android/bilix/app/core/store/BiliPaiThemeIconColorStore.kt | 35 | SharedPreferences | `app_icon_cache` |
| app/src/main/java/com/android/bilix/app/core/store/DataSaverState.kt | 15 | SharedPreferences | `data_saver` |
| app/src/main/java/com/android/bilix/app/core/store/PlayHistoryStore.kt | 39 | string | `audio_last_session_v1` |
| app/src/main/java/com/android/bilix/app/core/store/theme/ThemeSelectionStore.kt | 20 | string | `theme_selection_v1` |
| app/src/main/java/com/android/bilix/app/core/util/NetworkUtils.kt | 64 | SharedPreferences | `quality_settings` |
| app/src/main/java/com/android/bilix/app/core/util/NetworkUtils.kt | 86 | SharedPreferences | `quality_settings` |
| app/src/main/java/com/android/bilix/app/feature/agreement/UserAgreementTelemetryPolicy.kt | 30 | SharedPreferences | `crash_tracking` |
| app/src/main/java/com/android/bilix/app/feature/agreement/UserAgreementTelemetryPolicy.kt | 31 | SharedPreferences | `analytics_tracking` |
| app/src/main/java/com/android/bilix/app/feature/article/ArticleReadingStore.kt | 12 | SharedPreferences | `article_reading` |
| app/src/main/java/com/android/bilix/app/feature/dynamic/components/DynamicDraftStore.kt | 21 | SharedPreferences | `dynamic_publish_drafts` |
| app/src/main/java/com/android/bilix/app/feature/dynamic/components/DynamicDraftStore.kt | 66 | SharedPreferences | `dynamic_publish_drafts` |
| app/src/main/java/com/android/bilix/app/feature/dynamic/components/DynamicDraftStore.kt | 82 | SharedPreferences | `dynamic_publish_drafts` |
| app/src/main/java/com/android/bilix/app/feature/home/HomeViewModel.kt | 2507 | SharedPreferences | `following_cache` |
| app/src/main/java/com/android/bilix/app/feature/login/BiliPaiTransferContent.kt | 257 | SharedPreferences | `json_plugins` |
| app/src/main/java/com/android/bilix/app/feature/nearby/NearbySession.kt | 98 | SharedPreferences | `nearby_trusted_devices_v1` |
| app/src/main/java/com/android/bilix/app/feature/onboarding/FirstLaunchSetupScreen.kt | 273 | SharedPreferences | `app_prefs` |
| app/src/main/java/com/android/bilix/app/feature/plugin/js/BiliPaiJsPluginContentScreen.kt | 990 | SharedPreferences | `bilipai_js_plugin_params` |
| app/src/main/java/com/android/bilix/app/feature/plugin/js/BiliPaiJsPluginContentScreen.kt | 1004 | SharedPreferences | `bilipai_js_plugin_params` |
| app/src/main/java/com/android/bilix/app/feature/settings/SettingsViewModel.kt | 1084 | SharedPreferences | `app_prefs` |
| app/src/main/java/com/android/bilix/app/feature/settings/webdav/WebDavBackupStore.kt | 24 | string | `webdav_base_url` |
| app/src/main/java/com/android/bilix/app/feature/settings/webdav/WebDavBackupStore.kt | 25 | string | `webdav_username` |
| app/src/main/java/com/android/bilix/app/feature/settings/webdav/WebDavBackupStore.kt | 26 | string | `webdav_password` |
| app/src/main/java/com/android/bilix/app/feature/settings/webdav/WebDavBackupStore.kt | 27 | string | `webdav_remote_dir` |
| app/src/main/java/com/android/bilix/app/feature/settings/webdav/WebDavBackupStore.kt | 28 | boolean | `webdav_enabled` |
| app/src/main/java/com/android/bilix/app/feature/settings/webdav/WebDavBackupStore.kt | 29 | int | `webdav_max_remote_backups` |
| app/src/main/java/com/android/bilix/app/feature/video/danmaku/DanmakuManager.kt | 2578 | SharedPreferences | `playback_notices` |
| app/src/main/java/com/android/bilix/app/feature/video/ui/components/PlaybackHttp3Notice.kt | 50 | SharedPreferences | `playback_notices` |
| core-player/src/main/java/com/android/bilix/app/core/player/RecentPlaybackStore.kt | 11 | SharedPreferences | `tv_recent_playback` |

## A.3 上游有、本项目已删除的 key（历史删减痕迹，可作为回退参考）

- `liquid_controls_use_theme_color`
- `liquid_glass_advanced_preset`
- `liquid_glass_chromatic_aberration`
- `liquid_glass_content_distortion`
- `liquid_glass_content_readability`
- `liquid_glass_material_progress_v2`
- `liquid_glass_preview_image_uri`
- `liquid_glass_progressive_blur_curve`
- `liquid_glass_progressive_blur_extent`
- `liquid_glass_progressive_blur_radius`
- `liquid_glass_scenes_disabled`
- `liquid_switch_thumb_mode`

## A.4 设置搜索索引里的 UI 设置 ID（228 个）

animation.back_exit_direction, animation.back_preview_progress, animation.blur_intensity, animation.bottom_bar_blur_enabled, animation.card_animation_enabled, animation.card_transition_enabled, animation.external_drag_share_enabled, animation.full_screen_swipe_back_enabled, animation.global_drag_feedback_enabled, animation.global_text_tap_copy_enabled, animation.haptic_feedback_enabled, animation.header_blur_enabled, animation.page_transition_style, animation.progressive_top_blur_enabled, animation.progressive_top_fade_enabled, animation.skeleton_breathing_enabled, animation.ui_entrance_animation_enabled, animation.video_transition_realtime_blur_enabled, appearance.app_font_size_preset, appearance.app_font_weight_preset, appearance.app_icon_style, appearance.app_list_item_style, appearance.app_ui_scale_preset, appearance.back_to_top_button_enabled, appearance.common_list_header_collapse_mode, appearance.compact_video_stats_on_cover, appearance.effective_liquid_glass_enabled, appearance.full_video_card_content_visible, appearance.grid_column_count, appearance.home_card_dynamic_tint_enabled, appearance.home_card_frosted_glass_enabled, appearance.home_duration_style, appearance.home_feed_card_style, appearance.home_feed_card_width_preset, appearance.home_hero_carousel_autoplay_enabled, appearance.home_hero_carousel_enabled, appearance.home_publish_time_visible, appearance.home_refresh_count, appearance.home_refresh_tip_visible, appearance.home_refresh_undo_visible, appearance.home_up_avatars_visible, appearance.home_up_badges_visible, appearance.home_wallpaper_effect_mode, appearance.home_wallpaper_effect_scope, appearance.is_header_collapse_enabled, appearance.is_splash_enabled, appearance.md3_color_source, appearance.pinch_to_change_grid_columns_enabled, appearance.refresh_locator_button_visible, appearance.refresh_locator_duration, appearance.show_online_count, appearance.show_pgc_timeline, appearance.show_profile_edit_button, appearance.single_choice_presentation, appearance.splash_icon_animation_enabled, appearance.splash_random_enabled, appearance.theme_switch_transition_style, appearance.video_card_long_press_action_enabled, appearance.video_card_open_up_space, diagnostics.analytics_enabled, diagnostics.crash_tracking_enabled, diagnostics.enhanced_diagnostic_logging_enabled, gamepad.auto_hide_cursor, gamepad.auto_swap_switch, gamepad.enabled, gamepad.hide_bottom_key_hints, gamepad.hover_highlight, gamepad.invert_scroll, gamepad.player_shortcuts, gamepad.swap_confirm_back, help.auto_check_update_enabled, help.easter_egg_enabled, help.github_mirror_enabled, home.dynamic_comment_preview_visible, home.dynamic_image_preview_text_visible, home.dynamic_top_bar_collapse_on_scroll, home.incremental_timeline_refresh_enabled, navigation.bottom_bar_scroll_compact_enabled, navigation.bottom_bar_search_enabled, navigation.bottom_bar_search_inside_dock, navigation.bottom_bar_search_open_panel_enabled, navigation.hide_top_tabs, navigation.home_avatar_drawer, navigation.home_top_tab_swipe_drawer, navigation.is_bottom_bar_floating, navigation.keep_home_top_search, navigation.linked_dock_merge_on_scroll_enabled, navigation.list_scoped_search_enabled, navigation.navigation_icon_cross_scale_enabled, navigation.partition_side_rail_position, navigation.phone_dock_placement, navigation.sidebar_account_switcher_enabled, navigation.startup_bottom_tab_id, navigation.tablet_use_sidebar, notification.enabled, notification.foreground_toast_enabled, notification.mode, notification.notify_at_me, notification.notify_dynamic_updates, notification.notify_likes, notification.notify_live_alerts, notification.notify_private_messages, notification.notify_replies, notification.notify_system_notices, notification.resident_enabled, playback.app_gesture_screenshot_enabled, playback.app_screenshot_watermark_enabled, playback.audio_focus_enabled, playback.audio_mode_auto_pip_enabled, playback.audio_now_playing_bar_delete_button, playback.audio_now_playing_bar_enabled, playback.audio_now_playing_bar_immersive_enabled, playback.audio_now_playing_bar_opens_audio_mode, playback.audio_spectrum_enabled, playback.auto_enter_fullscreen, playback.auto_highest_quality_enabled, playback.auto_play_enabled, playback.auto_rotate_enabled, playback.auto_skip_op_ed, playback.background_playback_enabled, playback.center_swipe_to_fullscreen_enabled, playback.chapter_display_mode, playback.click_to_play_enabled, playback.comment_avatar_push_enabled, playback.comment_collapsed_reply_preview_limit, playback.comment_fraud_detection_enabled, playback.comment_hide_search_keywords, playback.comment_ip_location_enabled, playback.comment_member_decorations_enabled, playback.comment_sex_enabled, playback.completion_keepsake_prompt_enabled, playback.danmaku_tap_interaction_enabled, playback.dash_segment_requests_enabled, playback.default_audio_quality, playback.detailed_comment_time_enabled, playback.direct_portrait_story_entry, playback.directed_traffic_enabled, playback.double_tap_jump_ahead_enabled, playback.double_tap_like, playback.external_playlist_auto_continue_enabled, playback.favorite_quick_save_default_folder, playback.fullscreen_action_counts, playback.fullscreen_gesture_reverse, playback.fullscreen_swipe_seek_enabled, playback.fullscreen_swipe_up_more_enabled, playback.global_screenshot_share_overlay_enabled, playback.hide_interactive_command_danmaku, playback.horizontal_adaptation_enabled, playback.hw_decode, playback.image_preview3d_page_enabled, playback.image_preview_long_press_save_enabled, playback.immersive_video_page_status_bar, playback.landscape_back_shows_comments, playback.launch_to_portrait_feed_on_startup, playback.long_press_speed_hint_hidden, playback.long_press_speed_slide_adjust_enabled, playback.loudness_normalization_enabled, playback.mini_player_mode, playback.mobile_quality, playback.music_lyrics_ui_style, playback.music_player_ui_style, playback.next_watch_hint_enabled, playback.pause_on_player_collapse_enabled, playback.pinch_zoom_snap_and_badge_enabled, playback.pip_no_danmaku_enabled, playback.playback_cdn_preference, playback.playback_completion_behavior, playback.player_diagnostic_logging_enabled, playback.player_insight_mode, playback.portrait_letterbox_ambient_haze, playback.portrait_only_vertical_recommendations, playback.portrait_swipe_down_minimize_enabled, playback.portrait_swipe_to_fullscreen_enabled, playback.progress_fine_scrubbing_enabled, playback.progress_peak_danmaku_enabled, playback.progress_relative_drag_enabled, playback.progress_snap_and_origin_cancel_enabled, playback.quality_switch_failure_dialog_enabled, playback.quality_switch_failure_dialog_once_enabled, playback.remember_last_playback_speed, playback.resilient_video_buffer, playback.resume_playback_prompt_enabled, playback.return_home_from_video_chain, playback.seek_backward_seconds, playback.seek_forward_seconds, playback.set_system_brightness_enabled, playback.show_center_playback_button, playback.show_continue_part_notice, playback.show_detail_related_videos, playback.show_fullscreen_action_items, playback.show_fullscreen_battery_level, playback.show_fullscreen_lock_button, playback.show_fullscreen_screenshot_button, playback.show_fullscreen_time, playback.show_online_count, playback.show_video_detail_comment_count, playback.slide_volume_brightness_enabled, playback.space_played_video_locate_prompt_enabled, playback.startup_auto_play_enabled, playback.stop_playback_on_exit, playback.sub_reply_loaded_count_enabled, playback.sub_reply_preview_likes_enabled, playback.subtitle_auto_preference, playback.super_island_media_share_enabled, playback.swipe_seek_seconds, playback.tablet_comment_panel_width_preset, playback.tablet_secondary_danmaku_actions_enabled, playback.tablet_secondary_default_tab, playback.two_finger_chapter_skip_enabled, playback.video_ai_summary_entry_enabled, playback.video_argue_msg_shown, playback.video_codec_preference, playback.video_detail_bgm_visible, playback.video_detail_chrome_scroll_hide_enabled, playback.video_info_default_expanded, playback.video_note_default_collapsed, playback.video_note_enabled, playback.video_second_codec_preference, playback.video_tag_size_preset, playback.weak_network_degrade_prompt_enabled, playback.wifi_quality, privacy.link_preview_enabled, privacy.privacy_content_authentication_enabled, privacy.privacy_mode_enabled, privacy.search_discover_control, privacy.search_history_control, privacy.search_hot_control, privacy.search_suggestions_enabled

## 6. 附录 B：首次安装默认档案（default_settings_profile.json）原文

```json
{
  "schemaVersion": 1,
  "app": "BiliPai",
  "appVersion": "0.4.5",
  "exportedAtIso": "2026-11-06T00:00:00Z",
  "profileName": "BiliPai 首次安装推荐配置",
  "sections": {
    "appearance": {
      "theme_selection_v1": "MATERIAL3",
      "dynamic_color": true,
      "md3_color_source": "FOLLOW_WALLPAPER",
      "md3_custom_color_hex": "#007AFF",
      "theme_role_overrides_enabled": false,
      "theme_color_spec": "SPEC_2025",
      "app_icon_style": "AUTO",
      "bottom_bar_floating": false,
      "navigation_icon_cross_scale_enabled": true,
      "bottom_bar_label_mode": 0,
      "top_tab_label_mode": 2,
      "top_tab_order": "RECOMMEND,FOLLOW,POPULAR,LIVE,GAME",
      "top_tab_visible_tabs": "RECOMMEND,FOLLOW,POPULAR,LIVE,GAME",
      "header_blur_enabled": false,
      "bottom_bar_blur_enabled": false,
      "top_bar_liquid_glass_enabled": false,
      "home_search_liquid_glass_enabled": false,
      "bottom_bar_liquid_glass_enabled": false,
      "android_native_liquid_glass_enabled": false,
      "blur_intensity": "THICK",
      "display_mode": 0,
      "home_hero_carousel_enabled": false,
      "ui_entrance_animation_enabled": false,
      "card_transition_enabled": false,
      "card_removal_dissolve_enabled": true,
      "card_removal_dissolve_quick": false,
      "video_transition_mode": "system_preferred",
      "live_surface_card_transition_enabled": false,
      "skeleton_breathing_enabled": false,
      "video_transition_realtime_blur_enabled": false,
      "miuix_transition_blur_enabled": false,
      "miuix_predictive_back_max_progress_percent": 100,
      "home_wallpaper_effect_mode": 0,
      "home_video_duration_badges_visible": true,
      "home_duration_style": 0,
      "liquid_glass_enabled": false,
      "card_animation_enabled": false,
      "grid_column_count": 0,
      "grid_column_count_compact": 0,
      "grid_column_customization_enabled": true,
      "grid_columns_shared_across_pages": true,
      "home_hero_carousel_autoplay_enabled": false
    },
    "playback": {
      "comment_default_sort_mode": 3,
      "background_playback_enabled": false,
      "audio_focus_enabled": true,
      "video_ai_summary_entry_enabled": false,
      "video_note_enabled": false,
      "video_info_default_expanded": false,
      "video_detail_chrome_scroll_hide_enabled": false,
      "click_to_play": true,
      "space_played_video_locate_prompt_enabled": false,
      "stop_playback_on_exit": true,
      "bg_play": false,
      "hw_decode": true,
      "auto_play": false,
      "playback_completion_behavior": 1,
      "default_playback_speed": 1.0,
      "remember_last_playback_speed": false,
      "wifi_default_quality": 80,
      "mobile_default_quality": 64,
      "auto_highest_quality": false,
      "live_wifi_quality": 400,
      "live_mobile_quality": 250,
      "live_auto_mini_player_enabled": false,
      "resilient_video_buffer": false,
      "data_saver_mode": 1,
      "auto_rotate_enabled": false,
      "auto_portrait_fullscreen": false,
      "resume_playback_prompt_enabled": false,
      "end_screen_next_prompt_mode": 0,
      "completion_keepsake_prompt_enabled": false
    },
    "gesture": {
      "exp_double_tap_like": false,
      "swipe_hide_player": false,
      "portrait_player_collapse_mode": 0,
      "pause_on_player_collapse": true,
      "portrait_swipe_to_fullscreen": false
    },
    "danmaku": {
      "danmaku_opacity": 0.8,
      "danmaku_font_scale": 1.0,
      "danmaku_speed": 1.0,
      "danmaku_area": 0.5,
      "danmaku_font_weight": 5,
      "danmaku_stroke_width": 1.0,
      "danmaku_line_height": 1.2,
      "danmaku_scroll_duration_seconds": 8.0,
      "danmaku_static_duration_seconds": 4.0,
      "danmaku_scroll_fixed_velocity": false,
      "danmaku_static_to_scroll": false,
      "danmaku_massive_mode": false,
      "danmaku_allow_scroll": true,
      "danmaku_allow_top": true,
      "danmaku_allow_bottom": true,
      "danmaku_allow_colorful": true,
      "danmaku_allow_special": true,
      "danmaku_smart_occlusion": false,
      "danmaku_duplicate_merge_window_ms": 15000,
      "danmaku_duplicate_merge_count_threshold": 2
    },
    "navigation": {
      "bottom_bar_order": "HOME,DYNAMIC,HISTORY,LISTEN_VIDEO,PROFILE",
      "bottom_bar_visible_tabs": "HOME,DYNAMIC,HISTORY,LISTEN_VIDEO,PROFILE",
      "home_header_collapse_mode": 3,
      "header_collapse_enabled": false
    }
  },
  "deviceDebug": null
}
```

## 7. 首次安装默认档案里的失效 key

- `app/src/main/assets/default_settings_profile.json` 共 100 个 key，其中 **`video_transition_mode` 在全仓代码里已不存在**（只在档案中出现），属失效条目。
- 其余 99 个都能对上：`theme_selection_v1` → `core/store/theme/ThemeSelectionStore.kt`；`skeleton_breathing_enabled` → `core/store/SkeletonSettingsStore.kt`；`miuix_predictive_back_max_progress_percent` → `core/store/navigation/NavigationSettingsStore.kt`。
- 含义：后续删 key 时，这个档案必须同步更新，否则首启预设仍会写入不存在的键。**该文件目前由并行的顶栏线占用，改动需先协调。**
## 8. 分批删除方案（建议，不含任何执行）

# 分批删除方案（建议，**本轮不执行**）

## 分批原则

1. 每批只动一个语义簇，一批一笔提交，回退时 `git revert` 整批即可。
2. 顺序：先删「只写不读 / 死代码」（零效果、零风险），再删「硬编码 / 无入口」，再删「功能重叠」，最后才碰「有真实效果的个性化项」。
3. 涉及 `app/src/main/assets/default_settings_profile.json`、`BottomBar.kt`、顶栏相关文件的批次，**必须等并行的顶栏线 / 底栏线收尾后再做**（文件归属唯一）。
4. 每批先补一条可验证的断言（能证明「删掉后行为不变」）再删，避免删完没人知道有没有生效。

## 批次清单

### 第 1 批｜只写不读 / 死代码（零效果，零风险，约 18 个 key）

- 视频转场速度：`video_shared_transition_speed`、`video_shared_transition_custom_duration_millis`（getter 只喂 ViewModel，setter 零调用，渲染侧恒用默认）。
- 液态玻璃分键：`top_bar_liquid_glass_enabled`、`home_search_liquid_glass_enabled`、`bottom_bar_liquid_glass_enabled`、`liquid_glass_mode`、`liquid_glass_strength`、`liquid_glass_style`、`android_native_top_tab_liquid_glass_enabled`（渲染已改用总开关 / 常量 tuning）。
- 智能视觉守卫：`smart_visual_guard_enabled`（读恒 false、写恒 false）。
- 省流降封面：`low_quality_home_cover_in_data_saver`（设置页可开，无人读）。
- 直播竖屏展开：`live_portrait_expand_enabled`（getter/setter 全仓零调用）。
- 竖屏自动全屏：`portrait_fullscreen_enabled`（只在设置分享快照出现）。
- 实验键：`exp_auto_1080p`、`exp_prefetch_video`、`unlock_high_quality`（声明后零引用）。
- 播放侧遗留：`preferred_player_volume`、`native_miuix_player_popups`（无 UI、无播放侧读取）。
- 预计影响文件：`core/store/SettingsManager.kt`、`core/store/PlayerSettingsCache.kt`、`feature/settings/SettingsViewModel.kt`、`feature/settings/screen/AnimationSettingsScreen.kt`、`feature/settings/screen/PlaybackSettingsScreen.kt`、`feature/onboarding/OnboardingSettingsGuidePolicy.kt`、`feature/home/HomeScreen.kt`、`app/src/main/res/values/strings.xml`、`app/src/main/assets/default_settings_profile.json`（⚠ 顶栏线占用，需协调）。

### 第 2 批｜硬编码 / 只读不写 / 无界面入口（约 11 个 key）

- 卡片玻璃徽标四键：`home_cover_glass_badges_visible`、`home_info_glass_badges_visible`、`home_card_badge_effect_mode`、`home_card_info_glass_mode`（映射层硬编码，四个 setter 无调用者）。
- 底栏项目颜色：`bottom_bar_item_colors`（只有读取链路，无写入入口）。
- 动态页布局方向：`dynamic_page_layout_direction`（无读无写，只在分享清单里）。
- 顶栏收起方式：`home_bar_hide_type`（无界面入口，setter 无调用者）。
- 底栏搜索两个模式：`bottom_bar_search_auto_expand_mode`、`bottom_bar_search_layout_mode`（只在 BottomBar 读，设置界面无条目）。
- 进度条位置：`player_progress_placement`（setter 无调用，值恒定，且与 `bottom_progress_behavior` 重叠）。
- 长按倍速提示关闭：`long_press_speed_hint_close_enabled`（setter 无调用，值恒 false）。
- 快进快退：`seek_fast_enabled`（setter 无调用，值恒 true）。
- 弹幕屏蔽规则：`getDanmakuBlockRules`（无消费者，实际用的是 `getDanmakuBlockRulesRaw`）。
- 预计影响文件：`core/store/SettingsManager.kt`、`core/store/PlayerSettingsCache.kt`、`feature/settings/SettingsViewModel.kt`、`feature/settings/SettingsAdditionalDirectory.kt`、`feature/home/HomeScreen.kt`、`app/src/main/java/com/android/bilix/app/navigation/AppNavigation.kt`（⚠ 底栏线占用）、`BottomBar.kt`（⚠ 底栏线占用）、`app/src/main/assets/default_settings_profile.json`（⚠）。

### 第 3 批｜上游遗留旧键与派生双写键（约 9 个 key）

- 主题侧：`ui_preset`、`android_native_variant_v1`（写完新键即 remove）、`dynamic_color`（与 `md3_color_source` 双写，只作旧版回退）、`theme_color_index`（CUSTOM 模式下被忽略）。
- 播放侧：`bg_play`、`swipe_hide_player`、`auto_exit_fullscreen`、`next_watch_hint_enabled`、`end_screen_next_prompt_mode` / `end_screen_next_countdown_enabled`。
- 预计影响文件：`core/store/SettingsManager.kt`、`core/store/theme/ThemeSelectionStore.kt`、`feature/settings/ThemePreferencePolicy.kt`、`core/theme/Theme.kt`、`app/src/main/res/values/strings.xml`、`app/src/main/assets/default_settings_profile.json`（⚠ 顶栏线占用）。

### 第 4 批｜搜索页双开关重叠（4 个 key）

- `search_hot_section_enabled` / `search_hot_control_visible`、`search_discover_section_enabled` / `search_discover_control_visible`（同一功能两套开关，渲染端同时 collect）。
- 预计影响文件：`core/store/SettingsManager.kt`、`feature/search/SearchScreen.kt`、`feature/search/SearchLandingUi.kt`、`feature/settings/SettingsAdditionalDirectory.kt`。

### 第 5 批｜只改内存不落盘的界面状态与调试开关（约 6 项）

- WebDAV 备份范围三开关、设置导出「附带设备信息」、关于页头图高度（都是内存状态，重开即失效）。
- `diagnostics_process_memory_overlay`、性能采集开关、推送 `allow_plaintext`（纯调试 / 诊断用途）。
- 预计影响文件：`feature/settings/webdav/WebDavBackupScreen.kt`、`feature/settings/webdav/WebDavBackupViewModel.kt`、`feature/settings/share/SettingsShareScreen.kt`、`feature/settings/share/SettingsShareViewModel.kt`、`feature/settings/ui/MiuixAboutContent.kt`、`feature/settings/screen/SettingsScreen.kt`、`core/performance/PerformanceCapture.kt`、`core/push/PushConfigStore.kt`。

### 第 6 批｜内部状态键（建议只归档、不删）

- `msg_center`、`up_instance_token`、`wrapped_secret`、`recent_event_ids`、`plugin_data_*`、`github_mirror_prefs`、`update_highlights_*`、`last_auto_cache_clear_at`、`aicu_disclaimer_accepted_version`、TV 的 `search_history` / `last_parts` 等。
- 判据⑦：状态型内部键，不是用户可调项。删除收益低、迁移风险高，只在文档里标注即可。

## 执行顺序建议

1. 第 1 批 → 第 2 批 → 第 3 批 → 第 4 批 → 第 5 批，按批提交；每批装机验收一次（release 变体）。
2. 第 1/2/3 批都会碰到 `default_settings_profile.json`、`BottomBar.kt` 与顶栏相关文件 → **等顶栏线 / 底栏线收尾后再开工**，或与那两条线协商文件归属后再切。
3. 第 4、5 批与并行线无文件冲突，可先做，用来验证「删冗余不降体验」。

## 9. 归档说明
- 本文由 5 个子代理（按功能域并行盘点）+ 1 个机器抽取脚本（`SettingsManager` 全量 key）产出；人工确认后的权威数据在各域正文表格里，机器抽取部分在附录 A。
- 本次提交**只包含本文档**，不含任何代码改动；后续删除按批次单独提交，便于回退。

## 10. 复核更正（2026-12-06）

> 本节为**追加内容**，不修改上文任何表格与原始记录。上文按功能域盘点时，把「不落盘 / 会话内状态」直接判成「③ 界面暴露但实际无效果」；执行第 4、5 批前逐项读代码复核，结论如下，**以本节为准**。

### 10.1 第 4 批（搜索页双开关）——整批不删

| key | 实际作用 | 入口 |
|---|---|---|
| `search_hot_control_visible` | 控制搜索落地页「大家都在搜」分区是否渲染（`SearchScreen.kt:775` → `SearchLandingUi.kt:411`） | 设置页开关 |
| `search_hot_section_enabled` | 同一分区的启用态，持久化（`SearchScreen.kt:778`、`:2130` `onToggleHotSearch`） | 搜索页内「开/关」小按钮 |
| `search_discover_control_visible` | 控制「搜索发现」分区是否渲染（`SearchScreen.kt:777` → `SearchLandingUi.kt:412`） | 设置页开关 |
| `search_discover_section_enabled` | 同一分区的启用态，持久化（`SearchScreen.kt:779`、`:1797`） | 搜索页内「开/关」小按钮 |

两者效果重叠但**入口不同**：删设置页开关或删页内按钮，都会少一个用户可见控件。「渲染端同时 collect 两套开关」不等于其中一套无效——两套各自独立生效。

**结论**：4 个 key 全部保留，本批不产出删除提交。

### 10.2 第 5 批（只改内存 + 纯调试）——六项全部剔除

| 项 | 原文判定 | 代码复核 | 处置 |
|---|---|---|---|
| WebDAV 备份范围三开关（设置 / 插件 / 个人数据） | ③ 不落盘＝无效果 | `WebDavBackupViewModel.selectedScopes` 被 `exportLocalBackup`、`restoreLocalBackup` 读取；`AppBackupArchiveEngine.createArchive(scopes)`、`collectSourceEntries` 按范围筛选打包内容。它同时是「不把个人数据传云」的隐私控制 | 保留；改为落盘（`a7ae724ec`） |
| 设置导出「附带设备信息」 | ③ 不落盘＝无效果 | `SettingsShareService.createExportArtifact` 里 `includeDeviceDebug` 真的决定是否写入设备调试信息 | 保留；改为落盘（`a7ae724ec`） |
| 关于页头图高度 | ③ 无用户可调 | 不是设置项：`MiuixAboutContent` 的 `onSizeChanged` 写入 `aboutHeroHeightPx`，只供 `miuixAboutBackground` 计算滚动淡出；删除即视觉变化 | 保持原样 |
| 内存浮层 `diagnostics_process_memory_overlay` | ⑥ 纯诊断 | `ProcessMemoryOverlayHost` 真实渲染悬浮层，键持久化，宿主在 `AppNavigation.kt` | 保留；入口收进开发者选项（`59d3af3a9`） |
| 性能采集 | ⑥ 纯诊断 | `PerformanceCaptureSection` / `PerformanceCapture` 真实采样并落报告，是本项目自己的性能验收手段（见 `docs/wiki/PERFORMANCE_CAPTURE.md`） | 保留；入口收进开发者选项（`59d3af3a9`） |
| 推送 `allow_plaintext` | ⑥ 纯调试 | `PushIngressRouter` → `PushPayload`：未开启时直接返回 `plaintext_rejected`，开启后才接受明文包 | 保留；开关收进开发者选项（`59d3af3a9`） |

### 10.3 处置方式调整

- 「不落盘」是缺陷、不是无效果：WebDAV 备份范围与导出设备信息已改为持久化，默认值不变（范围全选、附带设备信息开启）。
- 四项诊断工具（内存浮层、性能采集、明文推送、折叠屏诊断）不删除，改为关于页连点版本号 7 次开启「开发者选项」后才显示，状态落盘、关闭即隐藏、已采集数据不清理。折叠屏诊断在关于页与动画设置页的两个入口都已门控（`c30d939d4`）。
- 关闭开发者选项时同时把推送 `allow_plaintext` 复位为 `false`，`PushIngressRouter` 也只在该模式开启时采信残留值（`1315b2a39`）：入口隐藏后不会出现「明文包仍被接受、用户又无处关闭」。
- WebDAV 备份范围改按 `AppBackupScope.id` 落盘（兼容旧的枚举名），部分失配记警告、完全失配不再静默回落全选；自动云备份也按落盘范围执行（`9d22dcf2f`、`ccf70bad1`）。
- 设置导出「附带设备信息」在落盘值到达前不渲染开关、导出与分享按钮一并禁用，避免默认 `true` 的首帧误导出（`ed35a39d7`）。
- 设置搜索的 legacy 静态索引同步开发者门控，防止目录条目被剔除后同名 legacy 条目补位（`16570292f`）。
- 该门控**不使用 `BuildConfig.DEBUG`**：装机验收跑的是签名 release 包，DEBUG 门控会让验收时用不到这些工具。

### 10.4 对第 1/2/3 批的要求

- 上文 3.2 与各域表格中「不落盘 / 会话内状态 ⇒ 无效果」的写法对上述条目不成立；执行剩余批次时，命中 ③ 的条目必须逐条确认「写进去是否真的没人读」，不能只看有没有持久化键。
- 第 1/2/3 批仍会触及 `default_settings_profile.json`、`BottomBar.kt`、顶栏文件与 `navigation/AppNavigation.kt`，需等顶栏线 / 底栏线收尾后再开工。

### 10.5 复审修复记录（2026-12-06 第二次复核）

| 问题 | 修法 | 提交 |
|---|---|---|
| 折叠屏诊断在动画设置页有第二个入口未门控（入口行 + 预览卡片诊断按钮） | 两处都按开发者模式判断 | `c30d939d4` |
| 关闭开发者选项后 `allow_plaintext` 残留为 true，明文包仍被接受且无从关闭 | 关闭时复位为 false，推送入口再按开发者模式兜底 | `1315b2a39` |
| 搜索 legacy 静态索引未走开发者门控，目录条目被剔除后同名 legacy 条目会补位 | legacy 条目套用同一套 id 过滤 | `16570292f` |
| 备份范围按枚举名落盘，枚举改名会全部失配并静默回落全选 | 改用 `AppBackupScope.id`，兼容旧名，失配记警告且不回到全选 | `9d22dcf2f` |
| 自动云备份忽略落盘的范围选择，始终全量 | Worker 读取 scopes 后传给 `backupNow` | `ccf70bad1` |
| 导出设备信息开关用默认值 true 作初值，落盘为 false 时首帧可误导出 | 落盘值到达前不渲染分组、禁用导出与分享，开关直接用落盘值 | `ed35a39d7` |
