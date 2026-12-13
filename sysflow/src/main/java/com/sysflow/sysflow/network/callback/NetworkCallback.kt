package com.sysflow.sysflow.network.callback

import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities

internal class NetworkCallback(
    private val onChanged: () -> Unit,
) : ConnectivityManager.NetworkCallback() {

    override fun onAvailable(network: Network) = onChanged()

    override fun onLost(network: Network) = onChanged()

    override fun onCapabilitiesChanged(
        network: Network,
        networkCapabilities: NetworkCapabilities,
    ) = onChanged()
}
