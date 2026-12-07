package com.android.bilix.app.feature.list

import com.android.bilix.app.core.refresh.HistoryRefreshBus
import kotlin.test.Test
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest

class HistoryRefreshContractTest {
    @Test
    fun historyRefreshSignal_emitsForActiveCollectors() = runTest {
        val events = Channel<Unit>(capacity = 1)
        val collector = backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) {
            HistoryRefreshBus.changes.collect {
                events.send(Unit)
                cancel()
            }
        }

        HistoryRefreshBus.notifyChanged()

        events.receive()
        collector.cancel()
    }
}
