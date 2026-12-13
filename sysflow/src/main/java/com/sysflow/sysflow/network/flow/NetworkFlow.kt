package com.sysflow.sysflow.network.flow

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.sysflow.sysflow.network.NetworkState
import com.sysflow.sysflow.network.callback.NetworkCallback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.stateIn

internal fun Context.networkFlow(
    scope: CoroutineScope,
): StateFlow<NetworkState> {
    val connectivityManager = getSystemService(ConnectivityManager::class.java)
    return callbackFlow {
        trySend(connectivityManager.readNetworkState())
        val callback = NetworkCallback(
            onChanged = {
                trySend(connectivityManager.readNetworkState())
            },
        )
        connectivityManager.registerDefaultNetworkCallback(callback)
        awaitClose { connectivityManager.unregisterNetworkCallback(callback) }
    }.stateIn(
        scope = scope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = connectivityManager.readNetworkState(),
    )
}

private fun ConnectivityManager.readNetworkState(): NetworkState {
    val network = activeNetwork
    val capabilities = network?.let { getNetworkCapabilities(it) }
    val hasInternet = capabilities?.let {
        it.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            it.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    } == true
    return NetworkState(
        isConnected = network != null,
        hasInternet = hasInternet,
    )
}
