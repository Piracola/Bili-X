package com.android.bilix.app.testutil

import com.android.bilix.app.feature.video.player.MiniPlayerManager
import com.android.bilix.app.feature.video.player.MiniPlayerManagerScope
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import org.junit.jupiter.api.extension.AfterEachCallback
import org.junit.jupiter.api.extension.BeforeAllCallback
import org.junit.jupiter.api.extension.ExtensionContext

/**
 * 单测 JVM 的全局收尾。
 *
 * MiniPlayerManager 的 init 会在自己的 scope 上订阅设置流与音频路由，读的是真实 DataStore，
 * 恢复线程是后台线程。若这个 scope 指向 Dispatchers.Main，测试 resetMain 之后那次恢复就会抛
 * 「Main 未设置」，异常被记到后面某个测试类头上，让无辜的用例失败。
 *
 * 这里做两件事：
 * 1. 每个测试类开始前把该 scope 换成不执行任务的调度器，订阅体不运行，迟到的恢复也不碰主线程；
 * 2. 每个用例结束后取消并清空遗留的进程级单例，避免订阅跨测试类存活。
 */
class MiniPlayerManagerTestExtension : BeforeAllCallback, AfterEachCallback {
    override fun beforeAll(context: ExtensionContext) {
        if (MiniPlayerManagerScope.dispatcher !== ParkedDispatcher) {
            MiniPlayerManagerScope.dispatcher = ParkedDispatcher
        }
    }

    override fun afterEach(context: ExtensionContext) {
        // 收尾不能反过来让用例失败；反射取不到字段时静默放弃。
        runCatching { releaseLeakedSingleton() }
    }

    private fun releaseLeakedSingleton() {
        val manager = MiniPlayerManager.getInstanceOrNull() ?: return
        val scopeField = MiniPlayerManager::class.java.getDeclaredField("scope").apply { isAccessible = true }
        (scopeField.get(manager) as CoroutineScope).cancel()
        MiniPlayerManager::class.java.getDeclaredField("INSTANCE").apply { isAccessible = true }.set(null, null)
    }
}

/** 接收但丢弃任务的调度器：测试期让订阅协程停在原地，既不读存储也不回主线程。 */
internal object ParkedDispatcher : CoroutineDispatcher() {
    override fun dispatch(context: CoroutineContext, block: Runnable) = Unit
}
