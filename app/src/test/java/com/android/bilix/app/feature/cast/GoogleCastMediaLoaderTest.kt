@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.android.bilix.app.feature.plugin.googlecast

import androidx.media3.common.MediaMetadata
import com.android.bilix.app.plugin.sdk.CastPluginMediaRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], manifest = Config.NONE)
class GoogleCastMediaLoaderTest {

    private fun mediaRequest(
        url: String = "https://example.com/video.mp4",
        title: String = "Test Video",
        creator: String = "",
        contentType: String = "video/mp4",
        startPositionMs: Long = 0L,
        autoplay: Boolean = true,
    ) = CastPluginMediaRequest(
        url = url,
        title = title,
        creator = creator,
        contentType = contentType,
        startPositionMs = startPositionMs,
        autoplay = autoplay,
    )

    @Test
    fun `buildMedia3CastMediaItem sets URL on MediaItem`() {
        val item = buildMedia3CastMediaItem(mediaRequest())
        assertEquals("https://example.com/video.mp4", item.localConfiguration?.uri?.toString())
    }

    @Test
    fun `buildMedia3CastMediaItem uses default content type video mp4`() {
        val item = buildMedia3CastMediaItem(mediaRequest())
        assertEquals("video/mp4", item.localConfiguration?.mimeType)
    }

    @Test
    fun `buildMedia3CastMediaItem falls back to video mp4 when content type blank`() {
        val item = buildMedia3CastMediaItem(mediaRequest(contentType = "   "))
        assertEquals("video/mp4", item.localConfiguration?.mimeType)
    }

    @Test
    fun `buildMedia3CastMediaItem accepts custom content type`() {
        val item = buildMedia3CastMediaItem(
            mediaRequest(
                url = "https://example.com/stream.m3u8",
                title = "HLS Stream",
                contentType = "application/x-mpegURL",
            )
        )
        assertEquals("application/x-mpegURL", item.localConfiguration?.mimeType)
    }

    @Test
    fun `buildMedia3CastMediaItem preserves application dash xml content type for DASH manifests`() {
        val item = buildMedia3CastMediaItem(
            mediaRequest(
                url = "https://example.com/manifest.mpd",
                title = "DASH Stream",
                contentType = "application/dash+xml",
            )
        )
        assertEquals("application/dash+xml", item.localConfiguration?.mimeType)
    }

    @Test
    fun `buildMedia3CastMediaItem creates metadata of movie type`() {
        val item = buildMedia3CastMediaItem(mediaRequest())
        assertEquals(MediaMetadata.MEDIA_TYPE_MOVIE, item.mediaMetadata.mediaType)
    }

    @Test
    fun `buildMedia3CastMediaItem sets title`() {
        val item = buildMedia3CastMediaItem(mediaRequest(title = "My Video Title"))
        assertEquals("My Video Title", item.mediaMetadata.title?.toString())
    }

    @Test
    fun `buildMedia3CastMediaItem sets creator as artist and subtitle`() {
        val item = buildMedia3CastMediaItem(mediaRequest(creator = "Channel Name"))
        assertEquals("Channel Name", item.mediaMetadata.artist?.toString())
        assertEquals("Channel Name", item.mediaMetadata.subtitle?.toString())
    }

    @Test
    fun `buildMedia3CastMediaItem does not set artist or subtitle when creator is blank`() {
        val item = buildMedia3CastMediaItem(mediaRequest(creator = "   "))
        assertNull(item.mediaMetadata.artist)
        assertNull(item.mediaMetadata.subtitle)
    }

    @Test
    fun `buildMedia3CastMediaItem does not set artist or subtitle when creator is empty`() {
        val item = buildMedia3CastMediaItem(mediaRequest(creator = ""))
        assertNull(item.mediaMetadata.artist)
        assertNull(item.mediaMetadata.subtitle)
    }

    @Test
    fun `buildMedia3CastMediaItem uses Bili X Video fallback for blank title`() {
        val item = buildMedia3CastMediaItem(mediaRequest(title = "   "))
        assertEquals("Bili X Video", item.mediaMetadata.title?.toString())
    }

    @Test
    fun `buildMedia3CastMediaItem uses Bili X Video fallback for empty title`() {
        val item = buildMedia3CastMediaItem(mediaRequest(title = ""))
        assertEquals("Bili X Video", item.mediaMetadata.title?.toString())
    }

    @Test
    fun `buildMedia3CastMediaItem trims title`() {
        val item = buildMedia3CastMediaItem(mediaRequest(title = "  Trimmed Title  "))
        assertEquals("Trimmed Title", item.mediaMetadata.title?.toString())
    }

    @Test
    fun `buildMedia3CastMediaItem trims content type`() {
        val item = buildMedia3CastMediaItem(mediaRequest(contentType = "  video/webm  "))
        assertEquals("video/webm", item.localConfiguration?.mimeType)
    }

    @Test
    fun `buildMedia3CastMediaItem trims creator`() {
        val item = buildMedia3CastMediaItem(mediaRequest(creator = "  Channel Name  "))
        assertEquals("Channel Name", item.mediaMetadata.artist?.toString())
        assertEquals("Channel Name", item.mediaMetadata.subtitle?.toString())
    }

    @Test
    fun `shouldContinueWaiting with no active session within timeout`() {
        assertTrue(
            shouldContinueWaitingForMedia3CastSession(
                remotePlaybackActive = false,
                elapsedMs = 1_000L,
                timeoutMs = 5_000L,
            )
        )
    }

    @Test
    fun `shouldContinueWaiting with session but remote client not ready within timeout`() {
        assertTrue(
            shouldContinueWaitingForMedia3CastSession(
                remotePlaybackActive = false,
                elapsedMs = 3_000L,
                timeoutMs = 5_000L,
            )
        )
    }

    @Test
    fun `shouldStopWaiting when session and remote client both ready`() {
        assertFalse(
            shouldContinueWaitingForMedia3CastSession(
                remotePlaybackActive = true,
                elapsedMs = 1_000L,
                timeoutMs = 5_000L,
            )
        )
    }

    @Test
    fun `shouldStopWaiting when timeout exceeded even with no remote client`() {
        assertFalse(
            shouldContinueWaitingForMedia3CastSession(
                remotePlaybackActive = false,
                elapsedMs = 5_000L,
                timeoutMs = 5_000L,
            )
        )
    }

    @Test
    fun `shouldStopWaiting when timeout exceeded with no session`() {
        assertFalse(
            shouldContinueWaitingForMedia3CastSession(
                remotePlaybackActive = false,
                elapsedMs = 10_001L,
                timeoutMs = 5_000L,
            )
        )
    }
}
