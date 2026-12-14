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
): Boolean = writeNewMediaEntry(
    openSource = openSource,
    openOutput = { resolver.openOutputStream(uri) },
    publish = {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) true else {
            val values = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
            resolver.update(uri, values, null, null) > 0
        }
    },
    discard = {
        try {
            resolver.delete(uri, null, null)
        } catch (error: Exception) {
            Log.w("MediaStore", "Failed to remove incomplete media entry", error)
        }
    },
)

internal suspend fun writeNewMediaEntry(
    openSource: () -> InputStream?,
    openOutput: () -> java.io.OutputStream?,
    publish: () -> Boolean,
    discard: () -> Unit,
): Boolean {
    var saved = false
    try {
        val output = openOutput() ?: return false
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
        saved = publish()
        return saved
    } finally {
        if (!saved) discard()
    }
}
