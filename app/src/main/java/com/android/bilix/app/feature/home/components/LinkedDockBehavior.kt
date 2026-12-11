package com.android.bilix.app.feature.home.components

import androidx.compose.runtime.FloatState
import androidx.compose.runtime.State
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.collect

internal suspend fun collectLinkedDockScroll(
    offset: FloatState,
    scrolling: State<Boolean>,
    enabled: () -> Boolean,
    onScroll: (offsetPx: Float, deltaPx: Float, accumulatedPx: Float) -> Boolean,
) {
    var previous = offset.floatValue
    var accumulated = 0f
    snapshotFlow { offset.floatValue to scrolling.value }.collect { (position, active) ->
        val delta = position - previous
        previous = position
        if (!active || !enabled()) {
            accumulated = 0f
        } else {
            accumulated = accumulateDockScroll(accumulated, delta)
            if (onScroll(position, delta, accumulated)) accumulated = 0f
        }
    }
}
