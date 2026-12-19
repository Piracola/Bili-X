package com.android.bilix.app.data.repository

import com.android.bilix.app.core.network.NetworkModule
import com.android.bilix.app.data.model.response.SongInfoResponse
import com.android.bilix.app.data.model.response.SongLyricResponse
import com.android.bilix.app.data.model.response.SongStreamResponse

object AudioRepository {
    
    suspend fun getSongInfo(sid: Long): SongInfoResponse {
        return try {
            NetworkModule.audioApi.getSongInfo(sid)
        } catch (e: Exception) {
            e.printStackTrace()
            SongInfoResponse(code = -1, msg = e.message ?: "Unknown Error")
        }
    }

    suspend fun getSongStream(sid: Long): SongStreamResponse {
        return try {
            NetworkModule.audioApi.getSongStream(sid)
        } catch (e: Exception) {
            e.printStackTrace()
            SongStreamResponse(code = -1, msg = e.message ?: "Unknown Error")
        }
    }

    suspend fun getSongLyric(sid: Long): SongLyricResponse {
        return try {
            NetworkModule.audioApi.getSongLyric(sid)
        } catch (e: Exception) {
            e.printStackTrace()
            SongLyricResponse(code = -1, msg = e.message ?: "Unknown Error")
        }
    }
    
}

