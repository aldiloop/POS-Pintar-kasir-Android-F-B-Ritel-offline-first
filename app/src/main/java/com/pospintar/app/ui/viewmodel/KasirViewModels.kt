package com.pospintar.app.ui.viewmodel

import com.pospintar.app.util.PriceCalculator
import com.pospintar.app.util.idBaru
import com.pospintar.app.data.repository.HasilSimpan
import com.pospintar.app.data.repository.HasilKasbon
import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospintar.app.AppContainer
import com.pospintar.app.R
import com.pospintar.app.data.AuditLog
import com.pospintar.app.data.Category
import com.pospintar.app.data.Customer
import com.pospintar.app.data.Keputusan
import com.pospintar.app.data.MetodeBayar
import com.pospintar.app.data.Order
import com.pospintar.app.data.OrderItem
import com.pospintar.app.data.Payment
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Permission
import com.pospintar.app.data.Product
import com.pospintar.app.data.RoleGuard
import com.pospintar.app.data.StatusOrder
import com.pospintar.app.data.dao.RingkasanDitahan
import com.pospintar.app.data.repository.HasilBayarSebagian
import com.pospintar.app.data.repository.HasilCheckout
import com.pospintar.app.data.repository.HasilKeranjang
import com.pospintar.app.data.repository.HasilManual
import com.pospintar.app.data.repository.HasilVoidRetur
import com.pospintar.app.data.repository.ManualInput
import com.pospintar.app.data.repository.LabelStruk
import com.pospintar.app.printer.AlasanGagalCetak
import com.pospintar.app.printer.DataStruk
import com.pospintar.app.printer.HasilCetak
import com.pospintar.app.printer.ReceiptRenderer
import com.pospintar.app.ui.screens.auth.Pesan
import com.pospintar.app.util.RupiahFormatter
import com.pospintar.app.util.formatJumlah
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private val BERBAGI = SharingStarted.WhileSubscribed(5_000)

/** Jeda debounce pencarian katalog (R5-AC3, T6.3). */
const val DEBOUNCE_CARI_MS = 300L

/** Pesan "Printer tidak terhubung…" dan sejenisnya untuk [AlasanGagalCetak] (R42-AC7). */
fun pesanGagalCetak(a: AlasanGagalCetak): Pesan = when (a) {
    AlasanGagalCetak.BELUM_DIPILIH -> Pesan(R.string.cetak_gagal_belum_dipilih)
    AlasanGagalCetak.IZIN_DITOLAK -> Pesan(R.string.cetak_gagal_izin)
    AlasanGagalCetak.TANPA_BLUETOOTH -> Pesan(R.string.cetak_gagal_tanpa_bluetooth)
    AlasanGagalCetak.BLUETOOTH_MATI, AlasanGagalCetak.KONEKSI_GAGAL -> Pesan(R.string.cetak_gagal_umum)
}

// ============================================================================ Katalog (T6)

/**
 * Katalog kasir (T6.1–T6.4, R5): filter kategori, pencarian nama/SKU/barcode dengan debounce
 * 300 ms (query Room LIKE ber-index), stok diperbarui otomatis lewat Flow Room (R19-AC3).
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class KatalogViewModel(container: AppContainer) : ViewModel() {
    private val repo = container.repositori
    private val outletId = container.settingsStore.outletAktifId

    private val _kata = MutableStateFlow("")
    val kata: StateFlow<String> = _kata.asStateFlow()

    private val _kategoriTerpilih = MutableStateFlow<String?>(null)
    /** null = chip "Semua". */
    val kategoriTerpilih: StateFlow<String?> = _kategoriTerpilih.asStateFlow()

    val kategori: StateFlow<List<Category>> = outletId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.produk.observeKategori(id) }
        .stateIn(viewModelScope, BERBAGI, emptyList())

    private val kataTenang = _kata
        .debounce { if (it.isBlank()) 0L else DEBOUNCE_CARI_MS }
        .map { it.trim() }
        .distinctUntilChanged()

    val produk: StateFlow<List<Product>> = combine(outletId, _kategoriTerpilih, kataTenang) { id, kat, kata -> Triple(id, kat, kata) }
        .flatMapLatest { (id, kat, kata) ->
            when {
                id == null -> flowOf(emptyList())
                kata.isNotEmpty() -> repo.produk.cari(id, kata).map { l -> if (kat == null) l else l.filter { it.categoryId == kat } }
                kat == null -> repo.produk.observeProdukAktif(id)
                else -> repo.produk.observeProdukPerKategori(id, kat)
            }
        }
        .stateIn(viewModelScope, BERBAGI, emptyList())

    /**
     * Slot badge "B1G1" (T6.4). Sengaja selalu kosong sampai promo B1G1 diaktifkan di T20;
     * T20 mengganti sumbernya dengan id produk yang punya promo berlaku.
     */
    val produkB1g1: StateFlow<Set<String>> = MutableStateFlow(emptySet<String>()).asStateFlow()

    /** Mode usaha: tombol satuan besar (dus) hanya di mode Ritel (R47-AC2). */
    val mode: StateFlow<com.pospintar.app.data.ModeUsaha> = container.settingsStore.mode
        .stateIn(viewModelScope, BERBAGI, com.pospintar.app.data.ModeUsaha.RETAIL)

    /** Nama toko untuk header kasir (hanya tampilan). */
    val namaOutlet: StateFlow<String?> = outletId
        .flatMapLatest { id -> if (id == null) flowOf(null) else repo.outlet.observe(id).map { it?.nama } }
        .stateIn(viewModelScope, BERBAGI, null)

    /** Apakah kasir yang login punya shift terbuka; hanya untuk chip header, tidak memblokir apa pun. */
    val shiftTerbuka: StateFlow<Boolean> = combine(outletId, container.sessionManager.sesi) { o, u -> o to u?.userId }
        .flatMapLatest { (o, u) -> if (o == null || u == null) flowOf(false) else repo.shift.observeShiftTerbuka(o, u).map { it != null } }
        .stateIn(viewModelScope, BERBAGI, false)

    /** Baris "Favorit" di atas grid kasir (R46-AC3). */
    val favorit: StateFlow<List<Product>> = outletId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.produk.observeFavorit(id) }
        .stateIn(viewModelScope, BERBAGI, emptyList())

    fun ubahKata(k: String) {
        _kata.value = k.take(60)
    }

    fun pilihKategori(id: String?) {
        _kategoriTerpilih.value = id
    }

    companion object {
        val Factory = pabrikVm { KatalogViewModel(it) }
    }
}

/** Cetak tiket dapur (R48-AC1) untuk [order] + [item]; hasil berupa pesan untuk UI. */
internal suspend fun cetakTiketDapurUntuk(container: AppContainer, order: Order, item: List<OrderItem>): Pesan {
    val repo = container.repositori
    val outlet = repo.outlet.ambil(order.outletId)
    val meja = order.tableId?.let { repo.db.mejaDao().ambil(it)?.nomor }
    val judul = listOfNotNull(meja?.let { "Meja $it" }, order.label, order.nomorStruk).joinToString(" • ").ifEmpty { null }
    val elemen = com.pospintar.app.printer.TiketDapur.elemen(
        outlet?.nama ?: "", judul, com.pospintar.app.util.TanggalFormatter.tanggalJam(System.currentTimeMillis()),
        com.pospintar.app.printer.TiketDapur.dariItem(item),
    )
    return when (val h = runCatching { container.layananCetak.cetakElemen(elemen) }.getOrDefault(HasilCetak.Gagal(AlasanGagalCetak.KONEKSI_GAGAL))) {
        HasilCetak.Berhasil -> Pesan(R.string.tiket_dapur_tercetak, galat = false)
        is HasilCetak.Gagal -> pesanGagalCetak(h.alasan)
    }
}

// ============================================================================ Keranjang & hold (T8)

/** Hasil scan untuk layar scan (T7.3, T7.4). */
sealed interface HasilScan {
    data class Ditambahkan(val nama: String) : HasilScan
    data class TidakDikenal(val kode: String) : HasilScan
    data class Ditolak(val pesan: Pesan) : HasilScan
}

/**
 * Keranjang berbasis Order OPEN di Room (T8.1): isi keranjang bertahan walau proses dimatikan
 * paksa karena selalu dibaca ulang dari database. Juga mengelola transaksi ditahan (T8.5).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CartViewModel(private val container: AppContainer) : ViewModel() {
    private val repo = container.repositori
    private val settings = container.settingsStore
    private val sesi = container.sessionManager

    val peran: StateFlow<Peran?> = sesi.peranAktif

    val keranjang: StateFlow<Order?> = combine(settings.outletAktifId, sesi.sesi) { o, s -> o to s?.userId }
        .distinctUntilChanged()
        .flatMapLatest { (o, u) -> if (o == null || u == null) flowOf(null) else repo.kasir.observeKeranjangAktif(o, u) }
        .stateIn(viewModelScope, BERBAGI, null)

    val item: StateFlow<List<OrderItem>> = keranjang.map { it?.id }.distinctUntilChanged()
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.kasir.observeItem(id) }
        .stateIn(viewModelScope, BERBAGI, emptyList())

    val ditahan: StateFlow<List<RingkasanDitahan>> = settings.outletAktifId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.kasir.observeDitahan(id) }
        .stateIn(viewModelScope, BERBAGI, emptyList())

    private val _pesan = MutableStateFlow<Pesan?>(null)
    val pesan: StateFlow<Pesan?> = _pesan.asStateFlow()

    /** Id transaksi ditahan yang menunggu keputusan "tahan keranjang aktif dulu?" (R8-AC3). */
    private val _tawarTahan = MutableStateFlow<String?>(null)
    val tawarTahan: StateFlow<String?> = _tawarTahan.asStateFlow()

    /** true sekali setelah "Lanjutkan" berhasil; layar kembali ke keranjang. */
    private val _dilanjutkan = MutableStateFlow(false)
    val dilanjutkan: StateFlow<Boolean> = _dilanjutkan.asStateFlow()

    private suspend fun konteks(): Pair<String, String>? {
        val o = settings.outletAktifId.first() ?: return null
        val u = sesi.sesi.value?.userId ?: return null
        return o to u
    }

    private fun jalankan(blok: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                blok()
            } catch (e: Exception) {
                _pesan.value = Pesan(R.string.galat_umum)
            }
        }
    }

    private fun tanganiHasil(h: HasilKeranjang) {
        _pesan.value = pesanKeranjang(h)
    }

    /** Mode usaha: modifier & tiket dapur hanya di mode F&B (R48-AC1). */
    val mode: StateFlow<com.pospintar.app.data.ModeUsaha> = settings.mode
        .stateIn(viewModelScope, BERBAGI, com.pospintar.app.data.ModeUsaha.RETAIL)

    /** Id produk yang punya modifier; ketuk produk ini membuka bottom sheet modifier. */
    val produkBermodifier: StateFlow<Set<String>> = settings.outletAktifId
        .flatMapLatest { o -> if (o == null) flowOf(emptyList()) else repo.toko.observeProdukBermodifier(o) }
        .map { it.toSet() }
        .stateIn(viewModelScope, BERBAGI, emptySet())

    suspend fun modifierProduk(productId: String): List<com.pospintar.app.util.PilihModifier.Grup> =
        runCatching {
            repo.toko.modifierProduk(productId).map { g ->
                com.pospintar.app.util.PilihModifier.Grup(
                    g.grup.id, g.grup.nama, g.grup.wajib, g.grup.maksPilih,
                    g.opsi.map { com.pospintar.app.util.PilihModifier.Opsi(it.id, it.nama, it.tambahanHarga) },
                )
            }
        }.getOrDefault(emptyList())

    fun tambahDenganModifier(p: Product, modifier: com.pospintar.app.util.PilihModifier.Hasil?, jumlah: Int) = jalankan {
        val (o, u) = konteks() ?: return@jalankan
        tanganiHasil(repo.kasir.keranjang.tambahProduk(o, u, p.id, settings.izinkanStokMinus.first(), jumlah = jumlah, modifier = modifier))
    }

    /** Barcode gun HID (R48-AC4): tambah langsung dan tampilkan hasilnya. */
    fun tambahBarcodeHid(kode: String) = jalankan {
        _pesan.value = when (val h = tambahBarcode(kode)) {
            is HasilScan.Ditambahkan -> Pesan(R.string.hid_ditambahkan, h.nama, galat = false)
            is HasilScan.TidakDikenal -> Pesan(R.string.hid_tidak_dikenal, h.kode)
            is HasilScan.Ditolak -> h.pesan
        }
    }

    /** Tiket dapur untuk keranjang aktif (konfirmasi pesanan, R48-AC1). */
    fun cetakTiketDapur() = jalankan {
        val o = keranjang.value ?: return@jalankan
        _pesan.value = cetakTiketDapurUntuk(container, o, item.value)
    }

    fun tambah(p: Product, satuanBesar: Boolean = false) = jalankan {
        val (o, u) = konteks() ?: return@jalankan
        tanganiHasil(repo.kasir.keranjang.tambahProduk(o, u, p.id, settings.izinkanStokMinus.first(), satuanBesar = satuanBesar))
    }

    /** Item cepat / non-SKU: nama + harga manual tanpa produk katalog (R46-AC2). */
    fun tambahItemCepat(nama: String, harga: Long, qty: Int) = jalankan {
        val (o, u) = konteks() ?: return@jalankan
        val h = repo.kasir.keranjang.tambahItemCepat(o, u, nama, harga, qty)
        _pesan.value = if (h is HasilKeranjang.Berhasil) Pesan(R.string.item_cepat_ditambah, nama, galat = false) else pesanKeranjang(h)
    }

    /** Tambah lewat barcode (scan kamera atau input manual, R6-AC3/AC5). */
    suspend fun tambahBarcode(kode: String): HasilScan {
        val (o, u) = konteks() ?: return HasilScan.Ditolak(Pesan(R.string.galat_umum))
        val p = repo.kasir.ambilProdukByBarcode(o, kode) ?: return HasilScan.TidakDikenal(kode)
        return when (val h = repo.kasir.keranjang.tambahProduk(o, u, p.id, settings.izinkanStokMinus.first())) {
            is HasilKeranjang.Berhasil -> HasilScan.Ditambahkan(p.nama)
            HasilKeranjang.ProdukTidakTersedia -> HasilScan.TidakDikenal(kode)
            else -> HasilScan.Ditolak(pesanKeranjang(h) ?: Pesan(R.string.galat_umum))
        }
    }

    fun ubahQty(i: OrderItem, qty: Int) = jalankan {
        tanganiHasil(repo.kasir.keranjang.ubahQty(i.id, i.orderId, qty, settings.izinkanStokMinus.first()))
    }

    fun hapus(i: OrderItem) = jalankan { tanganiHasil(repo.kasir.keranjang.hapusItem(i.id, i.orderId)) }

    fun ubahCatatan(i: OrderItem, catatan: String) = jalankan {
        tanganiHasil(repo.kasir.keranjang.ubahCatatan(i.id, i.orderId, catatan))
    }

    fun tahan(label: String?) = jalankan {
        val id = keranjang.value?.id ?: return@jalankan
        val h = repo.kasir.keranjang.tahan(id, label)
        _pesan.value = if (h is HasilKeranjang.Berhasil) Pesan(R.string.kasir_ditahan, galat = false) else pesanKeranjang(h)
    }

    fun lanjutkan(heldId: String, tahanAktif: Boolean = false) = jalankan {
        val (o, u) = konteks() ?: return@jalankan
        _tawarTahan.value = null
        when (val h = repo.kasir.keranjang.lanjutkan(heldId, o, u, tahanAktif)) {
            HasilKeranjang.PerluTahanKeranjangAktif -> { _tawarTahan.value = heldId }
            is HasilKeranjang.Berhasil -> { _dilanjutkan.value = true }
            else -> { tanganiHasil(h) }
        }
    }

    fun batalLanjutkan() {
        _tawarTahan.value = null
    }

    fun dilanjutkanDitangani() {
        _dilanjutkan.value = false
    }

    /**
     * C3: periksa dulu apakah transaksi ditahan boleh dihapus sebelum layar menampilkan
     * "Pesanan dibatalkan" + Urungkan. Bila ditolak (mis. sudah ada pembayaran) pesan galat
     * langsung tampil dan [onBoleh] tidak dipanggil.
     */
    fun mintaHapusDitahan(heldId: String, onBoleh: () -> Unit) = jalankan {
        if (!RoleGuard.boleh(sesi.peranAktif.value, Permission.TRANSAKSI)) return@jalankan
        when (val h = repo.kasir.keranjang.cekHapusDitahan(heldId)) {
            null -> onBoleh()
            else -> { _pesan.value = pesanKeranjang(h) }
        }
    }

    /** Hapus transaksi ditahan (status VOID) + AuditLog dengan nama pengguna (R8-AC4). */
    fun hapusDitahan(heldId: String) {
        val u = sesi.sesi.value?.userId ?: return
        if (!RoleGuard.boleh(sesi.peranAktif.value, Permission.TRANSAKSI)) return
        // Scope proses: pembatalan yang dikonfirmasi saat layar ditutup (jeda "Urungkan") tetap tersimpan.
        container.appScope.launch {
            val h = runCatching { repo.kasir.keranjang.hapusDitahan(heldId, u) }.getOrNull()
            _pesan.value = if (h == null) Pesan(R.string.galat_umum) else pesanKeranjang(h)
        }
    }

    /** Pelanggan yang terpasang di keranjang aktif (T19.1); null = tanpa pelanggan. */
    val pelangganAktif: StateFlow<Customer?> = keranjang.map { it?.customerId }.distinctUntilChanged()
        .flatMapLatest { id -> if (id == null) flowOf<Customer?>(null) else flow { emit(repo.crm.ambilPelanggan(id)) } }
        .stateIn(viewModelScope, BERBAGI, null)

    /** Pasang/lepas pelanggan di keranjang aktif (T19.1); diskon member dihitung ulang. */
    fun aturPelanggan(customerId: String?) = jalankan {
        val id = keranjang.value?.id ?: return@jalankan
        repo.kasir.keranjang.aturPelanggan(id, customerId)
    }

    /**
     * Kode voucher yang terpasang di keranjang aktif (T20.4); null = tanpa voucher. Validasi
     * (masa berlaku, minimal belanja, kuota) tetap di langkahVoucher kalkulator transaksi.
     */
    val kodeVoucherAktif: StateFlow<String?> = keranjang.map { it?.voucherId }.distinctUntilChanged()
        .flatMapLatest { id ->
            if (id == null) flowOf<String?>(null) else flow { emit(runCatching { repo.crm.ambilVoucherById(id)?.kode }.getOrNull()) }
        }
        .stateIn(viewModelScope, BERBAGI, null)

    /** Pasang voucher dari kode (Stitch Keranjang: Voucher); kode tidak dikenal → pesan galat. */
    fun pakaiVoucher(kode: String) = jalankan {
        val id = keranjang.value?.id ?: return@jalankan
        val o = settings.outletAktifId.first() ?: return@jalankan
        val v = kode.trim().takeIf { it.isNotEmpty() }?.let { repo.crm.ambilVoucher(o, it) }
        if (v == null) {
            _pesan.value = Pesan(R.string.keranjang_voucher_tidak_ditemukan)
            return@jalankan
        }
        repo.kasir.keranjang.aturVoucher(id, v.id)
    }

    fun lepasVoucher() = jalankan {
        val id = keranjang.value?.id ?: return@jalankan
        repo.kasir.keranjang.aturVoucher(id, null)
    }

    /** Tukar poin pelanggan (T19.3); 0 = batal tukar. Batas saldo & persen di LangkahPoin. */
    fun tukarPoin(jumlah: Long) = jalankan {
        val id = keranjang.value?.id ?: return@jalankan
        repo.kasir.keranjang.aturPoinDitukar(id, jumlah)
    }

    /** Cari pelanggan (nama/HP) untuk pemilih pelanggan di keranjang (T19.1). */
    suspend fun cariPelanggan(kata: String): List<Customer> {
        val o = settings.outletAktifId.first() ?: return emptyList()
        return repo.crm.cariPelanggan(o, kata).first()
    }

    fun pesanDitampilkan() {
        _pesan.value = null
    }

    companion object {
        val Factory = pabrikVm { CartViewModel(it) }

        /** Jumlah poin dari isian kasir, dibatasi 0..[saldo]. */
        fun jumlahPoinDariIsian(teks: String, saldo: Long): Long =
            teks.filter { it.isDigit() }.take(12).toLongOrNull()?.coerceIn(0L, saldo.coerceAtLeast(0L)) ?: 0L

        fun pesanKeranjang(h: HasilKeranjang): Pesan? = when (h) {
            is HasilKeranjang.Berhasil -> null
            is HasilKeranjang.StokKurang -> Pesan(R.string.kasir_stok_kurang, h.sisa)
            HasilKeranjang.ProdukTidakTersedia -> Pesan(R.string.kasir_produk_tidak_tersedia)
            HasilKeranjang.TidakDitemukan -> Pesan(R.string.kasir_tidak_ditemukan)
            HasilKeranjang.KeranjangKosong -> Pesan(R.string.kasir_keranjang_kosong)
            HasilKeranjang.QtyTidakValid -> Pesan(R.string.kasir_qty_tidak_valid)
            HasilKeranjang.IsianTidakValid -> Pesan(R.string.item_cepat_tidak_valid)
            HasilKeranjang.PerluTahanKeranjangAktif -> null
            HasilKeranjang.ItemSudahTerkirim -> Pesan(R.string.meja_kurangi_butuh_manager)
            HasilKeranjang.SudahAdaPembayaran -> Pesan(R.string.ditahan_sudah_dibayar)
        }
    }
}

// ============================================================================ Checkout tunai (T9.1)

data class CheckoutState(
    val diterima: Long? = null,
    val sedangProses: Boolean = false,
    val pesan: Pesan? = null,
    /** Guard shift (T9.7) menolak; UI menampilkan pintasan "Buka Shift" setelah T17. */
    val butuhShift: Boolean = false,
    /** Diisi setelah PAID tersimpan; layar pindah ke struk. */
    val selesaiOrderId: String? = null,
    /** Sisa yang belum dibayar (T13.2, split tender): total − Σ Payment SUCCESS. */
    val sisa: Long = 0,
    /** Total konfirmasi manual pada Order — dasar batas PIN Manager (T13A.7). */
    val totalManual: Long = 0,
    /** Pembayaran yang sudah tercatat pada Order ini (untuk tampilan split tender). */
    val pembayaran: List<Payment> = emptyList(),
    /**
     * A1 (review #2): kembalian sebenarnya bila berbeda dari pratinjau layar (total dihitung
     * ulang saat lunas). Layar menampilkan dialog dulu sebelum pindah ke struk; null = sama.
     */
    val kembalianBerubah: Long? = null,
    /**
     * Keputusan Owner 3: kasbon ditolak karena melewati batas tanpa persetujuan sah. Layar
     * membuka dialog PIN Manager lalu mengulang [CheckoutViewModel.catatKasbon] dengan penyetuju.
     */
    val kasbonButuhPersetujuan: InfoBatasKasbon? = null,
)

/** Rincian penolakan batas kasbon untuk dialog PIN Manager (Keputusan Owner 3). */
data class InfoBatasKasbon(val totalAktif: Long, val kasbonBaru: Long, val batas: Long, val hariTempo: Int?)

/**
 * A1 (review #2): kembalian yang benar-benar harus diserahkan bila berbeda dari pratinjau
 * layar checkout (`diterima − sisa` sebelum bayar); null bila sama.
 */
internal fun kembalianBerbedaDariPratinjau(diterima: Long, sisaPratinjau: Long, kembalianAktual: Long): Long? =
    kembalianAktual.takeIf { it != maxOf(0L, diterima - sisaPratinjau) }

/** Kelipatan pembulatan ke atas untuk saran nominal cepat (F4). */
private val KELIPATAN_SARAN = listOf(5_000L, 10_000L, 50_000L, 100_000L)

/**
 * F4: saran tombol nominal cepat di checkout tunai. Gabungan pecahan tetap
 * [CheckoutViewModel.NOMINAL_CEPAT] (tetap tampil walau di bawah sisa, untuk bayar sebagian)
 * dengan pembulatan sisa ke atas ke kelipatan 5.000/10.000/50.000/100.000 berikutnya.
 * Pembulatan hanya untuk sisa > 0. Nilai yang sama dengan sisa (sudah ada tombol "Uang pas") dan nilai <= 0 tidak dimasukkan.
 * Hasil urut naik tanpa duplikat; aman dari overflow untuk sisa sangat besar.
 */
internal fun saranNominalCepat(sisa: Long): List<Long> {
    val hasil = sortedSetOf<Long>()
    hasil.addAll(CheckoutViewModel.NOMINAL_CEPAT)
    if (sisa > 0) {
        for (m in KELIPATAN_SARAN) {
            if (sisa < Long.MAX_VALUE - m) hasil.add((sisa / m + 1) * m)
        }
    }
    return hasil.filter { it > 0 && it != sisa }
}

@OptIn(ExperimentalCoroutinesApi::class)
class CheckoutViewModel(
    private val container: AppContainer,
    /** Bila diisi (bill meja, T11.7), checkout menargetkan Order ini; null = keranjang aktif. */
    private val orderIdTetap: String? = null,
) : ViewModel() {
    private val repo = container.repositori
    private val settings = container.settingsStore
    private val sesi = container.sessionManager

    val keranjang: StateFlow<Order?> = if (orderIdTetap != null) {
        repo.kasir.observeOrder(orderIdTetap).stateIn(viewModelScope, BERBAGI, null)
    } else {
        combine(settings.outletAktifId, sesi.sesi) { o, s -> o to s?.userId }
            .distinctUntilChanged()
            .flatMapLatest { (o, u) -> if (o == null || u == null) flowOf(null) else repo.kasir.observeKeranjangAktif(o, u) }
            .stateIn(viewModelScope, BERBAGI, null)
    }

    val item: StateFlow<List<OrderItem>> = keranjang.map { it?.id }.distinctUntilChanged()
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.kasir.observeItem(id) }
        .stateIn(viewModelScope, BERBAGI, emptyList())

    private val _state = MutableStateFlow(CheckoutState())
    val state: StateFlow<CheckoutState> = _state.asStateFlow()

    /** Metode bayar yang dipilih (T13.1); default Tunai. */
    private val _metode = MutableStateFlow(MetodeBayar.CASH)
    val metode: StateFlow<MetodeBayar> = _metode.asStateFlow()

    /** Metode yang diaktifkan Owner untuk outlet ini (T13.2); default semua aktif. */
    val metodeAktif: StateFlow<Set<MetodeBayar>> = settings.outletAktifId
        .flatMapLatest { id -> if (id == null) flowOf(MetodeBayar.entries.toSet()) else settings.metodeAktif(id) }
        .stateIn(viewModelScope, BERBAGI, MetodeBayar.entries.toSet())

    /** Batas nominal konfirmasi manual (T13A.7) untuk keputusan PIN Manager di UI. */
    val batasManual: StateFlow<Long> = settings.batasManual
        .stateIn(viewModelScope, BERBAGI, com.pospintar.app.data.SettingsStore.BATAS_MANUAL_DEFAULT)

    init {
        // Muat sisa bayar + daftar pembayaran setiap kali Order berubah (split tender, T13.2).
        viewModelScope.launch {
            keranjang.map { it?.id }.distinctUntilChanged().collect { id ->
                if (id == null) {
                    _state.update { it.copy(sisa = 0, pembayaran = emptyList(), totalManual = 0) }
                } else {
                    val bayar = repo.kasir.observePayment(id).first()
                    val sisa = repo.payment.sisaBayar(id)
                    val manual = repo.payment.totalManual(id)
                    _state.update { it.copy(sisa = sisa, pembayaran = bayar, totalManual = manual) }
                }
            }
        }
    }

    fun pilihMetode(metode: MetodeBayar) {
        _metode.value = metode
        _kasbon.value = false
        _state.update { it.copy(pesan = null) }
    }

    // --- Split bayar (R48-AC3) ---

    /** Setelah bagian tunai tercatat: buka langkah non-tunai untuk sisa (QRIS / manual). */
    private val _lanjutNonTunai = MutableStateFlow<MetodeBayar?>(null)
    val lanjutNonTunai: StateFlow<MetodeBayar?> = _lanjutNonTunai.asStateFlow()
    fun lanjutNonTunaiDitangani() { _lanjutNonTunai.value = null }

    fun splitBayar(nonTunai: Long, metode: MetodeBayar, diterimaTunai: Long) {
        val order = keranjang.value ?: return
        val kasir = sesi.sesi.value?.userId ?: return
        if (_state.value.sedangProses || metode == MetodeBayar.CASH) return
        _state.update { it.copy(sedangProses = true, pesan = null) }
        viewModelScope.launch {
            val sisa = repo.payment.sisaBayar(order.id)
            val porsi = sisa - nonTunai
            val h = runCatching { repo.payment.bayarTunaiPorsi(order.id, kasir, porsi, diterimaTunai) }.getOrNull()
            if (h is HasilBayarSebagian.Berhasil) {
                _metode.value = metode
                _kasbon.value = false
                _state.update {
                    it.copy(
                        sedangProses = false,
                        sisa = repo.payment.sisaBayar(order.id),
                        pembayaran = repo.kasir.observePayment(order.id).first(),
                        pesan = Pesan(R.string.split_tunai_tercatat, RupiahFormatter.format(h.kembalian), galat = false),
                    )
                }
                _lanjutNonTunai.value = metode
            } else if (h == HasilBayarSebagian.MasaAktivasiHabis) {
                _state.update { it.copy(sedangProses = false, pesan = Pesan(R.string.checkout_masa_aktivasi_habis)) }
            } else {
                _state.update { it.copy(sedangProses = false, pesan = Pesan(R.string.split_tidak_valid)) }
            }
        }
    }

    // --- Kasbon / piutang (R47-AC1) ---

    private val _kasbon = MutableStateFlow(false)
    /** true = opsi "Kasbon/Piutang" dipilih (bukan MetodeBayar agar data lama/sync aman). */
    val kasbon: StateFlow<Boolean> = _kasbon.asStateFlow()

    val pelanggan: StateFlow<Customer?> = keranjang.map { it?.customerId }.distinctUntilChanged()
        .flatMapLatest { id -> if (id == null) flowOf<Customer?>(null) else flow { emit(repo.crm.ambilPelanggan(id)) } }
        .stateIn(viewModelScope, BERBAGI, null)

    /** Batas total kasbon aktif per pelanggan (Keputusan Owner 3) untuk tampilan panel kasbon. */
    val batasKasbon: StateFlow<Long> = settings.batasKasbon
        .stateIn(viewModelScope, BERBAGI, com.pospintar.app.data.SettingsStore.BATAS_KASBON_DEFAULT)

    /** Total kasbon aktif pelanggan terpilih (sisa piutang belum lunas, tidak dibatalkan). */
    val kasbonAktifPelanggan: StateFlow<Long> = keranjang.map { it?.customerId }.distinctUntilChanged()
        .flatMapLatest { id -> if (id == null) flowOf(0L) else repo.toko.observeKasbonAktifPelanggan(id) }
        .stateIn(viewModelScope, BERBAGI, 0L)

    /** true bila peran aktif butuh PIN Manager/Owner untuk kasbon di atas batas (Kasir). */
    val kasbonPerluPin: StateFlow<Boolean> = sesi.peranAktif
        .map { RoleGuard.cek(it, Permission.KASBON_MELEBIHI_BATAS) != com.pospintar.app.data.Keputusan.DIIZINKAN }
        .stateIn(viewModelScope, BERBAGI, true)

    fun persetujuanKasbonDitangani() = _state.update { it.copy(kasbonButuhPersetujuan = null) }

    fun pilihKasbon() {
        _kasbon.value = true
        _state.update { it.copy(pesan = null) }
    }

    suspend fun cariPelanggan(kata: String): List<Customer> {
        val o = settings.outletAktifId.first() ?: return emptyList()
        return runCatching { repo.crm.cariPelanggan(o, kata).first() }.getOrDefault(emptyList())
    }

    fun pilihPelanggan(c: Customer) {
        val id = keranjang.value?.id ?: return
        viewModelScope.launch { runCatching { repo.kasir.keranjang.aturPelanggan(id, c.id) } }
    }

    /** Tambah pelanggan baru dari sheet kasbon lalu langsung dipasang ke transaksi. */
    fun tambahPelanggan(nama: String, telepon: String) {
        val id = keranjang.value?.id ?: return
        viewModelScope.launch {
            val outletId = settings.outletAktifId.first() ?: return@launch
            val t = System.currentTimeMillis()
            val c = Customer(
                id = idBaru(), outletId = outletId, nama = nama.trim().take(60),
                telepon = telepon.filter { it.isDigit() }.ifEmpty { null },
                // Sheet hanya mengaktifkan tombol simpan setelah persetujuan dicentang (R49-AC1).
                persetujuanPada = t, createdAt = t, updatedAt = t,
            )
            val h = runCatching { repo.crm.simpanPelanggan(c) }.getOrElse { HasilSimpan.Ditolak(HasilSimpan.Alasan.TELEPON_DUPLIKAT) }
            if (h == HasilSimpan.Berhasil) {
                runCatching { repo.kasir.keranjang.aturPelanggan(id, c.id) }
            } else {
                _state.update { it.copy(pesan = Pesan(R.string.kasbon_pelanggan_gagal)) }
            }
        }
    }

    /**
     * Catat sisa tagihan sebagai kasbon pelanggan terpilih; [hariTempo] null = tanpa jatuh tempo.
     * [penyetujuId] = Manager/Owner dari dialog PIN bila total kasbon melewati batas (Keputusan
     * Owner 3); batas dibaca saat aksi, keputusan akhir tetap di [PaymentUseCase.kasbon].
     */
    fun catatKasbon(hariTempo: Int?, penyetujuId: String? = null) {
        val order = keranjang.value ?: return
        val kasir = sesi.sesi.value?.userId ?: return
        if (_state.value.sedangProses) return
        _state.update { it.copy(sedangProses = true, pesan = null, kasbonButuhPersetujuan = null) }
        viewModelScope.launch {
            val tempo = hariTempo?.let { System.currentTimeMillis() + it * 24L * 60 * 60 * 1000 }
            val h = runCatching {
                repo.payment.kasbon(
                    order.id, kasir, order.customerId, tempo, settings.izinkanStokMinus.first(),
                    batasKasbon = settings.batasKasbon.first(), penyetujuId = penyetujuId,
                )
            }.getOrNull()
            _state.update {
                when (h) {
                    is HasilKasbon.Berhasil -> {
                        container.jadwalkanSyncSekali()
                        repo.billMeja.kosongkanMejaUntukOrder(order.id)
                        it.copy(sedangProses = false, selesaiOrderId = order.id, sisa = 0)
                    }
                    HasilKasbon.TanpaPelanggan -> it.copy(sedangProses = false, pesan = Pesan(R.string.kasbon_wajib_pelanggan))
                    is HasilKasbon.ButuhPersetujuan -> if (penyetujuId != null) {
                        // Penyetuju dari dialog ternyata tidak sah (mis. nonaktif / beda outlet).
                        it.copy(sedangProses = false, pesan = Pesan(R.string.kasbon_penyetuju_tidak_sah))
                    } else {
                        it.copy(
                            sedangProses = false,
                            kasbonButuhPersetujuan = InfoBatasKasbon(h.totalAktif, h.kasbonBaru, h.batas, hariTempo),
                        )
                    }
                    is HasilKasbon.StokKurang -> it.copy(sedangProses = false, pesan = Pesan(R.string.kasir_stok_kurang, h.sisa))
                    is HasilKasbon.BahanKurang -> it.copy(sedangProses = false, pesan = Pesan(R.string.kasir_bahan_kurang, "${h.namaBahan} (${h.namaMenu}), sisa ${formatJumlah(h.sisa)} ${h.satuan}"))
                    HasilKasbon.TanpaShift -> it.copy(sedangProses = false, butuhShift = true, pesan = Pesan(R.string.checkout_butuh_shift))
                    HasilKasbon.KeranjangKosong -> it.copy(sedangProses = false, pesan = Pesan(R.string.kasir_keranjang_kosong))
                    HasilKasbon.MasaAktivasiHabis -> it.copy(sedangProses = false, pesan = Pesan(R.string.checkout_masa_aktivasi_habis))
                    else -> it.copy(sedangProses = false, pesan = Pesan(R.string.checkout_gagal_data_utuh))
                }
            }
        }
    }

    fun ubahDiterima(teks: String) {
        val angka = teks.filter { it.isDigit() }.take(12)
        _state.update { it.copy(diterima = angka.toLongOrNull(), pesan = null) }
    }

    fun nominalCepat(n: Long) = _state.update { it.copy(diterima = n, pesan = null) }

    fun bayar() {
        val order = keranjang.value ?: return
        val kasir = sesi.sesi.value?.userId ?: return
        val diterima = _state.value.diterima ?: return
        if (_state.value.sedangProses) return
        _state.update { it.copy(sedangProses = true, pesan = null) }
        viewModelScope.launch {
            val sisa = repo.payment.sisaBayar(order.id)
            val adaPembayaranSebelumnya = _state.value.pembayaran.any { it.status == com.pospintar.app.data.StatusBayar.SUCCESS }
            if (diterima < sisa || adaPembayaranSebelumnya) {
                // Split tender (T13.2): bayar sebagian, Order tetap OPEN sampai lunas.
                // Jalur ini juga dipakai untuk pelunasan terakhir bila sudah ada pembayaran
                // sebelumnya (bayarTunai penuh membandingkan dengan total, bukan sisa).
                val h = try {
                    repo.payment.bayarTunaiSebagian(order.id, kasir, diterima, settings.izinkanStokMinus.first())
                } catch (e: Exception) {
                    null
                }
                _state.update {
                    when (h) {
                        is HasilBayarSebagian.Berhasil -> {
                            if (h.lunas) {
                                container.jadwalkanSyncSekali()
                                repo.billMeja.kosongkanMejaUntukOrder(order.id)
                                it.copy(
                                    sedangProses = false, selesaiOrderId = order.id, sisa = 0,
                                    kembalianBerubah = kembalianBerbedaDariPratinjau(diterima, sisa, h.kembalian),
                                )
                            } else {
                                it.copy(
                                    sedangProses = false,
                                    sisa = repo.payment.sisaBayar(order.id),
                                    pembayaran = repo.kasir.observePayment(order.id).first(),
                                    pesan = Pesan(R.string.checkout_sebagian, RupiahFormatter.format(diterima), galat = false),
                                )
                            }
                        }
                        is HasilBayarSebagian.StokKurang -> it.copy(sedangProses = false, pesan = Pesan(R.string.kasir_stok_kurang, h.sisa))
                        is HasilBayarSebagian.BahanKurang -> it.copy(sedangProses = false, pesan = Pesan(R.string.kasir_bahan_kurang, "${h.namaBahan} (${h.namaMenu}), sisa ${formatJumlah(h.sisa)} ${h.satuan}"))
                        HasilBayarSebagian.TanpaShift -> it.copy(sedangProses = false, butuhShift = true, pesan = Pesan(R.string.checkout_butuh_shift))
                        is HasilBayarSebagian.TotalBerubah -> totalBerubah(it, order.id, h.totalBaru, h.sisa, h.kembalianDipakai)
                        HasilBayarSebagian.MasaAktivasiHabis -> it.copy(sedangProses = false, pesan = Pesan(R.string.checkout_masa_aktivasi_habis))
                        else -> it.copy(sedangProses = false, pesan = Pesan(R.string.checkout_gagal_data_utuh))
                    }
                }
                return@launch
            }
            val h = try {
                repo.kasir.checkout.bayarTunai(order.id, kasir, diterima, settings.izinkanStokMinus.first())
            } catch (e: Exception) {
                null
            }
            _state.update {
                when (h) {
                    is HasilCheckout.Berhasil -> {
                        // Transaksi tersimpan + antrean sync terisi (T9.2): minta kirim sekali jalan.
                        container.jadwalkanSyncSekali()
                        // Bill meja lunas → meja kembali Kosong (T11.7, R11-AC3).
                        repo.billMeja.kosongkanMejaUntukOrder(h.orderId)
                        it.copy(
                            sedangProses = false, selesaiOrderId = h.orderId,
                            kembalianBerubah = kembalianBerbedaDariPratinjau(diterima, sisa, h.kembalian),
                        )
                    }
                    is HasilCheckout.UangKurang -> it.copy(sedangProses = false, pesan = Pesan(R.string.checkout_uang_kurang, RupiahFormatter.format(h.total)))
                    is HasilCheckout.StokKurang -> it.copy(sedangProses = false, pesan = Pesan(R.string.kasir_stok_kurang, h.sisa))
                    is HasilCheckout.BahanKurang -> it.copy(sedangProses = false, pesan = Pesan(R.string.kasir_bahan_kurang, "${h.namaBahan} (${h.namaMenu}), sisa ${formatJumlah(h.sisa)} ${h.satuan}"))
                    HasilCheckout.TanpaShift -> it.copy(sedangProses = false, butuhShift = true, pesan = Pesan(R.string.checkout_butuh_shift))
                    HasilCheckout.KeranjangKosong -> it.copy(sedangProses = false, pesan = Pesan(R.string.kasir_keranjang_kosong))
                    HasilCheckout.TidakDitemukan -> it.copy(sedangProses = false, pesan = Pesan(R.string.kasir_tidak_ditemukan))
                    is HasilCheckout.TotalBerubah -> totalBerubah(it, order.id, h.totalBaru, h.sisa)
                    HasilCheckout.MasaAktivasiHabis -> it.copy(sedangProses = false, pesan = Pesan(R.string.checkout_masa_aktivasi_habis))
                    null -> it.copy(sedangProses = false, pesan = Pesan(R.string.checkout_gagal_data_utuh))
                }
            }
        }
    }

    fun selesaiDitangani() = _state.update { it.copy(selesaiOrderId = null) }

    /** Kasir sudah melihat dialog kembalian yang berubah; layar boleh pindah ke struk. */
    fun kembalianBerubahDitangani() = _state.update { it.copy(kembalianBerubah = null) }

    /**
     * A1: pembayaran tercatat tetapi total dihitung ulang naik; Order tetap OPEN. Sisa dan daftar
     * pembayaran dibaca ulang dari database agar kasir menagih sisa yang benar.
     */
    private suspend fun totalBerubah(
        s: CheckoutState,
        orderId: String,
        totalBaru: Long,
        sisa: Long,
        kembalianDipakai: Long = 0,
    ): CheckoutState =
        s.copy(
            sedangProses = false,
            sisa = repo.payment.sisaBayar(orderId),
            pembayaran = repo.kasir.observePayment(orderId).first(),
            pesan = if (kembalianDipakai > 0) {
                // Kelebihan uang tunai dipakai menutup kenaikan total: kasir tidak memberi kembalian.
                Pesan(
                    R.string.checkout_total_berubah_kembalian_dipakai,
                    listOf(RupiahFormatter.format(totalBaru), RupiahFormatter.format(kembalianDipakai), RupiahFormatter.format(sisa)),
                )
            } else {
                Pesan(R.string.checkout_total_berubah, listOf(RupiahFormatter.format(totalBaru), RupiahFormatter.format(sisa)))
            },
        )

    /** T13A.6–T13A.7 — konfirmasi manual dari layar checkout (kartu EDC / transfer / e-wallet / QRIS statis). */
    fun konfirmasiManual(
        metode: MetodeBayar,
        labelMetode: String?,
        jumlah: Long,
        input: ManualInput,
        penyetujuId: String?,
    ) {
        val order = keranjang.value ?: return
        val kasir = sesi.sesi.value?.userId ?: return
        if (_state.value.sedangProses) return
        _state.update { it.copy(sedangProses = true, pesan = null) }
        viewModelScope.launch {
            val gatewayTersedia = container.gatewayTersedia()
            val batas = settings.batasManual.first()
            val h = try {
                repo.payment.konfirmasiManual(
                    order.id, kasir, metode, labelMetode, jumlah, input, penyetujuId,
                    gatewayTersedia, batas, demo = false,
                    izinkanStokMinus = settings.izinkanStokMinus.first(),
                )
            } catch (e: Exception) {
                null
            }
            _state.update {
                when (h) {
                    is HasilManual.Berhasil -> {
                        if (h.lunas) {
                            container.jadwalkanSyncSekali()
                            repo.billMeja.kosongkanMejaUntukOrder(order.id)
                            it.copy(sedangProses = false, selesaiOrderId = order.id, sisa = 0)
                        } else {
                            it.copy(
                                sedangProses = false,
                                sisa = repo.payment.sisaBayar(order.id),
                                pembayaran = repo.kasir.observePayment(order.id).first(),
                                pesan = Pesan(R.string.manual_berhasil_sebagian, galat = false),
                            )
                        }
                    }
                    HasilManual.InputTidakLengkap -> it.copy(sedangProses = false, pesan = Pesan(R.string.manual_input_kurang))
                    HasilManual.ManualDitolakGatewayTersedia -> it.copy(sedangProses = false, pesan = Pesan(R.string.manual_ditolak_gateway))
                    HasilManual.ButuhPersetujuanManager -> it.copy(sedangProses = false, pesan = Pesan(R.string.manual_butuh_manager))
                    is HasilManual.StokKurang -> it.copy(sedangProses = false, pesan = Pesan(R.string.kasir_stok_kurang, h.sisa))
                    is HasilManual.BahanKurang -> it.copy(sedangProses = false, pesan = Pesan(R.string.kasir_bahan_kurang, "${h.namaBahan} (${h.namaMenu}), sisa ${formatJumlah(h.sisa)} ${h.satuan}"))
                    HasilManual.TanpaShift -> it.copy(sedangProses = false, butuhShift = true, pesan = Pesan(R.string.checkout_butuh_shift))
                    is HasilManual.TotalBerubah -> totalBerubah(it, order.id, h.totalBaru, h.sisa)
                    HasilManual.MasaAktivasiHabis -> it.copy(sedangProses = false, pesan = Pesan(R.string.checkout_masa_aktivasi_habis))
                    else -> it.copy(sedangProses = false, pesan = Pesan(R.string.checkout_gagal_data_utuh))
                }
            }
        }
    }

    companion object {
        val Factory = pabrikVm { CheckoutViewModel(it) }

        /** Checkout satu Order tertentu (bill meja, T11.7). */
        fun factory(orderId: String?) = pabrikVm { CheckoutViewModel(it, orderId) }

        /** Pecahan tetap tombol nominal cepat selain "Uang pas" (R15-AC2); dipakai [saranNominalCepat]. */
        val NOMINAL_CEPAT = listOf(10_000L, 20_000L, 50_000L, 100_000L)
    }
}

// ============================================================================ Struk, void, retur, cetak (T9.4–T9.6, T9A.6–T9A.7)

sealed interface StatusCetak {
    data object Diam : StatusCetak
    data object Mencetak : StatusCetak
    data object Berhasil : StatusCetak
    /** [alasan] dipakai layar untuk menawarkan aksi yang tepat (contoh "Pilih Printer"). */
    data class Gagal(val pesan: Pesan, val alasan: AlasanGagalCetak? = null) : StatusCetak
}

/**
 * Detail transaksi + struk. [salinan] true saat dibuka dari riwayat (cetak ulang berlabel
 * "SALINAN", R42-AC8). [baru] true tepat setelah checkout: cetak otomatis bila diaktifkan.
 * Pencetakan selalu terjadi setelah PAID tersimpan dan tidak pernah mengubah transaksi (R42-AC7).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class StrukViewModel(
    private val container: AppContainer,
    private val app: Application,
    private val orderId: String,
    private val salinan: Boolean,
    val baru: Boolean,
) : ViewModel() {
    private val repo = container.repositori
    private val sesi = container.sessionManager

    val peran: StateFlow<Peran?> = sesi.peranAktif
    val order: StateFlow<Order?> = repo.kasir.observeOrder(orderId).stateIn(viewModelScope, BERBAGI, null)
    val item: StateFlow<List<OrderItem>> = repo.kasir.observeItem(orderId).stateIn(viewModelScope, BERBAGI, emptyList())
    val auditOrder: StateFlow<List<AuditLog>> = repo.audit.observeRef(orderId).stateIn(viewModelScope, BERBAGI, emptyList())

    /** Data struk dibaca ulang setiap Order berubah (contoh setelah void/retur). */
    val data: StateFlow<DataStruk?> = repo.kasir.observeOrder(orderId)
        .flatMapLatest { flowOf(if (it == null) null else repo.kasir.dataStruk(orderId, label(), salinan)) }
        .stateIn(viewModelScope, BERBAGI, null)

    private val _cetak = MutableStateFlow<StatusCetak>(StatusCetak.Diam)
    val statusCetak: StateFlow<StatusCetak> = _cetak.asStateFlow()

    private val _pesan = MutableStateFlow<Pesan?>(null)
    val pesan: StateFlow<Pesan?> = _pesan.asStateFlow()

    private var otomatisSudahDicek = false

    private fun label() = LabelStruk(
        tunai = app.getString(R.string.metode_tunai),
        kartu = app.getString(R.string.metode_kartu),
        eWallet = app.getString(R.string.metode_ewallet),
        qris = app.getString(R.string.metode_qris),
        potonganPromo = app.getString(R.string.potongan_b1g1),
        diskonMember = app.getString(R.string.potongan_member),
        voucher = app.getString(R.string.potongan_voucher),
        poin = app.getString(R.string.potongan_poin),
        footer = app.getString(R.string.struk_footer),
        service = app.getString(R.string.struk_service),
        pajak = app.getString(R.string.struk_pajak),
        namaPb1 = app.getString(R.string.pajak_pb1),
        namaPpn = app.getString(R.string.pajak_ppn),
        pembulatan = app.getString(R.string.struk_pembulatan),
    )

    /** Teks struk untuk layar dan dibagikan (T9.4). */
    fun baris(d: DataStruk): List<String> = ReceiptRenderer.keBaris(ReceiptRenderer.tataLetak(d), KOLOM_LAYAR)

    fun teks(d: DataStruk): String = baris(d).joinToString("\n")

    /** true sekali bila struk baru dan "Cetak otomatis setelah bayar" aktif dengan printer terpilih. */
    suspend fun perluCetakOtomatis(): Boolean {
        if (!baru || otomatisSudahDicek) return false
        otomatisSudahDicek = true
        val p = container.printerStore.ambil()
        return p.cetakOtomatis && p.dipilih
    }

    fun cetak() {
        if (_cetak.value == StatusCetak.Mencetak) return
        _cetak.value = StatusCetak.Mencetak
        viewModelScope.launch {
            val d = data.value ?: data.first { it != null }
            val h = d?.let { container.layananCetak.cetakStruk(it) } ?: HasilCetak.Gagal(AlasanGagalCetak.KONEKSI_GAGAL)
            _cetak.value = when (h) {
                HasilCetak.Berhasil -> StatusCetak.Berhasil
                is HasilCetak.Gagal -> StatusCetak.Gagal(pesanGagalCetak(h.alasan), h.alasan)
            }
        }
    }

    fun izinCetakDitolak() {
        _cetak.value = StatusCetak.Gagal(pesanGagalCetak(AlasanGagalCetak.IZIN_DITOLAK), AlasanGagalCetak.IZIN_DITOLAK)
    }

    /** Tombol "Pilih Printer" hanya untuk peran yang boleh mengatur printer (Owner/Manager). */
    fun bolehAturPrinter(): Boolean = RoleGuard.boleh(sesi.peranAktif.value, Permission.ATUR_PRINTER)

    /** Verifikasi refund manual non-tunai (poin 13): hanya Owner/Manager, seperti Cek Mutasi. */
    fun bolehTandaiRefund(): Boolean = RoleGuard.boleh(sesi.peranAktif.value, Permission.TANDAI_CEK_MUTASI)

    fun tandaiRefundTerverifikasi() {
        val u = sesi.sesi.value?.userId ?: return
        viewModelScope.launch {
            val h = runCatching { repo.kasir.checkout.tandaiRefundTerverifikasi(orderId, u) }.getOrNull()
            _pesan.value = pesanVoidRetur(h, R.string.refund_terverifikasi_berhasil)
        }
    }

    fun tutupStatusCetak() {
        _cetak.value = StatusCetak.Diam
    }

    val mode: StateFlow<com.pospintar.app.data.ModeUsaha> = container.settingsStore.mode
        .stateIn(viewModelScope, BERBAGI, com.pospintar.app.data.ModeUsaha.RETAIL)

    fun cetakTiketDapur() {
        val o = order.value ?: return
        viewModelScope.launch { _pesan.value = cetakTiketDapurUntuk(container, o, item.value) }
    }

    /** Kasir butuh persetujuan PIN Manager untuk void/retur (R25-AC2). */
    fun keputusanVoidRetur(): Keputusan = RoleGuard.cek(sesi.peranAktif.value, Permission.VOID_RETUR)

    fun void(alasan: String, penyetujuId: String?) {
        val u = sesi.sesi.value?.userId ?: return
        viewModelScope.launch {
            val h = runCatching { repo.kasir.checkout.void(orderId, u, penyetujuId, alasan) }.getOrNull()
            if (h is HasilVoidRetur.Berhasil) repo.billMeja.kosongkanMejaUntukOrder(orderId)
            _pesan.value = pesanVoidRetur(h, R.string.void_berhasil)
        }
    }

    fun retur(qty: Map<String, Int>, alasan: String, penyetujuId: String?) {
        val u = sesi.sesi.value?.userId ?: return
        viewModelScope.launch {
            val h = runCatching { repo.kasir.checkout.retur(orderId, u, penyetujuId, qty, alasan) }.getOrNull()
            _pesan.value = pesanVoidRetur(h, R.string.retur_berhasil)
        }
    }

    /** Tukar barang sejenis (R48-AC4), tanpa uang kembali. */
    fun tukar(qty: Map<String, Int>, alasan: String, penyetujuId: String?) {
        val u = sesi.sesi.value?.userId ?: return
        viewModelScope.launch {
            val h = runCatching { repo.kasir.checkout.tukar(orderId, u, penyetujuId, qty, alasan) }.getOrNull()
            _pesan.value = pesanVoidRetur(h, R.string.tukar_berhasil)
        }
    }

    /** Retur/tukar: Pemilik langsung; peran lain wajib PIN Pemilik (R48-AC4). */
    fun pemilik(): Boolean = sesi.peranAktif.value == Peran.OWNER

    /** Perkiraan uang kembali (proporsional diskon/pajak), sebelum potong kasbon. */
    fun perkiraanRetur(qty: Map<String, Int>): Long {
        val o = order.value ?: return 0
        val nilai = item.value.sumOf { i -> val q = qty[i.id] ?: 0; i.hargaSnapshot * q - (if (i.qty > 0) i.diskonItem * q / i.qty else 0) }
        return PriceCalculator.proporsi(nilai, o.total, o.subtotal)
    }

    fun pesanDitampilkan() {
        _pesan.value = null
    }

    fun bolehVoidRetur(): Boolean = order.value?.status == StatusOrder.PAID

    companion object {
        /** Lebar teks struk di layar dan saat dibagikan (sama dengan kertas 58 mm). */
        const val KOLOM_LAYAR = 32

        fun factory(orderId: String, salinan: Boolean, baru: Boolean) =
            pabrikVmApp { c, app -> StrukViewModel(c, app, orderId, salinan, baru) }

        private fun pesanVoidRetur(h: HasilVoidRetur?, berhasil: Int): Pesan = when (h) {
            HasilVoidRetur.Berhasil -> Pesan(berhasil, galat = false)
            is HasilVoidRetur.BerhasilRetur -> if (h.uangKembali - h.tunai > 0) {
                Pesan(
                    R.string.retur_berhasil_rincian,
                    listOf(
                        RupiahFormatter.format(h.uangKembali),
                        RupiahFormatter.format(h.tunai),
                        RupiahFormatter.format(h.uangKembali - h.tunai),
                    ),
                    galat = false,
                )
            } else {
                Pesan(R.string.retur_berhasil_nominal, RupiahFormatter.format(h.uangKembali), galat = false)
            }
            HasilVoidRetur.AlasanWajib -> Pesan(R.string.alasan_wajib)
            HasilVoidRetur.ButuhPersetujuanManager -> Pesan(R.string.butuh_persetujuan_manager)
            HasilVoidRetur.BukanTransaksiLunas -> Pesan(R.string.bukan_transaksi_lunas)
            HasilVoidRetur.QtyTidakValid -> Pesan(R.string.kasir_qty_tidak_valid)
            HasilVoidRetur.SudahAdaRetur -> Pesan(R.string.void_sudah_ada_retur)
            HasilVoidRetur.PiutangSudahDicicil -> Pesan(R.string.void_piutang_dicicil)
            HasilVoidRetur.BerhasilTukar -> Pesan(R.string.tukar_berhasil, galat = false)
            HasilVoidRetur.ButuhPinPemilik -> Pesan(R.string.retur_butuh_pemilik)
            HasilVoidRetur.TidakDitemukan -> Pesan(R.string.kasir_tidak_ditemukan)
            HasilVoidRetur.SudahAdaPembayaran -> Pesan(R.string.meja_batal_sudah_dibayar)
            HasilVoidRetur.TanpaShift -> Pesan(R.string.void_retur_butuh_shift)
            null -> Pesan(R.string.galat_umum)
        }
    }
}

/** Riwayat transaksi untuk cetak ulang, void, dan retur (T9A.7). */
@OptIn(ExperimentalCoroutinesApi::class)
class RiwayatViewModel(container: AppContainer) : ViewModel() {
    private val repo = container.repositori
    val riwayat: StateFlow<List<Order>> = container.settingsStore.outletAktifId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.kasir.observeRiwayat(id) }
        .stateIn(viewModelScope, BERBAGI, emptyList())

    companion object {
        val Factory = pabrikVm { RiwayatViewModel(it) }
    }
}
