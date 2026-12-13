package com.sysflow.sysflow.network

data class NetworkState(
    val isConnected: Boolean,
    val hasInternet: Boolean,
) {
    val isOnline: Boolean
        get() = isConnected && hasInternet
}
