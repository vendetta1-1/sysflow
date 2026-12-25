package com.sysflow.sysflow.network.flow

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.sysflow.sysflow.ObservedState
import com.sysflow.sysflow.network.NetworkState
import com.sysflow.sysflow.network.callback.NetworkCallback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow

internal fun Context.networkFlow(
    scope: CoroutineScope,
): ObservedState<NetworkState> {
    val connectivityManager = getSystemService(ConnectivityManager::class.java)
    val upstream = callbackFlow {
        trySend(connectivityManager.readNetworkState())
        val callback = NetworkCallback(
            onChanged = {
                trySend(connectivityManager.readNetworkState())
            },
        )
        connectivityManager.registerDefaultNetworkCallback(callback)
        awaitClose { connectivityManager.unregisterNetworkCallback(callback) }
    }
    return ObservedState(scope, connectivityManager.readNetworkState(), upstream)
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
