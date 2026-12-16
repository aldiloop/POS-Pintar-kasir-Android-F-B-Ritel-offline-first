package com.pospintar.app.ui.screenshot

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pospintar.app.ui.navigation.BarNavigasiUtama
import com.pospintar.app.ui.navigation.Rute
import com.pospintar.app.ui.screens.BadgeStatus
import com.pospintar.app.ui.screens.KartuPos
import com.pospintar.app.ui.screens.TombolGaris
import com.pospintar.app.ui.screens.TombolUtama
import com.pospintar.app.ui.theme.LocalWarnaPos
import com.pospintar.app.ui.theme.PosPintarTheme
import com.pospintar.app.ui.theme.RadiusPos
import com.pospintar.app.util.RupiahFormatter
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Render headless 20 layar turunan (acuan design-terapan-2026-12-16/turunan/01..20) memakai
 * komponen UI + token tema aplikasi (KartuPos, BadgeStatus, TombolUtama, RadiusPos) dan data
 * contoh berlabel DataContohScreenshot. Fixture hanya untuk screenshot test, bukan data produksi.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w390dp-h884dp-port-mdpi", application = Application::class)
class TurunanScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private fun rekam(nama: String, isi: @Composable () -> Unit) {
        compose.setContent { isi() }
        compose.rekam("turunan/$nama")
    }

    @Composable
    private fun Bingkai(
        judul: String,
        tab: Rute? = null,
        isi: @Composable ColumnScope.() -> Unit,
    ) {
        PosPintarTheme {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Column(Modifier.fillMaxSize()) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = {}) {
                            Icon(Icons.Filled.ArrowBack, contentDescription = "Kembali")
                        }
                        Text(
                            judul,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Column(
                        Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        content = isi,
                    )
                    if (tab != null) {
                        BarNavigasiUtama(tab, {}, {}, {}, {}, {})
                    }
                }
            }
        }
    }

    @Composable
    private fun LayarTanpaBack(judul: String, isi: @Composable ColumnScope.() -> Unit) {
        PosPintarTheme {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Column(Modifier.fillMaxSize()) {
                    Text(
                        judul,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    )
                    Column(
                        Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        content = isi,
                    )
                }
            }
        }
    }

    @Composable
    private fun BarisItem(
        nama: String,
        sub: String,
        harga: Long,
        qty: String? = null,
    ) {
        KartuPos(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(nama, style = MaterialTheme.typography.titleMedium)
                    Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (qty != null) {
                    Text("$qty×", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(12.dp))
                }
                Text(RupiahFormatter.format(harga), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
    }

    @Composable
    private fun BarisMenu(ikon: ImageVector, judul: String, sub: String) {
        KartuPos(onClick = {}, modifier = Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(ikon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(judul, style = MaterialTheme.typography.titleMedium)
                    Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    @Composable
    private fun Field(label: String, nilai: String) {
        OutlinedTextField(
            value = nilai,
            onValueChange = {},
            label = { Text(label) },
            singleLine = true,
            shape = RoundedCornerShape(RadiusPos.chip),
            modifier = Modifier.fillMaxWidth(),
        )
    }

    @Composable
    private fun KartuTotal(label: String, nilai: Long) {
        KartuPos(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(
                    RupiahFormatter.format(nilai),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }

    @Composable
    private fun PapanAngka() {
        val tombol = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "00", "0", "⌫")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            tombol.chunked(3).forEach { baris ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    baris.forEach { t ->
                        Surface(
                            onClick = {},
                            shape = RoundedCornerShape(RadiusPos.tombol),
                            color = MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                        ) {
                            Box(Modifier.padding(14.dp), contentAlignment = Alignment.Center) {
                                Text(t, style = MaterialTheme.typography.titleLarge)
                            }
                        }
                    }
                }
            }
        }
    }

    @Test
    fun t01KasirKeranjang() {
        rekam("01-kasir-keranjang") {
            Bingkai("Keranjang", Rute.KASIR) {
                Spacer(Modifier.height(4.dp))
                BarisItem("Ayam Geprek", "Level sedang", 30_000, "2")
                BarisItem("Es Teh Manis", "Es sedikit", 5_000, "1")
                BarisItem("Air Mineral 600ml", "", 4_000, "1")
                Spacer(Modifier.weight(1f))
                KartuTotal("Total", 39_000)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TombolGaris("Tahan", {}, Modifier.weight(1f))
                    TombolUtama("Bayar", {}, Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    @Test
    fun t02KasirCheckoutTunai() {
        rekam("02-kasir-checkout-tunai") {
            Bingkai("Pembayaran Tunai", Rute.KASIR) {
                KartuTotal("Total tagihan", 39_000)
                Field("Uang diterima", "Rp50.000")
                KartuPos(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text("Kembalian", Modifier.weight(1f))
                        Text("Rp11.000", fontWeight = FontWeight.Bold)
                    }
                }
                PapanAngka()
                TombolUtama("Bayar Tunai Rp39.000", {})
            }
        }
    }

    @Test
    fun t03KasirQris() {
        rekam("03-kasir-qris") {
            Bingkai("QRIS", Rute.KASIR) {
                KartuTotal("Total tagihan", 39_000)
                KartuPos(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            Modifier.size(180.dp).clip(RoundedCornerShape(RadiusPos.kartu))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("QRIS", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        }
                        Text("Menunggu pembayaran…", style = MaterialTheme.typography.bodyMedium)
                        BadgeStatus(
                            "Belum terverifikasi",
                            warnaTeks = LocalWarnaPos.current.peringatan,
                            warnaWadah = LocalWarnaPos.current.peringatanWadah,
                            ikon = Icons.Filled.Warning,
                        )
                    }
                }
                TombolGaris("Pelanggan sudah bayar (konfirmasi manual)", {})
                TombolUtama("Batal", {})
            }
        }
    }

    @Test
    fun t04KasirStruk() {
        rekam("04-kasir-struk") {
            Bingkai("Struk", Rute.KASIR) {
                BadgeStatus(
                    "Lunas terverifikasi",
                    warnaTeks = LocalWarnaPos.current.sukses,
                    warnaWadah = LocalWarnaPos.current.suksesWadah,
                    ikon = Icons.Filled.CheckCircle,
                )
                KartuPos(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.fillMaxWidth().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text("Aldi Store", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Jl. Merdeka No. 1, Jakarta", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(8.dp))
                        listOf(
                            "Ayam Geprek 2×" to "Rp30.000",
                            "Es Teh Manis 1×" to "Rp5.000",
                            "Air Mineral 1×" to "Rp4.000",
                        ).forEach { (kiri, kanan) ->
                            Row(Modifier.fillMaxWidth()) {
                                Text(kiri, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                Text(kanan, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth()) {
                            Text("TOTAL", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                            Text("Rp39.000", fontWeight = FontWeight.Bold)
                        }
                        Row(Modifier.fillMaxWidth()) {
                            Text("Tunai", Modifier.weight(1f))
                            Text("Rp50.000")
                        }
                        Row(Modifier.fillMaxWidth()) {
                            Text("Kembali", Modifier.weight(1f))
                            Text("Rp11.000")
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Terima kasih sudah berbelanja.", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TombolGaris("Cetak", {}, Modifier.weight(1f))
                    TombolGaris("Bagikan", {}, Modifier.weight(1f))
                }
                TombolUtama("Transaksi Baru", {})
            }
        }
    }

    @Test
    fun t05KasirDitahan() {
        rekam("05-kasir-ditahan") {
            Bingkai("Transaksi Ditahan", Rute.KASIR) {
                BarisItem("Meja 3", "3 item · 12:40", 39_000)
                BarisItem("Budi", "1 item · 12:32", 15_000)
                Spacer(Modifier.weight(1f))
                TombolUtama("Transaksi Baru", {}, ikon = Icons.Filled.Add)
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    @Test
    fun t06ProdukForm() {
        rekam("06-produk-form") {
            Bingkai("Tambah Produk", Rute.PRODUK) {
                Field("Nama produk", "Ayam Geprek")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Makanan", "Minuman", "Snack").forEachIndexed { i, k ->
                        Surface(
                            onClick = {},
                            shape = RoundedCornerShape(RadiusPos.chip),
                            color = if (i == 0) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Box(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                                Text(k, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
                Field("Harga jual", "Rp15.000")
                Field("Stok", "20")
                BadgeStatus(
                    "Lacak stok aktif",
                    warnaTeks = LocalWarnaPos.current.fokus,
                    warnaWadah = LocalWarnaPos.current.fokusWadah,
                    ikon = Icons.Filled.Info,
                )
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TombolGaris("Batal", {}, Modifier.weight(1f))
                    TombolUtama("Simpan", {}, Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    @Test
    fun t07ProdukKategori() {
        rekam("07-produk-kategori") {
            Bingkai("Kategori", Rute.PRODUK) {
                DataContohScreenshot.kategori.forEach { k ->
                    KartuPos(Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(k.nama, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                            IconButton(onClick = {}) { Icon(Icons.Filled.Edit, contentDescription = "Ubah") }
                            IconButton(onClick = {}) { Icon(Icons.Filled.Delete, contentDescription = "Hapus") }
                        }
                    }
                }
                TombolUtama("Tambah kategori", {}, ikon = Icons.Filled.Add)
            }
        }
    }

    @Test
    fun t08ProdukStokMenipis() {
        rekam("08-produk-stok-menipis") {
            Bingkai("Stok Menipis", Rute.PRODUK) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BadgeStatus(
                        "3 menipis",
                        warnaTeks = LocalWarnaPos.current.peringatan,
                        warnaWadah = LocalWarnaPos.current.peringatanWadah,
                        ikon = Icons.Filled.Warning,
                    )
                    BadgeStatus(
                        "1 habis",
                        warnaTeks = MaterialTheme.colorScheme.error,
                        warnaWadah = MaterialTheme.colorScheme.errorContainer,
                        ikon = Icons.Filled.Warning,
                    )
                }
                DataContohScreenshot.daftar.filter { it.lacakStok && it.stok <= it.stokMinimum }.forEach { p ->
                    KartuPos(Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(p.nama, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    if (p.stok <= 0) "Habis · stok 0" else "Tersisa ${p.stok} · minimum ${p.stokMinimum}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (p.stok <= 0) MaterialTheme.colorScheme.error else LocalWarnaPos.current.peringatan,
                                )
                            }
                            Text(RupiahFormatter.format(p.hargaJual), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    @Test
    fun t09HppTambahBahan() {
        rekam("09-hpp-tambah-bahan") {
            Bingkai("Tambah Bahan", Rute.HITUNG_HPP) {
                Field("Bahan", "Ayam")
                Field("Jumlah", "200")
                Field("Satuan", "g")
                Field("Harga per satuan", "Rp47.500")
                KartuTotal("Biaya bahan", 9_500)
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TombolGaris("Batal", {}, Modifier.weight(1f))
                    TombolUtama("Simpan", {}, Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    @Test
    fun t10HppBahanBaku() {
        rekam("10-hpp-bahan-baku") {
            Bingkai("Bahan Baku", Rute.HITUNG_HPP) {
                DataContohScreenshot.bahan.forEach { b ->
                    KartuPos(Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(b.nama, style = MaterialTheme.typography.titleMedium)
                                Text("${b.stok.toInt()} ${b.satuan}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                "${RupiahFormatter.format(b.hargaPerSatuan)}/${b.satuan}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                TombolUtama("Tambah bahan", {}, ikon = Icons.Filled.Add)
            }
        }
    }

    @Test
    fun t11KelolaCekMutasi() {
        rekam("11-kelola-cek-mutasi") {
            Bingkai("Cek Mutasi", Rute.KELOLA) {
                Spacer(Modifier.height(4.dp))
                KartuPos(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("TRX-20261216-004", style = MaterialTheme.typography.titleMedium)
                        Text("QRIS statis · dikonfirmasi manual · Rp39.000", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TombolGaris("Tidak ditemukan", {}, Modifier.weight(1f))
                            TombolUtama("Dana masuk", {}, Modifier.weight(1f))
                        }
                    }
                }
                KartuPos(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("TRX-20261216-002", style = MaterialTheme.typography.titleMedium)
                        Text("QRIS statis · dikonfirmasi manual · Rp15.000", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TombolGaris("Tidak ditemukan", {}, Modifier.weight(1f))
                            TombolUtama("Dana masuk", {}, Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    @Test
    fun t12KelolaPiutang() {
        rekam("12-kelola-piutang") {
            Bingkai("Piutang", Rute.KELOLA) {
                KartuTotal("Total piutang", 135_000)
                BarisItem("Budi", "Jatuh tempo hari ini", 45_000)
                BarisItem("Sari", "Jatuh tempo 18 Des", 90_000)
                TombolUtama("Catat cicilan", {})
            }
        }
    }

    @Test
    fun t13KelolaLaporan() {
        rekam("13-kelola-laporan") {
            Bingkai("Laporan", Rute.KELOLA) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    KartuPos(Modifier.weight(1f)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Penjualan", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Rp1.250.000", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                    KartuPos(Modifier.weight(1f)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Transaksi", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("42", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                KartuPos(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text("Laba kotor", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        Text("Rp380.000", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
                BarisMenu(Icons.Filled.Settings, "Laporan penjualan", "Per produk, kategori, kasir")
                BarisMenu(Icons.Filled.Search, "Laporan stok", "Mutasi dan nilai persediaan")
                BarisMenu(Icons.Filled.Person, "Laporan shift", "Kas awal, tunai, selisih")
            }
        }
    }

    @Test
    fun t14KelolaShift() {
        rekam("14-kelola-shift") {
            Bingkai("Shift", Rute.KELOLA) {
                BadgeStatus(
                    "Shift terbuka",
                    warnaTeks = LocalWarnaPos.current.sukses,
                    warnaWadah = LocalWarnaPos.current.suksesWadah,
                    ikon = Icons.Filled.CheckCircle,
                )
                KartuTotal("Kas awal", 200_000)
                KartuTotal("Penjualan tunai", 450_000)
                Field("Uang fisik di laci", "Rp650.000")
                KartuPos(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text("Selisih kas", Modifier.weight(1f))
                        BadgeStatus(
                            "Sesuai · Rp0",
                            warnaTeks = LocalWarnaPos.current.sukses,
                            warnaWadah = LocalWarnaPos.current.suksesWadah,
                        )
                    }
                }
                TombolUtama("Tutup shift", {})
            }
        }
    }

    @Test
    fun t15KelolaSupplier() {
        rekam("15-kelola-supplier") {
            Bingkai("Supplier", Rute.KELOLA) {
                BarisItem("CV Sumber Ayam", "0812-1111-2222", 0)
                BarisItem("Toko Beras Jaya", "0813-3333-4444", 0)
                TombolUtama("Tambah supplier", {}, ikon = Icons.Filled.Add)
            }
        }
    }

    @Test
    fun t16KelolaOutlet() {
        rekam("16-kelola-outlet") {
            Bingkai("Outlet", Rute.KELOLA) {
                KartuPos(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Aldi Store", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Jl. Merdeka No. 1, Jakarta", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        BadgeStatus(
                            "Aktif",
                            warnaTeks = LocalWarnaPos.current.sukses,
                            warnaWadah = LocalWarnaPos.current.suksesWadah,
                            ikon = Icons.Filled.CheckCircle,
                        )
                    }
                }
                BarisItem("Cabang Dua", "Bandung", 0)
                BarisMenu(Icons.Filled.Settings, "Pengaturan Struk", "Nama toko, alamat, kasir, pesan bawah")
                TombolUtama("Tambah outlet", {}, ikon = Icons.Filled.Add)
            }
        }
    }

    @Test
    fun t17AkunPin() {
        rekam("17-akun-pin") {
            LayarTanpaBack("Masukkan PIN 6 digit") {
                Spacer(Modifier.height(16.dp))
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        repeat(6) { i ->
                            Box(
                                Modifier.size(16.dp).clip(CircleShape)
                                    .background(if (i < 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("PIN salah. Sisa 4 percobaan.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(16.dp))
                PapanAngka()
                Spacer(Modifier.weight(1f))
                Text(
                    "Lupa PIN? Hubungi Pemilik.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                )
            }
        }
    }

    @Test
    fun t18AkunPengaturan() {
        rekam("18-akun-pengaturan") {
            Bingkai("Pengaturan", Rute.AKUN) {
                BarisMenu(Icons.Filled.Person, "Profil & PIN", "Ganti PIN 6 digit")
                BarisMenu(Icons.Filled.Settings, "Pengaturan struk", "Nama toko, kasir, pesan bawah")
                BarisMenu(Icons.Filled.Refresh, "Sinkronisasi", "Terakhir 2 menit lalu")
                BarisMenu(Icons.Filled.Lock, "Backup & keamanan", "Cadangan lokal dan aktivasi")
                BarisMenu(Icons.Filled.Info, "Tentang aplikasi", "POS Pintar 1.0.0")
            }
        }
    }

    @Test
    fun t19AkunGantiPin() {
        rekam("19-akun-ganti-pin") {
            Bingkai("Ganti PIN", Rute.AKUN) {
                Text("PIN baru harus 6 digit dan tidak berurutan.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Field("PIN lama", "••••••")
                Field("PIN baru", "••••••")
                Field("Ulangi PIN baru", "••••••")
                Spacer(Modifier.weight(1f))
                TombolUtama("Simpan PIN", {})
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    @Test
    fun t20AkunAktivasi() {
        rekam("20-akun-aktivasi") {
            Bingkai("Aktivasi", Rute.AKUN) {
                BadgeStatus(
                    "Perlu aktivasi",
                    warnaTeks = LocalWarnaPos.current.peringatan,
                    warnaWadah = LocalWarnaPos.current.peringatanWadah,
                    ikon = Icons.Filled.Warning,
                )
                KartuPos(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Aktivasi aplikasi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Masukkan kode aktivasi dari pemilik untuk membuka semua fitur di perangkat ini.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                Field("Kode aktivasi", "POSP-XXXX-XXXX-XXXX")
                TombolUtama("Aktifkan", {})
                Text(
                    "Kode diterima di menu Kelola → Aktivasi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
