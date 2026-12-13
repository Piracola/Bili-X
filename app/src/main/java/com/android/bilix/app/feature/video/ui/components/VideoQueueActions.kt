package com.android.bilix.app.feature.video.ui.components

import android.content.Context
import android.widget.Toast
import com.android.bilix.app.data.model.response.RelatedVideo
import com.android.bilix.app.data.model.response.VideoItem
import com.android.bilix.app.feature.video.player.PlaylistItem
import com.android.bilix.app.feature.video.player.PlaylistManager

internal fun VideoItem.toQueueItem() = PlaylistItem(
    bvid = bvid,
    cid = cid,
    title = title,
    cover = pic,
    owner = owner.name,
    ownerFace = owner.face,
    duration = duration.toLong(),
)

internal fun RelatedVideo.toQueueItem() = PlaylistItem(
    bvid = bvid,
    cid = cid,
    title = title,
    cover = pic,
    owner = owner.name,
    ownerFace = owner.face,
    duration = duration.toLong(),
)

internal fun PlaylistItem.enqueueFromMenu(playNext: Boolean): String =
    if (playNext) {
        if (PlaylistManager.enqueuePlayNext(this)) "已设为下一集播放" else "当前正在播放该视频"
    } else {
        if (PlaylistManager.enqueueToEnd(this)) "已加入待播队列" else "已在待播队列中"
    }

internal fun Context.enqueueVideo(item: PlaylistItem, playNext: Boolean) {
    Toast.makeText(this, item.enqueueFromMenu(playNext), Toast.LENGTH_SHORT).show()
}
