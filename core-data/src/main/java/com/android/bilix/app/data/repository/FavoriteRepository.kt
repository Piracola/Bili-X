package com.android.bilix.app.data.repository

import com.android.bilix.app.core.network.NetworkModule
import com.android.bilix.app.core.store.TokenManager
import com.android.bilix.app.data.model.response.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException

class FavoriteRequestException(
    val apiCode: Int? = null,
    val httpCode: Int? = null,
    message: String,
    cause: Throwable? = null
) : Exception(message, cause)

private fun favoriteApiFailure(
    operation: String,
    code: Int,
    message: String
): FavoriteRequestException {
    val detail = message.ifBlank { "未知错误" }
    return FavoriteRequestException(
        apiCode = code,
        message = "$operation: $code $detail"
    )
}

private fun favoriteHttpFailure(
    operation: String,
    exception: HttpException
): FavoriteRequestException {
    return FavoriteRequestException(
        httpCode = exception.code(),
        message = "$operation: HTTP ${exception.code()}",
        cause = exception
    )
}

/** IO 调度、异常包装与取消传播沿用 dataRequest，这里只补 HttpException 到操作名和状态码的映射。 */
private suspend fun <T> favoriteRequest(operation: String, block: suspend () -> T): Result<T> =
    dataRequest {
        try {
            block()
        } catch (http: HttpException) {
            throw favoriteHttpFailure(operation, http)
        }
    }

data class FavoriteResourceRequestParams(
    val page: Int,
    val pageSize: Int,
    val keyword: String,
    val order: String,
    val type: Int,
    val tid: Int,
    val platform: String,
)

fun resolveFavoriteResourceRequestParams(
    pn: Int,
    ps: Int,
    keyword: String?,
    order: String?,
    type: Int,
    tid: Int,
    platform: String,
): FavoriteResourceRequestParams = FavoriteResourceRequestParams(
    page = pn.coerceAtLeast(1),
    pageSize = ps.coerceIn(1, 20),
    keyword = keyword.orEmpty(),
    order = order?.takeIf(String::isNotBlank) ?: "mtime",
    type = type,
    tid = tid,
    platform = platform.ifBlank { "web" },
)

object FavoriteRepository {
    private val api = NetworkModule.api
    private data class FavFoldersKey(val accountScope: String, val targetMid: Long)
    private val favFoldersRequests = OnDemandRequestCache<FavFoldersKey, Result<List<FavFolder>>>(
        maxEntries = 8,
        maxAgeMs = 0L,
    )

    fun invalidateFavFolders(mid: Long? = null) {
        favFoldersRequests.invalidateWhere { mid == null || it.targetMid == mid }
    }

    data class CollectedFavFoldersPage(
        val folders: List<FavFolder>,
        val totalCount: Int
    )

    suspend fun getFavFolders(mid: Long): Result<List<FavFolder>> {
        return withContext(Dispatchers.IO) {
            try {
                TokenManager.awaitRestore()
                val key = FavFoldersKey(videoMetadataAccountScope(), mid)
                val result = favFoldersRequests.getOrLoad(key) {
                    favoriteRequest("获取收藏夹失败") {
                        val response = api.getFavFolders(mid)
                        if (response.code != 0) {
                            throw favoriteApiFailure(
                                operation = "获取收藏夹失败",
                                code = response.code,
                                message = response.message
                            )
                        }
                        check(key.accountScope == videoMetadataAccountScope()) { "Account changed" }
                        response.data?.list
                            ?.map { it.copy(source = FavFolderSource.OWNED) }
                            ?: emptyList()
                    }
                }
                if (key.accountScope == videoMetadataAccountScope()) result
                else Result.failure(IllegalStateException("Account changed"))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    suspend fun getFolderInfo(mediaId: Long): Result<FavoriteInfo> = dataRequest {
        val response = api.getFavFolderInfo(mediaId)
        val info = response.data
        if (response.code == 0 && info != null && info.id == mediaId) {
            info
        } else {
            throw favoriteApiFailure("获取收藏夹信息失败", response.code, response.message)
        }
    }

    suspend fun editFolder(
        mediaId: Long,
        title: String,
        intro: String,
        isPrivate: Boolean,
        cover: String,
    ): Result<Unit> = dataRequest {
        val csrf = com.android.bilix.app.core.store.TokenManager.csrfCache.orEmpty()
        if (csrf.isBlank()) throw Exception("请先登录")
        val response = api.editFavFolder(
            mediaId = mediaId,
            title = title,
            intro = intro,
            privacy = if (isPrivate) 1 else 0,
            cover = cover,
            csrf = csrf,
        )
        if (response.code != 0) throw Exception(response.message.ifBlank { "编辑收藏夹失败" })
        invalidateFavFolders()
    }

    suspend fun deleteFolder(mediaId: Long): Result<Unit> = dataRequest {
        val csrf = com.android.bilix.app.core.store.TokenManager.csrfCache.orEmpty()
        if (csrf.isBlank()) throw Exception("请先登录")
        val response = api.deleteFavFolders(mediaIds = mediaId.toString(), csrf = csrf)
        if (response.code != 0) throw Exception(response.message.ifBlank { "删除收藏夹失败" })
        invalidateFavFolders()
    }

    suspend fun setFolderSubscription(
        mediaId: Long,
        subscribe: Boolean,
    ): Result<Boolean> {
        val operation = if (subscribe) "订阅收藏夹失败" else "取消订阅收藏夹失败"
        return favoriteRequest(operation) {
            if (mediaId <= 0L) throw Exception("收藏夹 ID 无效")
            val csrf = TokenManager.csrfCache.orEmpty()
            if (TokenManager.sessDataCache.isNullOrBlank() || csrf.isBlank()) {
                throw Exception("请先登录")
            }
            val response = if (subscribe) {
                api.favoriteFolder(mediaId = mediaId, csrf = csrf)
            } else {
                api.unfavoriteFolder(mediaId = mediaId, csrf = csrf)
            }
            if (response.code != 0) {
                throw favoriteApiFailure(operation, response.code, response.message)
            }
            subscribe
        }
    }

    suspend fun getCollectedFavFolders(
        mid: Long,
        pn: Int = 1,
        ps: Int = 20,
        platform: String = "web"
    ): Result<CollectedFavFoldersPage> = favoriteRequest("获取收藏合集失败") {
        val response = api.getCollectedFavFolders(mid = mid, pn = pn, ps = ps, platform = platform)
        if (response.code != 0) {
            throw favoriteApiFailure(
                operation = "获取收藏合集失败",
                code = response.code,
                message = response.message
            )
        }
        val data = response.data
            ?: throw FavoriteRequestException(message = "获取收藏合集失败: 响应缺少数据")
        CollectedFavFoldersPage(
            folders = data.list
                ?.map { it.copy(source = FavFolderSource.SUBSCRIBED) }
                ?: emptyList(),
            totalCount = data.count
        )
    }

    suspend fun getFavoriteList(
        mediaId: Long,
        pn: Int,
        ps: Int = 20,
        keyword: String? = null,
        order: String? = null,
        type: Int = 0,
        tid: Int = 0,
        platform: String = "web"
    ): Result<FavoriteResourceData> = favoriteRequest("获取收藏夹内容失败") {
        val request = resolveFavoriteResourceRequestParams(
            pn = pn,
            ps = ps,
            keyword = keyword,
            order = order,
            type = type,
            tid = tid,
            platform = platform,
        )
        val response = api.getFavoriteList(
            mediaId = mediaId,
            pn = request.page,
            ps = request.pageSize,
            keyword = request.keyword,
            order = request.order,
            type = request.type,
            tid = request.tid,
            platform = request.platform,
        )
        val data = response.data
        if (response.code == 0 && data != null) {
            data
        } else {
            throw favoriteApiFailure(
                operation = "获取收藏夹内容失败",
                code = response.code,
                message = response.message
            )
        }
    }

    suspend fun getFavoriteSeasonList(
        seasonId: Long,
        pn: Int
    ): Result<FavoriteResourceData> = dataRequest {
        val response = api.getFavoriteSeasonList(
            seasonId = seasonId,
            pn = pn
        )
        val data = response.data
        if (response.code == 0 && data != null) {
            data
        } else {
            throw ContentRequestException(response.code, response.message)
        }
    }

    suspend fun cleanInvalidResources(mediaId: Long): Result<Boolean> = dataRequest {
        val csrf = com.android.bilix.app.core.store.TokenManager.csrfCache.orEmpty()
        if (csrf.isBlank()) throw Exception("请先登录")
        val response = api.cleanInvalidFavResource(mediaId = mediaId, csrf = csrf)
        if (response.code != 0) {
            throw Exception(response.message.ifEmpty { "清理失效内容失败: ${response.code}" })
        }
        true
    }

    suspend fun removeResource(mediaId: Long, resourceId: Long): Result<Boolean> = dataRequest {
        val csrf = com.android.bilix.app.core.store.TokenManager.csrfCache ?: ""
        // type=2 代表视频
        val resourceStr = "$resourceId:2"
        val response = api.batchDelFavResource(mediaId, resourceStr, csrf)
        if (response.code != 0) throw ContentRequestException(response.code, response.message)
        true
    }

    suspend fun sortResources(
        mediaId: Long,
        ownerMid: Long,
        sort: String,
        identity: com.android.bilix.app.core.store.AccountSessionIdentity,
    ): Result<Unit> = dataRequest {
        require(mediaId > 0L && ownerMid > 0L && identity.mid == ownerMid) { "只能排序自己的收藏夹" }
        check(TokenManager.accountIdentity.value == identity) { "账号已切换，请重新打开排序" }
        val session = com.android.bilix.app.core.network.AccountCookieSession.main()
        check(TokenManager.accountIdentity.value == identity && session.seed["DedeUserID"] == ownerMid.toString()) { "账号已切换，请重新打开排序" }
        val csrf = session.seed["bili_jct"].orEmpty()
        check(csrf.isNotBlank()) { "请先登录" }
        require(sort.isNotBlank() && sort.length <= 60000) { "排序操作过多，请分批保存" }
        val response = api.sortFavResources(mediaId, sort, csrf, session)
        check(TokenManager.accountIdentity.value == identity) { "账号已切换，排序结果未应用到当前页面" }
        if (response.code != 0) {
            throw favoriteApiFailure("保存收藏顺序失败", response.code, response.message)
        }
    }

    suspend fun removeResources(mediaId: Long, resourceIds: Set<Long>): Result<Unit> {
        if (resourceIds.isEmpty()) return Result.success(Unit)
        return dataRequest {
            val csrf = com.android.bilix.app.core.store.TokenManager.csrfCache.orEmpty()
            if (csrf.isBlank()) throw Exception("请先登录")
            val response = api.batchDelFavResource(
                mediaId = mediaId,
                resources = resourceIds.joinToString(",") { "$it:2" },
                csrf = csrf,
            )
            if (response.code != 0) throw Exception(response.message.ifBlank { "批量删除失败" })
        }
    }

    suspend fun copyOrMoveResources(
        sourceMediaId: Long,
        targetMediaId: Long,
        mid: Long,
        resourceIds: Set<Long>,
        copy: Boolean,
    ): Result<Unit> {
        if (resourceIds.isEmpty()) return Result.success(Unit)
        return dataRequest {
            val csrf = com.android.bilix.app.core.store.TokenManager.csrfCache.orEmpty()
            if (csrf.isBlank()) throw Exception("请先登录")
            val resources = resourceIds.joinToString(",") { "$it:2" }
            val response = if (copy) {
                api.copyFavResources(sourceMediaId, targetMediaId, mid, resources, csrf = csrf)
            } else {
                api.moveFavResources(sourceMediaId, targetMediaId, mid, resources, csrf = csrf)
            }
            if (response.code != 0) {
                throw Exception(response.message.ifBlank { if (copy) "复制失败" else "移动失败" })
            }
        }
    }

    suspend fun shareFolderToDynamic(
        mediaId: Long,
        content: String,
    ): Result<Unit> = dataRequest {
        val csrf = com.android.bilix.app.core.store.TokenManager.csrfCache.orEmpty()
        if (csrf.isBlank()) throw Exception("请先登录")
        val response = NetworkModule.dynamicApi.repostDynamic(
            csrf = csrf,
            body = com.android.bilix.app.core.network.buildFavoriteFolderDynamicRequest(
                mediaId = mediaId,
                content = content,
            ),
        )
        if (response.code != 0) throw Exception(response.message.ifBlank { "分享至动态失败" })
    }
}
