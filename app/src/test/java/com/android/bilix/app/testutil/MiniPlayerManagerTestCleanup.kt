package com.android.bilix.app.testutil

import com.android.bilix.app.core.lifecycle.BackgroundManager
import com.android.bilix.app.feature.video.player.MiniPlayerManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel

/**
 * VideoPlaybackViewModel 的属性初始化会建起进程级 [MiniPlayerManager]，
 * 它的 init 在 Dispatchers.Main 上订阅真实 DataStore；测试收尾不取消，
 * resetMain 之后收集器仍会往主线程派发，异常被记到后面某个测试类头上。
 * release() 顺带刷新桌面小部件与通知栏，单测里没有这些系统服务；
 * 这里只取消主线程 scope 并清空单例，达到同样效果且不碰系统服务。
 */
internal fun releaseMiniPlayerManagerForTest() {
    val manager = MiniPlayerManager.getInstanceOrNull() ?: return
    BackgroundManager.removeListener(manager)
    MiniPlayerManager::class.java
        .getDeclaredField("scope")
        .apply { isAccessible = true }
        .get(manager)
        .let { (it as CoroutineScope).cancel() }
    MiniPlayerManager::class.java
        .getDeclaredField("INSTANCE")
        .apply { isAccessible = true }
        .set(null, null)
}
