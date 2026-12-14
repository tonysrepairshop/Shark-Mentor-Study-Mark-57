package com.example.sharkmentor.core.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.example.sharkmentor.core.time.ServerTimeAuthority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Sessiz çevrimdışı göstergesi için bağlantı durumu. Çevrimdışıdan çevrimiçine geçişte
 * sunucu saatini yeniler ve bekleyen eşitlemeyi sürdürür.
 */
object NetworkConnectivityMonitor {

    private val _isOnline = MutableStateFlow(true)
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    @Volatile private var started = false
    private val scope = CoroutineScope(Dispatchers.IO)

    fun start(context: Context) {
        if (started) return
        started = true
        val app = context.applicationContext
        val cm = app.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        _isOnline.value = cm.activeNetwork
            ?.let { cm.getNetworkCapabilities(it) }
            ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        runCatching {
            cm.registerNetworkCallback(
                NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build(),
                object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: Network) {
                        val wasOffline = !_isOnline.value
                        _isOnline.value = true
                        scope.launch {
                            if (wasOffline || ServerTimeAuthority.isStale()) {
                                ServerTimeAuthority.syncFromHttpsDateHeader()
                            }
                            if (wasOffline) {
                                runCatching {
                                    com.example.sharkmentor.service.sync.SyncWorker.enqueueImmediateSync(app)
                                }
                            }
                        }
                    }

                    override fun onLost(network: Network) {
                        _isOnline.value = cm.activeNetwork != null
                    }
                }
            )
        }
    }
}
