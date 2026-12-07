// 文件路径: data/repository/StoryRepository.kt
package com.android.bilix.app.data.repository

import com.android.bilix.app.core.network.NetworkModule
import com.android.bilix.app.data.model.response.StoryItem
import com.android.bilix.app.core.util.Logger
import kotlinx.coroutines.CancellationException

/**
 * 故事模式 (竖屏短视频) 数据仓库
 */
object StoryRepository {
    
    private const val TAG = "StoryRepository"
    
    /**
     * 获取故事流视频列表
     * @param aid 可选，从指定视频开始加载
     * @param pageSize 每页数量
     * @param displayId Story 列表页码，从 1 开始
     */
    suspend fun getStoryFeed(
        aid: Long = 0,
        bvid: String = "",
        pageSize: Int = 20,
        displayId: Int = 1
    ): Result<List<StoryItem>> {
        return try {
            val response = NetworkModule.storyApi.getStoryFeed(
                displayId = displayId,
                ps = pageSize,
                aid = aid,
                bvid = bvid
            )
            
            if (response.code == 0 && response.data != null) {
                val checkedResponseData = requireNotNull(response.data)
                val items = checkedResponseData.items ?: emptyList()
                Logger.d(TAG, " 获取故事流成功: ${items.size} 条视频")
                Result.success(items)
            } else {
                Logger.e(TAG, " 获取故事流失败: code=${response.code}, msg=${response.message}")
                Result.failure(Exception("获取失败: ${response.message}"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.e(TAG, " 获取故事流异常", e)
            Result.failure(e)
        }
    }
}
