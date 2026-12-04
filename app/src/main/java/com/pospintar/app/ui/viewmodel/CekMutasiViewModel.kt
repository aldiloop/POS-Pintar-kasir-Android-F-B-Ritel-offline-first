package com.pospintar.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospintar.app.AppContainer
import com.pospintar.app.R
import com.pospintar.app.data.HasilCekMutasi
import com.pospintar.app.data.Order
import com.pospintar.app.data.Permission
import com.pospintar.app.data.RoleGuard
import com.pospintar.app.ui.screens.auth.Pesan
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Laporan "Perlu Cek Mutasi" (T13A.9, R39-AC11): daftar transaksi dengan pembayaran
 * manual yang belum dicek mutasinya; Owner/Manager menandai "Sudah dicek di mutasi"
 * atau "Tidak ditemukan".
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CekMutasiViewModel(private val container: AppContainer) : ViewModel() {
    private val repo = container.repositori
    private val settings = container.settingsStore
    private val sesi = container.sessionManager

    val daftar: StateFlow<List<Order>> = settings.outletAktifId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.laporan.observePerluCekMutasi(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val bolehMenandai: Boolean
        get() = RoleGuard.boleh(sesi.peranAktif.value, Permission.TANDAI_CEK_MUTASI)

    private val _pesan = MutableStateFlow<Pesan?>(null)
    val pesan: StateFlow<Pesan?> = _pesan.asStateFlow()

    fun pesanDitampilkan() { _pesan.value = null }

    fun tandai(orderId: String, hasil: HasilCekMutasi) {
        val userId = sesi.sesi.value?.userId ?: return
        viewModelScope.launch {
            val ok = runCatching { repo.payment.tandaiCekMutasi(orderId, userId, hasil) }.getOrDefault(false)
            _pesan.value = if (ok) Pesan(R.string.cek_mutasi_tersimpan, galat = false)
            else Pesan(R.string.cek_mutasi_gagal)
        }
    }

    companion object {
        val Factory = pabrikVm { CekMutasiViewModel(it) }
    }
}
