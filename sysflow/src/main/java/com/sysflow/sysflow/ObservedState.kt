package com.sysflow.sysflow

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.launch

internal class ObservedState<T>(
    scope: CoroutineScope,
    initialValue: T,
    upstream: Flow<T>,
) {
    private val latest = MutableStateFlow(initialValue)
    val state = latest.asStateFlow()

    // Keep the public snapshot, but start event comparisons with a fresh reading after a stop.
    val readings = upstream.onEach { latest.value = it }.shareIn(
        scope = scope,
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000, replayExpirationMillis = 0),
        replay = 1,
    )

    init {
        // State and event subscribers keep the same Android listener alive.
        scope.launch {
            latest.subscriptionCount
                .map { it > 0 }
                .distinctUntilChanged()
                .collectLatest { active ->
                    if (active) readings.collect {}
                }
        }
    }
}
