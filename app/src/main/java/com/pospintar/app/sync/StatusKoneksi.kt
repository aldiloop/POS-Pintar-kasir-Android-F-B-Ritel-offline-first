package com.pospintar.app.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Status koneksi internet untuk indikator online/offline di layar utama (T10.5, R10-AC1).
 *
 * Hidup selama proses aplikasi (dibuat sekali di [AppContainer]); tidak pernah dipakai untuk
 * keputusan sinkronisasi — WorkManager tetap memakai Constraint NetworkType.CONNECTED sendiri.
 * `registerDefaultNetworkCallback` tersedia sejak API 24; minSdk aplikasi 26.
 */
class StatusKoneksi(context: Context, scope: CoroutineScope) {
    private val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val _online = MutableStateFlow(cekOnline())
    /** true bila ada jaringan aktif yang mampu mencapai internet. */
    val online: StateFlow<Boolean> = _online.asStateFlow()

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            scope.launch { _online.value = true }
        }

        override fun onLost(network: Network) {
            scope.launch { _online.value = cekOnline() }
        }

        override fun onUnavailable() {
            scope.launch { _online.value = false }
        }
    }

    init {
        cm.registerNetworkCallback(
            NetworkRequest.Builder().addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build(),
            callback,
        )
    }

    private fun cekOnline(): Boolean {
        val network = cm.activeNetwork ?: return false
        val kemampuan = cm.getNetworkCapabilities(network) ?: return false
        return kemampuan.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
