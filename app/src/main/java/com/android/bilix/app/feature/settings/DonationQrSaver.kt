package com.android.bilix.app.feature.settings

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.DrawableRes
import com.android.bilix.app.core.util.Logger
import com.android.bilix.app.core.util.writeToNewMediaStoreUri
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 赞赏码直接写入相册，保留原始 JPEG 字节；不受普通图片的自定义目录影响。 */
internal suspend fun saveDonationQrToGallery(context: Context, @DrawableRes qrResource: Int): Boolean = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver
    try {
        val name = "BiliPai_Support_${System.currentTimeMillis()}.jpg"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.DATE_TAKEN, System.currentTimeMillis())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/BiliX")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            } else {
                @Suppress("DEPRECATION")
                val directory = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "BiliX")
                check(directory.isDirectory || directory.mkdirs())
                @Suppress("DEPRECATION")
                put(MediaStore.Images.Media.DATA, File(directory, name).absolutePath)
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return@withContext false
        writeToNewMediaStoreUri(resolver, uri) { context.resources.openRawResource(qrResource) }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Logger.e("DonationQr", "Unable to save appreciation code", error)
        false
    }
}
