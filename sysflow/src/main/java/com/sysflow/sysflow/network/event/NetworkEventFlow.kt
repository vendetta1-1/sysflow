package com.sysflow.sysflow.network.event

import com.sysflow.sysflow.network.NetworkState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map

fun networkEventFlow(
    network: StateFlow<NetworkState>,
): Flow<NetworkEvent> = network
    .map { it.isOnline }
    .distinctUntilChanged()
    .drop(1)
    .map { isOnline ->
        if (isOnline) {
            NetworkEvent.NetworkRestored
        } else {
            NetworkEvent.NetworkLost
        }
    }
