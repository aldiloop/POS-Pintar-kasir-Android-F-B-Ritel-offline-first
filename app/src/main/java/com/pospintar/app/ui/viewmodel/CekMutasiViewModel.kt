package com.pospintar.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospintar.app.AppContainer
import com.pospintar.app.R
import com.pospintar.app.data.HasilCekMutasi
import com.pospintar.app.data.Order
import com.pospintar.app.data.Permission
import com.pospintar.app.data.RoleGuard
import com.pospintar.app.data.repository.HasilTinjauBayar
import com.pospintar.app.ui.screens.auth.Pesan
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Laporan "Perlu Cek Mutasi" (T13A.9, R39-AC11): daftar transaksi dengan pembayaran
 * manual yang belum dicek mutasinya; Owner/Manager menandai "Sudah dicek di mutasi"
 * atau "Tidak ditemukan".
 *
 * Juga daftar "Pembayaran perlu ditinjau" (H-03 opsi B, M-08): uang gateway sudah diterima
 * tetapi penjualan belum selesai, atau pembayaran ganda. Owner/Manager memilih "Lanjutkan
 * penjualan" atau "Uang sudah dikembalikan"; wewenang diperiksa ulang di PaymentUseCase.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CekMutasiViewModel(private val container: AppContainer) : ViewModel() {
    private val repo = container.repositori
    private val settings = container.settingsStore
    private val sesi = container.sessionManager

    val daftar: StateFlow<List<Order>> = settings.outletAktifId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.laporan.observePerluCekMutasi(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val perluTinjau: StateFlow<List<Order>> = settings.outletAktifId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.laporan.observePerluTinjauBayar(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Σ pembayaran SUCCESS yang belum dikembalikan per Order bertanda tinjauan. */
    suspend fun uangDiterima(orderId: String): Long =
        runCatching {
            repo.kasir.observePayment(orderId).first()
                .filter { it.status == com.pospintar.app.data.StatusBayar.SUCCESS && it.dikembalikanPada == null }
                .sumOf { it.jumlah - it.kembalian }
        }.getOrDefault(0L)

    private val _sibuk = MutableStateFlow(false)
    /** true selama satu aksi tinjauan diproses (cegah klik ganda). */
    val sibuk: StateFlow<Boolean> = _sibuk.asStateFlow()

    fun lanjutkanPenjualan(orderId: String) = tinjau { userId -> repo.payment.lanjutkanPenjualanTinjauan(orderId, userId) }

    fun uangDikembalikan(orderId: String) = tinjau { userId -> repo.payment.catatUangDikembalikanTinjauan(orderId, userId) }

    private fun tinjau(aksi: suspend (String) -> HasilTinjauBayar) {
        val userId = sesi.sesi.value?.userId ?: return
        if (_sibuk.value) return
        _sibuk.value = true
        viewModelScope.launch {
            val h = runCatching { aksi(userId) }.getOrNull()
            _pesan.value = when (h) {
                is HasilTinjauBayar.Lunas -> Pesan(R.string.tinjau_bayar_lunas, h.nomorStruk, galat = false)
                HasilTinjauBayar.Dikembalikan -> Pesan(R.string.tinjau_bayar_dikembalikan, galat = false)
                HasilTinjauBayar.TanpaShift -> Pesan(R.string.tinjau_bayar_tanpa_shift)
                HasilTinjauBayar.TidakBisaDilanjutkan -> Pesan(R.string.tinjau_bayar_tidak_bisa)
                HasilTinjauBayar.TanpaWewenang -> Pesan(R.string.tinjau_bayar_tanpa_wewenang)
                HasilTinjauBayar.TidakDitemukan, null -> Pesan(R.string.cek_mutasi_gagal)
            }
            _sibuk.value = false
        }
    }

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
