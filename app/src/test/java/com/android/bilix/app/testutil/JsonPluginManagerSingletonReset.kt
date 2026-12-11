package com.android.bilix.app.testutil

import com.android.bilix.app.core.plugin.json.JsonPluginManager

/**
 * JsonPluginManager 是进程级单例：initialize 只认第一次传入的 context，之后写盘一直用那份 filesDir。
 * Robolectric 每个用例结束会删掉自己的临时目录，于是后跑的测试类写盘仍落在旧目录、读盘读新目录，
 * 表现为 FileNotFoundException 或「找不到刚装的插件」这类跨类漂移。安装插件前把初始化标记清掉，
 * 下一次 initialize 就会重新绑定当前 application。
 */
object JsonPluginManagerSingletonReset {
    fun clearInitialized() {
        JsonPluginManager::class.java
            .getDeclaredField("isInitialized")
            .apply { isAccessible = true }
            .setBoolean(JsonPluginManager, false)
    }
}
