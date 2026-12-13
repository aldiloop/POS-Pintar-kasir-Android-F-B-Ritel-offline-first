package com.pospintar.app.ui.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.res.stringResource
import com.pospintar.app.ui.viewmodel.PengingatTutupShiftViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.pospintar.app.BuildConfig
import com.pospintar.app.R
import com.pospintar.app.ui.screens.auth.BannerMasaAktivasi
import com.pospintar.app.ui.screens.auth.LayarPenjualanDiblokir
import com.pospintar.app.util.Aktivasi
import com.pospintar.app.ui.screens.LayarMemuat
import com.pospintar.app.ui.screens.LayarPesan
import com.pospintar.app.ui.screens.auth.AktivasiScreen
import com.pospintar.app.ui.screens.auth.AkunScreen
import com.pospintar.app.ui.screens.auth.GantiPinScreen
import com.pospintar.app.ui.screens.auth.KeamananAkunScreen
import com.pospintar.app.ui.screens.auth.LoginScreen
import com.pospintar.app.ui.screens.auth.LupaPinScreen
import com.pospintar.app.ui.screens.backup.BackupScreen
import com.pospintar.app.ui.screens.backup.PaketBackupScreen
import com.pospintar.app.ui.screens.backup.PulihkanScreen
import com.pospintar.app.ui.screens.bantuan.BantuanScreen
import com.pospintar.app.ui.screens.bantuan.ChangelogScreen
import com.pospintar.app.ui.screens.kelola.KelolaScreen
import com.pospintar.app.ui.screens.laporan.LaporanPajakScreen
import com.pospintar.app.ui.screens.crm.CrmScreen
import com.pospintar.app.ui.screens.hpp.HitungHppScreen
import com.pospintar.app.ui.screens.inventori.StockOpnameScreen
import com.pospintar.app.ui.screens.toko.PiutangScreen
import com.pospintar.app.ui.screens.inventori.ImporProdukScreen
import com.pospintar.app.ui.screens.inventori.PembelianScreen
import com.pospintar.app.ui.screens.inventori.ProdukScreen
import com.pospintar.app.ui.screens.kasir.CheckoutScreen
import com.pospintar.app.ui.screens.kasir.DitahanScreen
import com.pospintar.app.ui.screens.kasir.KatalogKasir
import com.pospintar.app.ui.screens.kasir.KeranjangScreen
import com.pospintar.app.ui.screens.kasir.PanelKeranjang
import com.pospintar.app.ui.adaptif.LocalUkuranLayar
import com.pospintar.app.ui.screens.kasir.QrisScreen
import com.pospintar.app.ui.screens.kasir.RiwayatScreen
import com.pospintar.app.ui.screens.kasir.StrukScreen
import com.pospintar.app.ui.screens.laporan.CekMutasiScreen
import com.pospintar.app.ui.screens.laporan.LaporanScreen
import com.pospintar.app.ui.screens.meja.MejaDaftarScreen
import com.pospintar.app.ui.screens.meja.MejaKelolaScreen
import com.pospintar.app.ui.screens.meja.MejaScreen
import com.pospintar.app.ui.screens.outlet.OutletScreen
import com.pospintar.app.ui.screens.shift.ShiftScreen
import com.pospintar.app.ui.screens.onboarding.KeamananScreen
import com.pospintar.app.ui.screens.onboarding.OnboardingScreen
import com.pospintar.app.ui.screens.scan.ScanScreen
import com.pospintar.app.ui.screens.settings.PengaturanScreen
import com.pospintar.app.ui.screens.settings.PembayaranScreen
import com.pospintar.app.ui.screens.settings.PrinterScreen
import com.pospintar.app.ui.screens.settings.SinkronisasiScreen
import com.pospintar.app.ui.viewmodel.NavigasiViewModel

/**
 * NavHost utama (T2.3, T5.6). Rute terlindungi dibungkus [composableTerjaga] sehingga guard peran
 * berlaku walau rute dibuka langsung (R25-AC3). Bila sesi berakhir (keluar, restore backup),
 * rute terlindungi mengarahkan kembali ke login dan seluruh back stack dibersihkan.
 *
 * Bottom nav utama (Kasir, Produk, HPP & Bahan Baku, Lainnya, Akun) tinggal di shell ini dan
 * hanya tampil di layar tab; Kasir adalah layar utama aplikasi (pengganti Beranda yang dihapus).
 */
@Composable
fun PosNavHost(
    ruteAwal: Rute,
    sesi: PenyediaSesi,
    navController: NavHostController = rememberNavController(),
) {
    val navVm: NavigasiViewModel = viewModel(factory = NavigasiViewModel.Factory)
    val peran by navVm.peran.collectAsStateWithLifecycle()
    val mode by navVm.mode.collectAsStateWithLifecycle()
    val sesiAktif by navVm.sesiAktif.collectAsStateWithLifecycle()
    val statusMasa by navVm.statusMasa.collectAsStateWithLifecycle()
    var tampilKonfirmasiKeluar by remember { mutableStateOf(false) }
    val entriSekarang by navController.currentBackStackEntryAsState()
    val tabAktif = when (entriSekarang?.destination?.route) {
        Rute.KASIR.path -> Rute.KASIR
        Rute.PRODUK.path -> Rute.PRODUK
        Rute.HITUNG_HPP.path -> Rute.HITUNG_HPP
        Rute.KELOLA.path -> Rute.KELOLA
        Rute.AKUN.path -> Rute.AKUN
        else -> null
    }

    /** Bersihkan seluruh back stack (ViewModel lama ikut dibuang) lalu buka [tujuan]. */
    fun keAwal(tujuan: Rute) {
        navController.navigate(tujuan.path) {
            popUpTo(navController.graph.id) { inclusive = true }
            launchSingleTop = true
        }
    }

    /** Pindah tab: kembali ke Kasir bila perlu, tanpa menumpuk back stack. */
    fun keTab(tujuan: Rute) {
        navController.navigate(tujuan.path) {
            popUpTo(Rute.KASIR.path) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val ukuran = LocalUkuranLayar.current

    /** Layar status + perpanjang kode aktivasi (hanya prod). */
    fun kePerpanjang() {
        navController.navigate(Rute.PERPANJANG_AKTIVASI.path) { launchSingleTop = true }
    }
    val bukaAktivasi: (() -> Unit)? = if (BuildConfig.IS_DEMO) null else ({ kePerpanjang() })

    val keadaanMasa = remember(statusMasa) { KeadaanMasaAktivasi(statusMasa, ::kePerpanjang) }
    CompositionLocalProvider(LocalMasaAktivasi provides keadaanMasa) {
    Scaffold(
        bottomBar = {
            // HP (< 600 dp): bottom nav. Tablet/landscape: NavigationRail di kiri (R50-AC2).
            if (tabAktif != null && ukuran.ringkas) {
                BarNavigasiUtama(
                    ruteAktif = tabAktif,
                    onKasir = { keTab(Rute.KASIR) },
                    onProduk = { keTab(Rute.PRODUK) },
                    onHpp = { keTab(Rute.HITUNG_HPP) },
                    onLainnya = { keTab(Rute.KELOLA) },
                    onAkun = { keTab(Rute.AKUN) },
                )
            }
        },
    ) { padding ->
    Column(Modifier.padding(padding).fillMaxSize()) {
    // H-7 dan masa tenggang (prod): banner di layar tab dengan tombol Perpanjang.
    if (tabAktif != null) BannerMasaAktivasi(statusMasa, ::kePerpanjang)
    Row(Modifier.weight(1f).fillMaxWidth()) {
    if (tabAktif != null && ukuran.pakaiRail) {
        RailNavigasiUtama(
            ruteAktif = tabAktif,
            onKasir = { keTab(Rute.KASIR) },
            onProduk = { keTab(Rute.PRODUK) },
            onHpp = { keTab(Rute.HITUNG_HPP) },
            onLainnya = { keTab(Rute.KELOLA) },
            onAkun = { keTab(Rute.AKUN) },
        )
    }
    NavHost(navController = navController, startDestination = ruteAwal.path, modifier = Modifier.weight(1f).fillMaxHeight()) {
        composable(Rute.AKTIVASI.path) {
            val onboardingSelesai by navVm.onboardingSelesai.collectAsStateWithLifecycle()
            val outletId by navVm.outletAktifId.collectAsStateWithLifecycle()
            AktivasiScreen(
                onSelesai = {
                    // Lanjut ke alur normal seperti bila aplikasi baru dibuka.
                    keAwal(
                        when {
                            onboardingSelesai -> Rute.LOGIN
                            outletId != null -> Rute.KEAMANAN
                            else -> Rute.ONBOARDING
                        },
                    )
                },
            )
        }
        composable(Rute.ONBOARDING.path) {
            OnboardingScreen(
                onSelesai = {
                    navController.navigate(Rute.KEAMANAN.path) {
                        popUpTo(Rute.ONBOARDING.path) { inclusive = true }
                    }
                },
                onPulihkanBackup = { navController.navigate(Rute.PULIHKAN_BACKUP.path) },
            )
        }
        composable(Rute.KEAMANAN.path) {
            KeamananScreen(onLanjut = { keAwal(Rute.LOGIN) })
        }
        composable(Rute.PULIHKAN_BACKUP.path) {
            PulihkanScreen(
                onSelesai = { keAwal(Rute.LOGIN) },
                onKembali = { navController.popBackStack() },
                onBuatBackupDulu = { navController.navigate(Rute.BACKUP.path) },
            )
        }
        composable(Rute.LOGIN.path) {
            LoginScreen(
                onMasuk = { keAwal(Rute.KASIR) },
                onLupaPin = { navController.navigate(Rute.LUPA_PIN.path) },
            )
        }
        composable(Rute.LUPA_PIN.path) {
            LupaPinScreen(onSelesai = { navController.popBackStack() })
        }
        composableTerjaga(Rute.MEJA, sesi, { keAwal(Rute.LOGIN) }) { backStack ->
            MejaScreen(
                tableId = backStack.arguments?.getString("tableId") ?: "",
                onKembali = { navController.popBackStack() },
                onBayar = { orderId -> navController.navigate(TujuanRute.checkout(orderId)) },
            )
        }
        composableTerjaga(Rute.MEJA_KELOLA, sesi, { keAwal(Rute.LOGIN) }) {
            MejaKelolaScreen(onKembali = { navController.popBackStack() })
        }
        composableTerjaga(Rute.MEJA_DAFTAR, sesi, { keAwal(Rute.LOGIN) }) {
            MejaDaftarScreen(
                onKembali = { navController.popBackStack() },
                onMeja = { tableId -> navController.navigate(TujuanRute.meja(tableId)) },
            )
        }
        composableTerjaga(Rute.KASIR, sesi, { keAwal(Rute.LOGIN) }) {
            if (ukuran.splitKasir) {
                // Tablet landscape (R50-AC3): katalog + keranjang permanen berdampingan. Kedua
                // panel memakai CartViewModel yang sama (satu back stack entry), tanpa bilah
                // keranjang bawah.
                Row(Modifier.fillMaxSize()) {
                    KatalogKasir(
                        onKeranjang = {},
                        onScan = { navController.navigate(Rute.SCAN.path) },
                        onDitahan = { navController.navigate(Rute.DITAHAN.path) },
                        onRiwayat = { navController.navigate(Rute.RIWAYAT.path) },
                        tampilBilahKeranjang = false,
                        onSelfOrder = { navController.navigate(Rute.SELF_ORDER_PESANAN.path) },
                        modifier = Modifier.weight(0.62f).fillMaxHeight(),
                    )
                    VerticalDivider()
                    PanelKeranjang(
                        onBayar = { navController.navigate(TujuanRute.checkout()) },
                        onDitahan = { navController.navigate(Rute.DITAHAN.path) },
                        modifier = Modifier.weight(0.38f).fillMaxHeight(),
                    )
                }
            } else {
                KatalogKasir(
                    onKeranjang = { navController.navigate(Rute.KERANJANG.path) },
                    onScan = { navController.navigate(Rute.SCAN.path) },
                    onDitahan = { navController.navigate(Rute.DITAHAN.path) },
                    onRiwayat = { navController.navigate(Rute.RIWAYAT.path) },
                    onSelfOrder = { navController.navigate(Rute.SELF_ORDER_PESANAN.path) },
                )
            }
        }
        composableTerjaga(Rute.KERANJANG, sesi, { keAwal(Rute.LOGIN) }) {
            KeranjangScreen(
                onKembali = { navController.popBackStack() },
                onBayar = { navController.navigate(TujuanRute.checkout()) },
                onDitahan = { navController.navigate(Rute.DITAHAN.path) },
            )
        }
        composableTerjaga(Rute.DITAHAN, sesi, { keAwal(Rute.LOGIN) }) {
            DitahanScreen(
                onKembali = { navController.popBackStack() },
                // Split-pane: keranjang sudah tampil di layar Kasir, jadi kembali ke sana.
                onDilanjutkan = {
                    if (ukuran.splitKasir) keTab(Rute.KASIR) else navController.navigate(Rute.KERANJANG.path)
                },
            )
        }
        composableTerjaga(Rute.SCAN, sesi, { keAwal(Rute.LOGIN) }) {
            ScanScreen(
                onKembali = { navController.popBackStack() },
                onTambahProduk = { barcode -> navController.navigate(TujuanRute.produkBaru(barcode)) },
            )
        }
        composableTerjaga(Rute.CHECKOUT, sesi, { keAwal(Rute.LOGIN) }) { backStack ->
            CheckoutScreen(
                onKembali = { navController.popBackStack() },
                onSelesai = { orderId ->
                    navController.navigate(TujuanRute.struk(orderId, salinan = false, baru = true)) {
                        popUpTo(Rute.KERANJANG.path) { inclusive = true }
                    }
                },
                orderId = backStack.arguments?.getString("orderId"),
                onQris = { orderId -> navController.navigate(TujuanRute.qris(orderId)) },
            )
        }
        composableTerjaga(Rute.QRIS, sesi, { keAwal(Rute.LOGIN) }) { backStack ->
            QrisScreen(
                orderId = backStack.arguments?.getString("orderId") ?: "",
                onKembali = { navController.popBackStack() },
                onLunas = { orderId ->
                    navController.navigate(TujuanRute.struk(orderId, salinan = false, baru = true)) {
                        popUpTo(Rute.CHECKOUT.path) { inclusive = true }
                    }
                },
            )
        }
        composableTerjaga(Rute.CEK_MUTASI, sesi, { keAwal(Rute.LOGIN) }) {
            CekMutasiScreen(onKembali = { navController.popBackStack() })
        }
        composableTerjaga(Rute.PRODUK, sesi, { keAwal(Rute.LOGIN) }) {
            ProdukScreen(
                onKembali = { navController.popBackStack() },
                onBuatPo = { navController.navigate(Rute.PEMBELIAN.path) },
                onAturResep = { id -> navController.navigate(TujuanRute.hitungHppMenu(id)) },
                onImpor = { navController.navigate(Rute.IMPOR_PRODUK.path) },
                onOpname = { navController.navigate(Rute.STOCK_OPNAME.path) },
            )
        }
        composableTerjaga(Rute.IMPOR_PRODUK, sesi, { keAwal(Rute.LOGIN) }) {
            ImporProdukScreen(onKembali = { navController.popBackStack() })
        }
        composableTerjaga(Rute.STOCK_OPNAME, sesi, { keAwal(Rute.LOGIN) }) {
            StockOpnameScreen(onKembali = { navController.popBackStack() })
        }
        composableTerjaga(Rute.PIUTANG, sesi, { keAwal(Rute.LOGIN) }) {
            PiutangScreen(onKembali = { navController.popBackStack() })
        }
        composableTerjaga(Rute.HITUNG_HPP, sesi, { keAwal(Rute.LOGIN) }) {
            HitungHppScreen(onKembali = { navController.popBackStack() })
        }
        composableTerjaga(Rute.HITUNG_HPP_MENU, sesi, { keAwal(Rute.LOGIN) }) { backStack ->
            HitungHppScreen(
                onKembali = { navController.popBackStack() },
                produkIdAwal = backStack.arguments?.getString("produkId"),
            )
        }
        composableTerjaga(Rute.PEMBELIAN, sesi, { keAwal(Rute.LOGIN) }) {
            PembelianScreen(onKembali = { navController.popBackStack() })
        }
        composableTerjaga(Rute.LAPORAN, sesi, { keAwal(Rute.LOGIN) }) {
            LaporanScreen(onKembali = { navController.popBackStack() })
        }
        composableTerjaga(Rute.SHIFT, sesi, { keAwal(Rute.LOGIN) }) {
            ShiftScreen(onKembali = { navController.popBackStack() })
        }
        composableTerjaga(Rute.OUTLET, sesi, { keAwal(Rute.LOGIN) }) {
            OutletScreen(
                onKembali = { navController.popBackStack() },
                onLaporan = { navController.navigate(Rute.LAPORAN.path) },
            )
        }
        composableTerjaga(Rute.CRM, sesi, { keAwal(Rute.LOGIN) }) {
            CrmScreen(onKembali = { navController.popBackStack() })
        }
        composableTerjaga(Rute.STRUK, sesi, { keAwal(Rute.LOGIN) }) { backStack ->
            val args = backStack.arguments
            StrukScreen(
                orderId = args?.getString("orderId") ?: "",
                salinan = args?.getBoolean("salinan") ?: false,
                baru = args?.getBoolean("baru") ?: false,
                onKembali = { navController.popBackStack() },
                onTransaksiBaru = { keAwal(Rute.KASIR) },
                onAturPrinter = { navController.navigate(Rute.PRINTER.path) },
            )
        }
        composableTerjaga(Rute.RIWAYAT, sesi, { keAwal(Rute.LOGIN) }) {
            RiwayatScreen(
                onKembali = { navController.popBackStack() },
                onBuka = { orderId -> navController.navigate(TujuanRute.struk(orderId, salinan = true, baru = false)) },
                onTransaksiBaru = { keAwal(Rute.KASIR) },
                onAturPrinter = { navController.navigate(Rute.PRINTER.path) },
            )
        }
        composableTerjaga(Rute.PRINTER, sesi, { keAwal(Rute.LOGIN) }) {
            PrinterScreen(onKembali = { navController.popBackStack() })
        }
        composableTerjaga(Rute.PRODUK_BARU, sesi, { keAwal(Rute.LOGIN) }) { backStack ->
            // Form produk lengkap (T14.2): barcode dari hasil scan sudah terisi di form.
            ProdukScreen(
                onKembali = { navController.popBackStack() },
                onBuatPo = { navController.navigate(Rute.PEMBELIAN.path) },
                barcodeAwal = backStack.arguments?.getString("barcode"),
                onAturResep = { id -> navController.navigate(TujuanRute.hitungHppMenu(id)) },
            )
        }
        composableTerjaga(Rute.PENGATURAN, sesi, { keAwal(Rute.LOGIN) }) {
            PengaturanScreen(
                onKembali = { navController.popBackStack() },
                onBackup = { navController.navigate(Rute.BACKUP.path) },
                onKeamanan = { navController.navigate(Rute.KEAMANAN_AKUN.path) },
                onGantiPin = { navController.navigate(Rute.GANTI_PIN.path) },
                onSinkronisasi = { navController.navigate(Rute.SINKRONISASI.path) },
                onPembayaran = { navController.navigate(Rute.PEMBAYARAN.path) },
                onKonfirmasiQris = { navController.navigate(Rute.PENGATURAN_QRIS.path) },
                onBantuan = { navController.navigate(Rute.BANTUAN.path) },
                onPrinter = { navController.navigate(Rute.PRINTER.path) },
                onResetDemoSelesai = { keAwal(Rute.KEAMANAN) },
                onAktivasi = bukaAktivasi,
            )
        }
        composableTerjaga(Rute.PEMBAYARAN, sesi, { keAwal(Rute.LOGIN) }) {
            PembayaranScreen(onKembali = { navController.popBackStack() })
        }
        composableTerjaga(Rute.PENGATURAN_QRIS, sesi, { keAwal(Rute.LOGIN) }) {
            com.pospintar.app.ui.screens.settings.PengaturanQrisScreen(onKembali = { navController.popBackStack() })
        }
        composableTerjaga(Rute.SINKRONISASI, sesi, { keAwal(Rute.LOGIN) }) {
            SinkronisasiScreen(
                onKembali = { navController.popBackStack() },
                onBackup = { navController.navigate(Rute.BACKUP.path) },
            )
        }
        composableTerjaga(Rute.BACKUP, sesi, { keAwal(Rute.LOGIN) }) {
            BackupScreen(
                onKembali = { navController.popBackStack() },
                onPulihkan = { navController.navigate(Rute.PULIHKAN_BACKUP.path) },
            )
        }
        composableTerjaga(Rute.KEAMANAN_AKUN, sesi, { keAwal(Rute.LOGIN) }) {
            KeamananAkunScreen(
                onKembali = { navController.popBackStack() },
                onGantiPin = { navController.navigate(Rute.GANTI_PIN.path) },
            )
        }
        composableTerjaga(Rute.GANTI_PIN, sesi, { keAwal(Rute.LOGIN) }) {
            GantiPinScreen(onSelesai = { navController.popBackStack() })
        }
        // --- R49: kepatuhan & dukungan ---
        composableTerjaga(Rute.LAPORAN_PAJAK, sesi, { keAwal(Rute.LOGIN) }) {
            LaporanPajakScreen(onKembali = { navController.popBackStack() })
        }
        composableTerjaga(Rute.PAKET_BACKUP, sesi, { keAwal(Rute.LOGIN) }) {
            PaketBackupScreen(
                onKembali = { navController.popBackStack() },
                onPulihkan = { navController.navigate(Rute.PULIHKAN_BACKUP.path) },
                onBackupBiasa = { navController.navigate(Rute.BACKUP.path) },
            )
        }
        composableTerjaga(Rute.BANTUAN, sesi, { keAwal(Rute.LOGIN) }) {
            BantuanScreen(
                onKembali = { navController.popBackStack() },
                onChangelog = { navController.navigate(Rute.CHANGELOG.path) },
            )
        }
        composableTerjaga(Rute.CHANGELOG, sesi, { keAwal(Rute.LOGIN) }) {
            ChangelogScreen(onKembali = { navController.popBackStack() })
        }
        composableTerjaga(Rute.KELOLA, sesi, { keAwal(Rute.LOGIN) }) {
            KelolaScreen(
                mode = mode,
                peran = peran,
                onLaporan = { navController.navigate(Rute.LAPORAN.path) },
                onPembelian = { navController.navigate(Rute.PEMBELIAN.path) },
                onShift = { navController.navigate(Rute.SHIFT.path) },
                onPiutang = { navController.navigate(Rute.PIUTANG.path) },
                onOutlet = { navController.navigate(Rute.OUTLET.path) },
                onSinkronisasi = { navController.navigate(Rute.SINKRONISASI.path) },
                onCrm = { navController.navigate(Rute.CRM.path) },
                onMeja = { navController.navigate(Rute.MEJA_DAFTAR.path) },
                onKelolaMeja = { navController.navigate(Rute.MEJA_KELOLA.path) },
                onLaporanPajak = { navController.navigate(Rute.LAPORAN_PAJAK.path) },
                onPaketBackup = { navController.navigate(Rute.PAKET_BACKUP.path) },
                onCekMutasi = { navController.navigate(Rute.CEK_MUTASI.path) },
                onSelfOrder = { navController.navigate(Rute.SELF_ORDER_PESANAN.path) },
                onModeSelfOrder = { navController.navigate(Rute.SELF_ORDER_MULAI.path) },
            )
        }
        composableTerjaga(Rute.SELF_ORDER_PESANAN, sesi, { keAwal(Rute.LOGIN) }) {
            com.pospintar.app.ui.screens.selforder.PesananSelfOrderScreen(onKembali = { navController.popBackStack() })
        }
        composableTerjaga(Rute.SELF_ORDER_MULAI, sesi, { keAwal(Rute.LOGIN) }) {
            com.pospintar.app.ui.screens.selforder.MulaiSelfOrderScreen(onKembali = { navController.popBackStack() })
        }
        composableTerjaga(Rute.AKUN, sesi, { keAwal(Rute.LOGIN) }) {
            AkunScreen(
                sesi = sesiAktif,
                peran = peran,
                onGantiPin = { navController.navigate(Rute.GANTI_PIN.path) },
                onBantuan = { navController.navigate(Rute.BANTUAN.path) },
                onPengaturan = { navController.navigate(Rute.PENGATURAN.path) },
                onKunciLayar = { navVm.kunci() },
                onKeluar = { tampilKonfirmasiKeluar = true },
            )
        }
        composableTerjaga(Rute.PERPANJANG_AKTIVASI, sesi, { keAwal(Rute.LOGIN) }) {
            if (BuildConfig.IS_DEMO) {
                // Demo tidak memakai aktivasi; rute ini tidak punya pintu masuk di demo.
                LaunchedEffect(Unit) { navController.popBackStack() }
                LayarMemuat()
            } else {
                AktivasiScreen(onSelesai = { navController.popBackStack() }, perpanjang = true)
            }
        }
    }
    }
    }
    }
    }
    // F2: keluar akun wajib dikonfirmasi dulu.
    if (tampilKonfirmasiKeluar) {
        AlertDialog(
            onDismissRequest = { tampilKonfirmasiKeluar = false },
            title = { Text(stringResource(R.string.keluar_konfirmasi_judul)) },
            text = { Text(stringResource(R.string.keluar_konfirmasi_teks)) },
            confirmButton = {
                TextButton(onClick = { tampilKonfirmasiKeluar = false; navVm.keluar() }) {
                    Text(stringResource(R.string.keluar), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { tampilKonfirmasiKeluar = false }) { Text(stringResource(R.string.batal)) }
            },
        )
    }

    // Pengingat tutup shift (R26-AC8): konfirmasi dulu, tidak pernah menutup shift sendiri.
    val pengingatVm: PengingatTutupShiftViewModel = viewModel(factory = PengingatTutupShiftViewModel.Factory)
    val jamPengingat by pengingatVm.tampil.collectAsStateWithLifecycle()
    jamPengingat?.let { jam ->
        if (sesiAktif != null) {
            AlertDialog(
                onDismissRequest = pengingatVm::nanti,
                title = { Text(stringResource(R.string.shift_pengingat_judul)) },
                text = { Text(stringResource(R.string.shift_pengingat_pesan, jam)) },
                confirmButton = {
                    TextButton(onClick = {
                        pengingatVm.tutupSekarang()
                        navController.navigate(Rute.SHIFT.path) { launchSingleTop = true }
                    }) { Text(stringResource(R.string.shift_tutup)) }
                },
                dismissButton = {
                    TextButton(onClick = pengingatVm::nanti) { Text(stringResource(R.string.shift_pengingat_nanti)) }
                },
            )
        }
    }
}

/** Status masa aktivasi + aksi buka layar perpanjang, untuk [composableTerjaga]. */
private data class KeadaanMasaAktivasi(val status: Aktivasi.StatusMasa?, val onPerpanjang: () -> Unit)

private val LocalMasaAktivasi = compositionLocalOf { KeadaanMasaAktivasi(null) {} }

/**
 * Mendaftarkan rute dengan pemeriksaan [Rute.boleh] sebelum isi layar dirender. Tanpa sesi →
 * kembali ke login; peran tidak berhak → layar "Akses ditolak". Rute [Rute.penjualanBaru]
 * diganti layar penjelasan bila masa aktivasi prod habis atau jam HP mundur (data tidak
 * dikunci: rute lain tetap terbuka). Selama status prod belum terbaca, rute itu menampilkan
 * layar memuat. Sisi domain juga menolak: CheckoutUseCase.bayarTunai dan jalur mulai bayar di
 * PaymentUseCase (kasbon, tunai sebagian, buat QRIS, manual kartu/e-wallet).
 */
private fun NavGraphBuilder.composableTerjaga(
    rute: Rute,
    sesi: PenyediaSesi,
    keLogin: () -> Unit,
    isi: @Composable (androidx.navigation.NavBackStackEntry) -> Unit,
) {
    composable(rute.path) { backStack ->
        val peran by sesi.peranAktif.collectAsStateWithLifecycle()
        when {
            peran == null -> {
                LaunchedEffect(Unit) { keLogin() }
                LayarMemuat()
            }
            !rute.boleh(peran) -> LayarPesan(
                judul = stringResource(R.string.akses_ditolak_judul),
                pesan = stringResource(R.string.akses_ditolak_pesan),
                teksTombol = null,
                onTombol = {},
            )
            else -> {
                val masa = LocalMasaAktivasi.current
                val status = masa.status
                when {
                    !rute.penjualanBaru -> isi(backStack)
                    // Status belum terbaca (prod, sesaat setelah buka): tunggu, jangan buka dulu.
                    status == null -> LayarMemuat()
                    !Aktivasi.bolehPenjualan(status) -> LayarPenjualanDiblokir(status, masa.onPerpanjang)
                    else -> isi(backStack)
                }
            }
        }
    }
}
