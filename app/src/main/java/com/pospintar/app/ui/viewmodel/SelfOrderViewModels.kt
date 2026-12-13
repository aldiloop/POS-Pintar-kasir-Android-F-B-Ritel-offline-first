package com.pospintar.app.ui.viewmodel

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospintar.app.AppContainer
import com.pospintar.app.R
import com.pospintar.app.data.Category
import com.pospintar.app.data.Order
import com.pospintar.app.data.OrderItem
import com.pospintar.app.data.Product
import com.pospintar.app.data.StatusOrder
import com.pospintar.app.data.User
import com.pospintar.app.data.repository.HasilBuatPesanan
import com.pospintar.app.data.repository.HasilKonfirmasiPesanan
import com.pospintar.app.data.repository.SelfOrderUseCase
import com.pospintar.app.payment.QrRenderer
import com.pospintar.app.payment.QrisPayloadBuilder
import com.pospintar.app.selforder.AturanSelfOrder
import com.pospintar.app.ui.screens.auth.Pesan
import com.pospintar.app.util.PilihModifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Layar tablet self-order (bagian 4). */
enum class LayarKiosk { AWAL, MENU, RINGKASAN, BAYAR, MENUNGGU_KASIR, SELESAI, KEDALUWARSA }

data class KioskState(
    val layar: LayarKiosk = LayarKiosk.AWAL,
    /** Pesanan yang sedang memegang QR (AWAITING_*) atau baru selesai/kedaluwarsa. */
    val pesanan: Order? = null,
    val qr: Bitmap? = null,
    val sekarang: Long = System.currentTimeMillis(),
    val sibuk: Boolean = false,
    val pesan: Pesan? = null,
    /** Masalah yang membuat tablet tidak bisa menerima pesanan (mis. QRIS statis belum diatur). */
    val masalah: Pesan? = null,
)

/**
 * Tablet self-order (bagian 4): menu → ringkasan → QR (nominal tertanam, hitung mundur) →
 * menunggu konfirmasi kasir → nomor antrean. Tanpa sesi login (MainActivity merender layar ini
 * di luar NavHost); keluar hanya lewat PIN supervisor.
 *
 * - Satu QR aktif per tablet: QR berikutnya baru dibuat setelah pesanan sebelumnya PAID,
 *   CANCELLED, atau EXPIRED (dijaga di [SelfOrderUseCase.buatPesanan]).
 * - Kedaluwarsa: pesanan EXPIRED (masuk tinjauan kasir), layar menawarkan QR baru / kembali.
 * - Tidak ada aktivitas [AturanSelfOrder.IDLE_MS] di menu/ringkasan: keranjang dibuang.
 * - Selama menunggu, sync dipicu berkala agar pesanan sampai ke perangkat kasir dan konfirmasi
 *   kembali ke tablet (bila sinkronisasi antar perangkat aktif).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SelfOrderViewModel(private val container: AppContainer) : ViewModel() {
    private val repo = container.repositori
    private val settings = container.settingsStore
    private val selfOrder = repo.selfOrder

    private val perangkat = MutableStateFlow<String?>(null)
    private val outlet = settings.outletAktifId.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _state = MutableStateFlow(KioskState())
    val state: StateFlow<KioskState> = _state.asStateFlow()

    val namaOutlet: StateFlow<String?> = outlet
        .flatMapLatest { id -> if (id == null) flowOf(null) else repo.outlet.observe(id).map { it?.nama } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val kategori: StateFlow<List<Category>> = outlet
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.produk.observeKategori(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _kategoriTerpilih = MutableStateFlow<String?>(null)
    val kategoriTerpilih: StateFlow<String?> = _kategoriTerpilih.asStateFlow()

    val produk: StateFlow<List<Product>> = combine(outlet, _kategoriTerpilih) { o, k -> o to k }
        .flatMapLatest { (o, k) ->
            when {
                o == null -> flowOf(emptyList())
                k == null -> repo.produk.observeProdukAktif(o)
                else -> repo.produk.observeProdukPerKategori(o, k)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val produkBermodifier: StateFlow<Set<String>> = outlet
        .flatMapLatest { o -> if (o == null) flowOf(emptyList()) else repo.toko.observeProdukBermodifier(o) }
        .map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val keranjang: StateFlow<Order?> = combine(outlet, perangkat) { o, p -> o to p }
        .flatMapLatest { (o, p) ->
            if (o == null || p == null) flowOf(null) else repo.kasir.observeKeranjangAktif(o, SelfOrderUseCase.kasirKiosk(p))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val item: StateFlow<List<OrderItem>> = keranjang.map { it?.id }
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.kasir.observeItem(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    @Volatile private var aktivitasTerakhir = System.currentTimeMillis()
    private var pantauPesanan: Job? = null

    init {
        viewModelScope.launch {
            perangkat.value = settings.idPerangkatSelfOrder()
            val o = outlet.filterNotNull().first()
            if (settings.qrisStatis.first().isNullOrBlank()) {
                _state.update { it.copy(masalah = Pesan(R.string.so_qris_belum_diatur)) }
            }
            // Setelah restart: lanjutkan pesanan yang masih memegang QR di tablet ini.
            selfOrder.qrAktif(o, perangkat.value!!)?.let { tampilkanPesanan(it) }
        }
        viewModelScope.launch { detak() }
    }

    /** Dipanggil setiap sentuhan di layar tablet (reset hitungan idle). */
    fun catatAktivitas() { aktivitasTerakhir = System.currentTimeMillis() }

    fun mulai() {
        catatAktivitas()
        _state.update { it.copy(layar = LayarKiosk.MENU, pesan = null) }
    }

    fun pilihKategori(id: String?) {
        catatAktivitas()
        _kategoriTerpilih.value = id
    }

    fun tambah(p: Product, modifier: PilihModifier.Hasil? = null, jumlah: Int = 1) = jalankan {
        val o = outlet.value ?: return@jalankan
        val dev = perangkat.value ?: return@jalankan
        val h = repo.kasir.keranjang.tambahProduk(o, SelfOrderUseCase.kasirKiosk(dev), p.id, settings.izinkanStokMinus.first(), jumlah, modifier = modifier)
        _state.update { it.copy(pesan = CartViewModel.pesanKeranjang(h)) }
    }

    /** Kurangi satu; baris dihapus bila qty jadi 0. */
    fun kurang(i: OrderItem) = jalankan {
        val h = if (i.qty <= 1) repo.kasir.keranjang.hapusItem(i.id, i.orderId)
        else repo.kasir.keranjang.ubahQty(i.id, i.orderId, i.qty - 1, settings.izinkanStokMinus.first())
        _state.update { it.copy(pesan = CartViewModel.pesanKeranjang(h)) }
    }

    fun tambahSatu(i: OrderItem) = jalankan {
        val h = repo.kasir.keranjang.ubahQty(i.id, i.orderId, i.qty + 1, settings.izinkanStokMinus.first())
        _state.update { it.copy(pesan = CartViewModel.pesanKeranjang(h)) }
    }

    fun ubahCatatan(i: OrderItem, catatan: String) = jalankan {
        repo.kasir.keranjang.ubahCatatan(i.id, i.orderId, catatan)
    }

    suspend fun modifierProduk(productId: String): List<PilihModifier.Grup> =
        runCatching {
            repo.toko.modifierProduk(productId).map { g ->
                PilihModifier.Grup(g.grup.id, g.grup.nama, g.grup.wajib, g.grup.maksPilih, g.opsi.map { PilihModifier.Opsi(it.id, it.nama, it.tambahanHarga) })
            }
        }.getOrDefault(emptyList())

    fun keRingkasan() {
        catatAktivitas()
        if (item.value.isNotEmpty()) _state.update { it.copy(layar = LayarKiosk.RINGKASAN, pesan = null) }
    }

    fun keMenu() {
        catatAktivitas()
        _state.update { it.copy(layar = LayarKiosk.MENU, pesan = null) }
    }

    /** "Bayar dengan QRIS": buat pesanan AWAITING_PAYMENT lalu tampilkan QR bernominal. */
    fun bayar() {
        if (_state.value.sibuk) return
        val o = outlet.value ?: return
        val dev = perangkat.value ?: return
        _state.update { it.copy(sibuk = true, pesan = null) }
        viewModelScope.launch {
            val h = runCatching {
                selfOrder.buatPesanan(
                    o, dev, settings.prefiksAntrean.first(), settings.batasBayarSelfOrderMenit.first() * 60_000L,
                    settings.izinkanStokMinus.first(),
                )
            }.getOrNull()
            when (h) {
                is HasilBuatPesanan.Berhasil -> tampilkanPesanan(h.order)
                is HasilBuatPesanan.MasihAdaQrAktif -> {
                    tampilkanPesanan(h.order)
                    _state.update { it.copy(pesan = Pesan(R.string.so_masih_ada_qr)) }
                }
                is HasilBuatPesanan.StokKurang -> _state.update { it.copy(pesan = Pesan(R.string.so_stok_kurang, h.namaProduk)) }
                HasilBuatPesanan.KeranjangKosong -> _state.update { it.copy(pesan = Pesan(R.string.kasir_keranjang_kosong)) }
                HasilBuatPesanan.MasaAktivasiHabis -> _state.update { it.copy(pesan = Pesan(R.string.checkout_masa_aktivasi_habis)) }
                null -> _state.update { it.copy(pesan = Pesan(R.string.galat_umum)) }
            }
            _state.update { it.copy(sibuk = false) }
            mintaSync()
        }
    }

    private suspend fun tampilkanPesanan(order: Order) {
        val statis = settings.qrisStatis.first()
        val qr = if (statis.isNullOrBlank() || order.total <= 0) null else withContext(Dispatchers.Default) {
            runCatching { QrRenderer.render(QrisPayloadBuilder.buatDinamis(statis, order.total)) }.getOrNull()
        }
        _state.update {
            it.copy(
                pesanan = order, qr = qr,
                layar = if (order.status == StatusOrder.AWAITING_CASHIER_CONFIRM) LayarKiosk.MENUNGGU_KASIR else LayarKiosk.BAYAR,
            )
        }
        pantau(order.id)
    }

    /** Ikuti perubahan status pesanan (kasir menandai PAID, kedaluwarsa, dibatalkan). */
    private fun pantau(orderId: String) {
        pantauPesanan?.cancel()
        pantauPesanan = viewModelScope.launch {
            repo.kasir.observeOrder(orderId).filterNotNull().collect { o ->
                _state.update { s ->
                    if (s.pesanan?.id != orderId) return@update s
                    when (o.status) {
                        StatusOrder.PAID -> s.copy(pesanan = o, layar = LayarKiosk.SELESAI, qr = null)
                        StatusOrder.EXPIRED -> s.copy(pesanan = o, layar = LayarKiosk.KEDALUWARSA, qr = null)
                        StatusOrder.CANCELLED -> s.copy(pesanan = null, layar = LayarKiosk.AWAL, qr = null)
                        StatusOrder.AWAITING_CASHIER_CONFIRM -> s.copy(pesanan = o, layar = LayarKiosk.MENUNGGU_KASIR)
                        else -> s.copy(pesanan = o)
                    }
                }
                if (o.status == StatusOrder.PAID) {
                    delay(AturanSelfOrder.SELESAI_MS)
                    if (_state.value.pesanan?.id == orderId && _state.value.layar == LayarKiosk.SELESAI) keAwal()
                }
            }
        }
    }

    fun sudahBayar() = aksiPesanan { selfOrder.pelangganSudahBayar(it) }

    fun batalkan() = aksiPesanan { selfOrder.batalkan(it) }

    private fun aksiPesanan(aksi: suspend (String) -> Boolean) {
        val id = _state.value.pesanan?.id ?: return
        if (_state.value.sibuk) return
        _state.update { it.copy(sibuk = true) }
        viewModelScope.launch {
            val ok = runCatching { aksi(id) }.getOrDefault(false)
            _state.update { it.copy(sibuk = false, pesan = if (ok) null else Pesan(R.string.so_gagal_ubah)) }
            mintaSync()
        }
    }

    /** "Minta QR baru" setelah kedaluwarsa: isi pesanan lama disalin ke keranjang baru, lalu bayar lagi. */
    fun mintaQrBaru() {
        val lama = _state.value.pesanan ?: return
        val o = outlet.value ?: return
        val dev = perangkat.value ?: return
        viewModelScope.launch {
            if (runCatching { selfOrder.salinKeKeranjang(lama.id, o, dev) }.getOrDefault(false)) {
                _state.update { it.copy(pesanan = null, qr = null) }
                bayar()
            } else {
                keAwal()
            }
        }
    }

    /** Kembali ke layar awal; keranjang yang belum dibayar dibuang (tidak menyimpan data pelanggan). */
    fun keAwal() {
        pantauPesanan?.cancel()
        _state.update { it.copy(layar = LayarKiosk.AWAL, pesanan = null, qr = null, pesan = null, sibuk = false) }
        _kategoriTerpilih.value = null
        val o = outlet.value ?: return
        val dev = perangkat.value ?: return
        viewModelScope.launch { runCatching { selfOrder.buangKeranjang(o, dev) } }
    }

    /** Konfirmasi petugas di tablet (cadangan tanpa sync): Owner/Manager setelah PIN. */
    fun konfirmasiPetugas(petugas: User) {
        val id = _state.value.pesanan?.id ?: return
        viewModelScope.launch {
            val h = runCatching {
                selfOrder.konfirmasiKasir(
                    id, petugas.id, settings.izinkanStokMinus.first(), settings.batasManual.first(), penyetujuId = petugas.id,
                )
            }.getOrNull()
            _state.update { it.copy(pesan = pesanKonfirmasiPesanan(h)) }
        }
    }

    /** Detak 1 detik: hitung mundur, kedaluwarsa, reset idle, pemicu sync. */
    private suspend fun detak() {
        var hitungSync = 0
        while (viewModelScope.isActive) {
            delay(1_000)
            val t = System.currentTimeMillis()
            _state.update { it.copy(sekarang = t) }
            val s = _state.value
            val o = outlet.value ?: continue
            val p = s.pesanan
            if (p != null && (s.layar == LayarKiosk.BAYAR || s.layar == LayarKiosk.MENUNGGU_KASIR) &&
                p.kedaluwarsaPada != null && t >= p.kedaluwarsaPada
            ) {
                runCatching { selfOrder.kedaluwarsakan(o) }
            }
            if ((s.layar == LayarKiosk.MENU || s.layar == LayarKiosk.RINGKASAN) && t - aktivitasTerakhir >= AturanSelfOrder.IDLE_MS) {
                keAwal()
            }
            if (s.layar == LayarKiosk.KEDALUWARSA && t - aktivitasTerakhir >= 3 * AturanSelfOrder.IDLE_MS) keAwal()
            if (s.layar == LayarKiosk.BAYAR || s.layar == LayarKiosk.MENUNGGU_KASIR) {
                if (++hitungSync >= 15) {
                    hitungSync = 0
                    mintaSync()
                }
            }
        }
    }

    private suspend fun mintaSync() {
        if (runCatching { settings.syncAktif.first() }.getOrDefault(false)) runCatching { container.jadwalkanSyncSekali() }
    }

    /** Keluar mode self-order setelah PIN supervisor sah (DialogPersetujuanManager). */
    fun keluarMode() {
        viewModelScope.launch { settings.setModeSelfOrder(false) }
    }

    private fun jalankan(blok: suspend () -> Unit) {
        catatAktivitas()
        viewModelScope.launch {
            try {
                blok()
            } catch (e: Exception) {
                _state.update { it.copy(pesan = Pesan(R.string.galat_umum)) }
            }
        }
    }

    companion object {
        val Factory = pabrikVm { SelfOrderViewModel(it) }
    }
}

/** Pesan hasil konfirmasi pesanan self-order (tablet dan kasir). */
fun pesanKonfirmasiPesanan(h: HasilKonfirmasiPesanan?): Pesan = when (h) {
    is HasilKonfirmasiPesanan.Berhasil -> Pesan(R.string.so_konfirmasi_berhasil, galat = false)
    HasilKonfirmasiPesanan.TidakDitemukan, null -> Pesan(R.string.kasir_tidak_ditemukan)
    HasilKonfirmasiPesanan.StatusTidakSah -> Pesan(R.string.so_status_tidak_sah)
    HasilKonfirmasiPesanan.TanpaWewenang -> Pesan(R.string.akses_ditolak_pesan)
    HasilKonfirmasiPesanan.ButuhPersetujuanManager -> Pesan(R.string.manual_butuh_manager)
    HasilKonfirmasiPesanan.TanpaShift -> Pesan(R.string.checkout_butuh_shift)
    is HasilKonfirmasiPesanan.StokKurang -> Pesan(R.string.so_stok_kurang, h.namaProduk)
    is HasilKonfirmasiPesanan.BahanKurang -> Pesan(R.string.so_stok_kurang, h.namaMenu)
    is HasilKonfirmasiPesanan.TotalBerubah -> Pesan(R.string.so_total_berubah, com.pospintar.app.util.RupiahFormatter.format(h.totalBaru))
    is HasilKonfirmasiPesanan.PerluTinjau -> Pesan(R.string.so_perlu_tinjau)
}

/** Satu pesanan self-order di layar kasir. */
data class PesananMenunggu(val order: Order, val nominalKembar: Boolean)

/**
 * Layar kasir "Pesanan self-order" (bagian 4): pesanan menunggu dari tablet, terlama dulu,
 * dengan nomor antrean, nominal, jam, status, dan peringatan nominal kembar. "Sudah masuk"
 * → PAID + tiket dapur. Sync dipicu berkala selama layar terbuka (bila aktif).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PesananSelfOrderViewModel(private val container: AppContainer) : ViewModel() {
    private val repo = container.repositori
    private val settings = container.settingsStore
    private val sesi = container.sessionManager

    val pesanan: StateFlow<List<PesananMenunggu>> = settings.outletAktifId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.db.orderDao().observeSelfOrderMenunggu(id) }
        .map { list ->
            val kembar = AturanSelfOrder.nominalKembar(list)
            list.map { PesananMenunggu(it, it.id in kembar) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _sekarang = MutableStateFlow(System.currentTimeMillis())
    val sekarang: StateFlow<Long> = _sekarang.asStateFlow()

    private val _sibuk = MutableStateFlow<String?>(null)
    /** Id pesanan yang sedang diproses (tombol mati, cegah klik ganda). */
    val sibuk: StateFlow<String?> = _sibuk.asStateFlow()

    private val _butuhPin = MutableStateFlow<String?>(null)
    /** Pesanan di atas batas manual yang menunggu PIN Manager/Owner. */
    val butuhPin: StateFlow<String?> = _butuhPin.asStateFlow()

    private val _pesan = MutableStateFlow<Pesan?>(null)
    val pesan: StateFlow<Pesan?> = _pesan.asStateFlow()

    fun pesanDitampilkan() { _pesan.value = null }

    init {
        viewModelScope.launch {
            var n = 0
            while (isActive) {
                _sekarang.value = System.currentTimeMillis()
                if (n % 10 == 0) {
                    settings.outletAktifId.first()?.let { o -> runCatching { repo.selfOrder.kedaluwarsakan(o) } }
                    if (runCatching { settings.syncAktif.first() }.getOrDefault(false)) runCatching { container.jadwalkanSyncSekali() }
                }
                n++
                delay(1_000)
            }
        }
    }

    suspend fun item(orderId: String): List<OrderItem> = runCatching { repo.kasir.observeItem(orderId).first() }.getOrDefault(emptyList())

    /** "Sudah masuk": PAID atas nama kasir + tiket dapur. [penyetujuId] bila di atas batas manual. */
    fun sudahMasuk(orderId: String, penyetujuId: String? = null) {
        val kasir = sesi.sesi.value?.userId ?: return
        if (_sibuk.value != null) return
        _sibuk.value = orderId
        viewModelScope.launch {
            val h = runCatching {
                repo.selfOrder.konfirmasiKasir(
                    orderId, kasir, settings.izinkanStokMinus.first(), settings.batasManual.first(), penyetujuId,
                )
            }.getOrNull()
            if (h == HasilKonfirmasiPesanan.ButuhPersetujuanManager && penyetujuId == null) {
                _butuhPin.value = orderId
            } else {
                _pesan.value = pesanKonfirmasiPesanan(h)
            }
            if (h is HasilKonfirmasiPesanan.Berhasil) {
                // Pesanan diteruskan ke dapur (tiket dapur ke printer bila terpasang).
                runCatching {
                    val o = repo.kasir.observeOrder(orderId).first()
                    if (o != null) {
                        val cetak = cetakTiketDapurUntuk(container, o, repo.kasir.observeItem(orderId).first())
                        if (cetak.galat) _pesan.value = Pesan(R.string.so_konfirmasi_tanpa_tiket, o.nomorAntrean ?: "")
                        else _pesan.value = Pesan(R.string.so_konfirmasi_ke_dapur, o.nomorAntrean ?: "", galat = false)
                    }
                }
                runCatching { container.jadwalkanSyncSekali() }
            }
            _sibuk.value = null
        }
    }

    fun pinDisetujui(penyetuju: User) {
        val id = _butuhPin.value ?: return
        _butuhPin.value = null
        sudahMasuk(id, penyetuju.id)
    }

    fun pinDibatalkan() { _butuhPin.value = null }

    companion object {
        val Factory = pabrikVm { PesananSelfOrderViewModel(it) }
    }
}
