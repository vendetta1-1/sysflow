package com.sysflow.sysflow.event

import com.sysflow.sysflow.battery.BatteryState
import com.sysflow.sysflow.battery.event.batteryEventFlow
import com.sysflow.sysflow.network.NetworkState
import com.sysflow.sysflow.network.event.networkEventFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.shareIn

internal fun eventsFlow(
    scope: CoroutineScope,
    battery: StateFlow<BatteryState>,
    network: StateFlow<NetworkState>,
): SharedFlow<SystemEvent> = merge(
    flows = arrayOf(
        networkEventFlow(network),
        batteryEventFlow(battery),
    ),
).shareIn(
    scope = scope,
    started = SharingStarted.WhileSubscribed(5_000),
    replay = 0,
)
