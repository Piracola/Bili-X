package com.android.bilix.app.feature.share

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.android.bilix.app.core.util.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private const val SHARED_IMAGES_DIR_NAME = "shared_images"
private const val SHARE_FILE_KEEP_COUNT = 4

internal data class CardImageSpec(
    val logTag: String,
    val galleryFileNamePrefix: String,
    val galleryFileTimeFormat: DateTimeFormatter,
    val galleryRelativePath: String,
    val galleryFailureMessage: String,
    val shareFilePrefix: String,
    val shareFailureMessage: String,
)

internal suspend fun saveCardImageToGallery(
    context: Context,
    bitmap: Bitmap,
    spec: CardImageSpec,
    timestampMs: Long = System.currentTimeMillis(),
): Uri? = withContext(Dispatchers.IO) {
    val timePart = spec.galleryFileTimeFormat.format(
        Instant.ofEpochMilli(timestampMs).atZone(ZoneId.systemDefault())
    )
    val fileName = "${spec.galleryFileNamePrefix}$timePart.png"
    val resolver = context.contentResolver
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.Images.Media.IS_PENDING, 1)
            put(MediaStore.Images.Media.RELATIVE_PATH, spec.galleryRelativePath)
        }
    }
    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext null
    try {
        val wrote = resolver.openOutputStream(uri)?.use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        } ?: false
        if (!wrote) {
            resolver.delete(uri, null, null)
            return@withContext null
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
        uri
    } catch (cancelled: CancellationException) {
        runCatching { resolver.delete(uri, null, null) }
        throw cancelled
    } catch (error: Exception) {
        Logger.e(spec.logTag, spec.galleryFailureMessage, error)
        runCatching { resolver.delete(uri, null, null) }
        null
    }
}

internal suspend fun writeCardShareFile(
    context: Context,
    bitmap: Bitmap,
    spec: CardImageSpec,
): Uri? = withContext(Dispatchers.IO) {
    var created: File? = null
    try {
        val dir = File(context.cacheDir, SHARED_IMAGES_DIR_NAME).apply { mkdirs() }
        dir.listFiles { f -> f.name.startsWith(spec.shareFilePrefix) }
            ?.sortedByDescending { it.lastModified() }
            ?.drop(SHARE_FILE_KEEP_COUNT)
            ?.forEach { it.delete() }
        val file = File.createTempFile(spec.shareFilePrefix, ".png", dir)
        created = file
        FileOutputStream(file).use { out ->
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) { "PNG compression failed" }
        }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    } catch (cancelled: CancellationException) {
        created?.let { file -> runCatching { file.delete() } }
        throw cancelled
    } catch (error: Exception) {
        created?.let { file -> runCatching { file.delete() } }
        Logger.e(spec.logTag, spec.shareFailureMessage, error)
        null
    }
}
