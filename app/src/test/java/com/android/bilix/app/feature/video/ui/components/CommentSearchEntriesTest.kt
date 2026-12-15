package com.android.bilix.app.feature.video.ui.components

import com.android.bilix.app.data.model.response.ReplyContent
import com.android.bilix.app.data.model.response.ReplyItem
import com.android.bilix.app.data.model.response.ReplyMember
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CommentSearchEntriesTest {

    @Test
    fun `blank query returns no entries`() {
        val replies = listOf(reply(rpid = 1L, message = "needle"))

        assertTrue(searchCommentEntries(replies, "", CommentSearchScope.ALL, CommentSearchSortMode.HOT, 0L).isEmpty())
        assertTrue(searchCommentEntries(replies, "   \t\n", CommentSearchScope.ALL, CommentSearchSortMode.HOT, 0L).isEmpty())
    }

    @Test
    fun `matches author and message case insensitively after trimming`() {
        val replies = listOf(
            reply(rpid = 1L, message = "Hello World", uname = "Alice"),
            reply(rpid = 2L, message = "plain", uname = "BobBuilder"),
            reply(rpid = 3L, message = "nothing", uname = "Carol"),
        )

        fun ids(query: String) = searchCommentEntries(
            replies,
            query,
            CommentSearchScope.ALL,
            CommentSearchSortMode.HOT,
            0L,
        ).map { it.reply.rpid }

        assertEquals(listOf(1L), ids("  hELLo  "))
        assertEquals(listOf(1L), ids("aLiCe"))
        assertEquals(listOf(2L), ids("bObbUildEr"))
        assertTrue(ids("missing").isEmpty())
    }

    @Test
    fun `folded roots and folded children are excluded`() {
        val replies = listOf(
            reply(
                rpid = 1L,
                aiBotFolded = true,
                replies = listOf(reply(rpid = 2L)),
            ),
            reply(
                rpid = 3L,
                repeatedReplyFolded = true,
                replies = listOf(reply(rpid = 4L)),
            ),
            reply(
                rpid = 5L,
                replies = listOf(
                    reply(rpid = 6L),
                    reply(rpid = 7L, aiBotFolded = true),
                    reply(rpid = 8L, repeatedReplyFolded = true),
                ),
            ),
        )

        val result = searchCommentEntries(
            replies,
            "needle",
            CommentSearchScope.ALL,
            CommentSearchSortMode.HOT,
            0L,
        )

        assertEquals(listOf(5L, 6L), result.map { it.reply.rpid })
    }

    @Test
    fun `child entries keep their root reply association`() {
        val root = reply(
            rpid = 10L,
            replies = listOf(
                reply(rpid = 11L),
                reply(rpid = 12L),
            ),
        )

        val result = searchCommentEntries(
            listOf(root),
            "needle",
            CommentSearchScope.ALL,
            CommentSearchSortMode.HOT,
            0L,
        )

        assertEquals(listOf(10L, 11L, 12L), result.map { it.reply.rpid })
        val rootEntry = result[0]
        assertEquals(false, rootEntry.isSubReply)
        assertNull(rootEntry.rootReply)
        for (entry in result.drop(1)) {
            assertTrue(entry.isSubReply)
            assertEquals(root, entry.rootReply)
        }
    }

    @Test
    fun `up only scope keeps matching roots and children`() {
        val upMid = 42L
        val replies = listOf(
            reply(
                rpid = 1L,
                mid = upMid,
                replies = listOf(
                    reply(rpid = 2L, mid = upMid),
                    reply(rpid = 3L, mid = 7L),
                ),
            ),
            reply(
                rpid = 4L,
                mid = 7L,
                replies = listOf(
                    reply(rpid = 5L, mid = upMid),
                ),
            ),
        )

        val upOnly = searchCommentEntries(
            replies,
            "needle",
            CommentSearchScope.UP_ONLY,
            CommentSearchSortMode.HOT,
            upMid,
        )
        val all = searchCommentEntries(
            replies,
            "needle",
            CommentSearchScope.ALL,
            CommentSearchSortMode.HOT,
            upMid,
        )

        assertEquals(listOf(1L, 2L, 5L), upOnly.map { it.reply.rpid })
        assertEquals(listOf(1L, 2L, 3L, 4L, 5L), all.map { it.reply.rpid })
    }

    @Test
    fun `equal hot and time values keep flattened order`() {
        val replies = listOf(
            reply(
                rpid = 20L,
                like = 9,
                ctime = 500L,
                replies = listOf(
                    reply(rpid = 40L, like = 5, ctime = 300L),
                    reply(rpid = 10L, like = 9, ctime = 300L),
                ),
            ),
            reply(rpid = 30L, like = 5, ctime = 300L),
        )

        val hot = searchCommentEntries(
            replies,
            "needle",
            CommentSearchScope.ALL,
            CommentSearchSortMode.HOT,
            0L,
        )
        val time = searchCommentEntries(
            replies,
            "needle",
            CommentSearchScope.ALL,
            CommentSearchSortMode.TIME,
            0L,
        )

        assertEquals(listOf(20L, 10L, 40L, 30L), hot.map { it.reply.rpid })
        assertEquals(listOf(20L, 40L, 10L, 30L), time.map { it.reply.rpid })
    }

    private fun reply(
        rpid: Long,
        message: String = "needle",
        uname: String = "user$rpid",
        mid: Long = 100L + rpid,
        like: Int = 0,
        ctime: Long = 0L,
        replies: List<ReplyItem>? = null,
        aiBotFolded: Boolean = false,
        repeatedReplyFolded: Boolean = false,
    ): ReplyItem = ReplyItem(
        rpid = rpid,
        mid = mid,
        like = like,
        ctime = ctime,
        member = ReplyMember(mid = mid.toString(), uname = uname),
        content = ReplyContent(message = message),
        replies = replies,
        aiBotFolded = aiBotFolded,
        repeatedReplyFolded = repeatedReplyFolded,
    )
}
