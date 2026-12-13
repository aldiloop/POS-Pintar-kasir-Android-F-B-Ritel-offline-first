package com.pospintar.app.ui.viewmodel

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospintar.app.AppContainer
import com.pospintar.app.R
import com.pospintar.app.data.MetodeBayar
import com.pospintar.app.data.Order
import com.pospintar.app.data.Payment
import com.pospintar.app.data.PenyediaGateway
import com.pospintar.app.data.StatusBayar
import com.pospintar.app.data.StatusOrder
import com.pospintar.app.data.repository.HasilManual
import com.pospintar.app.payment.MidtransGatewayStub
import com.pospintar.app.payment.PaymentGateway
import com.pospintar.app.payment.PaymentVerifier
import com.pospintar.app.payment.QrisPayloadBuilder
import com.pospintar.app.payment.QrRenderer
import com.pospintar.app.payment.StatusGateway
import com.pospintar.app.payment.XenditGatewayStub
import com.pospintar.app.ui.screens.auth.Pesan
import com.pospintar.app.util.RupiahFormatter
import com.pospintar.app.util.formatJumlah
import kotlinx.coroutines.Dispatchers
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Sumber QR yang ditampilkan (T13.7, R16-AC2). */
enum class SumberQris { GATEWAY, STATIS, DEMO }

/**
 * A2: konfirmasi manual di layar QRIS hanya untuk QR statis atau QR Mode Demo yang benar-benar
 * tampil dan masih menunggu. Gagal membuat QR (gateway maupun stub) tidak pernah membuka jalur
 * manual; sumber null (belum ada QR) juga tidak.
 */
fun bolehKonfirmasiManualQris(sumber: SumberQris?, gagalBuat: Boolean, adaQr: Boolean, status: StatusGateway): Boolean =
    !gagalBuat && adaQr && status == StatusGateway.PENDING &&
        (sumber == SumberQris.STATIS || sumber == SumberQris.DEMO)

/**
 * Nilai `gatewayTersedia` (aturan V11) untuk konfirmasi manual di layar QRIS, ditentukan dari
 * sumber QR yang DITAMPILKAN, bukan status online saat tombol ditekan (review A2).
 * - STATIS hanya tampil bila tidak ada gateway atau HP offline saat QR dibuat (R48-AC2,
 *   R39-AC6): pelanggan sudah membayar QR itu, jadi internet yang kembali sebelum kasir
 *   mengonfirmasi tidak boleh membuat pembayarannya ditolak.
 * - DEMO hanya tampil bila tidak ada gateway; bila gateway dikonfigurasi belakangan, domain
 *   menolak lewat `demoSah` di [com.pospintar.app.data.repository.PaymentUseCase.konfirmasiManual].
 * - GATEWAY tidak pernah boleh dikonfirmasi manual ([bolehKonfirmasiManualQris]).
 */
fun gatewayTersediaKonfirmasiManualQris(sumber: SumberQris?): Boolean = sumber == SumberQris.GATEWAY

/** Tiga poin yang dicentang kasir saat melihat layar bukti bayar pelanggan (bagian 1). */
enum class PoinCekQris { NAMA_MERCHANT, NOMINAL, STATUS_BERHASIL }

/**
 * Tombol "Sudah cek, uang masuk" aktif? Di bawah/sama dengan ambang: selalu (satu tap). Di atas
 * ambang: setelah ketiga poin dicentang. Selalu mati saat sedang memproses (cegah klik ganda).
 */
fun bolehSudahCekQris(perluChecklist: Boolean, dicentang: Set<PoinCekQris>, sibuk: Boolean): Boolean =
    !sibuk && (!perluChecklist || dicentang.containsAll(PoinCekQris.entries))

/**
 * A1: gateway SUCCESS dan `terapkanHasilGateway` mengembalikan true juga untuk pembayaran
 * sebagian sah (total dihitung ulang naik). Kembalikan sisa yang harus ditagih bila Order masih
 * OPEN tanpa tinjauan dan sisa > 0; null = buka struk / tampilkan hasil biasa.
 */
fun sisaTagihSetelahSukses(h: PaymentVerifier.HasilVerifikasi, order: Order?, sisa: Long?): Long? {
    if (h.statusAkhir != StatusGateway.SUCCESS || !h.lunas || h.perluTinjau) return null
    if (order == null || order.status != StatusOrder.OPEN || order.perluTinjauBayar) return null
    return sisa?.takeIf { it > 0 }
}

/**
 * Uang sudah diterima tetapi total naik (A1): QR lama disembunyikan (sudah terbayar), nominal
 * = sisa baru, dan tombol "Buat QR Baru" tampil (status non-PENDING/SUCCESS di layar).
 */
internal fun QrisState.denganTotalBerubah(sisa: Long) = copy(
    status = StatusGateway.EXPIRED, qrBitmap = null, kedaluwarsaPada = null, paymentId = null,
    jumlah = sisa, lunasOrderId = null, perluTinjau = false,
    pesan = Pesan(R.string.qris_total_berubah, RupiahFormatter.format(sisa)),
)

data class QrisState(
    val sedangMemuat: Boolean = true,
    /** null = belum ada QR. DEMO hanya setelah QR stub Mode Demo berhasil dibuat (A2). */
    val sumber: SumberQris? = null,
    /** true bila pembuatan QR gagal (tanpa kunci / gateway galat); layar menawarkan buat ulang. */
    val gagalBuat: Boolean = false,
    val penyedia: PenyediaGateway? = null,
    val qrBitmap: Bitmap? = null,
    val kedaluwarsaPada: Long? = null,
    val status: StatusGateway = StatusGateway.PENDING,
    val pesan: Pesan? = null,
    /** Diisi bila Order lunas; layar pindah ke struk. */
    val lunasOrderId: String? = null,
    /** Payment PENDING yang sedang diverifikasi (gateway/demo). */
    val paymentId: String? = null,
    /** Nominal yang ditagihkan di QR = sisa bayar (bisa < total setelah split bayar). */
    val jumlah: Long = 0,
    /** true bila QR statis dipakai karena HP offline walau gateway tersedia (R48-AC2). */
    val offline: Boolean = false,
    /** Uang sudah diterima tetapi transaksi menunggu tinjauan Owner/Manager (H-03, M-08). */
    val perluTinjau: Boolean = false,
    /** Nama merchant di QRIS statis (tag 59) untuk poin checklist "nama merchant benar". */
    val namaMerchant: String? = null,
    /** Konfirmasi QRIS sedang diproses (tombol mati, cegah klik ganda). */
    val sibuk: Boolean = false,
    /** Nama berkas foto bukti (opsional) di penyimpanan privat. */
    val fotoBukti: String? = null,
    /** Hasil OCR foto bukti (hanya bila fitur OCR diaktifkan); null = belum/tidak dijalankan. */
    val ocr: com.pospintar.app.payment.HasilOcrBukti? = null,
    /** true bila konfirmasi tercatat sebagai "Verifikasi nanti" (layar struk menampilkan catatan). */
    val ditunda: Boolean = false,
    /** Konfirmasi QRIS sudah tercatat (foto bukti tidak lagi dihapus saat layar ditutup). */
    val terkonfirmasi: Boolean = false,
) {
    val bolehKonfirmasiManual: Boolean
        get() = bolehKonfirmasiManualQris(sumber, gagalBuat, qrBitmap != null, status)
}

/**
 * Layar QRIS (T13.4, T13.7, T13A.4): prioritas sumber QR gateway → QRIS statis + nominal
 * → Mode Demo berlabel. Gateway: polling status sampai SUCCESS/FAILED/EXPIRED.
 * Statis/demo: konfirmasi manual (T13A.6).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class QrisViewModel(
    private val container: AppContainer,
    private val orderId: String,
) : ViewModel() {
    private val repo = container.repositori
    private val settings = container.settingsStore
    private val sesi = container.sessionManager

    val order: StateFlow<Order?> = repo.kasir.observeOrder(orderId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val namaOutlet: StateFlow<String?> = settings.outletAktifId
        .flatMapLatest { id -> if (id == null) flowOf(null) else repo.outlet.observe(id).map { it?.nama } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _state = MutableStateFlow(QrisState())
    val state: StateFlow<QrisState> = _state.asStateFlow()

    /** Batas nominal konfirmasi manual (T13A.7) untuk dialog manual di layar ini. */
    val batasManual: StateFlow<Long> = settings.batasManual
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), com.pospintar.app.data.SettingsStore.BATAS_MANUAL_DEFAULT)

    private val _totalManual = MutableStateFlow(0L)
    val totalManual: StateFlow<Long> = _totalManual.asStateFlow()

    /** Ambang checklist QRIS statis (Pengaturan, default Rp50.000). */
    val ambangChecklist: StateFlow<Long> = settings.ambangChecklistQris
        .stateIn(viewModelScope, SharingStarted.Eagerly, com.pospintar.app.data.SettingsStore.AMBANG_CHECKLIST_QRIS_DEFAULT)

    /** OCR foto bukti diaktifkan (tahap lanjutan, opt-in). */
    private val ocrAktif: StateFlow<Boolean> = settings.ocrFotoBuktiAktif
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val penyimpanFoto = container.penyimpanFotoBukti
    private val pencocok = container.pencocokPembayaran

    private var gatewayDipakai: PaymentGateway? = null
    private var verifier: PaymentVerifier? = null

    init {
        viewModelScope.launch {
            _totalManual.value = runCatching { repo.payment.totalManual(orderId) }.getOrDefault(0L)
        }
        viewModelScope.launch { siapkanQr() }
        // Tahap lanjutan: notifikasi pembayaran cocok dengan TEPAT SATU QR → konfirmasi otomatis.
        viewModelScope.launch {
            pencocok.konfirmasiOtomatis.collect { k ->
                val s = _state.value
                if (k.orderId == orderId && s.bolehKonfirmasiManual && s.sumber == SumberQris.STATIS && k.nominal == s.jumlah) {
                    konfirmasiQris(com.pospintar.app.data.repository.CaraKonfirmasiQris.OTOMATIS, checklistLengkap = true, penyetujuId = null, sumberOtomatis = k.sumber)
                }
            }
        }
    }

    override fun onCleared() {
        pencocok.hapusQr(orderId)
        // Foto yang tidak jadi dipakai (transaksi belum dikonfirmasi) langsung dihapus (privasi).
        val s = _state.value
        if (s.fotoBukti != null && s.lunasOrderId == null && !s.terkonfirmasi) {
            val nama = s.fotoBukti
            container.appScope.launch { penyimpanFoto.hapus(nama) }
        }
        super.onCleared()
    }

    private suspend fun siapkanQr() {
        val order = repo.kasir.observeOrder(orderId).first() ?: run {
            _state.update { it.copy(sedangMemuat = false, pesan = Pesan(R.string.kasir_tidak_ditemukan)) }
            return
        }
        val kasir = sesi.sesi.value?.userId ?: return
        // H-03/M-08: uang gateway sudah diterima, transaksi menunggu tinjauan → jangan tagih lagi.
        if (order.perluTinjauBayar) {
            _state.update {
                it.copy(sedangMemuat = false, status = StatusGateway.SUCCESS, perluTinjau = true, pesan = Pesan(R.string.qris_perlu_tinjau))
            }
            return
        }
        val sisa = repo.payment.sisaBayar(orderId)
        if (sisa <= 0) {
            rapikanMeja()
            _state.update { it.copy(sedangMemuat = false, lunasOrderId = orderId) }
            return
        }
        // Membuat/menampilkan QR baru = penjualan baru: ditolak saat masa aktivasi prod habis atau
        // jam HP mundur. Hasil QR yang sudah dibayar (tinjauan/lunas di atas) tetap diproses.
        if (!repo.kasir.checkout.penjualanBaruDiizinkan()) {
            _state.update {
                it.copy(
                    sedangMemuat = false, gagalBuat = true, status = StatusGateway.FAILED,
                    pesan = Pesan(R.string.checkout_masa_aktivasi_habis),
                )
            }
            return
        }
        _state.update { it.copy(jumlah = sisa) }
        val gateway = container.gatewayAktif()
        val statis = settings.qrisStatis.first()
        // R48-AC2: tanpa internet, gateway tidak bisa dipakai; QRIS statis diubah jadi dinamis lokal.
        val online = container.statusKoneksi.online.value
        if (gateway != null && (online || statis.isNullOrBlank())) {
            buatQrGateway(order, kasir, sisa, gateway, SumberQris.GATEWAY)
            return
        }
        if (!statis.isNullOrBlank()) {
            val payload = runCatching { QrisPayloadBuilder.buatDinamis(statis, sisa) }.getOrNull()
            if (payload != null) {
                val bitmap = withContext(Dispatchers.Default) { QrRenderer.render(payload) }
                _state.update {
                    it.copy(
                        sedangMemuat = false, sumber = SumberQris.STATIS, qrBitmap = bitmap, offline = !online,
                        kedaluwarsaPada = System.currentTimeMillis() + 15 * 60_000L,
                        namaMerchant = QrisPayloadBuilder.namaMerchant(statis),
                    )
                }
                pencocok.daftarkanQr(orderId, sisa)
                return
            }
        }
        // Mode Demo (R16-AC7): stub tanpa jaringan, berlabel DEMO.
        val penyedia = settings.gatewayPenyedia.first() ?: PenyediaGateway.MIDTRANS
        val stub: PaymentGateway = if (penyedia == PenyediaGateway.XENDIT) XenditGatewayStub() else MidtransGatewayStub()
        buatQrGateway(order, kasir, sisa, stub, SumberQris.DEMO)
    }

    private suspend fun buatQrGateway(order: Order, kasir: String, jumlah: Long, gateway: PaymentGateway, sumber: SumberQris) {
        gatewayDipakai = gateway
        val percobaan = (repo.kasir.observePayment(orderId).first().count { it.metode == MetodeBayar.QRIS } + 1)
        val gatewayOrderId = "PP-${order.id}-${percobaan}".take(50)
        when (val hasil = gateway.buatQris(gatewayOrderId, jumlah)) {
            is com.pospintar.app.payment.HasilBuatQris.Berhasil -> {
                val payment = repo.payment.buatPaymentQris(
                    orderId, kasir, jumlah, gatewayOrderId, hasil.qris.qrPayload,
                    hasil.qris.kedaluwarsaPada, gateway.penyedia,
                )
                if (payment == null) {
                    _state.update { it.gagalDibuat(sumber, Pesan(R.string.qris_gagal)) }
                    return
                }
                val bitmap = withContext(Dispatchers.Default) { QrRenderer.render(hasil.qris.qrPayload) }
                _state.update {
                    it.copy(
                        sedangMemuat = false, sumber = sumber,
                        penyedia = gateway.penyedia,
                        qrBitmap = bitmap, kedaluwarsaPada = hasil.qris.kedaluwarsaPada,
                        paymentId = payment.id,
                    )
                }
                // Polling status (T13A.4) — hanya untuk gateway nyata & demo.
                val verifierBaru = PaymentVerifier(
                    com.pospintar.app.data.repository.RoomPortKasir(repo.db),
                    repo.payment,
                )
                verifier = verifierBaru
                viewModelScope.launch {
                    val verifikasi = verifierBaru.verifikasi(
                        payment.id, gateway, kasir, settings.izinkanStokMinus.first(),
                    )
                    if (verifikasi.statusAkhir == StatusGateway.SUCCESS && verifikasi.lunas) rapikanMeja()
                    val sisaBaru = sisaSetelahSukses(verifikasi)
                    _state.update {
                        if (sisaBaru != null) return@update it.denganTotalBerubah(sisaBaru)
                        when (verifikasi.statusAkhir) {
                            StatusGateway.SUCCESS -> it.copy(
                                status = StatusGateway.SUCCESS,
                                lunasOrderId = if (verifikasi.lunas) orderId else null,
                                perluTinjau = verifikasi.perluTinjau,
                                pesan = when {
                                    verifikasi.nominalTidakCocok -> Pesan(R.string.qris_nominal_tidak_cocok)
                                    verifikasi.perluTinjau -> Pesan(R.string.qris_perlu_tinjau)
                                    else -> Pesan(R.string.qris_lunas, galat = false)
                                },
                            )
                            StatusGateway.FAILED -> it.copy(status = StatusGateway.FAILED, pesan = Pesan(R.string.qris_gagal_bayar))
                            StatusGateway.EXPIRED -> it.copy(status = StatusGateway.EXPIRED, pesan = Pesan(R.string.qris_kedaluwarsa))
                            // L-13: internet bermasalah sampai QR kedaluwarsa; worker mengecek lagi nanti.
                            StatusGateway.PENDING -> it.copy(status = StatusGateway.EXPIRED, pesan = Pesan(R.string.qris_belum_terverifikasi))
                        }
                    }
                }
            }
            com.pospintar.app.payment.HasilBuatQris.TanpaKunci -> {
                _state.update { it.gagalDibuat(sumber, Pesan(R.string.qris_tanpa_kunci)) }
            }
            is com.pospintar.app.payment.HasilBuatQris.Gagal -> {
                _state.update { it.gagalDibuat(sumber, Pesan(R.string.qris_gagal)) }
            }
        }
    }

    /** Buat QR baru setelah kedaluwarsa/gagal. */
    fun buatUlang() {
        _state.update { QrisState(sedangMemuat = true) }
        viewModelScope.launch { siapkanQr() }
    }

    /** Batalkan QR (V8): bila ternyata sudah dibayar, Order tetap lunas. */
    fun batalkan() {
        val paymentId = _state.value.paymentId ?: return
        val gateway = gatewayDipakai ?: return
        val kasir = sesi.sesi.value?.userId ?: return
        viewModelScope.launch {
            val hasil = (verifier ?: PaymentVerifier(
                com.pospintar.app.data.repository.RoomPortKasir(repo.db), repo.payment,
            )).batalkanDanCekUlang(paymentId, gateway, kasir, settings.izinkanStokMinus.first())
            if (hasil.statusAkhir == StatusGateway.SUCCESS && hasil.lunas) rapikanMeja()
            val sisaBaru = sisaSetelahSukses(hasil)
            _state.update {
                if (sisaBaru != null) return@update it.denganTotalBerubah(sisaBaru)
                when (hasil.statusAkhir) {
                    StatusGateway.SUCCESS -> it.copy(
                        status = StatusGateway.SUCCESS, lunasOrderId = if (hasil.lunas) orderId else null,
                        perluTinjau = hasil.perluTinjau,
                        pesan = if (hasil.perluTinjau) Pesan(R.string.qris_perlu_tinjau) else Pesan(R.string.qris_lunas, galat = false),
                    )
                    else -> it.copy(status = StatusGateway.EXPIRED, pesan = Pesan(R.string.qris_dibatalkan))
                }
            }
        }
    }

    /**
     * Konfirmasi QRIS statis/demo yang disederhanakan (bagian 1). A2: ditolak bila QR gagal dibuat
     * atau sumbernya gateway. V11 memakai sumber QR yang ditampilkan
     * ([gatewayTersediaKonfirmasiManualQris]), bukan status online saat ini, agar QR statis yang
     * sudah dibayar saat offline tetap bisa dicatat walau internet kembali. [sibuk] mencegah
     * klik ganda; checklist juga divalidasi ulang di domain.
     */
    fun konfirmasiQris(
        cara: com.pospintar.app.data.repository.CaraKonfirmasiQris,
        checklistLengkap: Boolean,
        penyetujuId: String?,
        sumberOtomatis: String? = null,
    ) {
        val kasir = sesi.sesi.value?.userId ?: return
        val awal = _state.value
        if (!awal.bolehKonfirmasiManual || awal.sibuk) return
        _state.update { it.copy(sibuk = true) }
        viewModelScope.launch {
            val sisa = runCatching { repo.payment.sisaBayar(orderId) }.getOrNull()
            if (sisa == null) {
                _state.update { it.copy(sibuk = false, pesan = Pesan(R.string.checkout_gagal_data_utuh)) }
                return@launch
            }
            val h = runCatching {
                repo.payment.konfirmasiQrisStatis(
                    orderId, kasir, sisa,
                    com.pospintar.app.data.repository.KonfirmasiQris(cara, checklistLengkap, awal.fotoBukti, sumberOtomatis),
                    penyetujuId,
                    gatewayTersedia = gatewayTersediaKonfirmasiManualQris(awal.sumber),
                    batasManual = settings.batasManual.first(),
                    ambangChecklist = settings.ambangChecklistQris.first(),
                    demo = awal.sumber == SumberQris.DEMO,
                    izinkanStokMinus = settings.izinkanStokMinus.first(),
                )
            }.getOrNull()
            if (h is HasilManual.Berhasil) {
                pencocok.hapusQr(orderId)
                if (h.lunas) rapikanMeja()
            }
            _state.update {
                val dasar = it.copy(sibuk = false)
                when (h) {
                    is HasilManual.Berhasil -> dasar.copy(
                        lunasOrderId = if (h.lunas) orderId else null,
                        terkonfirmasi = true,
                        ditunda = cara == com.pospintar.app.data.repository.CaraKonfirmasiQris.VERIFIKASI_NANTI,
                        pesan = Pesan(
                            if (cara == com.pospintar.app.data.repository.CaraKonfirmasiQris.VERIFIKASI_NANTI) R.string.qris_tersimpan_nanti
                            else R.string.qris_tercatat,
                            galat = false,
                        ),
                    )
                    HasilManual.InputTidakLengkap -> dasar.copy(pesan = Pesan(R.string.qris_checklist_kurang))
                    HasilManual.ManualDitolakGatewayTersedia -> dasar.copy(pesan = Pesan(R.string.manual_ditolak_gateway))
                    HasilManual.ButuhPersetujuanManager -> dasar.copy(pesan = Pesan(R.string.manual_butuh_manager))
                    is HasilManual.StokKurang -> dasar.copy(pesan = Pesan(R.string.kasir_stok_kurang, h.sisa))
                    is HasilManual.BahanKurang -> dasar.copy(pesan = Pesan(R.string.kasir_bahan_kurang, "${h.namaBahan} (${h.namaMenu}), sisa ${formatJumlah(h.sisa)} ${h.satuan}"))
                    is HasilManual.TotalBerubah -> dasar.denganTotalBerubah(h.sisa)
                    HasilManual.TanpaShift -> dasar.copy(pesan = Pesan(R.string.checkout_butuh_shift))
                    else -> dasar.copy(pesan = Pesan(R.string.checkout_gagal_data_utuh))
                }
            }
        }
    }

    /** Simpan foto bukti (opsional) dari kamera; foto lama diganti. OCR dijalankan bila aktif. */
    fun simpanFoto(gambar: Bitmap, rotasi: Int) {
        viewModelScope.launch {
            val nama = penyimpanFoto.simpan(orderId, gambar, rotasi)
            if (nama == null) {
                _state.update { it.copy(pesan = Pesan(R.string.qris_foto_gagal)) }
                return@launch
            }
            val lama = _state.value.fotoBukti
            _state.update { it.copy(fotoBukti = nama, ocr = null) }
            if (lama != null && lama != nama) penyimpanFoto.hapus(lama)
            if (ocrAktif.value) {
                val teks = penyimpanFoto.bitmap(nama)?.let { com.pospintar.app.bukti.OcrBukti.baca(it) }
                val hasil = teks?.let { com.pospintar.app.payment.PencocokNominalOcr.periksa(it, _state.value.jumlah) }
                    ?: com.pospintar.app.payment.HasilOcrBukti.TidakTerbaca
                _state.update { if (it.fotoBukti == nama) it.copy(ocr = hasil) else it }
            }
        }
    }

    /** Hapus foto bukti yang belum dipakai. */
    fun hapusFoto() {
        val nama = _state.value.fotoBukti ?: return
        _state.update { it.copy(fotoBukti = null, ocr = null) }
        viewModelScope.launch { penyimpanFoto.hapus(nama) }
    }

    fun pesanDitampilkan() = _state.update { it.copy(pesan = null) }

    fun izinKameraDitolak() = _state.update { it.copy(pesan = Pesan(R.string.qris_kamera_ditolak)) }

    /** Thumbnail foto bukti dari penyimpanan privat. */
    suspend fun muatFoto(nama: String): androidx.compose.ui.graphics.ImageBitmap? = penyimpanFoto.muat(nama)

    fun lunasDitangani() = _state.update { it.copy(lunasOrderId = null) }

    /**
     * F8: setelah Order lunas lewat QRIS, rapikan status meja seperti jalur tunai/kasbon.
     * Idempoten; meja baru Kosong bila tidak ada lagi bill OPEN. Gagal merapikan tidak
     * membatalkan pembayaran yang sudah tercatat.
     */
    private suspend fun rapikanMeja() {
        runCatching { repo.billMeja.kosongkanMejaUntukOrder(orderId) }
    }

    /** Struk hanya dibuka bila Order benar-benar PAID; lihat [sisaTagihSetelahSukses]. */
    private suspend fun sisaSetelahSukses(h: PaymentVerifier.HasilVerifikasi): Long? {
        if (h.statusAkhir != StatusGateway.SUCCESS || !h.lunas || h.perluTinjau) return null
        val o = runCatching { repo.kasir.observeOrder(orderId).first() }.getOrNull()
        val sisa = runCatching { repo.payment.sisaBayar(orderId) }.getOrNull()
        return sisaTagihSetelahSukses(h, o, sisa)
    }

    /**
     * A2: QR gagal dibuat. Sumber = sumber yang dicoba (GATEWAY), tidak pernah DEMO; status FAILED
     * supaya layar menampilkan tombol "Buat QR Baru", bukan konfirmasi manual.
     */
    private fun QrisState.gagalDibuat(dicoba: SumberQris, pesan: Pesan) = copy(
        sedangMemuat = false, gagalBuat = true, status = StatusGateway.FAILED,
        sumber = dicoba.takeIf { it != SumberQris.DEMO }, qrBitmap = null, kedaluwarsaPada = null,
        paymentId = null, pesan = pesan,
    )

    companion object {
        fun factory(orderId: String) = pabrikVm { QrisViewModel(it, orderId) }
    }
}
