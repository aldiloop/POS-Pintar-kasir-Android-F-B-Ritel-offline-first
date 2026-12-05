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
 * Hitung HPP gabungan Bahan Baku + HPP ala Kalkuliner: satu layar untuk resep
 * (tambah/ubah/hapus bahan langsung mengubah HPP), biaya tenaga kerja +
 * overhead per porsi, HPP total, harga jual saran, analisa margin, ringkasan,
 * target penjualan, kebutuhan belanja, dan simulasi promo. Guard rute memakai
 * KELOLA_INVENTORI (Owner/Manager); tampil di Mode Pemula juga.
 *
 * Biaya overhead: kolom kanonik [Product.biayaOverhead]; [Product.biayaLain]
 * selalu ditulis dengan nilai yang sama (cermin) supaya DialogProduk
 * (Kalkulator Harga) yang masih membaca `biayaLain` tetap sepakat — keduanya
 * satu arti, bukan dua biaya berbeda.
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

    /** Bahan aktif untuk penambah resep. */
    val bahanAktif: StateFlow<List<BahanBaku>> = outletId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.bahanBaku.observeBahanAktif(id) }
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

    /** Total biaya bahan baku 1 porsi menu yang dipilih; 0 bila belum ada resep. */
    val biayaBahan: StateFlow<Long> = resep
        .map { baris -> hitungHppMenu(baris.map { BarisResep(it.resep.qtyPerPorsi, it.bahan.hargaPerSatuan) }) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    private val _pesan = MutableStateFlow<Pesan?>(null)
    val pesan: StateFlow<Pesan?> = _pesan.asStateFlow()
    fun pesanDitampilkan() { _pesan.value = null }

    fun muatResep(productId: String) {
        produkId.value = productId
    }

    /** Tambah bahan ke resep menu (atau timpa qty bila sudah ada). */
    fun tambahResep(productId: String, bahanId: String, qtyPerPorsi: Double) {
        viewModelScope.launch {
            val hasil = runCatching { repo.bahanBaku.tambahResep(productId, bahanId, qtyPerPorsi) }
                .getOrElse { HasilSimpan.Ditolak(HasilSimpan.Alasan.HARGA_TIDAK_VALID) }
            if (hasil is HasilSimpan.Ditolak) _pesan.value = Pesan(R.string.produk_gagal)
        }
    }

    /** Ubah qty satu baris resep (qty ≤ 0 menghapus baris). */
    fun ubahQtyResep(resepId: String, qtyPerPorsi: Double) {
        viewModelScope.launch {
            val hasil = runCatching { repo.bahanBaku.ubahQtyResep(resepId, qtyPerPorsi) }
                .getOrElse { HasilSimpan.Ditolak(HasilSimpan.Alasan.HARGA_TIDAK_VALID) }
            if (hasil is HasilSimpan.Ditolak) _pesan.value = Pesan(R.string.produk_gagal)
        }
    }

    /** Hapus satu baris resep. */
    fun hapusResep(resepId: String) {
        viewModelScope.launch {
            val hasil = runCatching { repo.bahanBaku.hapusResep(resepId) }
                .getOrElse { HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN) }
            if (hasil is HasilSimpan.Ditolak) _pesan.value = Pesan(R.string.produk_gagal)
        }
    }

    /**
     * Simpan biaya tenaga kerja + overhead per porsi ke produk. Overhead juga
     * dicerminkan ke `biayaLain` (satu arti, lihat KDoc kelas). Tidak menulis
     * bila nilainya tidak berubah.
     */
    fun simpanBiayaProduk(productId: String, biayaTenagaKerja: Long, biayaOverhead: Long) {
        viewModelScope.launch {
            val produk = repo.produk.ambil(productId) ?: return@launch
            val tk = biayaTenagaKerja.coerceAtLeast(0)
            val oh = biayaOverhead.coerceAtLeast(0)
            if (tk == produk.biayaTenagaKerja && oh == produk.biayaOverhead) return@launch
            val hasil = runCatching {
                repo.produk.simpan(produk.copy(biayaTenagaKerja = tk, biayaOverhead = oh, biayaLain = oh))
            }.getOrElse { HasilSimpan.Ditolak(HasilSimpan.Alasan.HARGA_TIDAK_VALID) }
            if (hasil is HasilSimpan.Ditolak) _pesan.value = Pesan(R.string.produk_gagal)
        }
    }

    /**
     * Terapkan harga jual saran ke menu, sekaligus menyimpan biaya tenaga kerja
     * + overhead per porsi saat itu (dipakai tombol "Pakai harga ini").
     */
    fun terapkanHargaJual(productId: String, hargaBaru: Long, biayaTenagaKerja: Long, biayaOverhead: Long) {
        viewModelScope.launch {
            val produk = repo.produk.ambil(productId) ?: return@launch
            val oh = biayaOverhead.coerceAtLeast(0)
            val hasil = runCatching {
                repo.produk.simpan(
                    produk.copy(
                        hargaJual = hargaBaru,
                        biayaTenagaKerja = biayaTenagaKerja.coerceAtLeast(0),
                        biayaOverhead = oh,
                        biayaLain = oh,
                    )
                )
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
