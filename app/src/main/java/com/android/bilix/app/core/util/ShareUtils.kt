// 文件路径: core/util/ShareUtils.kt
package com.android.bilix.app.core.util

import android.content.Context
import android.content.Intent

/**
 * 🔗 分享工具类
 * 
 * 提供视频分享功能，自动去除B站跟踪参数
 */
object ShareUtils {
    
    //  B站常见的跟踪参数列表
    private val TRACKING_PARAMS = setOf(
        "spm_id_from",      // 来源追踪
        "from_spmid",       // 来源追踪
        "from_source",      // 来源追踪
        "share_source",     // 分享来源
        "share_medium",     // 分享媒介
        "share_plat",       // 分享平台
        "share_session_id", // 分享会话ID
        "share_tag",        // 分享标签
        "share_from",       // 分享来源
        "share_times",      // 分享次数
        "timestamp",        // 时间戳
        "unique_k",         // 唯一标识
        "vd_source",        // 视频来源
        "from",             // 来源
        "seid",             // 会话ID
        "bbid",             // 设备ID
        "ts",               // 时间戳
        "is_story_h5",      // 故事模式标记
        "mid",              // 用户ID
        "plat_id",          // 平台ID
        "buvid",            // 设备标识
        "up_id",            // UP主ID
        "session_id"        // 会话ID
    )
    
    /**
     * 清理URL中的跟踪参数
     * 
     * @param url 原始URL
     * @return 清理后的URL
     */
    fun cleanUrl(url: String): String {
        return try {
            val uri = android.net.Uri.parse(url)
            val builder = uri.buildUpon().clearQuery()
            
            // 只保留非跟踪参数
            uri.queryParameterNames.forEach { param ->
                if (param.lowercase() !in TRACKING_PARAMS) {
                    uri.getQueryParameter(param)?.let { value ->
                        builder.appendQueryParameter(param, value)
                    }
                }
            }
            
            builder.build().toString()
        } catch (e: Exception) {
            url // 解析失败时返回原URL
        }
    }
    
    /**
     * 分享合集/列表页
     *
     * @param mid UP主 uid（合集页挂在空间频道下）
     * @param seasonId 合集 id (ugc_season.id)
     */
    fun shareCollection(context: Context, title: String, mid: Long, seasonId: Long) {
        val url = "https://space.bilibili.com/$mid/channel/collectiondetail?sid=$seasonId"
        val shareText = "$title\n$url"

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, shareText)
        }

        try {
            context.startActivity(Intent.createChooser(intent, "分享合集"))
        } catch (e: Exception) {
            Logger.e("ShareUtils", "分享合集失败: ${e.message}")
        }
    }

    fun shareText(
        context: Context,
        subject: String,
        text: String,
        chooserTitle: String = "分享"
    ) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }

        try {
            context.startActivity(Intent.createChooser(intent, chooserTitle))
        } catch (e: Exception) {
            Logger.e("ShareUtils", "分享文本失败: ${e.message}")
        }
    }
    
}
