package com.pospintar.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospintar.app.AppContainer
import com.pospintar.app.R
import com.pospintar.app.data.BahanBaku
import com.pospintar.app.data.Product
import com.pospintar.app.data.ResepDenganBahan
import com.pospintar.app.data.TipeProduk
import com.pospintar.app.data.repository.HasilSimpan
import com.pospintar.app.ui.screens.auth.Pesan
import com.pospintar.app.util.BarisResep
import com.pospintar.app.util.hitungHppMenu
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Hitung HPP ala Kalkuliner: satu layar untuk HPP dari resep, harga jual saran,
 * target penjualan, kebutuhan belanja, dan simulasi promo. Guard rute memakai
 * KELOLA_INVENTORI (Owner/Manager); tampil di Mode Pemula juga.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HitungHppViewModel(private val container: AppContainer) : ViewModel() {
    private val repo = container.repositori
    private val settings = container.settingsStore

    private val outletId = settings.outletAktifId

    /** Menu aktif (tipe MENU) di outlet ini, untuk pemilih menu. */
    val menu: StateFlow<List<Product>> = outletId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.produk.observeProdukAktif(id) }
        .map { daftar -> daftar.filter { it.tipe == TipeProduk.MENU } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val bahan: StateFlow<List<BahanBaku>> = outletId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.bahanBaku.observeBahan(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val produkId = MutableStateFlow<String?>(null)

    /** Baris resep menu yang dipilih (beserta data bahannya). */
    val resep: StateFlow<List<ResepDenganBahan>> = produkId
        .flatMapLatest { pid ->
            if (pid == null) flowOf(emptyList())
            else combine(repo.bahanBaku.observeResep(pid), bahan) { baris, daftar ->
                baris.mapNotNull { r ->
                    daftar.firstOrNull { it.id == r.bahanId }?.let { ResepDenganBahan(r, it) }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** HPP terhitung menu yang dipilih; null bila menu belum punya resep. */
    val hppTerhitung: StateFlow<Long?> = resep
        .map { baris ->
            if (baris.isEmpty()) null
            else hitungHppMenu(baris.map { BarisResep(it.resep.qtyPerPorsi, it.bahan.hargaPerSatuan) })
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _pesan = MutableStateFlow<Pesan?>(null)
    val pesan: StateFlow<Pesan?> = _pesan.asStateFlow()
    fun pesanDitampilkan() { _pesan.value = null }

    fun muatResep(productId: String) {
        produkId.value = productId
    }

    /** Terapkan harga jual saran (+ biaya lain) ke menu; dipakai tombol "Pakai harga ini". */
    fun terapkanHargaJual(productId: String, hargaBaru: Long, biayaLain: Long) {
        viewModelScope.launch {
            val produk = repo.produk.ambil(productId) ?: return@launch
            val hasil = runCatching {
                repo.produk.simpan(produk.copy(hargaJual = hargaBaru, biayaLain = biayaLain))
            }.getOrElse { HasilSimpan.Ditolak(HasilSimpan.Alasan.HARGA_TIDAK_VALID) }
            _pesan.value = when (hasil) {
                HasilSimpan.Berhasil -> Pesan(R.string.hpp_harga_tersimpan, galat = false)
                is HasilSimpan.Ditolak -> Pesan(R.string.produk_gagal)
            }
        }
    }

    companion object {
        val Factory = pabrikVm { HitungHppViewModel(it) }
    }
}
