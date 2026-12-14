package com.android.bilix.app.core.util

import android.content.ContentResolver
import android.content.ContentValues
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.InputStream

/** 仅用于刚插入的条目。内容写入和发布都成功才保留，否则清理本次插入。 */
internal suspend fun writeToNewMediaStoreUri(
    resolver: ContentResolver,
    uri: Uri,
    openSource: () -> InputStream?,
): Boolean {
    var saved = false
    try {
        val output = resolver.openOutputStream(uri) ?: return false
        val written = output.use { sink ->
            val input = openSource() ?: return false
            input.use { source ->
                val buffer = ByteArray(64 * 1024)
                var bytes = 0L
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val count = source.read(buffer)
                    if (count < 0) break
                    sink.write(buffer, 0, count)
                    bytes += count
                }
                sink.flush()
                bytes
            }
        }
        if (written == 0L) return false
        currentCoroutineContext().ensureActive()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
            if (resolver.update(uri, values, null, null) <= 0) return false
        }
        saved = true
        return true
    } finally {
        if (!saved) {
            try {
                resolver.delete(uri, null, null)
            } catch (error: Exception) {
                Log.w("MediaStore", "Failed to remove incomplete media entry", error)
            }
        }
    }
}
