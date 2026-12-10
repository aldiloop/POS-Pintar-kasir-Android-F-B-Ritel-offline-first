package com.pospintar.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospintar.app.AppContainer
import com.pospintar.app.R
import com.pospintar.app.data.BahanBaku
import com.pospintar.app.data.PembelianBahan
import com.pospintar.app.data.ResepDenganBahan
import com.pospintar.app.data.repository.HasilSimpan
import com.pospintar.app.ui.screens.auth.Pesan
import com.pospintar.app.util.BarisResep
import com.pospintar.app.util.hitungHppPorsiProduk
import com.pospintar.app.util.idBaru
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Bahan baku & resep menu (HPP otomatis). Guard rute memakai KELOLA_INVENTORI
 * (Owner/Manager).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class BahanBakuViewModel(private val container: AppContainer) : ViewModel() {
    private val repo = container.repositori
    private val settings = container.settingsStore

    private val outletId = settings.outletAktifId

    val bahan: StateFlow<List<BahanBaku>> = outletId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.bahanBaku.observeBahan(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Bahan aktif untuk pemilih resep. */
    val bahanAktif: StateFlow<List<BahanBaku>> = outletId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.bahanBaku.observeBahanAktif(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Riwayat pembelian bahan (nota kulakan), terbaru dulu. */
    val riwayatPembelian: StateFlow<List<PembelianBahan>> = outletId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.bahanBaku.observePembelianTerakhir(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val produkResepId = MutableStateFlow<String?>(null)

    /** Baris resep produk yang sedang dibuka (beserta data bahannya). */
    val resep: StateFlow<List<ResepDenganBahan>> = produkResepId
        .flatMapLatest { pid ->
            if (pid == null) flowOf(emptyList())
            else combine(repo.bahanBaku.observeResep(pid), bahan) { baris, daftar ->
                baris.mapNotNull { r ->
                    daftar.firstOrNull { it.id == r.bahanId }?.let { ResepDenganBahan(r, it) }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * Baris resep per porsi (qty × harga bahan saat ini) produk yang sedang dibuka; null bila
     * belum ada resep. Form produk menghitung HPP lengkapnya dengan [hitungHppPorsiProduk]
     * (bahan + tenaga kerja + overhead, sama dengan Product.hpp; Keputusan Owner 1).
     */
    val barisResepTerhitung: StateFlow<List<BarisResep>?> = resep
        .map { baris ->
            if (baris.isEmpty()) null
            else baris.map { BarisResep(it.resep.qtyPerPorsi, it.bahan.hargaPerSatuan) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _pesan = MutableStateFlow<Pesan?>(null)
    val pesan: StateFlow<Pesan?> = _pesan.asStateFlow()
    fun pesanDitampilkan() { _pesan.value = null }

    fun muatResep(productId: String) {
        produkResepId.value = productId
    }

    /** Simpan bahan baru atau ubah yang sudah ada (termasuk satuan beli + faktor konversi). */
    fun simpanBahan(
        ada: BahanBaku?,
        nama: String,
        satuan: String,
        satuanBeli: String,
        faktorKonversi: Double,
        hargaPerSatuan: Long,
        stok: Double,
        stokMinimum: Double,
    ) {
        viewModelScope.launch {
            val outlet = settings.outletAktifId.first()
                ?: container.repositori.db.outletDao().ambilPertama()?.id ?: return@launch
            val t = System.currentTimeMillis()
            val bahan = (ada ?: BahanBaku(
                id = idBaru(), outletId = outlet, nama = "", satuan = "",
                hargaPerSatuan = 0, createdAt = t, updatedAt = t,
            )).copy(
                nama = nama.trim(), satuan = satuan.trim().ifEmpty { "pcs" },
                satuanBeli = satuanBeli.trim().ifEmpty { null },
                faktorKonversi = faktorKonversi.takeIf { it > 0 },
                hargaPerSatuan = hargaPerSatuan, stok = stok, stokMinimum = stokMinimum,
                updatedAt = t,
            )
            val hasil = runCatching { repo.bahanBaku.simpanBahan(bahan) }
                .getOrElse { HasilSimpan.Ditolak(HasilSimpan.Alasan.HARGA_TIDAK_VALID) }
            _pesan.value = when (hasil) {
                HasilSimpan.Berhasil -> Pesan(R.string.bahan_tersimpan, galat = false)
                is HasilSimpan.Ditolak -> Pesan(
                    when (hasil.alasan) {
                        HasilSimpan.Alasan.NAMA_KOSONG -> R.string.produk_nama_kosong
                        else -> R.string.produk_harga_tidak_valid
                    }
                )
            }
        }
    }

    /** Beli bahan dari supplier: stok bertambah, harga rata-rata tertimbang dihitung ulang. */
    fun beliBahan(bahan: BahanBaku, qtyBeli: Double, hargaPerSatuanBeli: Long) {
        viewModelScope.launch {
            val hasil = runCatching { repo.bahanBaku.beliBahan(bahan.id, qtyBeli, hargaPerSatuanBeli) }
                .getOrElse { HasilSimpan.Ditolak(HasilSimpan.Alasan.HARGA_TIDAK_VALID) }
            _pesan.value = when (hasil) {
                HasilSimpan.Berhasil -> Pesan(R.string.bahan_beli_tersimpan, galat = false)
                is HasilSimpan.Ditolak -> Pesan(R.string.produk_harga_tidak_valid)
            }
        }
    }

    /** Nonaktifkan bahan (tidak tampil di pemilih resep; resep lama tetap jalan). */
    fun nonaktifkanBahan(bahan: BahanBaku) {
        viewModelScope.launch {
            val hasil = runCatching { repo.bahanBaku.nonaktifkanBahan(bahan) }
                .getOrElse { HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN) }
            _pesan.value = when (hasil) {
                HasilSimpan.Berhasil -> Pesan(R.string.bahan_tersimpan, galat = false)
                is HasilSimpan.Ditolak -> Pesan(R.string.produk_gagal)
            }
        }
    }

    /** Tambah bahan ke resep produk (atau timpa qty bila sudah ada). */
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

    companion object {
        val Factory = pabrikVm { BahanBakuViewModel(it) }
    }
}
