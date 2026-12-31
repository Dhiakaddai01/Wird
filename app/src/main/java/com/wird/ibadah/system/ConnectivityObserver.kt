package com.wird.ibadah.system

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.wird.ibadah.model.ConnectionStatus
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

class ConnectivityObserver(context: Context) {
    private val manager = context.getSystemService(ConnectivityManager::class.java)

    fun observeStatus(): Flow<ConnectionStatus> = callbackFlow {
        fun checkNow(): ConnectionStatus {
            val net = manager?.activeNetwork ?: return ConnectionStatus.OFFLINE
            val caps = manager.getNetworkCapabilities(net) ?: return ConnectionStatus.OFFLINE
            val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            return if (hasInternet) ConnectionStatus.ONLINE else ConnectionStatus.OFFLINE
        }

        trySend(checkNow())

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(ConnectionStatus.ONLINE)
            }

            override fun onLost(network: Network) {
                trySend(checkNow())
            }

            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                val hasInternet = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                trySend(if (hasInternet) ConnectionStatus.ONLINE else ConnectionStatus.OFFLINE)
            }
        }

        val req = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching { manager?.registerNetworkCallback(req, callback) }
        awaitClose {
            runCatching { manager?.unregisterNetworkCallback(callback) }
        }
    }.distinctUntilChanged()
}
