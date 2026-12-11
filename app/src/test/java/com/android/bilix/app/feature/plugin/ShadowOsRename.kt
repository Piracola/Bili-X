package com.android.bilix.app.feature.plugin

import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import java.io.File

/**
 * 补上 Robolectric 缺的 `android.system.Os.rename`：框架 `ShadowOs` 只实现 `sysconf`/`lseek`，
 * android-all 里这条 native 绑定是空桩，落盘会静默失败。
 * 先删目标再改名：同一测试里第二次导入要覆盖已存在的正式库，而 Windows 上 `File.renameTo` 不覆盖已存在目标。
 * 注意 `@Config(shadows = ...)` 是顶替而非叠加，本测试类里的 `Os.sysconf`/`Os.lseek` 不再走框架实现。
 */
@Implements(Os::class)
class ShadowOsRename {
    companion object {
        @Implementation
        @JvmStatic
        fun rename(oldPath: String, newPath: String) {
            val target = File(newPath)
            if (target.exists() && !target.delete()) {
                throw ErrnoException("rename", OsConstants.EIO)
            }
            if (!File(oldPath).renameTo(target)) {
                throw ErrnoException("rename", OsConstants.EIO)
            }
        }
    }
}
