package com.android.bilix.app.feature.comment

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import com.android.bilix.app.data.model.response.ReplyPicture
import com.android.bilix.app.data.repository.CommentRepository

internal suspend fun ContentResolver.uploadCommentPicture(
    uri: Uri,
    index: Int,
    mimeType: String? = null,
    requireNameQuery: Boolean = false,
): ReplyPicture {
    fun displayName(): String? =
        query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            val column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (column >= 0 && cursor.moveToFirst()) cursor.getString(column) else null
        }

    // 动态保留读取异常，视频评论允许文件名查询失败后使用默认名称。
    val name = if (requireNameQuery) displayName() else runCatching { displayName() }.getOrNull()
    return CommentRepository.uploadCommentImage(
        fileName = name ?: "comment_${System.currentTimeMillis()}_${index + 1}.jpg",
        mimeType = mimeType ?: getType(uri) ?: "image/jpeg",
        resolver = this,
        uri = uri,
    ).getOrThrow()
}
