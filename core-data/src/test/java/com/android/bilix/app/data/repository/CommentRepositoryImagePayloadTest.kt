package com.android.bilix.app.data.repository

import com.android.bilix.app.data.model.response.ReplyPicture
import java.io.ByteArrayInputStream
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CommentRepositoryImagePayloadTest {
    @Test
    fun `unsized images stop after the first excess byte and accept the exact limit`() = runTest {
        val limit = 15 * 1024 * 1024
        val input = ByteArrayInputStream(ByteArray(limit + 20))
        val oversized = CommentRepository.readUnsizedImage(input)
        assertEquals("图片过大（单张最大 15MB）", oversized.exceptionOrNull()?.message)
        assertEquals(19, input.available())

        val exact = CommentRepository.readUnsizedImage(ByteArrayInputStream(ByteArray(limit)))
        assertEquals(limit, exact.getOrThrow().size)
    }

    @Test
    fun `unsized images preserve payload and reject empty input`() = runTest {
        val bytes = byteArrayOf(1, 2, 0, -1)
        val image = CommentRepository.readUnsizedImage(ByteArrayInputStream(bytes))
        assertArrayEquals(bytes, image.getOrThrow().toByteArray())
        val empty = CommentRepository.readUnsizedImage(ByteArrayInputStream(byteArrayOf()))
        assertEquals("图片内容为空", empty.exceptionOrNull()?.message)
    }


    @Test
    fun `buildPicturesPayload returns null when no pictures`() {
        val payload = CommentRepository.buildPicturesPayload(emptyList())
        assertNull(payload)
    }

    @Test
    fun `buildPicturesPayload serializes expected fields`() {
        val payload = CommentRepository.buildPicturesPayload(
            listOf(
                ReplyPicture(
                    imgSrc = "https://i0.hdslb.com/bfs/new_dyn/test.png",
                    imgWidth = 1080,
                    imgHeight = 720,
                    imgSize = 321.5f
                )
            )
        )

        requireNotNull(payload)
        assertTrue(payload.contains("\"img_src\":\"https://i0.hdslb.com/bfs/new_dyn/test.png\""))
        assertTrue(payload.contains("\"img_width\":1080"))
        assertTrue(payload.contains("\"img_height\":720"))
        assertTrue(payload.contains("\"img_size\":321.5"))
    }

    @Test
    fun `resolveSyncToDynamicField only sends flag when enabled`() {
        assertNull(CommentRepository.resolveSyncToDynamicField(false))
        assertEquals(1, CommentRepository.resolveSyncToDynamicField(true))
    }

    @Test
    fun `resolveReplyTopActionField maps current state to api action`() {
        assertEquals(1, CommentRepository.resolveReplyTopActionField(isCurrentlyTop = false))
        assertEquals(0, CommentRepository.resolveReplyTopActionField(isCurrentlyTop = true))
    }

    @Test
    fun `shouldTryGrpcMainList supports hot and time modes with offset paging`() {
        assertTrue(CommentRepository.shouldTryGrpcMainList(type = 1, page = 1, mode = 3, paginationOffset = null))
        assertTrue(CommentRepository.shouldTryGrpcMainList(type = 11, page = 1, mode = 3, paginationOffset = null))
        assertTrue(CommentRepository.shouldTryGrpcMainList(type = 1, page = 2, mode = 3, paginationOffset = "next"))
        assertTrue(CommentRepository.shouldTryGrpcMainList(type = 1, page = 1, mode = 2, paginationOffset = null))
        assertNull(CommentRepository.resolveSyncToDynamicField(false))
        assertTrue(!CommentRepository.shouldTryGrpcMainList(type = 17, page = 1, mode = 3, paginationOffset = null))
        assertTrue(!CommentRepository.shouldTryGrpcMainList(type = 1, page = 2, mode = 3, paginationOffset = null))
        assertTrue(!CommentRepository.shouldTryGrpcMainList(type = 1, page = 1, mode = 4, paginationOffset = null))
        assertTrue(CommentRepository.shouldTryGrpcPagedRequest(page = 1, paginationOffset = null))
        assertTrue(CommentRepository.shouldTryGrpcPagedRequest(page = 2, paginationOffset = "offset"))
        assertTrue(!CommentRepository.shouldTryGrpcPagedRequest(page = 2, paginationOffset = null))
    }

    @Test
    fun `guest main list uses grpc like official app flow`() {
        assertTrue(
            CommentRepository.shouldTryGrpcMainList(
                type = 1,
                page = 1,
                mode = 3,
                paginationOffset = null
            )
        )
    }

    @Test
    fun `comment main list uses documented pagination offset before deprecated next`() {
        val offset = "{\"type\":1,\"direction\":1,\"data\":{\"pn\":2}}"

        val parameters = CommentRepository.resolveCommentMainListPaginationParameters(
            page = 2,
            paginationOffset = offset
        )

        assertEquals("{\"offset\":\"{\\\"type\\\":1,\\\"direction\\\":1,\\\"data\\\":{\\\"pn\\\":2}}\"}", parameters["pagination_str"])
        assertNull(parameters["next"])
    }

    @Test
    fun `comment main list first page does not send fake seek rpid`() {
        val parameters = CommentRepository.resolveCommentMainListPaginationParameters(
            page = 1,
            paginationOffset = null
        )

        assertEquals("{\"offset\":\"\"}", parameters["pagination_str"])
        assertNull(parameters["seek_rpid"])
        assertNull(parameters["next"])
    }

    @Test
    fun `comment main list maps newest to documented wbi time mode`() {
        assertEquals(2, CommentRepository.resolveCommentMainListMode(mode = 2))
        assertEquals(3, CommentRepository.resolveCommentMainListMode(mode = 3))
    }
}
