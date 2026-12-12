package com.android.bilix.app.feature.live

import com.android.bilix.app.data.repository.LiveShieldInfo
import com.android.bilix.app.data.repository.LiveShieldKeyword
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LiveShieldRulesTest {
    @Test
    fun `enable writes both rules before reading once and retains successful writes on stale response`() = runTest {
        val calls = mutableListOf<String>()
        val update = saveLiveShieldRules(
            linkedMapOf(LiveShieldRule.RANK to 1, LiveShieldRule.VERIFY to 1),
            write = { rule, value ->
                calls += "${rule.apiType}=$value"
                Result.success(Unit)
            },
            read = {
                calls += "read"
                Result.success(LiveShieldInfo(keywords = listOf(LiveShieldKeyword(keyword = "广告"))))
            },
        )

        assertEquals(listOf("rank=1", "verify=1", "read"), calls)
        assertNull(update.firstFailure)
        assertFalse(update.confirmed)
        assertEquals(
            LiveShieldInfo(rank = 1, verify = 1, keywords = listOf(LiveShieldKeyword(keyword = "广告"))),
            update.mergeWith(null),
        )
    }

    @Test
    fun `partial failure with failed read changes only the saved rule`() = runTest {
        val failure = IllegalStateException("write failed")
        val update = saveLiveShieldRules(
            linkedMapOf(LiveShieldRule.RANK to 0, LiveShieldRule.VERIFY to 0),
            write = { rule, _ ->
                if (rule == LiveShieldRule.RANK) Result.success(Unit) else Result.failure(failure)
            },
            read = { Result.failure(IllegalStateException("read failed")) },
        )

        assertEquals(failure, update.firstFailure)
        assertFalse(update.confirmed)
        assertEquals(LiveShieldInfo(level = 12, verify = 1), update.mergeWith(LiveShieldInfo(level = 12, rank = 1, verify = 1)))
    }

    @Test
    fun `matched readback confirms the successful changes`() = runTest {
        val update = saveLiveShieldRules(
            mapOf(LiveShieldRule.RANK to 1),
            write = { _, _ -> Result.success(Unit) },
            read = { Result.success(LiveShieldInfo(rank = 1)) },
        )

        assertTrue(update.confirmed)
    }

    @Test
    fun `a failed batch does not read back or change any rules`() = runTest {
        val failure = IllegalStateException("write failed")
        val update = saveLiveShieldRules(
            mapOf(LiveShieldRule.RANK to 1, LiveShieldRule.VERIFY to 1),
            write = { _, _ -> Result.failure(failure) },
            read = { error("read called after all writes failed") },
        )

        assertTrue(update.saved.isEmpty())
        assertEquals(failure, update.firstFailure)
    }
}
