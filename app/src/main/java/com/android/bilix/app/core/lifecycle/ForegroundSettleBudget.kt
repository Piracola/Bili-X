package com.android.bilix.app.core.lifecycle

import com.android.bilix.app.core.coroutines.AppScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** 回前台后让给首次交互的安定窗口长度。 */
internal const val FOREGROUND_SETTLE_WINDOW_MILLIS = 1_200L

/**
 * 只有「真的从后台回来」才需要安定窗口。
 *
 * 短暂失焦（系统弹窗、权限对话框、下拉通知栏、画中画切换）不会打断既有工作，
 * 冷启动另有自己的启动编排，都不该被推迟。
 */
internal const val FOREGROUND_SETTLE_MIN_BACKGROUND_MILLIS = 1_500L

/**
 * 冷启动首屏安定窗口长度。
 *
 * 冷启动时首帧组合、首屏入场动画、封面首次解码挤在同一段主线程时间里。这期间任何
 * 「提前铺下一屏」的猜测性工作（离屏封面预取）都只会把帧预算从入场动画手里
 * 抢走，用户看到的却是同一块画面。所以冷启动后先开一段窗口，只做看得见的事。
 *
 * 取值依据（release 0.11.9(643) 真机冷启动 atrace，Xiaomi 2109119BC / Android 14，
 * 计时原点是进程内首个 trace 事件）：首帧 traversal 结束于 0.56s，内容帧 0.72–1.17s 落位，
 * 入场动画最后一帧出现在 1.6s 附近，1.8s 之后不再产生新帧。窗口取 1.8s，能盖住整段动画。
 * 计时从 Application 初始化末尾开始，比首帧略早；慢机上整段一起后移，只会多压一点预取，
 * 不会漏盖动画。
 */
internal const val COLD_START_SETTLE_WINDOW_MILLIS = 1_800L

internal fun shouldArmForegroundSettleBudget(
    backgroundElapsedMs: Long,
    minBackgroundElapsedMs: Long = FOREGROUND_SETTLE_MIN_BACKGROUND_MILLIS,
): Boolean = backgroundElapsedMs >= minBackgroundElapsedMs

/**
 * 前台安定预算。
 *
 * 从后台切回时，主题配色重算、壁纸调色板重建、全站生命周期订阅重建、封面重新解码会挤在
 * 同一两秒内。如果用户正好这时去点底栏，这些工作就和切页动画抢主线程——这正是「切回后台
 * 一段时间内切页掉帧」的第二个成因。
 *
 * 因此回前台后先开一段安定窗口：非关键的后台工作（封面预取、调色板重建）等窗口结束再开始，
 * 把这两秒让给用户的首次交互。挂载底栏页面骨架的预热不在暂缓之列——它本身就是为了让
 * 首次切页不必冷组合。
 *
 * 冷启动另有一条独立窗口 [isColdStartSettling]：它只拦「猜下一屏」的离屏封面预取，
 * 不拦详情页方向预取、壁纸调色板这类会影响下一屏观感的工作，避免把一个通用开关
 * 的语义搅在一起。
 */
object ForegroundSettleBudget {
    private val _isSettling = MutableStateFlow(false)

    /** true 表示刚回到前台，非关键后台工作应当暂缓。 */
    val isSettling: StateFlow<Boolean> = _isSettling.asStateFlow()

    private val _isColdStartSettling = MutableStateFlow(false)

    /** true 表示冷启动首屏还在出现：只暂缓离屏预取，其它前台工作不受影响。 */
    val isColdStartSettling: StateFlow<Boolean> = _isColdStartSettling.asStateFlow()

    private var backgroundEnteredAtMs = 0L
    private var settleJob: Job? = null
    private var coldStartJob: Job? = null

    fun onEnterBackground(nowMs: Long) {
        backgroundEnteredAtMs = nowMs
    }

    fun onEnterForeground(nowMs: Long) {
        val backgroundElapsedMs =
            if (backgroundEnteredAtMs <= 0L) 0L else nowMs - backgroundEnteredAtMs
        backgroundEnteredAtMs = 0L
        settleJob?.cancel()
        settleJob = null
        if (!shouldArmForegroundSettleBudget(backgroundElapsedMs)) {
            _isSettling.value = false
            return
        }
        _isSettling.value = true
        settleJob = AppScope.mainScope.launch {
            delay(FOREGROUND_SETTLE_WINDOW_MILLIS)
            _isSettling.value = false
        }
    }

    /**
     * 冷启动：开一段首屏安定窗口。
     *
     * 与 [onEnterForeground] 不同，它不看后台停留时长——冷启动一定要开，所以调用点放在
     * Application 的启动编排之后。正常启动和「恢复失败后重试正常启动」都会走到这里，两者都算全新启动。
     */
    fun armColdStart() {
        coldStartJob?.cancel()
        _isColdStartSettling.value = true
        coldStartJob = AppScope.mainScope.launch {
            delay(COLD_START_SETTLE_WINDOW_MILLIS)
            _isColdStartSettling.value = false
        }
    }

    /**
     * 清空两条窗口的状态。生产代码无调用点：冷启动走 [armColdStart]，回前台走 [onEnterForeground]。
     */
    fun reset() {
        backgroundEnteredAtMs = 0L
        settleJob?.cancel()
        settleJob = null
        _isSettling.value = false
        coldStartJob?.cancel()
        coldStartJob = null
        _isColdStartSettling.value = false
    }
}
