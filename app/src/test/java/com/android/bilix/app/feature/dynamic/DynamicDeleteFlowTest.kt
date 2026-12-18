package com.android.bilix.app.feature.dynamic

import com.android.bilix.app.core.network.DynamicApi
import com.android.bilix.app.core.network.DynamicDeleteRequest
import com.android.bilix.app.core.network.NetworkModule
import com.android.bilix.app.data.model.response.SimpleApiResponse
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.slot
import io.mockk.unmockkAll
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

@OptIn(ExperimentalCoroutinesApi::class)
class DynamicDeleteFlowTest {
    private fun action() = DynamicDeleteAction(
        dynamicId = "123",
        dynType = 1,
        rid = "456",
        label = "删除",
        title = "要删除动态吗？",
        content = "动态删除后将无法恢复",
        confirmText = "删除",
        cancelText = "取消",
    )

    @Test
    fun successPassesCsrfAndBodyToDynamicApi() = runTest {
        val api = mockk<DynamicApi>()
        val captured = slot<DynamicDeleteRequest>()
        coEvery { api.deleteDynamic(csrf = "csrf", body = capture(captured)) } returns SimpleApiResponse(code = 0)
        try {
            mockkObject(NetworkModule)
            every { NetworkModule.dynamicApi } returns api
            assertEquals(DynamicDeleteResult.Success, executeDynamicDelete(action(), "csrf"))
            assertEquals("123", captured.captured.dyn_id_str)
            assertEquals(1, captured.captured.dyn_type)
            assertEquals("456", captured.captured.rid_str)
        } finally {
            unmockkAll()
        }
    }

    @Test
    fun nonZeroCodeUsesMessageOrFallback() = runTest {
        val api = mockk<DynamicApi>()
        coEvery { api.deleteDynamic(csrf = "csrf", body = any()) } returns
            SimpleApiResponse(code = -1, message = "")
        try {
            mockkObject(NetworkModule)
            every { NetworkModule.dynamicApi } returns api
            val result = executeDynamicDelete(action(), "csrf")
            assertEquals(DynamicDeleteResult.Error("删除失败"), result)
        } finally {
            unmockkAll()
        }
    }

    @Test
    fun exceptionUsesMessageOrFallback() = runTest {
        val api = mockk<DynamicApi>()
        coEvery { api.deleteDynamic(csrf = "csrf", body = any()) } throws IllegalStateException()
        try {
            mockkObject(NetworkModule)
            every { NetworkModule.dynamicApi } returns api
            assertEquals(DynamicDeleteResult.Error("网络错误"), executeDynamicDelete(action(), "csrf"))
        } finally {
            unmockkAll()
        }
    }

    @Test
    fun cancellationIsRethrown() = runTest {
        val api = mockk<DynamicApi>()
        coEvery { api.deleteDynamic(csrf = "csrf", body = any()) } throws CancellationException("cancel")
        try {
            mockkObject(NetworkModule)
            every { NetworkModule.dynamicApi } returns api
            assertFailsWith<CancellationException> {
                executeDynamicDelete(action(), "csrf")
            }
        } finally {
            unmockkAll()
        }
    }
}
