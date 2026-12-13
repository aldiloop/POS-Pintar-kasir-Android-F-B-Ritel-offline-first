package com.pospintar.app

import android.content.Context
import android.os.SystemClock
import com.pospintar.app.backup.BackupExporter
import com.pospintar.app.backup.BackupOtomatis
import com.pospintar.app.backup.KonfigurasiBackupOtomatis
import com.pospintar.app.backup.BackupRestorer
import com.pospintar.app.data.AppDatabase
import com.pospintar.app.data.DemoSeeder
import com.pospintar.app.data.PenyediaGateway
import com.pospintar.app.data.PenjagaAktivasi
import com.pospintar.app.data.SettingsStore
import kotlinx.coroutines.flow.first
import com.pospintar.app.data.crypto.DatabaseKeyProvider
import com.pospintar.app.data.crypto.DatabaseManager
import com.pospintar.app.data.repository.AuditRepository
import com.pospintar.app.data.repository.AuthRepository
import com.pospintar.app.data.repository.BahanBakuRepository
import com.pospintar.app.data.repository.BillMejaUseCase
import com.pospintar.app.data.repository.CrmRepository
import com.pospintar.app.data.repository.InventoryRepository
import com.pospintar.app.data.repository.KaryawanRepository
import com.pospintar.app.data.repository.KasirRepository
import com.pospintar.app.data.repository.LaporanRepository
import com.pospintar.app.data.repository.MejaRepository
import com.pospintar.app.data.repository.MergeSplitUseCase
import com.pospintar.app.data.repository.OrderRepository
import com.pospintar.app.data.repository.OutletRepository
import com.pospintar.app.data.repository.PaymentUseCase
import com.pospintar.app.data.repository.PembelianRepository
import com.pospintar.app.data.repository.ProdukRepository
import com.pospintar.app.data.repository.RoomPortKasir
import com.pospintar.app.data.repository.RoomPortMeja
import com.pospintar.app.data.repository.ShiftRepository
import com.pospintar.app.data.repository.UserRepository
import com.pospintar.app.printer.LayananCetak
import com.pospintar.app.printer.PengaturanPrinterStore
import com.pospintar.app.printer.PrinterManager
import com.pospintar.app.net.HttpClientNyata
import com.pospintar.app.payment.KunciGatewayStore
import com.pospintar.app.payment.MidtransGateway
import com.pospintar.app.payment.PaymentGateway
import com.pospintar.app.payment.XenditGateway
import com.pospintar.app.sync.KonfigurasiSyncStore
import com.pospintar.app.sync.PenyediaSyncApi
import com.pospintar.app.sync.StatusKoneksi
import com.pospintar.app.sync.SyncWorker
import com.pospintar.app.ui.navigation.SessionManager
import com.pospintar.app.util.EncryptedPrefsSecureStore
import com.pospintar.app.util.Jam
import com.pospintar.app.util.KredensialStore
import com.pospintar.app.util.LayananKodePemulihan
import com.pospintar.app.util.LayananPin
import com.pospintar.app.util.Pbkdf2PinHasher
import com.pospintar.app.util.SafeLog
import com.pospintar.app.util.PinHasher
import com.pospintar.app.util.SecureStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * DI manual (T2.2, spec §2.1: tanpa Hilt/Dagger). Satu instance per proses, dibuat di [PosPintarApp].
 *
 * Objek ringan (SecureStore, DataStore, DatabaseManager, SessionManager) dibuat langsung. Database
 * baru tersedia setelah [DatabaseManager.buka] sukses (dipanggil di luar main thread oleh
 * StartupViewModel); [repositori] dibuat sesudahnya dan dibuat ulang otomatis bila database
 * diganti (contoh setelah restore backup).
 */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext

    /** Scope proses untuk kerja yang tidak boleh ikut batal saat layar ditutup. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val secureStore: SecureStore = EncryptedPrefsSecureStore(appContext)
    val kredensial = KredensialStore(secureStore)
    val databaseKeyProvider = DatabaseKeyProvider(secureStore)
    val databaseManager = DatabaseManager(appContext, secureStore, databaseKeyProvider)
    val settingsStore = SettingsStore(appContext)

    /** Masa berlaku aktivasi (prod); demo selalu boleh berjualan. */
    val penjagaAktivasi = PenjagaAktivasi(settingsStore, BuildConfig.IS_DEMO)
    val pinHasher: PinHasher = Pbkdf2PinHasher()
    val layananPin = LayananPin(kredensial, pinHasher)
    val layananKode = LayananKodePemulihan(kredensial, pinHasher)

    /** Sesi login (T5.5); jam monoton agar mengubah jam HP tidak memperpanjang sesi. */
    val sessionManager = SessionManager(
        scope = appScope,
        timeoutMenit = settingsStore.timeoutSesiMenit,
        jamMonoton = Jam { SystemClock.elapsedRealtime() },
    )

    /** Printer thermal Bluetooth opsional (T9A); tidak membuka koneksi apa pun saat dibuat. */
    val printerStore = PengaturanPrinterStore(appContext)
    val printerManager = PrinterManager(appContext)
    val layananCetak = LayananCetak(printerManager, printerStore)

    /** Status koneksi internet untuk indikator online/offline (T10.5). */
    val statusKoneksi = StatusKoneksi(appContext, appScope)

    /** Klien HTTP + konfigurasi sync (T10A.1–T10A.3). */
    val httpClient = HttpClientNyata()
    val konfigurasiSync = KonfigurasiSyncStore(settingsStore, secureStore)

    /** Kunci gateway pembayaran (T13.6): Server Key Midtrans / Secret Key Xendit. */
    val kunciGateway = KunciGatewayStore(secureStore)

    /** Gateway aktif sesuai pengaturan Owner (T13.7): gateway nyata bila kunci ada, stub demo bila tidak. */
    suspend fun gatewayAktif(): PaymentGateway? {
        val penyedia = settingsStore.gatewayPenyedia.first() ?: return null
        val kunci = kunciGateway.ambil(penyedia) ?: return null
        val sandbox = settingsStore.gatewaySandbox.first()
        return when (penyedia) {
            PenyediaGateway.MIDTRANS -> MidtransGateway(httpClient, kunci, sandbox)
            PenyediaGateway.XENDIT -> XenditGateway(httpClient, kunci)
        }
    }

    /** true bila gateway nyata tersedia (penyedia + kunci terisi). */
    suspend fun gatewayTersedia(): Boolean = gatewayAktif() != null

    /** Kode perangkat aktif untuk nomor struk (T10A.9): diset saat sync diaktifkan (R43-AC10). */
    @Volatile
    var kodePerangkatAktif: String? = null
        private set

    /** Terapkan konfigurasi sync terbaru ke [PenyediaSyncApi] (T10A.3). Dipanggil saat aplikasi
     *  start dan setiap kali Owner mengubah/menghapus konfigurasi sync. */
    fun perbaruiSync() {
        appScope.launch {
            val konfigurasi = konfigurasiSync.baca()
            val aktif = settingsStore.syncAktif.first()
            kodePerangkatAktif = if (aktif) konfigurasi?.kodePerangkat else null
            PenyediaSyncApi.perbarui(if (aktif) konfigurasi else null, httpClient)
        }
    }

    /** Pop-up pengingat → layar Shift langsung membuka dialog tutup shift (R26-AC8). */
    val mintaTutupShift = MutableStateFlow(false)

    /** Pencocok notifikasi pembayaran ↔ transaksi menunggu (tahap lanjutan, opt-in). */
    val pencocokPembayaran = com.pospintar.app.payment.PencocokPembayaran(settingsStore, databaseManager) { repositori }.also { p ->
        // Self-order (bagian 4): pesanan menunggu jadi kandidat; tandai PAID otomatis hanya bila
        // tepat satu kandidat cocok DAN ada kasir yang login di perangkat ini.
        p.sumberTambahan = { outletId, waktu ->
            repositori.db.orderDao().daftarSelfOrderMenunggu(outletId)
                .filter { !com.pospintar.app.selforder.AturanSelfOrder.kedaluwarsa(it, waktu) }
                .map {
                    com.pospintar.app.payment.KandidatBayar(
                        it.id, com.pospintar.app.payment.JenisKandidat.SELF_ORDER, it.total,
                        it.createdAt - com.pospintar.app.payment.PencocokPembayaran.TOLERANSI_MS,
                        (it.kedaluwarsaPada ?: it.createdAt) + com.pospintar.app.payment.PencocokPembayaran.TOLERANSI_MS,
                    )
                }
        }
        p.aksiTambahan = { k, sumber ->
            val kasir = sessionManager.userIdTerautentikasi()
            if (kasir != null) {
                repositori.selfOrder.konfirmasiKasir(
                    k.id, kasir, settingsStore.izinkanStokMinus.first(), settingsStore.batasManual.first(),
                    otomatis = true, sumberOtomatis = sumber,
                )
            }
        }
    }

    /** Foto bukti bayar di penyimpanan privat aplikasi. */
    val penyimpanFotoBukti = com.pospintar.app.bukti.PenyimpanFotoBukti(appContext)

    /** Jalankan penghapusan foto bukti sekali (setelah rekonsiliasi / tutup shift). */
    fun bersihkanFotoBuktiSekarang() = com.pospintar.app.bukti.HapusFotoBuktiWorker.jalankanSekarang(appContext)

    /** Jadwalkan satu kali jalan SyncWorker setelah transaksi berhasil (T10.3). */
    fun jadwalkanSyncSekali() = SyncWorker.jadwalkanSekali(appContext)

    val backupExporter = BackupExporter(appContext, databaseManager, kredensial, settingsStore)
    val backupRestorer = BackupRestorer(appContext, databaseManager, databaseKeyProvider, kredensial, settingsStore)

    /** Backup otomatis saat tutup shift (R38-AC15): folder + password diatur Owner. */
    val backupOtomatis = KonfigurasiBackupOtomatis(settingsStore, secureStore)

    /** Antrekan backup otomatis bila aktif. true = dijadwalkan. */
    suspend fun jadwalkanBackupOtomatisBilaAktif(): Boolean {
        if (!backupOtomatis.aktif()) return false
        BackupOtomatis.jadwalkan(appContext)
        return true
    }

    /**
     * Keputusan Owner 1: sekali per instalasi (dan sekali lagi setelah restore backup), hitung ulang
     * HPP semua menu ber-resep menjadi HPP lengkap (bahan + tenaga kerja + overhead). Dijalankan di
     * [appScope] setelah database terbuka (StartupViewModel) dan langsung setelah restore berhasil
     * (PulihkanViewModel). Tanda di [SettingsStore.hppLengkapSelesai] baru diset
     * setelah berhasil; gagal hanya dicatat (tidak membuat aplikasi berhenti) dan dicoba lagi saat
     * start berikutnya. Aman diulang: produk yang HPP-nya sudah benar tidak ditulis ulang.
     * hppSnapshot penjualan lama tidak disentuh.
     */
    fun hitungUlangHppSekali() {
        appScope.launch {
            try {
                if (settingsStore.hppLengkapSelesai.first()) return@launch
                repositori.bahanBaku.hitungUlangHppSemuaMenuBerResep()
                settingsStore.setHppLengkapSelesai(true)
            } catch (e: Exception) {
                SafeLog.w("Hitung ulang HPP lengkap gagal; dicoba lagi saat start berikutnya", e)
            }
        }
    }

    @Volatile
    private var cache: Repositori? = null

    /** Repository untuk database yang sedang terbuka. Melempar bila database belum dibuka. */
    val repositori: Repositori
        get() {
            val db = databaseManager.database ?: error("Database belum dibuka")
            cache?.takeIf { it.db === db }?.let { return it }
            synchronized(this) {
                cache?.takeIf { it.db === db }?.let { return it }
                return Repositori(
                    db, settingsStore, secureStore, pinHasher, kredensial, layananPin, layananKode,
                    kodePerangkat = { kodePerangkatAktif },
                    // C-01: pelaku kelola akun = pengguna yang login lewat PIN dan tidak terkunci.
                    sesiPelaku = sessionManager::userIdTerautentikasi,
                    // A2: dievaluasi saat konfirmasi manual (bukan saat Repositori dibuat).
                    gatewayTerkonfigurasi = { gatewayTersedia() },
                    // Masa aktivasi habis / jam mundur: tolak penjualan tunai baru.
                    bolehPenjualanBaru = penjagaAktivasi::bolehPenjualan,
                )
                    .also { cache = it }
            }
        }
}

/** Kumpulan repository per domain (T4.1) untuk satu instance database. */
class Repositori(
    val db: AppDatabase,
    settingsStore: SettingsStore,
    secureStore: SecureStore,
    pinHasher: PinHasher,
    kredensial: KredensialStore,
    layananPin: LayananPin,
    layananKode: LayananKodePemulihan,
    /** Kode perangkat 2 karakter bila sync aktif (T10A.9, R43-AC10). */
    kodePerangkat: () -> String? = { null },
    /** Id pengguna sesi login sah (lolos PIN, tidak terkunci) untuk otorisasi kelola akun (C-01). */
    sesiPelaku: () -> String?,
    /** A2: true bila gateway nyata terkonfigurasi; Mode Demo hanya sah bila false (R16-AC2c). */
    gatewayTerkonfigurasi: suspend () -> Boolean = { false },
    /** Masa aktivasi masih memperbolehkan penjualan baru (prod); default true. */
    bolehPenjualanBaru: suspend () -> Boolean = { true },
) {
    val audit = AuditRepository(db)
    val outlet = OutletRepository(db, settingsStore, audit)
    val user = UserRepository(db, secureStore)
    val auth = AuthRepository(db, kredensial, layananPin, layananKode, audit, settingsStore)
    val produk = ProdukRepository(db)
    val bahanBaku = BahanBakuRepository(db)
    val inventory = InventoryRepository(db, audit)
    val order = OrderRepository(db)
    val kasir = KasirRepository(
        db, kodePerangkat = kodePerangkat, settingsStore = settingsStore, bolehPenjualanBaru = bolehPenjualanBaru,
    )
    val meja = MejaRepository(db)
    val billMeja = BillMejaUseCase(RoomPortKasir(db), RoomPortMeja(db), pembangunKalkulator = kasir.pembangunKalkulator)
    val mergeSplit = MergeSplitUseCase(RoomPortKasir(db), RoomPortMeja(db), pembangunKalkulator = kasir.pembangunKalkulator)
    val payment = PaymentUseCase(RoomPortKasir(db), kasir.checkout, gatewayTerkonfigurasi = gatewayTerkonfigurasi)
    /** Mode self-order tablet (bagian 4). */
    val selfOrder = com.pospintar.app.data.repository.SelfOrderUseCase(RoomPortKasir(db), kasir.checkout, kasir.keranjang)
    val laporan = LaporanRepository(db)
    val crm = CrmRepository(db)
    val pembelian = PembelianRepository(db, audit)
    val shift = ShiftRepository(db, audit)
    val toko = com.pospintar.app.data.repository.TokoRepository(db)
    val karyawan = KaryawanRepository(db, layananPin, audit, sesiPelaku)
    val demoSeeder = DemoSeeder(db, user, pinHasher)
}
