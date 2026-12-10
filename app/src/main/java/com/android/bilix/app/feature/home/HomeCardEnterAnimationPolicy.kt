package com.android.bilix.app.feature.home

/**
 * 「首页卡片淡入」设置项已下线：卡片进场动画固定开启。
 *
 * 原开关出厂默认关闭；按用户口径删除设置项后行为固定为开。
 * 系统「减弱动效」仍能单独关掉卡片动效。
 */
internal const val HOME_CARD_ANIMATION_ENABLED: Boolean = true

/**
 * 首页卡片进场动画在「挂载瞬间」的门控。
 *
 * 流畅度优先：
 * - 基础门控关闭 → 不播
 * - 从详情返回 / 切分类 → 不播，避免和 shared 过渡叠双重动效
 * - 列表正在滚动时挂载（Lazy 复用进屏）→ 不播，避免快滑时多卡并发 spring
 *
 * 注意：判定只在卡片首次 composition 读取一次（见 call site 的 remember(bvid)），
 * 因此「滚动中进屏」永久跳过该次挂载的进场，滚动停止也不会补播——这是刻意取舍。
 */
internal fun resolveHomeCardEnterAnimationEnabledAtMount(
    baseAnimationEnabled: Boolean,
    isReturningFromDetail: Boolean,
    isSwitchingCategory: Boolean,
    isScrollInProgress: Boolean = false
): Boolean {
    if (!baseAnimationEnabled) return false
    if (isReturningFromDetail) return false
    if (isSwitchingCategory) return false
    if (isScrollInProgress) return false
    return true
}
