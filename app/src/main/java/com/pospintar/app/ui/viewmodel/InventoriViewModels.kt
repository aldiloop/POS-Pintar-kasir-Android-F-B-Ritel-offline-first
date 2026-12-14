package com.pospintar.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospintar.app.AppContainer
import com.pospintar.app.R
import com.pospintar.app.data.Category
import com.pospintar.app.data.Product
import com.pospintar.app.data.StockMovement
import com.pospintar.app.data.TipeProduk
import com.pospintar.app.data.repository.HasilSimpan
import com.pospintar.app.ui.screens.auth.Pesan
import com.pospintar.app.util.RupiahFormatter
import com.pospintar.app.util.TanggalFormatter
import com.pospintar.app.util.idBaru
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Pesan kesalahan simpan produk/kategori dari [HasilSimpan.Alasan]. */
fun pesanHasilSimpan(hasil: HasilSimpan): Pesan? = when (hasil) {
    HasilSimpan.Berhasil -> null
    is HasilSimpan.Ditolak -> Pesan(
        when (hasil.alasan) {
            HasilSimpan.Alasan.BARCODE_DUPLIKAT -> R.string.produk_barcode_duplikat
            HasilSimpan.Alasan.NAMA_KOSONG -> R.string.produk_nama_kosong
            HasilSimpan.Alasan.HARGA_TIDAK_VALID -> R.string.produk_harga_tidak_valid
            HasilSimpan.Alasan.KATEGORI_MASIH_BERISI -> R.string.kategori_hapus_gagal
            else -> R.string.produk_gagal
        }
    )
}

/**
 * Inventori: produk, kategori, stok menipis (T14, R18–R20). Guard rute memakai
 * KELOLA_INVENTORI (Owner/Manager); kasir hanya membaca lewat layar kasir.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ProdukViewModel(private val container: AppContainer) : ViewModel() {
    private val repo = container.repositori
    private val settings = container.settingsStore

    private val outletId = settings.outletAktifId

    private val _percobaanUlang = MutableStateFlow(0)

    /**
     * True bila daftar produk gagal dimuat (DB/IO). Layar Produk menampilkan keadaan galat
     * dengan tombol "Coba lagi" (design fresh Produk "galat"), bukan daftar kosong yang menyesatkan.
     */
    private val _galat = MutableStateFlow(false)
    val galat: StateFlow<Boolean> = _galat.asStateFlow()

    val produk: StateFlow<List<Product>> = _percobaanUlang
        .flatMapLatest {
            outletId.flatMapLatest { id ->
                if (id == null) flowOf(emptyList()) else repo.produk.observeProdukAktif(id)
            }.onEach { _galat.value = false }
                .catch { e ->
                    if (e is kotlinx.coroutines.CancellationException) throw e
                    _galat.value = true
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Tombol "Coba lagi" pada keadaan galat: mulai ulang aliran produk dari Room. */
    fun cobaLagi() {
        _galat.value = false
        _percobaanUlang.value++
    }

    val kategori: StateFlow<List<Category>> = outletId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.produk.observeKategori(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val stokMenipis: StateFlow<List<Product>> = outletId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.produk.observeStokMenipis(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Daftar supplier outlet aktif — untuk pemilih supplier "Buat PO" dari stok menipis (T15.4). */
    val supplier: StateFlow<List<com.pospintar.app.data.Supplier>> = outletId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.pembelian.observeSupplier(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _riwayatStok = MutableStateFlow<List<StockMovement>>(emptyList())
    val riwayatStok: StateFlow<List<StockMovement>> = _riwayatStok.asStateFlow()

    /**
     * True sampai daftar produk pertama kali datang dari Room. Dipakai skeleton daftar Produk
     * (design fresh Produk "loading skeleton") supaya layar tidak sempat tampil "kosong".
     */
    private val _dimuat = MutableStateFlow(false)
    val dimuat: StateFlow<Boolean> = _dimuat.asStateFlow()
    init {
        viewModelScope.launch { produk.first(); _dimuat.value = true }
    }

    private val _pesan = MutableStateFlow<Pesan?>(null)
    val pesan: StateFlow<Pesan?> = _pesan.asStateFlow()
    fun pesanDitampilkan() { _pesan.value = null }

    /** F5: true selama [simpanProduk] berjalan; tombol Simpan form produk dinonaktifkan. */
    private val _sedangMenyimpan = MutableStateFlow(false)
    val sedangMenyimpan: StateFlow<Boolean> = _sedangMenyimpan.asStateFlow()

    fun muatRiwayatStok(productId: String) {
        viewModelScope.launch {
            repo.inventory.observeRiwayat(productId).collect { _riwayatStok.value = it }
        }
    }

    /**
     * Simpan produk baru atau ubah yang sudah ada (T14.2, R18-AC2/AC3).
     * Mengembalikan false bila ditolak karena simpan sebelumnya masih berjalan (F5);
     * pemanggil tidak boleh menutup form agar isian tidak hilang.
     */
    fun simpanProduk(
        ada: Product?,
        nama: String,
        hargaJual: Long,
        hpp: Long,
        stok: Int,
        stokMinimum: Int,
        barcode: String?,
        sku: String?,
        categoryId: String?,
        tipe: TipeProduk,
        lacakStok: Boolean,
        biayaLain: Long,
        /** Dipanggil dengan id produk bila tersimpan (mis. lanjut ke layar resep & HPP). */
        setelahTersimpan: ((String) -> Unit)? = null,
    ): Boolean {
        // F5: tolak panggilan kedua selama simpan pertama berjalan (cegah produk ganda dari ketukan ganda).
        if (_sedangMenyimpan.value) {
            _pesan.value = Pesan(R.string.produk_sedang_menyimpan)
            return false
        }
        _sedangMenyimpan.value = true
        viewModelScope.launch {
            try {
                simpanProdukInti(
                    ada, nama, hargaJual, hpp, stok, stokMinimum, barcode, sku,
                    categoryId, tipe, lacakStok, biayaLain, setelahTersimpan,
                )
            } finally {
                _sedangMenyimpan.value = false
            }
        }
        return true
    }

    private suspend fun simpanProdukInti(
        ada: Product?,
        nama: String,
        hargaJual: Long,
        hpp: Long,
        stok: Int,
        stokMinimum: Int,
        barcode: String?,
        sku: String?,
        categoryId: String?,
        tipe: TipeProduk,
        lacakStok: Boolean,
        biayaLain: Long,
        setelahTersimpan: ((String) -> Unit)?,
    ) {
        val outlet = settings.outletAktifId.first()
            ?: container.repositori.db.outletDao().ambilPertama()?.id ?: return
        // Product.categoryId non-null: tanpa kategori dipilih, pakai kategori pertama,
        // atau buat kategori "Umum" bila belum ada (T14.2).
        val katId = categoryId ?: run {
            val daftar = repo.produk.observeKategori(outlet).first()
            daftar.firstOrNull { it.nama.equals("Umum", ignoreCase = true) }?.id
                ?: daftar.firstOrNull()?.id
                ?: run {
                    val t = System.currentTimeMillis()
                    val baru = Category(id = idBaru(), outletId = outlet, nama = "Umum", urutan = 1, createdAt = t, updatedAt = t)
                    repo.produk.simpanKategori(baru)
                    baru.id
                }
        }
        val produk = (ada ?: Product(
            id = idBaru(), outletId = outlet, categoryId = katId,
            nama = "", hargaJual = 0, hpp = 0, stokAwal = stok, stok = stok,
            createdAt = System.currentTimeMillis(), updatedAt = System.currentTimeMillis(),
        )).copy(
            nama = nama.trim(), hargaJual = hargaJual, hpp = hpp, biayaLain = biayaLain,
            // Overhead kanonik (v5) dicerminkan dari biayaLain: satu arti, lihat Product.
            biayaOverhead = biayaLain,
            stok = stok,
            stokMinimum = stokMinimum, barcode = barcode?.trim()?.takeIf { it.isNotEmpty() },
            sku = sku?.trim()?.takeIf { it.isNotEmpty() }, categoryId = katId,
            tipe = tipe, lacakStok = lacakStok,
            updatedAt = System.currentTimeMillis(),
        )
        var hasil = runCatching { repo.produk.simpanProdukLengkap(produk) }
            .getOrElse { HasilSimpan.Ditolak(HasilSimpan.Alasan.HARGA_TIDAK_VALID) }
        // H-05: stok produk lama tidak ditimpa oleh simpan. Bila pengguna mengubah angka stok
        // di form, catat sebagai penyesuaian stok (mutasi ADJUSTMENT + audit).
        if (hasil == HasilSimpan.Berhasil && ada != null && lacakStok && stok != ada.stok) {
            hasil = runCatching {
                repo.inventory.sesuaikanStok(
                    ada.id, stok, com.pospintar.app.data.repository.InventoryRepository.ALASAN_EDIT_FORM_PRODUK,
                    container.sessionManager.sesi.value?.userId,
                )
            }.getOrElse { HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN) }
        }
        // Menu ber-resep: HPP dari resep menang atas isian manual di form.
        if (hasil == HasilSimpan.Berhasil && tipe == TipeProduk.MENU) {
            runCatching { repo.bahanBaku.perbaruiHppDariResep(produk.id) }
        }
        _pesan.value = pesanHasilSimpan(hasil) ?: Pesan(R.string.produk_tersimpan, galat = false)
        if (hasil == HasilSimpan.Berhasil) setelahTersimpan?.invoke(produk.id)
    }

    /** Arsipkan produk (nonaktif) — riwayat tetap ada (T14.1, R18-AC1). */
    /** Mode usaha: grosir & satuan besar hanya tampil di mode Ritel/Toko (R47-AC2). */
    val mode: StateFlow<com.pospintar.app.data.ModeUsaha> = settings.mode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), com.pospintar.app.data.ModeUsaha.RETAIL)

    suspend fun tierProduk(productId: String): List<com.pospintar.app.util.HargaGrosir.Tier> =
        runCatching { repo.toko.tierProduk(productId).map { com.pospintar.app.util.HargaGrosir.Tier(it.minQty, it.hargaGrosir) } }
            .getOrDefault(emptyList())

    fun simpanGrosir(
        produk: Product, satuanDasar: String?, satuanBesar: String?, isi: Int, hargaBesar: Long,
        tier: List<com.pospintar.app.util.HargaGrosir.Tier>,
    ) {
        viewModelScope.launch {
            val hasil = runCatching { repo.toko.simpanGrosir(produk.id, satuanDasar, satuanBesar, isi, hargaBesar, tier) }
                .getOrElse { HasilSimpan.Ditolak(HasilSimpan.Alasan.HARGA_TIDAK_VALID) }
            _pesan.value = if (hasil == HasilSimpan.Berhasil) Pesan(R.string.grosir_tersimpan, galat = false) else Pesan(R.string.grosir_tidak_valid)
        }
    }

    suspend fun isianModifier(productId: String): List<com.pospintar.app.data.repository.IsianGrupModifier> =
        runCatching {
            repo.toko.modifierProduk(productId).map { g ->
                com.pospintar.app.data.repository.IsianGrupModifier(g.grup.nama, g.grup.wajib, g.grup.maksPilih, g.opsi.map { it.nama to it.tambahanHarga })
            }
        }.getOrDefault(emptyList())

    fun simpanModifier(produk: Product, isian: List<com.pospintar.app.data.repository.IsianGrupModifier>) {
        viewModelScope.launch {
            val h = runCatching { repo.toko.simpanModifier(produk.id, isian) }.getOrElse { HasilSimpan.Ditolak(HasilSimpan.Alasan.HARGA_TIDAK_VALID) }
            _pesan.value = if (h == HasilSimpan.Berhasil) Pesan(R.string.modifier_tersimpan, galat = false) else Pesan(R.string.modifier_tidak_valid)
        }
    }

    /** Simpan nama file foto (sudah dikompres layar) atau null untuk hapus (R48-AC1). */
    fun aturFoto(produk: Product, nama: String?) {
        viewModelScope.launch {
            val h = runCatching { repo.toko.aturFoto(produk.id, nama) }.getOrElse { HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN) }
            _pesan.value = if (h == HasilSimpan.Berhasil) Pesan(R.string.foto_tersimpan, galat = false) else Pesan(R.string.foto_gagal)
        }
    }

    fun simpanKonsinyasi(produk: Product, aktif: Boolean, penitip: String?, hargaSetor: Long) {
        viewModelScope.launch {
            val hasil = runCatching { repo.toko.simpanKonsinyasi(produk.id, aktif, penitip, hargaSetor) }
                .getOrElse { HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN) }
            _pesan.value = if (hasil == HasilSimpan.Berhasil) Pesan(R.string.konsinyasi_tersimpan, galat = false) else Pesan(R.string.konsinyasi_tidak_valid)
        }
    }

    /** Tandai/lepas produk favorit untuk baris "Favorit" kasir (R46-AC3). */
    fun aturFavorit(produk: Product, favorit: Boolean) {
        viewModelScope.launch {
            val hasil = runCatching { repo.produk.aturFavorit(produk.id, favorit) }
                .getOrElse { HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN) }
            _pesan.value = pesanHasilSimpan(hasil)
                ?: Pesan(if (favorit) R.string.produk_favorit_ditambah else R.string.produk_favorit_dihapus, galat = false)
        }
    }

    fun arsipkanProduk(produk: Product) {
        viewModelScope.launch {
            val hasil = runCatching { repo.produk.nonaktifkanProduk(produk) }
                .getOrElse { HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN) }
            _pesan.value = pesanHasilSimpan(hasil) ?: Pesan(R.string.produk_tersimpan, galat = false)
        }
    }

    /** Hapus permanen bila belum pernah terjual; bila sudah, diarsipkan (T14.1). */
    fun hapusProduk(produk: Product) {
        viewModelScope.launch {
            val hasil = runCatching { repo.produk.hapusProduk(produk) }
                .getOrElse { HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN) }
            _pesan.value = pesanHasilSimpan(hasil) ?: Pesan(R.string.produk_tersimpan, galat = false)
        }
    }

    /** Penyesuaian stok dengan alasan wajib (T14.5, R19-AC4). */
    fun sesuaikanStok(productId: String, stokBaru: Int, alasan: String, userId: String?) {
        viewModelScope.launch {
            val hasil = runCatching { repo.inventory.sesuaikanStok(productId, stokBaru, alasan, userId) }
                .getOrElse { HasilSimpan.Ditolak(HasilSimpan.Alasan.ALASAN_WAJIB) }
            _pesan.value = when (hasil) {
                HasilSimpan.Berhasil -> Pesan(R.string.produk_stok_tersimpan, galat = false)
                is HasilSimpan.Ditolak -> Pesan(
                    if (hasil.alasan == HasilSimpan.Alasan.ALASAN_WAJIB) R.string.produk_alasan_kosong
                    else R.string.produk_gagal
                )
            }
        }
    }

    fun simpanKategori(nama: String) {
        viewModelScope.launch {
            val outlet = settings.outletAktifId.first()
                ?: container.repositori.db.outletDao().ambilPertama()?.id ?: return@launch
            if (nama.isBlank()) {
                _pesan.value = Pesan(R.string.produk_nama_kosong)
                return@launch
            }
            val urutan = (kategori.value.maxOfOrNull { it.urutan } ?: 0) + 1
            val t = System.currentTimeMillis()
            repo.produk.simpanKategori(
                Category(id = idBaru(), outletId = outlet, nama = nama.trim(), urutan = urutan, createdAt = t, updatedAt = t)
            )
            _pesan.value = Pesan(R.string.kategori_tersimpan, galat = false)
        }
    }

    fun hapusKategori(kategori: Category) {
        viewModelScope.launch {
            val hasil = runCatching { repo.produk.hapusKategori(kategori) }
                .getOrElse { HasilSimpan.Ditolak(HasilSimpan.Alasan.KATEGORI_MASIH_BERISI) }
            _pesan.value = pesanHasilSimpan(hasil) ?: Pesan(R.string.kategori_tersimpan, galat = false)
        }
    }

    fun geserKategori(kategori: Category, naik: Boolean) {
        viewModelScope.launch { repo.produk.geserKategori(kategori, naik) }
    }

    /** Buat PO DRAFT dari stok menipis ke supplier (T14.6 + T15.4, R20-AC3). */
    fun buatPoDariStokMenipis(supplierId: String) {
        viewModelScope.launch {
            val outlet = settings.outletAktifId.first() ?: return@launch
            val hasil = runCatching { repo.pembelian.buatPoDariStokMenipis(outlet, supplierId) }
                .getOrElse { HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN) }
            _pesan.value = pesanHasilSimpan(hasil) ?: Pesan(R.string.po_buat, galat = false)
        }
    }

    companion object {
        val Factory = pabrikVm { ProdukViewModel(it) }
    }
}

/**
 * Supplier & Purchase Order (T15, R20–R21). Guard rute memakai KELOLA_INVENTORI.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PembelianViewModel(private val container: AppContainer) : ViewModel() {
    private val repo = container.repositori
    private val settings = container.settingsStore

    val supplier: StateFlow<List<com.pospintar.app.data.Supplier>> = settings.outletAktifId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.pembelian.observeSupplier(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val po: StateFlow<List<com.pospintar.app.data.PurchaseOrder>> = settings.outletAktifId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.pembelian.observePo(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _pesan = MutableStateFlow<Pesan?>(null)
    val pesan: StateFlow<Pesan?> = _pesan.asStateFlow()
    fun pesanDitampilkan() { _pesan.value = null }

    fun simpanSupplier(nama: String, telepon: String?, alamat: String?) {
        viewModelScope.launch {
            val outlet = settings.outletAktifId.first() ?: return@launch
            val t = System.currentTimeMillis()
            val hasil = runCatching {
                repo.pembelian.simpanSupplier(
                    com.pospintar.app.data.Supplier(
                        id = idBaru(), outletId = outlet, nama = nama.trim(),
                        telepon = telepon?.trim()?.takeIf { it.isNotEmpty() },
                        alamat = alamat?.trim()?.takeIf { it.isNotEmpty() },
                        createdAt = t, updatedAt = t,
                    )
                )
            }.getOrElse { HasilSimpan.Ditolak(HasilSimpan.Alasan.NAMA_KOSONG) }
            _pesan.value = pesanHasilSimpan(hasil) ?: Pesan(R.string.supplier_tersimpan, galat = false)
        }
    }

    fun hapusSupplier(supplierId: String) {
        viewModelScope.launch {
            val hasil = runCatching { repo.pembelian.hapusSupplier(supplierId) }
                .getOrElse { HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN) }
            _pesan.value = pesanHasilSimpan(hasil) ?: Pesan(R.string.supplier_tersimpan, galat = false)
        }
    }

    /** Buat PO DRAFT (T15.2); [baris] = (productId, qty, hargaBeli). */
    fun buatPo(supplierId: String, baris: List<Triple<String, Int, Long>>, catatan: String?) {
        viewModelScope.launch {
            val outlet = settings.outletAktifId.first() ?: return@launch
            val hasil = runCatching { repo.pembelian.buatPo(outlet, supplierId, baris, catatan) }
                .getOrElse { HasilSimpan.Ditolak(HasilSimpan.Alasan.HARGA_TIDAK_VALID) }
            _pesan.value = pesanHasilSimpan(hasil) ?: Pesan(R.string.po_buat, galat = false)
        }
    }

    fun tandaiDipesan(poId: String) {
        viewModelScope.launch {
            repo.pembelian.ubahStatusPo(poId, com.pospintar.app.data.StatusPo.ORDERED)
        }
    }

    fun batalkanPo(poId: String) {
        viewModelScope.launch {
            repo.pembelian.ubahStatusPo(poId, com.pospintar.app.data.StatusPo.CANCELLED)
        }
    }

    /** Terima barang (T15.3): stok bertambah atomik, opsional bayar + perbarui HPP. */
    fun terimaBarang(poId: String, qtyDiterima: Map<String, Int>, perbaruiHpp: Boolean, bayar: Boolean) {
        viewModelScope.launch {
            val userId = container.sessionManager.sesi.value?.userId
            val hasil = runCatching {
                repo.pembelian.terimaBarang(poId, qtyDiterima, perbaruiHpp, bayar, userId)
            }.getOrElse { HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN) }
            _pesan.value = when (hasil) {
                HasilSimpan.Berhasil -> Pesan(R.string.po_diterima, galat = false)
                is HasilSimpan.Ditolak -> Pesan(R.string.po_gagal)
            }
        }
    }

    /**
     * Teks PO untuk dibagikan lewat share sheet (T15.4): supplier, tanggal, status, baris
     * item + total. Bukan file — cukup dikirim ke WhatsApp supplier.
     */
    suspend fun teksPo(poId: String): String {
        val po = repo.pembelian.ambilPo(poId) ?: return ""
        val namaSupplier = supplier.value.firstOrNull { it.id == po.supplierId }?.nama ?: po.supplierId
        val sb = StringBuilder()
        sb.appendLine("Purchase Order — POS Pintar")
        sb.appendLine("Supplier: $namaSupplier")
        sb.appendLine("Tanggal: " + TanggalFormatter.tanggal(po.tanggal))
        sb.appendLine("Status: " + po.status.name)
        for (item in repo.pembelian.ambilItemPo(poId)) {
            val nama = repo.produk.ambil(item.productId)?.nama ?: item.productId
            sb.appendLine("- $nama × ${item.qtyPesan} @ ${RupiahFormatter.format(item.hargaBeli)}")
        }
        sb.appendLine("Total: " + RupiahFormatter.format(po.total))
        return sb.toString().trimEnd()
    }

    companion object {
        val Factory = pabrikVm { PembelianViewModel(it) }
    }
}
