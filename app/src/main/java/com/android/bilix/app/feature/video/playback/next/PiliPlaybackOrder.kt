package com.android.bilix.app.feature.video.playback.next

import com.android.bilix.app.data.model.response.UgcEpisode
import com.android.bilix.app.data.model.response.UgcSeason
import com.android.bilix.app.data.model.response.ViewInfo
import java.util.concurrent.ConcurrentHashMap

internal fun UgcEpisode.publishTimestamp(): Long? =
    arc?.pubdate?.takeIf { it > 0L } ?: arc?.ctime?.takeIf { it > 0L }

// Equal or missing timestamps retain their relative order from the collection response.
internal fun List<UgcEpisode>.inPublishOrder(): List<UgcEpisode> =
    sortedBy { it.publishTimestamp() ?: Long.MAX_VALUE }

internal fun UgcSeason.episodesInPublishOrder(): List<UgcEpisode> {
    val episodes = ArrayList<UgcEpisode>()
    var ordered = true
    var previous = Long.MIN_VALUE
    for (section in sections) {
        for (episode in section.episodes) {
            val timestamp = episode.publishTimestamp() ?: Long.MAX_VALUE
            if (timestamp < previous) ordered = false
            previous = timestamp
            episodes.add(episode)
        }
    }
    if (!ordered) episodes.sortWith(compareBy { it.publishTimestamp() ?: Long.MAX_VALUE })
    return episodes
}

/** Shared by displayed episode order, lookahead, autoplay, and explicit previous/next. */
internal object PiliPlaybackOrder {
    private const val MAX_REVERSED_ENTRIES = 128
    private val reversed = object : LinkedHashMap<String, Boolean>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Boolean>?): Boolean =
            size > MAX_REVERSED_ENTRIES
    }
    private fun key(seasonId: Long, bvid: String): String = if (seasonId > 0) "season:$seasonId" else "video:$bvid"

    @Synchronized
    fun setReversed(seasonId: Long, bvid: String, value: Boolean) {
        val targetKey = key(seasonId, bvid)
        if (value) {
            reversed[targetKey] = true
        } else {
            reversed.remove(targetKey)
        }
    }

    fun pageStep(bvid: String): Int = step(0L, bvid)

    fun seasonStep(info: ViewInfo): Int {
        val season = info.ugc_season
        val id = season?.id?.takeIf { it > 0 }
            ?: season?.sections?.firstOrNull { it.season_id > 0 }?.season_id ?: 0L
        return step(id, info.bvid)
    }

    @Synchronized
    private fun step(seasonId: Long, bvid: String): Int =
        if (reversed[key(seasonId, bvid)] == true) -1 else 1
}
