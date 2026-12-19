package com.android.bilix.app.feature.bangumi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.bilix.app.data.model.response.BangumiDetail
import com.android.bilix.app.data.model.response.UserStatus
import com.android.bilix.app.data.repository.BangumiRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 番剧详情页 UI 状态
 */
sealed class BangumiDetailState {
    object Loading : BangumiDetailState()
    @androidx.compose.runtime.Immutable
    data class Success(val detail: BangumiDetail) : BangumiDetailState()
    data class Error(val message: String) : BangumiDetailState()
}

@androidx.compose.runtime.Immutable
data class BangumiUiState(
    val detailState: BangumiDetailState = BangumiDetailState.Loading,
)

class BangumiViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(BangumiUiState())
    val uiState: StateFlow<BangumiUiState> = _uiState.asStateFlow()

    private val followStatusCache = mutableMapOf<Long, Boolean>()
    private val followStatusValueCache = mutableMapOf<Long, Int>()
    private val followedSeasonIds = mutableSetOf<Long>()
    private var followVerificationJob: Job? = null
    private var detailRequestGeneration = 0L
    private var followCacheSession: BangumiFollowSession = currentBangumiFollowSession()

    private fun ensureFollowCacheSession(): BangumiFollowSession {
        val session = currentBangumiFollowSession()
        if (session != followCacheSession) {
            followCacheSession = session
            followStatusCache.clear()
            followStatusValueCache.clear()
            followedSeasonIds.clear()
            followVerificationJob?.cancel()
            ++detailRequestGeneration
            _uiState.update { it.copy(detailState = BangumiDetailState.Loading) }
        }
        return session
    }

    private fun verifyDetailFollowStatus(detail: BangumiDetail, generation: Long) {
        val session = ensureFollowCacheSession()
        val seasonId = detail.seasonId
        if (followStatusCache.containsKey(seasonId) ||
            followStatusValueCache.containsKey(seasonId) ||
            followedSeasonIds.contains(seasonId) || isBangumiFollowed(detail.userStatus)) return
        if (session.session.isNullOrEmpty()) return
        followVerificationJob = viewModelScope.launch {
            val foundIds = mutableSetOf<Long>()
            val type = defaultMyFollowTypeForSeasonType(detail.seasonType)
            val result = preloadFollowedSeasonsForType(
                type = type,
                followedSeasonIds = foundIds,
                targetSeasonId = seasonId
            )
            kotlinx.coroutines.currentCoroutineContext().ensureActive()
            if (generation != detailRequestGeneration || session != currentBangumiFollowSession()) return@launch
            followedSeasonIds.addAll(foundIds)
            if (seasonId !in foundIds) return@launch
            val current = (_uiState.value.detailState as? BangumiDetailState.Success)?.detail
                ?.takeIf { it.seasonId == seasonId } ?: return@launch
            val verifiedDetail = if (!followStatusCache.containsKey(seasonId) &&
                !followStatusValueCache.containsKey(seasonId) && result.targetFollowStatus != null) {
                current.copy(userStatus = (current.userStatus ?: UserStatus()).copy(
                    follow = 1, followStatus = result.targetFollowStatus
                ))
            } else current
            _uiState.update { it.copy(detailState = BangumiDetailState.Success(correctFollowStatus(verifiedDetail))) }
        }
    }

    private fun correctFollowStatus(detail: BangumiDetail): BangumiDetail {
        ensureFollowCacheSession()
        val merged = resolveBangumiMergedFollowStatus(
            detail.seasonId, detail.userStatus, followStatusCache,
            followStatusValueCache, followedSeasonIds
        )
        return detail.copy(userStatus = (detail.userStatus ?: UserStatus()).copy(
            follow = if (merged.isFollowing) 1 else 0,
            followStatus = merged.followStatus
        ))
    }

    fun loadSeasonDetail(seasonId: Long, epId: Long = 0, mediaId: Long = 0) {
        val session = ensureFollowCacheSession()
        val generation = ++detailRequestGeneration
        followVerificationJob?.cancel()
        viewModelScope.launch {
            _uiState.update { it.copy(detailState = BangumiDetailState.Loading) }

            val detailResult = if (mediaId > 0L && seasonId <= 0L && epId <= 0L) {
                BangumiRepository.getSeasonDetailByMediaId(mediaId)
            } else {
                BangumiRepository.getSeasonDetail(seasonId, epId)
            }
            if (generation != detailRequestGeneration || session != ensureFollowCacheSession()) return@launch
            detailResult.fold(
                onSuccess = { detail ->
                    //  获取真实的 seasonId (如果传入的是 0 或错误的 ID，这里会纠正)
                    val realSeasonId = detail.seasonId
                    val mergedFollowStatus = resolveBangumiMergedFollowStatus(
                        seasonId = realSeasonId,
                        apiUserStatus = detail.userStatus,
                        cachedFollow = followStatusCache,
                        cachedStatus = followStatusValueCache,
                        followedSeasonIds = followedSeasonIds
                    )

                    val correctedDetail = detail.copy(
                        userStatus = detail.userStatus?.copy(
                            follow = if (mergedFollowStatus.isFollowing) 1 else 0,
                            followStatus = mergedFollowStatus.followStatus
                        ) ?: com.android.bilix.app.data.model.response.UserStatus(
                            follow = if (mergedFollowStatus.isFollowing) 1 else 0,
                            followStatus = mergedFollowStatus.followStatus
                        )
                    )
                    _uiState.update { it.copy(detailState = BangumiDetailState.Success(correctedDetail)) }
                    verifyDetailFollowStatus(detail, generation)
                },
                onFailure = { error ->
                    if (generation != detailRequestGeneration || session != ensureFollowCacheSession()) return@fold
                    _uiState.update { it.copy(detailState = BangumiDetailState.Error(error.message ?: "加载失败")) }
                }
            )
        }
    }

    fun updateFollowStatus(seasonId: Long, status: Int) {
        val session = ensureFollowCacheSession()
        val generation = ++detailRequestGeneration
        viewModelScope.launch {
            val currentDetail = (_uiState.value.detailState as? BangumiDetailState.Success)?.detail
                ?.takeIf { it.seasonId == seasonId }
            val wasFollowing = isBangumiFollowed(currentDetail?.userStatus) ||
                followStatusCache[seasonId] == true ||
                (followStatusValueCache[seasonId] ?: 0) > 0

            val result = when {
                status == BANGUMI_FOLLOW_STATUS_UNFOLLOW -> {
                    BangumiRepository.unfollowBangumi(seasonId)
                }
                wasFollowing -> {
                    BangumiRepository.updateBangumiFollowStatus(seasonId, status)
                }
                status == BANGUMI_FOLLOW_STATUS_WATCHING -> {
                    BangumiRepository.followBangumi(seasonId)
                }
                else -> {
                    val followResult = BangumiRepository.followBangumi(seasonId)
                    if (followResult.isSuccess && session == ensureFollowCacheSession()) {
                        BangumiRepository.updateBangumiFollowStatus(seasonId, status)
                    } else {
                        Result.failure(followResult.exceptionOrNull() ?: Exception("追番失败"))
                    }
                }
            }

            result.fold(
                onSuccess = {
                    if (generation != detailRequestGeneration || session != ensureFollowCacheSession()) return@fold
                    val isNowFollowing = status != BANGUMI_FOLLOW_STATUS_UNFOLLOW
                    followStatusCache[seasonId] = isNowFollowing
                    if (isNowFollowing) {
                        followedSeasonIds.add(seasonId)
                        followStatusValueCache[seasonId] = status
                    } else {
                        followedSeasonIds.remove(seasonId)
                        followStatusValueCache.remove(seasonId)
                    }
                    val currentState = _uiState.value.detailState as? BangumiDetailState.Success
                    if (currentState?.detail?.seasonId == seasonId) {
                        val updatedUserStatus = currentState.detail.userStatus?.copy(
                            follow = if (isNowFollowing) 1 else 0,
                            followStatus = if (isNowFollowing) status else 0
                        ) ?: UserStatus(
                            follow = if (isNowFollowing) 1 else 0,
                            followStatus = if (isNowFollowing) status else 0
                        )
                        _uiState.update { it.copy(detailState = BangumiDetailState.Success(
                            currentState.detail.copy(userStatus = updatedUserStatus)
                        )) }
                    }
                    android.util.Log.d("BangumiVM", "追番状态更新成功: seasonId=$seasonId, status=$status")
                },
                onFailure = { error ->
                    if (generation != detailRequestGeneration || session != ensureFollowCacheSession()) return@fold
                    android.util.Log.e("BangumiVM", "Toggle follow failed: ${error.message}")
                    followStatusCache.remove(seasonId)
                    followStatusValueCache.remove(seasonId)
                    loadSeasonDetail(seasonId)
                }
            )
        }
    }
}
