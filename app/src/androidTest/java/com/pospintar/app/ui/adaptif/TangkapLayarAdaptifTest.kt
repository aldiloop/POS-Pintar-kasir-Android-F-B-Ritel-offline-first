package com.pospintar.app.ui.adaptif

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Density
import com.pospintar.app.ui.screens.kelola.KelolaScreen
import com.pospintar.app.ui.screens.laporan.GrafikBatangOmzet
import com.pospintar.app.util.DataGrafik
import com.pospintar.app.data.dao.OmzetHarian
import com.pospintar.app.data.dao.OmzetPerJam
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.pospintar.app.PosPintarApp
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.Peran
import com.pospintar.app.data.repository.HasilCheckout
import com.pospintar.app.data.repository.HasilKeranjang
import com.pospintar.app.ui.navigation.PosNavHost
import com.pospintar.app.ui.navigation.Rute
import com.pospintar.app.ui.screens.auth.DialogPin
import com.pospintar.app.ui.screens.inventori.ProdukScreen
import com.pospintar.app.ui.screens.kasir.DialogItemCepat
import com.pospintar.app.ui.screens.kasir.KeranjangScreen
import com.pospintar.app.ui.screens.kasir.RiwayatScreen
import com.pospintar.app.ui.screens.laporan.LaporanScreen
import com.pospintar.app.ui.screens.settings.PembayaranScreen
import com.pospintar.app.ui.screens.settings.PengaturanScreen
import com.pospintar.app.ui.screens.toko.PiutangScreen
import com.pospintar.app.ui.theme.PosPintarTheme
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Tangkapan layar R50 (bukan uji fungsional): layar asli dengan data demo dirender di kotak
 * 360×640 dp (HP potret) dan 1024×768 dp (tablet landscape), [LocalUkuranLayar] diatur sesuai
 * ukuran itu. PNG disimpan di `files/tangkapan/` aplikasi lalu ditarik workflow
 * `tangkapan-adaptif.yml` untuk diperiksa manual (teks terpotong, tombol berhimpitan, area kosong).
 * Perangkat uji harus ≥ 1024×768 dp (workflow mengatur `wm size`/`wm density`).
 */
@RunWith(AndroidJUnit4::class)
class TangkapLayarAdaptifTest {
    @get:org.junit.Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private class Layar(val nama: String, val lebar: Int, val tinggi: Int, val isi: @Composable () -> Unit)

    private var layar by mutableStateOf<Layar?>(null)
    private var hpPenuh = false

    private val folder: File by lazy {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        File(ctx.getExternalFilesDir(null), "tangkapan").apply { mkdirs() }
    }

    @Test
    fun tangkapSemua() {
        val nomorStruk = siapkanData()
        rule.setContent {
            val l = layar
            if (l != null) {
                key(l.nama, l.lebar) {
                    CompositionLocalProvider(LocalUkuranLayar provides UkuranLayar.dariDp(l.lebar.toFloat(), l.tinggi.toFloat())) {
                        PosPintarTheme(gelap = false) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopStart) {
                                Surface(
                                    color = MaterialTheme.colorScheme.background,
                                    modifier = (if (hpPenuh) Modifier.fillMaxSize() else Modifier.requiredSize(l.lebar.dp, l.tinggi.dp)).testTag(TAG),
                                ) { l.isi() }
                            }
                        }
                    }
                }
            }
        }
        val sesi = app().container.sessionManager
        // Argumen "ukuran": "hp" = layar HP sungguhan (jendela penuh, tanpa kotak), selain itu
        // kedua ukuran dirender dalam kotak di layar tablet.
        val args = InstrumentationRegistry.getArguments()
        hpPenuh = args.getString("ukuran") == "hp"
        val daftar = if (hpPenuh) listOf(360 to 640) else listOf(360 to 640, 1024 to 768)
        for ((w, h) in daftar) {
            val akhiran = (if (hpPenuh) "hp_" else "") + "${w}x$h"
            tangkap(Layar("kasir_$akhiran", w, h) { PosNavHost(ruteAwal = Rute.KASIR, sesi = sesi) })
            tangkap(Layar("keranjang_$akhiran", w, h) { KeranjangScreen(onKembali = {}, onBayar = {}, onDitahan = {}) })
            tangkap(Layar("riwayat_$akhiran", w, h) { RiwayatScreen(onKembali = {}, onBuka = {}) }) {
                if (w >= 840 && nomorStruk != null) rule.onNodeWithText(nomorStruk).performClick()
            }
            tangkap(Layar("produk_$akhiran", w, h) { ProdukScreen(onKembali = {}, onBuatPo = {}) }) {
                if (w >= 840) rule.onNodeWithText(PRODUK_DIKLIK, substring = true).performClick()
            }
            tangkap(Layar("piutang_$akhiran", w, h) { PiutangScreen(onKembali = {}) })
            // Grid Kelola: Owner F&B (item terbanyak), huruf normal dan huruf sistem 1,3×.
            tangkap(Layar("kelola_$akhiran", w, h) { KelolaOwnerFnb() })
            tangkap(Layar("kelola_huruf130_$akhiran", w, h) {
                val d = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(d.density, fontScale = 1.3f)) { KelolaOwnerFnb() }
            })
            tangkap(Layar("laporan_$akhiran", w, h) { LaporanScreen(onKembali = {}) })
            // Grafik Laporan: data 1 hari, 7 hari, 30 hari, per jam, dan kosong (data sintetis).
            tangkap(Layar("grafik_$akhiran", w, h) { ContohGrafik() })
            tangkap(Layar("pengaturan_$akhiran", w, h) {
                PengaturanScreen(
                    onKembali = {}, onBackup = {}, onKeamanan = {}, onGantiPin = {}, onSinkronisasi = {},
                    onPembayaran = {}, onBantuan = {}, onPrinter = {}, onResetDemoSelesai = {},
                )
            })
            tangkap(Layar("pembayaran_$akhiran", w, h) { PembayaranScreen(onKembali = {}) })
            // Bagian 1: panel konfirmasi QRIS (nominal kecil = satu tap, besar = checklist), Cek Mutasi, pengaturan.
            tangkap(Layar("qris_kecil_$akhiran", w, h) { ContohPanelQris(24_000) })
            tangkap(Layar("qris_besar_$akhiran", w, h) { ContohPanelQris(185_000) })
            tangkap(Layar("cekmutasi_$akhiran", w, h) { com.pospintar.app.ui.screens.laporan.CekMutasiScreen(onKembali = {}) })
            tangkap(Layar("pengaturan_qris_$akhiran", w, h) { com.pospintar.app.ui.screens.settings.PengaturanQrisScreen(onKembali = {}) })
            // Bagian 4: layar kasir pesanan self-order, mulai mode, dan tablet pelanggan (awal → menu).
            tangkap(Layar("selforder_kasir_$akhiran", w, h) { com.pospintar.app.ui.screens.selforder.PesananSelfOrderScreen(onKembali = {}) })
            tangkap(Layar("selforder_mulai_$akhiran", w, h) { com.pospintar.app.ui.screens.selforder.MulaiSelfOrderScreen(onKembali = {}) })
            tangkap(Layar("kiosk_awal_$akhiran", w, h) { com.pospintar.app.ui.screens.selforder.SelfOrderKiosk() })
            tangkap(Layar("kiosk_menu_$akhiran", w, h) { com.pospintar.app.ui.screens.selforder.SelfOrderKiosk() }) {
                rule.onNodeWithText("Mulai pesan").performClick()
            }
            // Dialog/sheet: jendela terpisah; semua root ditangkap.
            tangkap(Layar("itemcepat_$akhiran", w, h) { DialogItemCepat(onSimpan = { _, _, _ -> }, onBatal = {}) })
            tangkap(Layar("pin_$akhiran", w, h) {
                DialogPin(
                    judul = "PIN Pemilik", pesanAtas = null, panjangPin = 2, pesan = null, sedangProses = false,
                    onAngka = {}, onHapus = {}, onOk = {}, onBatal = {},
                )
            })
        }
    }

    @Composable
    private fun ContohPanelQris(jumlah: Long) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            com.pospintar.app.ui.screens.kasir.PanelKonfirmasiQris(
                jumlah = jumlah, namaMerchant = "TOKO UJI", perluChecklist = jumlah > 50_000, butuhPin = false,
                batasManual = 500_000, sibuk = false, foto = null, adaFoto = false, ocr = null,
                onSudahCek = { _, _ -> }, onVerifikasiNanti = {}, onFoto = {}, onHapusFoto = {},
            )
        }
    }

    @Composable
    private fun ContohGrafik() {
        val hariIni = java.time.LocalDate.now()
        fun tgl(mundur: Long) = hariIni.minusDays(mundur).toString()
        val satuHari = DataGrafik.harian(listOf(OmzetHarian(tgl(0), 24_000)), hariIni, 7)
        val tujuhHari = DataGrafik.harian(
            listOf(OmzetHarian(tgl(6), 120_000), OmzetHarian(tgl(4), 1_000), OmzetHarian(tgl(2), 845_000), OmzetHarian(tgl(0), 310_000)),
            hariIni, 7,
        )
        val tigaPuluh = DataGrafik.harian((0L..29L step 3).map { OmzetHarian(tgl(it), 50_000 + it * 9_000) }, hariIni, 30)
        val perJam = DataGrafik.perJam(listOf(OmzetPerJam(8, 36_000), OmzetPerJam(12, 152_000), OmzetPerJam(13, 98_000), OmzetPerJam(19, 64_000)))
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            GrafikBatangOmzet(satuHari, "1 hari")
            GrafikBatangOmzet(tujuhHari, "7 hari")
            GrafikBatangOmzet(tigaPuluh, "30 hari")
            GrafikBatangOmzet(perJam, "per jam")
            GrafikBatangOmzet(DataGrafik.harian(emptyList(), hariIni, 7), "kosong")
        }
    }

    @Composable
    private fun KelolaOwnerFnb() {
        KelolaScreen(
            mode = ModeUsaha.FNB, peran = Peran.OWNER, onLaporan = {}, onPembelian = {}, onShift = {}, onPiutang = {},
            onOutlet = {}, onSinkronisasi = {}, onCrm = {}, onMeja = {}, onKelolaMeja = {}, onLaporanPajak = {},
            onPaketBackup = {}, onCekMutasi = {},
        )
    }

    private fun tangkap(l: Layar, aksi: () -> Unit = {}) {
        rule.runOnIdle { layar = l }
        rule.waitForIdle()
        Thread.sleep(800)
        runCatching(aksi)
        rule.waitForIdle()
        Thread.sleep(800)
        rule.waitForIdle()
        runCatching { simpan(l.nama, rule.onNodeWithTag(TAG).captureToImage().asAndroidBitmap()) }
        // Dialog/bottom sheet ada di jendela sendiri (captureToImage kosong untuk jendela itu):
        // ambil tangkapan seluruh layar perangkat bila ada lebih dari satu root.
        if (rule.onAllNodes(isRoot()).fetchSemanticsNodes().size > 1) {
            InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()?.let { simpan(l.nama + "_layar", it) }
        }
    }

    private fun simpan(nama: String, bmp: Bitmap) {
        FileOutputStream(File(folder, "$nama.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun app() = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as PosPintarApp

    /** Data demo Ritel + Owner login + 3 transaksi lunas + keranjang berisi 3 item. */
    private fun siapkanData(): String? = runBlocking {
        val c = app().container
        c.databaseManager.buka()
        val repo = c.repositori
        val outletId = repo.demoSeeder.seedJikaPerlu(ModeUsaha.RETAIL)
        c.settingsStore.setOutletAktif(outletId, ModeUsaha.RETAIL)
        c.settingsStore.setOnboardingSelesai(true)
        val db = c.databaseManager.database!!
        val owner = db.userDao().ambilAktifPerPeran(Peran.OWNER).first()
        c.sessionManager.masuk(owner)
        repo.shift.bukaShift(outletId, owner.id, 200_000)
        val produk = db.produkDao().daftarProduk(outletId)
        var nomor: String? = null
        repeat(3) { n ->
            var orderId: String? = null
            produk.drop(n).take(2).forEach { p ->
                (repo.kasir.keranjang.tambahProduk(outletId, owner.id, p.id, izinkanStokMinus = true) as? HasilKeranjang.Berhasil)?.let { orderId = it.orderId }
            }
            orderId?.let { id ->
                (repo.kasir.checkout.bayarTunai(id, owner.id, 1_000_000, izinkanStokMinus = true) as? HasilCheckout.Berhasil)?.let { nomor = it.nomorStruk }
            }
        }
        // Bagian 1: satu transaksi QRIS "Verifikasi nanti" agar Cek Mutasi berisi.
        produk.take(1).forEach { p -> repo.kasir.keranjang.tambahProduk(outletId, owner.id, p.id, izinkanStokMinus = true) }
        db.orderDao().keranjangAktif(outletId, owner.id)?.let { o ->
            repo.payment.konfirmasiQrisStatis(
                o.id, owner.id, o.total,
                com.pospintar.app.data.repository.KonfirmasiQris(com.pospintar.app.data.repository.CaraKonfirmasiQris.VERIFIKASI_NANTI),
                penyetujuId = null, gatewayTersedia = false, batasManual = 100_000_000, ambangChecklist = 50_000,
                izinkanStokMinus = true,
            )
        }
        produk.take(3).forEach { p -> repo.kasir.keranjang.tambahProduk(outletId, owner.id, p.id, izinkanStokMinus = true) }
        // Bagian 4: QRIS statis contoh (CRC valid) + dua pesanan self-order bernominal sama dari dua tablet.
        val dasar = "00020101021153033605802ID5908TOKO UJI6007JAKARTA6304"
        c.settingsStore.setQrisStatis(dasar + com.pospintar.app.payment.QrisPayloadBuilder.crc16(dasar))
        for ((tablet, huruf) in listOf("ujiA" to "A", "ujiB" to "B")) {
            repo.kasir.keranjang.tambahProduk(
                outletId, com.pospintar.app.data.repository.SelfOrderUseCase.kasirKiosk(tablet), produk.first().id, izinkanStokMinus = true,
            )
            repo.selfOrder.buatPesanan(outletId, tablet, huruf, 5 * 60_000L, izinkanStokMinus = true)
        }
        PRODUK_DIKLIK = produk.first().nama
        nomor
    }

    private companion object {
        const val TAG = "layar"
        var PRODUK_DIKLIK = ""
    }
}
