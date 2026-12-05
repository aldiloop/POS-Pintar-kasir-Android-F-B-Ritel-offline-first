package com.pospintar.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospintar.app.AppContainer
import com.pospintar.app.R
import com.pospintar.app.data.BahanBaku
import com.pospintar.app.data.CaraHitungHpp
import com.pospintar.app.data.Category
import com.pospintar.app.data.PembelianBahan
import com.pospintar.app.data.Product
import com.pospintar.app.data.TipeProduk
import com.pospintar.app.data.repository.HasilSimpan
import com.pospintar.app.ui.screens.auth.Pesan
import com.pospintar.app.util.idBaru
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Satu baris resep di draft layar HPP & Bahan Baku. [qtyTampil] memakai satuan
 * tampil sesuai [draftCara]: jumlah per porsi (PER_PORSI) atau jumlah total
 * 1x masak (PER_BATCH). Di database resep SELALU disimpan per porsi
 * ([ResepItem.qtyPerPorsi]) — saat disimpan, qty batch dibagi hasil porsi.
 */
data class DraftBaris(val bahanId: String, val qtyTampil: Double)

/**
 * HPP & Bahan Baku (gabungan total, alur bahan dulu): layar ini dimulai dari
 * bahan — kelola master bahan (tambah/ubah/beli/nonaktifkan) + susun resep
 * draft — baru di akhir dikonfirmasi jadi produk (pilih menu yang sudah ada
 * atau buat menu baru, lalu Simpan). Guard rute memakai KELOLA_INVENTORI
 * (Owner/Manager); tampil di Mode Pemula juga.
 *
 * Draft hidup di ViewModel (bukan di layar) supaya tidak hilang saat layar
 * di-recompose; yang tersimpan ke database hanya saat "Simpan ke produk".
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

    /** Menu aktif (tipe MENU) di outlet ini, untuk pemilih menu di konfirmasi. */
    val menu: StateFlow<List<Product>> = outletId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.produk.observeProdukAktif(id) }
        .map { daftar -> daftar.filter { it.tipe == TipeProduk.MENU } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Semua bahan di outlet ini (termasuk yang nonaktif), untuk kartu master bahan. */
    val bahan: StateFlow<List<BahanBaku>> = outletId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.bahanBaku.observeBahan(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Bahan aktif untuk penambah resep. */
    val bahanAktif: StateFlow<List<BahanBaku>> = outletId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.bahanBaku.observeBahanAktif(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Riwayat pembelian bahan (nota kulakan), terbaru dulu. */
    val riwayatPembelian: StateFlow<List<PembelianBahan>> = outletId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.bahanBaku.observePembelianTerakhir(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Id menu tujuan simpan; null = menu baru. */
    private val _menuTerpilihId = MutableStateFlow<String?>(null)
    val menuTerpilihId: StateFlow<String?> = _menuTerpilihId.asStateFlow()

    /** Produk tujuan simpan (null bila menu baru); layar memakai ini untuk isi awal field. */
    private val _produkTerpilih = MutableStateFlow<Product?>(null)
    val produkTerpilih: StateFlow<Product?> = _produkTerpilih.asStateFlow()

    /** Baris resep draft (qty dalam satuan tampil sesuai [draftCara]). */
    private val _draftBaris = MutableStateFlow<List<DraftBaris>>(emptyList())
    val draftBaris: StateFlow<List<DraftBaris>> = _draftBaris.asStateFlow()

    /** Cara hitung draft: per porsi atau per batch. */
    private val _draftCara = MutableStateFlow(CaraHitungHpp.PER_PORSI)
    val draftCara: StateFlow<CaraHitungHpp> = _draftCara.asStateFlow()

    /** Hasil jadi berapa porsi untuk 1x masak (hanya dipakai bila cara PER_BATCH). */
    private val _draftHasilBatch = MutableStateFlow(1)
    val draftHasilBatch: StateFlow<Int> = _draftHasilBatch.asStateFlow()

    private val _pesan = MutableStateFlow<Pesan?>(null)
    val pesan: StateFlow<Pesan?> = _pesan.asStateFlow()
    fun pesanDitampilkan() { _pesan.value = null }

    /**
     * Pilih menu tujuan simpan (atau null = menu baru) lalu muat datanya ke draft.
     * Memilih menu yang sudah ada MEMUAT resep + biayanya ke draft — draft yang
     * sedang disusun diganti isinya (sama seperti pilih menu di layar lama).
     */
    fun pilihMenu(productId: String?) {
        _menuTerpilihId.value = productId
        muatDraft(productId)
    }

    /** Muat resep + biaya menu ke draft; null = draft kosong baru. */
    private fun muatDraft(productId: String?) {
        viewModelScope.launch {
            if (productId == null) {
                _produkTerpilih.value = null
                _draftBaris.value = emptyList()
                _draftCara.value = CaraHitungHpp.PER_PORSI
                _draftHasilBatch.value = 1
                return@launch
            }
            val produk = repo.produk.ambil(productId) ?: return@launch
            val hasil = produk.hasilBatchPorsi.coerceAtLeast(1)
            val baris = repo.bahanBaku.ambilResep(productId).map { r ->
                // Tampil batch = qty per porsi × hasil porsi; tampil per porsi = apa adanya.
                val qtyTampil = if (produk.caraHitungHpp == CaraHitungHpp.PER_BATCH) r.qtyPerPorsi * hasil else r.qtyPerPorsi
                DraftBaris(r.bahanId, qtyTampil)
            }
            // Produk diisi TERAKHIR supaya layar yang mengamatinya melihat draft sudah konsisten.
            _draftBaris.value = baris
            _draftCara.value = produk.caraHitungHpp
            _draftHasilBatch.value = hasil
            _produkTerpilih.value = produk
        }
    }

    /**
     * Ganti cara hitung. Jumlah bahan per porsi TIDAK berubah — yang berubah
     * hanya satuan tampil: ke batch, qty tampil dikali hasil porsi; ke per
     * porsi, qty tampil dibagi hasil porsi.
     */
    fun setCara(cara: CaraHitungHpp) {
        val lama = _draftCara.value
        if (lama == cara) return
        val hasil = _draftHasilBatch.value.coerceAtLeast(1).toDouble()
        _draftBaris.value = _draftBaris.value.map { b ->
            val qty = if (cara == CaraHitungHpp.PER_BATCH) b.qtyTampil * hasil else b.qtyTampil / hasil
            b.copy(qtyTampil = qty)
        }
        _draftCara.value = cara
    }

    /** Ubah hasil jadi per 1x masak (dijepit ≥ 1); jumlah tampil tidak berubah. */
    fun setHasilBatch(hasil: Int) {
        _draftHasilBatch.value = hasil.coerceAtLeast(1)
    }

    /** Tambah bahan ke draft (atau timpa qty bila sudah ada). */
    fun tambahDraftBaris(bahanId: String, qtyTampil: Double) {
        if (qtyTampil <= 0) return
        val ada = _draftBaris.value.firstOrNull { it.bahanId == bahanId }
        _draftBaris.value = if (ada != null) {
            _draftBaris.value.map { if (it.bahanId == bahanId) it.copy(qtyTampil = qtyTampil) else it }
        } else {
            _draftBaris.value + DraftBaris(bahanId, qtyTampil)
        }
    }

    /** Ubah qty tampil satu baris draft (qty ≤ 0 menghapus baris). */
    fun ubahDraftQty(bahanId: String, qtyTampil: Double) {
        _draftBaris.value = if (qtyTampil <= 0) {
            _draftBaris.value.filterNot { it.bahanId == bahanId }
        } else {
            _draftBaris.value.map { if (it.bahanId == bahanId) it.copy(qtyTampil = qtyTampil) else it }
        }
    }

    /** Hapus satu baris draft. */
    fun hapusDraftBaris(bahanId: String) {
        _draftBaris.value = _draftBaris.value.filterNot { it.bahanId == bahanId }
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

    /**
     * Konfirmasi akhir: simpan draft (resep + tenaga kerja + overhead + cara
     * hitung + harga jual) ke produk tujuan. Menu baru dibuat di sini (kategori
     * "Umum" bila belum ada, tipe MENU, lacakStok false seperti menu demo).
     * Resep lama yang tidak ada di draft dihapus; qty batch dibagi hasil porsi
     * sebelum disimpan supaya stok kasir tetap terpotong per porsi.
     */
    fun simpanKeProduk(namaBaru: String, tenagaKerja: Long, overhead: Long, hargaJual: Long) {
        viewModelScope.launch {
            val baris = _draftBaris.value
            if (baris.isEmpty()) {
                _pesan.value = Pesan(R.string.resep_kosong)
                return@launch
            }
            val outlet = settings.outletAktifId.first()
                ?: container.repositori.db.outletDao().ambilPertama()?.id ?: return@launch
            val t = System.currentTimeMillis()
            val cara = _draftCara.value
            val hasil = _draftHasilBatch.value.coerceAtLeast(1)
            val tk = tenagaKerja.coerceAtLeast(0)
            val oh = overhead.coerceAtLeast(0)
            val harga = hargaJual.coerceAtLeast(0)
            val produk: Product = if (_menuTerpilihId.value != null) {
                val lama = repo.produk.ambil(_menuTerpilihId.value!!) ?: return@launch
                lama.copy(
                    hargaJual = harga, biayaTenagaKerja = tk, biayaOverhead = oh, biayaLain = oh,
                    caraHitungHpp = cara, hasilBatchPorsi = if (cara == CaraHitungHpp.PER_BATCH) hasil else 0,
                    updatedAt = t,
                )
            } else {
                if (namaBaru.isBlank()) {
                    _pesan.value = Pesan(R.string.hpp_nama_kosong)
                    return@launch
                }
                val katId = run {
                    val daftar = repo.produk.observeKategori(outlet).first()
                    daftar.firstOrNull { it.nama.equals("Umum", ignoreCase = true) }?.id
                        ?: daftar.firstOrNull()?.id
                        ?: run {
                            val baru = Category(id = idBaru(), outletId = outlet, nama = "Umum", urutan = 1, createdAt = t, updatedAt = t)
                            repo.produk.simpanKategori(baru)
                            baru.id
                        }
                }
                Product(
                    id = idBaru(), outletId = outlet, categoryId = katId,
                    nama = namaBaru.trim(), hargaJual = harga, hpp = 0,
                    biayaTenagaKerja = tk, biayaOverhead = oh, biayaLain = oh,
                    caraHitungHpp = cara, hasilBatchPorsi = if (cara == CaraHitungHpp.PER_BATCH) hasil else 0,
                    tipe = TipeProduk.MENU, lacakStok = false,
                    createdAt = t, updatedAt = t,
                )
            }
            val hasilSimpan = runCatching { repo.produk.simpanProdukLengkap(produk) }
                .getOrElse { HasilSimpan.Ditolak(HasilSimpan.Alasan.HARGA_TIDAK_VALID) }
            if (hasilSimpan != HasilSimpan.Berhasil) {
                _pesan.value = Pesan(R.string.produk_gagal)
                return@launch
            }
            // Ganti resep dengan isi draft (qty tampil → qty per porsi).
            val qtyPerPorsi = baris.associate { b ->
                b.bahanId to if (cara == CaraHitungHpp.PER_BATCH) b.qtyTampil / hasil else b.qtyTampil
            }
            val lamaResep = repo.bahanBaku.ambilResep(produk.id)
            for (r in lamaResep) {
                if (r.bahanId !in qtyPerPorsi) runCatching { repo.bahanBaku.hapusResep(r.id) }
            }
            for ((bahanId, qty) in qtyPerPorsi) {
                if (qty > 0) runCatching { repo.bahanBaku.tambahResep(produk.id, bahanId, qty) }
            }
            runCatching { repo.bahanBaku.perbaruiHppDariResep(produk.id) }
            _menuTerpilihId.value = produk.id
            _produkTerpilih.value = repo.produk.ambil(produk.id) ?: produk
            _pesan.value = Pesan(R.string.hpp_tersimpan, galat = false)
        }
    }

    companion object {
        val Factory = pabrikVm { HitungHppViewModel(it) }
    }
}
