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
import com.pospintar.app.data.repository.HasilSimpanResep
import com.pospintar.app.util.AlasanTolakResep
import com.pospintar.app.ui.screens.auth.Pesan
import com.pospintar.app.util.idBaru
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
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
 * Satu baris rincian biaya (tenaga kerja atau overhead) untuk SELURUH jumlah produksi.
 * [uraian] kosong = baris hasil muat dari produk (layar memberi label default).
 * Rincian hanya hidup di draft; yang tersimpan ke produk hanya totalnya per porsi.
 */
data class BarisBiaya(val id: Long, val uraian: String, val nilai: Long)

/**
 * HPP & Bahan Baku (gabungan total, alur bahan dulu): layar ini dimulai dari
 * bahan — kelola master bahan (tambah/ubah/beli/nonaktifkan) + susun resep
 * draft — baru di akhir dikonfirmasi jadi produk (pilih menu yang sudah ada
 * atau buat menu baru, lalu Simpan). Guard rute memakai KELOLA_INVENTORI
 * (Owner/Manager).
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

    /** F5: true selama [simpanKeProduk] berjalan; tombol simpan layar HPP dinonaktifkan. */
    private val _sedangMenyimpan = MutableStateFlow(false)
    val sedangMenyimpan: StateFlow<Boolean> = _sedangMenyimpan.asStateFlow()

    /** Hasil jadi berapa porsi untuk 1x masak (hanya dipakai bila cara PER_BATCH). */
    private val _draftHasilBatch = MutableStateFlow(1)
    val draftHasilBatch: StateFlow<Int> = _draftHasilBatch.asStateFlow()

    /** Rincian biaya tenaga kerja untuk seluruh jumlah produksi. */
    private val _biayaTenaga = MutableStateFlow<List<BarisBiaya>>(emptyList())
    val biayaTenaga: StateFlow<List<BarisBiaya>> = _biayaTenaga.asStateFlow()

    /** Rincian biaya overhead (listrik, gas, kemasan, …) untuk seluruh jumlah produksi. */
    private val _biayaOverhead = MutableStateFlow<List<BarisBiaya>>(emptyList())
    val biayaOverhead: StateFlow<List<BarisBiaya>> = _biayaOverhead.asStateFlow()

    private var idBarisBerikut = 1L

    private val _pesan = MutableStateFlow<Pesan?>(null)
    val pesan: StateFlow<Pesan?> = _pesan.asStateFlow()
    fun pesanDitampilkan() { _pesan.value = null }

    private var menuAwalDimuat = false

    /**
     * Dibuka dari form produk ("Atur resep & HPP"): muat menu itu sekali saja,
     * supaya putar layar / recompose tidak menimpa draft yang sedang diedit.
     */
    fun pilihMenuAwal(productId: String) {
        if (menuAwalDimuat) return
        menuAwalDimuat = true
        pilihMenu(productId)
    }

    /** Tambah baris biaya; [tenaga] true = tenaga kerja, false = overhead. */
    fun tambahBiaya(tenaga: Boolean, uraian: String) {
        val baru = BarisBiaya(idBarisBerikut++, uraian, 0)
        if (tenaga) _biayaTenaga.value = _biayaTenaga.value + baru
        else _biayaOverhead.value = _biayaOverhead.value + baru
    }

    fun ubahBiaya(tenaga: Boolean, id: Long, uraian: String, nilai: Long) {
        val ubah = { daftar: List<BarisBiaya> ->
            daftar.map { if (it.id == id) it.copy(uraian = uraian, nilai = nilai.coerceAtLeast(0)) else it }
        }
        if (tenaga) _biayaTenaga.value = ubah(_biayaTenaga.value)
        else _biayaOverhead.value = ubah(_biayaOverhead.value)
    }

    fun hapusBiaya(tenaga: Boolean, id: Long) {
        if (tenaga) _biayaTenaga.value = _biayaTenaga.value.filterNot { it.id == id }
        else _biayaOverhead.value = _biayaOverhead.value.filterNot { it.id == id }
    }

    /** Satu baris biaya hasil muat (total produksi) bila nilainya > 0. */
    private fun barisMuat(nilaiTotal: Long): List<BarisBiaya> =
        if (nilaiTotal > 0) listOf(BarisBiaya(idBarisBerikut++, "", nilaiTotal)) else emptyList()

    /**
     * Pilih menu tujuan simpan (atau null = menu baru) lalu muat datanya ke draft.
     * Memilih menu yang sudah ada MEMUAT resep + biayanya ke draft — draft yang
     * sedang disusun diganti isinya (sama seperti pilih menu di layar lama).
     */
    fun pilihMenu(productId: String?) {
        _menuTerpilihId.value = productId
        muatDraft(productId)
    }

    /** Pemuatan draft yang sedang berjalan; dibatalkan bila menu lain dipilih. */
    private var muatJob: Job? = null

    /**
     * Muat resep + biaya menu ke draft; null = draft kosong baru.
     * Pemuatan sebelumnya dibatalkan, dan setelah tiap baca database dicek lagi bahwa
     * menu ini masih yang terpilih, supaya draft menu A tidak menimpa layar menu B.
     */
    private fun muatDraft(productId: String?) {
        muatJob?.cancel()
        muatJob = viewModelScope.launch {
            if (productId == null) {
                _produkTerpilih.value = null
                _draftBaris.value = emptyList()
                _draftCara.value = CaraHitungHpp.PER_PORSI
                _draftHasilBatch.value = 1
                _biayaTenaga.value = emptyList()
                _biayaOverhead.value = emptyList()
                return@launch
            }
            val produk = repo.produk.ambil(productId) ?: return@launch
            val resep = repo.bahanBaku.ambilResep(productId)
            if (_menuTerpilihId.value != productId) return@launch
            // Per porsi = jumlah produksi 1 (nilai hasilBatchPorsi lama diabaikan).
            val hasil = if (produk.caraHitungHpp == CaraHitungHpp.PER_BATCH) produk.hasilBatchPorsi.coerceAtLeast(1) else 1
            val overheadPorsi = produk.biayaOverhead.takeIf { it > 0 } ?: produk.biayaLain.coerceAtLeast(0)
            _biayaTenaga.value = barisMuat(produk.biayaTenagaKerja.coerceAtLeast(0) * hasil)
            _biayaOverhead.value = barisMuat(overheadPorsi * hasil)
            val baris = resep.map { r ->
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
     * Jumlah produksi (gaya spreadsheet HPP): semua jumlah bahan dan biaya di
     * layar adalah untuk SELURUH produksi ini; HPP per porsi = total ÷ jumlah.
     * 1 = per porsi (PER_PORSI), > 1 = per batch (PER_BATCH). Jumlah bahan
     * yang sudah diketik TIDAK diubah — yang berubah hanya pembaginya.
     */
    fun setJumlahProduksi(jumlah: Int) {
        val n = jumlah.coerceAtLeast(1)
        _draftHasilBatch.value = n
        _draftCara.value = if (n > 1) CaraHitungHpp.PER_BATCH else CaraHitungHpp.PER_PORSI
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
        // F5: tolak panggilan kedua selama simpan pertama berjalan (cegah menu ganda dari ketukan ganda).
        if (_sedangMenyimpan.value) return
        _sedangMenyimpan.value = true
        viewModelScope.launch {
            try {
                val baris = _draftBaris.value
                // Draft dan menu tujuan dibaca sekali di awal supaya keduanya selalu sepasang.
                val targetId = _menuTerpilihId.value
                if (muatJob?.isActive == true) {
                    // Draft di layar masih milik menu sebelumnya; jangan simpan ke menu yang baru dipilih.
                    _pesan.value = Pesan(R.string.hpp_masih_memuat)
                    return@launch
                }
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
                val produk: Product = if (targetId != null) {
                    val lama = repo.produk.ambil(targetId) ?: return@launch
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
                // Draft resep (qty tampil → qty per porsi). Produk + resep + HPP disimpan dalam
                // SATU transaksi: bahan tidak valid = tidak ada yang berubah.
                val qtyPerPorsi = baris.associate { b ->
                    b.bahanId to if (cara == CaraHitungHpp.PER_BATCH) b.qtyTampil / hasil else b.qtyTampil
                }
                val hasilSimpan = runCatching {
                    repo.bahanBaku.simpanResepLengkap(produk, qtyPerPorsi) { repo.produk.simpanProdukLengkap(it) }
                }.getOrNull()
                when (hasilSimpan) {
                    is HasilSimpanResep.Berhasil -> {
                        // Bila pengguna sudah pindah menu selama menyimpan, layar menu itu tidak ditimpa.
                        if (_menuTerpilihId.value == targetId) {
                            _menuTerpilihId.value = produk.id
                            _produkTerpilih.value = hasilSimpan.produk
                        }
                        _pesan.value = Pesan(R.string.hpp_tersimpan, galat = false)
                    }
                    is HasilSimpanResep.ResepDitolak -> _pesan.value = Pesan(
                        when (hasilSimpan.alasan) {
                            AlasanTolakResep.RESEP_KOSONG -> R.string.resep_kosong
                            AlasanTolakResep.QTY_TIDAK_VALID -> R.string.hpp_qty_tidak_valid
                            else -> R.string.hpp_bahan_tidak_tersedia
                        }
                    )
                    is HasilSimpanResep.ProdukDitolak -> _pesan.value = Pesan(
                        if (hasilSimpan.alasan == HasilSimpan.Alasan.NAMA_KOSONG) R.string.produk_nama_kosong
                        else R.string.produk_gagal
                    )
                    HasilSimpanResep.BukanMenu, null -> _pesan.value = Pesan(R.string.produk_gagal)
                }
            } finally {
                _sedangMenyimpan.value = false
            }
        }
    }

    companion object {
        val Factory = pabrikVm { HitungHppViewModel(it) }
    }
}
