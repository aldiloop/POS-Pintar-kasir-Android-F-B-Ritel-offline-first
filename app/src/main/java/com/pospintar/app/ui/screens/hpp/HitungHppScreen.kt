package com.pospintar.app.ui.screens.hpp

import androidx.compose.foundation.clickable
import com.pospintar.app.ui.theme.GayaUang
import com.pospintar.app.ui.theme.LocalWarnaPos
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import com.pospintar.app.ui.screens.KartuPos
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.data.BahanBaku
import com.pospintar.app.data.CaraHitungHpp
import com.pospintar.app.data.PembelianBahan
import com.pospintar.app.data.Product
import com.pospintar.app.data.faktorKonversiEfektif
import com.pospintar.app.data.satuanBeliEfektif
import com.pospintar.app.ui.screens.auth.teksPesan
import com.pospintar.app.ui.viewmodel.BarisBiaya
import com.pospintar.app.ui.viewmodel.DraftBaris
import com.pospintar.app.ui.viewmodel.HitungHppViewModel
import com.pospintar.app.util.BahanBelanjaInput
import com.pospintar.app.util.BarisResep
import com.pospintar.app.util.RupiahFormatter
import com.pospintar.app.util.TanggalFormatter
import com.pospintar.app.util.formatJumlah
import com.pospintar.app.util.formatPersen
import com.pospintar.app.util.hargaDariTargetUntung
import com.pospintar.app.util.hargaSetelahDiskon
import com.pospintar.app.util.hitungHargaRataRata
import com.pospintar.app.util.hitungHppMenu
import com.pospintar.app.util.hitungRincianHppPorsi
import com.pospintar.app.util.kebutuhanBelanja
import com.pospintar.app.util.labaSetelahDiskon
import com.pospintar.app.util.marginBersihDariHarga
import com.pospintar.app.util.markupDariHarga
import com.pospintar.app.util.parseJumlahDesimal
import com.pospintar.app.util.porsiUntukTargetLaba
import com.pospintar.app.util.totalBiayaBelanja
import kotlin.math.roundToLong

/** Pilihan cepat jumlah produksi, target untung (%), dan kelipatan pembulatan harga. */
private val JUMLAH_CEPAT = listOf(1, 5, 10, 20, 50)
private val PERSEN_CEPAT = listOf(10, 20, 30, 40, 50, 60)
private val KELIPATAN = listOf(100L, 500L, 1000L)

/**
 * HPP & Bahan Baku, dua tab:
 * - "Hitung HPP" bersusun seperti spreadsheet HPP UMKM: 1) Data produk (menu +
 *   jumlah produksi) → 2) Biaya bahan baku (tabel, tambah bahan cukup ketuk chip)
 *   → 3) Tenaga kerja (rincian) → 4) Overhead (rincian, chip Listrik/Gas/…) →
 *   5) HPP → 6) Harga jual (chip target untung + pembulatan) → 7) Analisa margin
 *   (donat + grafik) → 8) Ringkasan → "Hitung lainnya" (target, belanja, promo;
 *   terlipat). Tombol Simpan selalu terlihat di bawah.
 * - "Bahan Baku": kelola master bahan + riwayat beli (dulu ikut di layar hitung).
 *
 * Semua jumlah bahan & biaya diisi untuk SELURUH jumlah produksi; HPP per porsi
 * = total ÷ jumlah produksi. Di database resep tetap per porsi (lihat ViewModel).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HitungHppScreen(
    onKembali: () -> Unit,
    produkIdAwal: String? = null,
    vm: HitungHppViewModel = viewModel(factory = HitungHppViewModel.Factory),
) {
    val menu by vm.menu.collectAsStateWithLifecycle()
    val bahan by vm.bahan.collectAsStateWithLifecycle()
    val bahanAktif by vm.bahanAktif.collectAsStateWithLifecycle()
    val riwayat by vm.riwayatPembelian.collectAsStateWithLifecycle()
    val menuTerpilihId by vm.menuTerpilihId.collectAsStateWithLifecycle()
    val produkTerpilih by vm.produkTerpilih.collectAsStateWithLifecycle()
    val draftBaris by vm.draftBaris.collectAsStateWithLifecycle()
    val sedangMenyimpan by vm.sedangMenyimpan.collectAsStateWithLifecycle()
    val draftHasilBatch by vm.draftHasilBatch.collectAsStateWithLifecycle()
    val biayaTenaga by vm.biayaTenaga.collectAsStateWithLifecycle()
    val biayaOverhead by vm.biayaOverhead.collectAsStateWithLifecycle()
    val pesan by vm.pesan.collectAsStateWithLifecycle()

    LaunchedEffect(produkIdAwal) { produkIdAwal?.let { vm.pilihMenuAwal(it) } }

    // teksPesan adalah @Composable: hitung di scope composable, bukan di LaunchedEffect.
    val teksPesanSnackbar = pesan?.let { teksPesan(it) }
    HitungHppIsi(
        menu = menu,
        bahan = bahan,
        bahanAktif = bahanAktif,
        riwayat = riwayat,
        menuTerpilihId = menuTerpilihId,
        produkTerpilih = produkTerpilih,
        draftBaris = draftBaris,
        draftHasilBatch = draftHasilBatch,
        biayaTenaga = biayaTenaga,
        biayaOverhead = biayaOverhead,
        sedangMenyimpan = sedangMenyimpan,
        pesan = teksPesanSnackbar,
        onKembali = onKembali,
        onPilihMenu = vm::pilihMenu,
        onSetJumlahProduksi = vm::setJumlahProduksi,
        onUbahDraftQty = vm::ubahDraftQty,
        onHapusDraftBaris = vm::hapusDraftBaris,
        onTambahDraftBaris = vm::tambahDraftBaris,
        onTambahBiaya = vm::tambahBiaya,
        onUbahBiaya = vm::ubahBiaya,
        onHapusBiaya = vm::hapusBiaya,
        onSimpan = vm::simpanKeProduk,
        onSimpanBahan = vm::simpanBahan,
        onBeliBahan = vm::beliBahan,
        onNonaktifkanBahan = vm::nonaktifkanBahan,
        onPesanDitampilkan = vm::pesanDitampilkan,
    )
}

/**
 * Isi layar HPP tanpa ViewModel (param biasa) agar bisa dirender headless di screenshot
 * test (Robolectric tidak memuat .so SQLCipher, jadi VM sungguhan tidak bisa dibuat).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HitungHppIsi(
    menu: List<Product>,
    bahan: List<BahanBaku>,
    bahanAktif: List<BahanBaku>,
    riwayat: List<PembelianBahan>,
    menuTerpilihId: String?,
    produkTerpilih: Product?,
    draftBaris: List<DraftBaris>,
    draftHasilBatch: Int,
    biayaTenaga: List<BarisBiaya>,
    biayaOverhead: List<BarisBiaya>,
    sedangMenyimpan: Boolean,
    pesan: String?,
    onKembali: () -> Unit,
    onPilihMenu: (String?) -> Unit,
    onSetJumlahProduksi: (Int) -> Unit,
    onUbahDraftQty: (String, Double) -> Unit,
    onHapusDraftBaris: (String) -> Unit,
    onTambahDraftBaris: (String, Double) -> Unit,
    onTambahBiaya: (Boolean, String) -> Unit,
    onUbahBiaya: (Boolean, Long, String, Long) -> Unit,
    onHapusBiaya: (Boolean, Long) -> Unit,
    onSimpan: (String, Long, Long, Long) -> Unit,
    onSimpanBahan: (BahanBaku?, String, String, String, Double, Long, Double, Double) -> Unit,    onBeliBahan: (BahanBaku, Double, Long) -> Unit,
    onNonaktifkanBahan: (BahanBaku) -> Unit,
    onPesanDitampilkan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(pesan) {
        pesan?.let {
            snackbar.showSnackbar(it)
            onPesanDitampilkan()
        }
    }

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var hargaJual by remember { mutableStateOf("") }
    var jumlahTeks by remember { mutableStateOf("1") }
    var targetPersen by remember { mutableStateOf("") }
    var dariHargaJual by remember { mutableStateOf(true) }
    var kelipatan by remember { mutableLongStateOf(500L) }
    // Isi ulang dari produk tujuan simpan setiap ganti produk (null = menu baru → kosong).
    LaunchedEffect(produkTerpilih) {
        val pilih = produkTerpilih
        hargaJual = pilih?.hargaJual?.takeIf { it > 0 }?.toString() ?: ""
        jumlahTeks = if (pilih != null && pilih.caraHitungHpp == CaraHitungHpp.PER_BATCH) {
            pilih.hasilBatchPorsi.coerceAtLeast(1).toString()
        } else "1"
        targetPersen = ""
    }

    var namaMenuBaru by remember { mutableStateOf("") }
    var pilihMenuBuka by remember { mutableStateOf(false) }
    var cariBahan by remember { mutableStateOf("") }
    var bahanUntukQty by remember { mutableStateOf<BahanBaku?>(null) }
    var tambahBaru by remember { mutableStateOf(false) }
    var editBahan by remember { mutableStateOf<BahanBaku?>(null) }
    var beliBahan by remember { mutableStateOf<BahanBaku?>(null) }
    var nonaktifBahan by remember { mutableStateOf<BahanBaku?>(null) }
    var lainnyaBuka by remember { mutableStateOf(false) }
    var targetLaba by remember { mutableStateOf("") }
    var porsiBelanja by remember { mutableStateOf("") }
    var diskon by remember { mutableStateOf("") }

    // --- Hitungan (semua total untuk seluruh produksi; per porsi = total ÷ jumlah) ---
    val jumlahProduksi = draftHasilBatch.coerceAtLeast(1)
    val petaBahan = bahan.associateBy { it.id }
    val barisTampil = draftBaris.mapNotNull { d -> petaBahan[d.bahanId]?.let { b -> d to b } }
    val totalBahan = hitungHppMenu(barisTampil.map { (d, b) -> BarisResep(d.qtyTampil, b.hargaPerSatuan) })
    val totalTenaga = biayaTenaga.sumOf { it.nilai }
    val totalOverhead = biayaOverhead.sumOf { it.nilai }
    val totalProduksi = totalBahan + totalTenaga + totalOverhead
    // Rumus yang sama dipakai BahanBakuRepository untuk Product.hpp (Keputusan Owner 1).
    val rincianPorsi = hitungRincianHppPorsi(
        barisTampil.map { (d, b) -> BarisResep(d.qtyTampil, b.hargaPerSatuan) },
        jumlahProduksi, totalTenaga, totalOverhead,
    )
    val bahanPorsi = rincianPorsi.bahan
    val tenagaPorsi = rincianPorsi.tenagaKerja
    val overheadPorsi = rincianPorsi.overhead
    val hppPorsi = rincianPorsi.total
    val targetVal = targetPersen.trim().replace(',', '.').toDoubleOrNull()
    val hargaTarget = targetVal?.let { hargaDariTargetUntung(hppPorsi, it, dariHargaJual, kelipatan) } ?: 0L
    val ikutTarget = hargaTarget > 0
    val hargaFinal = if (ikutTarget) hargaTarget else hargaJual.toLongOrNull() ?: 0L
    val untungPorsi = hargaFinal - hppPorsi
    val biayaLainPorsi = tenagaPorsi + overheadPorsi

    val menuBaru = menuTerpilihId == null
    val bisaSimpan = draftBaris.isNotEmpty() && (!menuBaru || namaMenuBaru.isNotBlank())

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.hpp_judul)) },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                    }
                },
            )
        },
        bottomBar = {
            if (tab == 0) {
                Surface(color = MaterialTheme.colorScheme.surface) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        // Kartu hasil (design hpp.png): HPP/porsi & harga jual di baris 1,
                        // Untung tabular + chip margin di baris 2, tombol Simpan baris 3.
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f, fill = false)) {
                                Text(
                                    stringResource(R.string.hpp_per_porsi_label),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                                Text(
                                    RupiahFormatter.format(hppPorsi),
                                    style = GayaUang.nominal,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    stringResource(R.string.hpp_ringkasan_harga_jual),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                                Text(
                                    RupiahFormatter.format(hargaFinal),
                                    style = GayaUang.nominal,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                        HorizontalDivider(Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f, fill = false)) {
                                Text(
                                    stringResource(R.string.hpp_laba_per_porsi).removeSuffix(":"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                                Text(
                                    RupiahFormatter.format(untungPorsi),
                                    style = GayaUang.nominal.copy(fontSize = 24.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold),
                                    color = if (untungPorsi < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                )
                            }
                            marginBersihDariHarga(hppPorsi, hargaFinal)?.let { m ->
                                Text(
                                    formatPersen(m),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondary,
                                    modifier = Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.secondary)
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                        teksLabaKotorHpp(hppPorsi, hargaFinal)?.let {
                            Text(
                                stringResource(R.string.hpp_laba_kotor_bilah, it),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (untungPorsi < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                        Button(
                            onClick = { onSimpan(namaMenuBaru, tenagaPorsi, overheadPorsi, hargaFinal) },
                            enabled = bisaSimpan && !sedangMenyimpan,
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 48.dp),
                        ) { Text(stringResource(R.string.hpp_simpan), maxLines = 1) }
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            SegmenTabHpp(tab, pilih = { tab = it })
            if (tab == 1) {
                TabBahan(
                    bahan = bahan,
                    riwayat = riwayat,
                    onTambah = { tambahBaru = true },
                    onUbah = { editBahan = it },
                    onBeli = { beliBahan = it },
                    onNonaktif = { nonaktifBahan = it },
                )
            } else LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { Box(Modifier.padding(top = 4.dp)) }
                // 1) Data produk: menu tujuan + jumlah produksi.
                item {
                    KartuBagian(stringResource(R.string.hpp_s1), nomor = 1) {
                        Box {
                            OutlinedButton(
                                onClick = { pilihMenuBuka = true },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            ) {
                                Text(
                                    produkTerpilih?.nama ?: stringResource(R.string.hpp_simpan_menu_baru),
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null)
                            }
                            DropdownMenu(expanded = pilihMenuBuka, onDismissRequest = { pilihMenuBuka = false }) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.hpp_menu_baru_opsi)) },
                                    leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) },
                                    onClick = { onPilihMenu(null); pilihMenuBuka = false },
                                )
                                menu.forEach { m ->
                                    DropdownMenuItem(
                                        text = { Text(m.nama) },
                                        onClick = { onPilihMenu(m.id); pilihMenuBuka = false },
                                    )
                                }
                            }
                        }
                        if (menuBaru) {
                            OutlinedTextField(
                                value = namaMenuBaru,
                                onValueChange = { namaMenuBaru = it },
                                label = { Text(stringResource(R.string.hpp_simpan_nama_menu)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Text(stringResource(R.string.hpp_jumlah_produksi), style = MaterialTheme.typography.labelLarge)
                        BarisChip(
                            pilihan = JUMLAH_CEPAT,
                            terpilih = jumlahProduksi,
                            label = { it.toString() },
                            onPilih = { jumlahTeks = it.toString(); onSetJumlahProduksi(it) },
                        )
                        OutlinedTextField(
                            value = jumlahTeks,
                            onValueChange = {
                                jumlahTeks = it.filter(Char::isDigit).take(5)
                                jumlahTeks.toIntOrNull()?.let { n -> onSetJumlahProduksi(n) }
                            },
                            label = { Text(stringResource(R.string.hpp_jumlah_produksi_ketik)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(stringResource(R.string.hpp_jumlah_info), style = MaterialTheme.typography.bodySmall)
                    }
                }
                // 2) Biaya bahan baku: tabel + chip bahan (ketuk untuk menambah).
                item {
                    KartuBagian(stringResource(R.string.hpp_s2), nomor = 2) {
                        if (barisTampil.isEmpty()) {
                            Text(stringResource(R.string.resep_kosong), style = MaterialTheme.typography.bodyMedium)
                        } else {
                            barisTampil.forEach { (d, b) ->
                                BarisResepEdit(
                                    bahan = b,
                                    qtyTampil = d.qtyTampil,
                                    kunci = menuTerpilihId,
                                    onQty = { qty -> onUbahDraftQty(b.id, qty) },
                                    onHapus = { onHapusDraftBaris(b.id) },
                                )
                                HorizontalDivider()
                            }
                            BarisAngka(stringResource(R.string.hpp_bahan_total), RupiahFormatter.format(totalBahan))
                        }
                        val sudahDipakai = draftBaris.map { it.bahanId }.toSet()
                        val bisaDitambah = bahanAktif.filter { it.id !in sudahDipakai }
                        Text(stringResource(R.string.hpp_ketuk_bahan), style = MaterialTheme.typography.labelLarge)
                        if (bisaDitambah.size > 12) {
                            OutlinedTextField(
                                value = cariBahan,
                                onValueChange = { cariBahan = it },
                                label = { Text(stringResource(R.string.hpp_cari_bahan)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        val tampilChip = bisaDitambah.filter { cariBahan.isBlank() || it.nama.contains(cariBahan.trim(), ignoreCase = true) }
                        ChipTambah(
                            pilihan = tampilChip.map { it.nama },
                            onPilih = { i -> bahanUntukQty = tampilChip[i] },
                            teksBaru = stringResource(R.string.hpp_bahan_baru_chip),
                            onBaru = { tambahBaru = true },
                        )
                    }
                }
                // 3) Tenaga kerja & 4) Overhead: rincian, chip uraian umum.
                item {
                    KartuBiaya(
                        judul = stringResource(R.string.hpp_s3),
                        baris = biayaTenaga,
                        opsi = stringArrayResource(R.array.hpp_opsi_tenaga).toList(),
                        labelDefault = stringResource(R.string.hpp_tenaga_kerja_judul),
                        labelTotal = stringResource(R.string.hpp_total_tenaga),
                        total = totalTenaga,
                        onTambah = { onTambahBiaya(true, it) },
                        onUbah = { id, u, n -> onUbahBiaya(true, id, u, n) },
                        onHapus = { onHapusBiaya(true, it) },
                    )
                }
                item {
                    KartuBiaya(
                        judul = stringResource(R.string.hpp_s4),
                        baris = biayaOverhead,
                        opsi = stringArrayResource(R.array.hpp_opsi_overhead).toList(),
                        labelDefault = stringResource(R.string.hpp_overhead_judul),
                        labelTotal = stringResource(R.string.hpp_total_overhead),
                        total = totalOverhead,
                        onTambah = { onTambahBiaya(false, it) },
                        onUbah = { id, u, n -> onUbahBiaya(false, id, u, n) },
                        onHapus = { onHapusBiaya(false, it) },
                    )
                }
                // 5) HPP.
                item {
                    KartuBagian(stringResource(R.string.hpp_s5), nomor = 5) {
                        BarisAngka(stringResource(R.string.hpp_total_produksi, jumlahProduksi), RupiahFormatter.format(totalProduksi))
                        HorizontalDivider()
                        Text(stringResource(R.string.hpp_per_porsi_label), style = MaterialTheme.typography.bodyMedium)
                        Text(RupiahFormatter.format(hppPorsi), style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
                // 6) Penentuan harga jual: chip target untung + pembulatan.
                item {
                    KartuBagian(stringResource(R.string.hpp_s6), nomor = 6) {
                        Text(stringResource(R.string.hpp_untung_dari), style = MaterialTheme.typography.labelLarge)
                        BarisChip(
                            pilihan = listOf(true, false),
                            terpilih = dariHargaJual,
                            label = { stringResource(if (it) R.string.hpp_dari_harga else R.string.hpp_dari_modal) },
                            onPilih = { dariHargaJual = it },
                        )
                        Text(stringResource(R.string.hpp_untung_persen), style = MaterialTheme.typography.labelLarge)
                        BarisChip(
                            pilihan = PERSEN_CEPAT,
                            terpilih = PERSEN_CEPAT.firstOrNull { targetVal == it.toDouble() },
                            label = { formatPersen(it.toDouble()) },
                            onPilih = { targetPersen = it.toString() },
                        )
                        OutlinedTextField(
                            value = targetPersen,
                            onValueChange = { targetPersen = saringDesimal(it) },
                            label = { Text(stringResource(R.string.hpp_persen_lain)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(stringResource(R.string.hpp_dibulatkan), style = MaterialTheme.typography.labelLarge)
                        BarisChip(
                            pilihan = KELIPATAN,
                            terpilih = kelipatan,
                            label = { RupiahFormatter.format(it) },
                            onPilih = { kelipatan = it },
                        )
                        OutlinedTextField(
                            value = if (ikutTarget) hargaTarget.toString() else hargaJual,
                            onValueChange = { targetPersen = ""; hargaJual = it.filter(Char::isDigit) },
                            label = { Text(stringResource(R.string.hpp_harga_jual)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            supportingText = if (ikutTarget) {
                                { Text(stringResource(R.string.hpp_harga_ikut_target)) }
                            } else null,
                        )
                    }
                }
                // Catatan bahan (design fresh HPP): pengingat perbarui harga di tab Bahan.
                item {
                    Text(
                        stringResource(R.string.hpp_catatan_bahan),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
                // 7) Analisa margin: donat + grafik HPP vs harga jual.
                item {
                    KartuBagian(stringResource(R.string.hpp_s7), nomor = 7) {
                        if (hargaFinal > 0 && hppPorsi > 0) {
                            DonatMargin(hppPorsi, hargaFinal)
                            BarisAngka(
                                stringResource(R.string.hpp_laba_per_porsi),
                                RupiahFormatter.format(untungPorsi),
                                merah = untungPorsi < 0,
                            )
                            marginBersihDariHarga(hppPorsi, hargaFinal)?.let {
                                BarisAngka(stringResource(R.string.harga_margin_bersih), formatPersen(it))
                            }
                            markupDariHarga(hppPorsi, hargaFinal)?.let {
                                BarisAngka(stringResource(R.string.harga_markup), formatPersen(it))
                            }
                            Text(stringResource(R.string.hpp_grafik_judul), style = MaterialTheme.typography.labelLarge)
                            GrafikHppVsHarga(hppPorsi, hargaFinal)
                        } else {
                            Text(stringResource(R.string.hpp_isi_harga_dulu), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                // 8) Ringkasan.
                item {
                    KartuBagian(stringResource(R.string.hpp_s8), nomor = 8) {
                        BarisAngka(stringResource(R.string.hpp_bahan_total), RupiahFormatter.format(totalBahan))
                        BarisAngka(stringResource(R.string.hpp_total_tenaga), RupiahFormatter.format(totalTenaga))
                        BarisAngka(stringResource(R.string.hpp_total_overhead), RupiahFormatter.format(totalOverhead))
                        BarisAngka(stringResource(R.string.hpp_total_produksi, jumlahProduksi), RupiahFormatter.format(totalProduksi))
                        HorizontalDivider()
                        BarisAngka(stringResource(R.string.hpp_per_porsi_label), RupiahFormatter.format(hppPorsi))
                        BarisAngka(stringResource(R.string.hpp_ringkasan_harga_jual), RupiahFormatter.format(hargaFinal))
                        BarisAngka(
                            stringResource(R.string.hpp_laba_per_porsi),
                            RupiahFormatter.format(untungPorsi),
                            merah = untungPorsi < 0,
                        )
                    }
                }
                // Hitung lainnya (terlipat): target penjualan, kebutuhan belanja, simulasi promo.
                item {
                    KartuPos(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { lainnyaBuka = !lainnyaBuka }.heightIn(min = 40.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(stringResource(R.string.hpp_lainnya), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                Icon(if (lainnyaBuka) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, contentDescription = null)
                            }
                            if (lainnyaBuka) {
                                HitungLainnya(
                                    targetLaba = targetLaba,
                                    onTargetLaba = { targetLaba = it },
                                    untungPorsi = untungPorsi,
                                    porsiBelanja = porsiBelanja,
                                    onPorsiBelanja = { porsiBelanja = it },
                                    barisBelanja = kebutuhanBelanja(
                                        barisTampil.map { (d, b) ->
                                            BahanBelanjaInput(
                                                nama = b.nama,
                                                qtyPerPorsi = d.qtyTampil / jumlahProduksi,
                                                faktorKonversi = b.faktorKonversiEfektif,
                                                satuanBeli = b.satuanBeliEfektif,
                                                hargaPerSatuanPakai = b.hargaPerSatuan,
                                            )
                                        },
                                        (porsiBelanja.toLongOrNull() ?: 0L).toDouble(),
                                    ),
                                    diskon = diskon,
                                    onDiskon = { diskon = it },
                                    hargaFinal = hargaFinal,
                                    bahanPorsi = bahanPorsi,
                                    biayaLainPorsi = biayaLainPorsi,
                                )
                            }
                        }
                    }
                }
                item { Box(Modifier.padding(bottom = 8.dp)) }
            }
        }
    }

    bahanUntukQty?.let { b ->
        DialogJumlahBahan(
            bahan = b,
            onTambah = { qty -> onTambahDraftBaris(b.id, qty); bahanUntukQty = null; cariBahan = "" },
            onBatal = { bahanUntukQty = null },
        )
    }
    if (tambahBaru || editBahan != null) {
        DialogBahan(
            ada = editBahan,
            onSimpan = { nama, satuan, satuanBeli, faktor, harga, stok, stokMin ->
                onSimpanBahan(editBahan, nama, satuan, satuanBeli, faktor, harga, stok, stokMin)
                tambahBaru = false
                editBahan = null
            },
            onBatal = { tambahBaru = false; editBahan = null },
        )
    }
    beliBahan?.let { b ->
        DialogBeliBahan(
            bahan = b,
            onSimpan = { qty, harga ->
                onBeliBahan(b, qty, harga)
                beliBahan = null
            },
            onBatal = { beliBahan = null },
        )
    }
    nonaktifBahan?.let { b ->
        AlertDialog(
            onDismissRequest = { nonaktifBahan = null },
            title = { Text(stringResource(R.string.bahan_nonaktif_judul)) },
            text = { Text(stringResource(R.string.bahan_nonaktif_pesan, b.nama)) },
            confirmButton = {
                TextButton(onClick = { onNonaktifkanBahan(b); nonaktifBahan = null }) {
                    Text(stringResource(R.string.ya))
                }
            },
            dismissButton = {
                TextButton(onClick = { nonaktifBahan = null }) {
                    Text(stringResource(R.string.batal))
                }
            },
        )
    }
}

/** Tab Bahan Baku: tambah bahan, daftar bahan, riwayat beli. */
@Composable
private fun TabBahan(
    bahan: List<BahanBaku>,
    riwayat: List<PembelianBahan>,
    onTambah: () -> Unit,
    onUbah: (BahanBaku) -> Unit,
    onBeli: (BahanBaku) -> Unit,
    onNonaktif: (BahanBaku) -> Unit,
) {
    val petaBahan = bahan.associateBy { it.id }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Button(
                onClick = onTambah,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.bahan_tambah)) }
        }
        if (bahan.isEmpty()) {
            item { Text(stringResource(R.string.bahan_kosong), style = MaterialTheme.typography.bodyMedium) }
        } else {
            bahan.forEach { b ->
                item(key = b.id) {
                    KartuBahan(bahan = b, onUbah = { onUbah(b) }, onBeli = { onBeli(b) }, onNonaktif = { onNonaktif(b) })
                }
            }
        }
        item { Text(stringResource(R.string.bahan_riwayat_judul), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)) }
        if (riwayat.isEmpty()) {
            item { Text(stringResource(R.string.bahan_riwayat_kosong), style = MaterialTheme.typography.bodyMedium) }
        } else {
            riwayat.forEach { p -> item(key = "beli-" + p.id) { KartuRiwayatBeli(p, petaBahan) } }
        }
        item { Box(Modifier.padding(bottom = 8.dp)) }
    }
}

/** Chip "ketuk untuk menambah" + chip "baru" di akhir. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChipTambah(
    pilihan: List<String>,
    onPilih: (Int) -> Unit,
    teksBaru: String?,
    onBaru: () -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        pilihan.forEachIndexed { i, nama ->
            AssistChip(
                onClick = { onPilih(i) },
                label = { Text(nama) },
                leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.width(18.dp)) },
            )
        }
        if (teksBaru != null) {
            AssistChip(
                onClick = onBaru,
                label = { Text(teksBaru) },
                colors = AssistChipDefaults.assistChipColors(
                    labelColor = MaterialTheme.colorScheme.primary,
                ),
            )
        }
    }
}

/** Kartu rincian biaya (tenaga kerja / overhead) dengan chip uraian umum. */
@Composable
internal fun KartuBiaya(
    judul: String,
    baris: List<BarisBiaya>,
    opsi: List<String>,
    labelDefault: String,
    labelTotal: String,
    total: Long,
    onTambah: (String) -> Unit,
    onUbah: (Long, String, Long) -> Unit,
    onHapus: (Long) -> Unit,
) {
    KartuBagian(judul) {
        if (baris.isEmpty()) {
            Text(stringResource(R.string.hpp_biaya_kosong), style = MaterialTheme.typography.bodyMedium)
        } else {
            baris.forEach { b ->
                BarisBiayaEdit(b, labelDefault, onUbah = { u, n -> onUbah(b.id, u, n) }, onHapus = { onHapus(b.id) })
            }
        }
        Text(stringResource(R.string.hpp_ketuk_tambah_biaya), style = MaterialTheme.typography.labelLarge)
        ChipTambah(pilihan = opsi, onPilih = { onTambah(opsi[it]) }, teksBaru = null, onBaru = {})
        if (baris.isNotEmpty()) {
            HorizontalDivider()
            BarisAngka(labelTotal, RupiahFormatter.format(total))
        }
    }
}

/** Satu baris biaya: uraian + nominal (untuk seluruh produksi) + hapus. */
@Composable
private fun BarisBiayaEdit(
    baris: BarisBiaya,
    labelDefault: String,
    onUbah: (String, Long) -> Unit,
    onHapus: () -> Unit,
) {
    var uraian by remember(baris.id) { mutableStateOf(baris.uraian) }
    var nilai by remember(baris.id) { mutableStateOf(baris.nilai.takeIf { it > 0 }?.toString() ?: "") }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = uraian,
            onValueChange = { uraian = it; onUbah(it, nilai.toLongOrNull() ?: 0) },
            label = { Text(stringResource(R.string.hpp_uraian)) },
            placeholder = { Text(labelDefault) },
            singleLine = true,
            modifier = Modifier.weight(1.2f),
        )
        OutlinedTextField(
            value = nilai,
            onValueChange = { nilai = it.filter(Char::isDigit).take(12); onUbah(uraian, nilai.toLongOrNull() ?: 0) },
            label = { Text(stringResource(R.string.hpp_biaya_rp)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onHapus) {
            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.hapus))
        }
    }
}

/** Isi bagian "Hitung lainnya": target penjualan, kebutuhan belanja, simulasi promo. */
@Composable
private fun HitungLainnya(
    targetLaba: String,
    onTargetLaba: (String) -> Unit,
    untungPorsi: Long,
    porsiBelanja: String,
    onPorsiBelanja: (String) -> Unit,
    barisBelanja: List<com.pospintar.app.util.BarisBelanja>,
    diskon: String,
    onDiskon: (String) -> Unit,
    hargaFinal: Long,
    bahanPorsi: Long,
    biayaLainPorsi: Long,
) {
    val targetLabaVal = targetLaba.toLongOrNull() ?: 0L
    Text(stringResource(R.string.hpp_target_laba_judul), style = MaterialTheme.typography.labelLarge)
    OutlinedTextField(
        value = targetLaba,
        onValueChange = { onTargetLaba(it.filter(Char::isDigit)) },
        label = { Text(stringResource(R.string.hpp_target_laba)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )
    if (targetLabaVal > 0) {
        BarisAngka(stringResource(R.string.hpp_porsi_per_hari), porsiUntukTargetLaba(targetLabaVal, untungPorsi).toString())
    }
    HorizontalDivider()
    Text(stringResource(R.string.hpp_belanja_judul), style = MaterialTheme.typography.labelLarge)
    OutlinedTextField(
        value = porsiBelanja,
        onValueChange = { onPorsiBelanja(it.filter(Char::isDigit)) },
        label = { Text(stringResource(R.string.hpp_belanja_porsi)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )
    if ((porsiBelanja.toLongOrNull() ?: 0L) > 0 && barisBelanja.isNotEmpty()) {
        barisBelanja.forEach { b ->
            BarisAngka(b.nama + " — " + formatJumlah(b.jumlahBeli) + " " + b.satuanBeli, RupiahFormatter.format(b.biaya))
        }
        BarisAngka(stringResource(R.string.hpp_belanja_total), RupiahFormatter.format(totalBiayaBelanja(barisBelanja)))
    }
    HorizontalDivider()
    Text(stringResource(R.string.hpp_promo_judul), style = MaterialTheme.typography.labelLarge)
    OutlinedTextField(
        value = diskon,
        onValueChange = { onDiskon(saringDesimal(it)) },
        label = { Text(stringResource(R.string.hpp_promo_diskon)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth(),
    )
    val diskonVal = diskon.trim().replace(',', '.').toDoubleOrNull() ?: 0.0
    val hargaDiskon = hargaSetelahDiskon(hargaFinal, diskonVal)
    val labaDiskon = labaSetelahDiskon(hargaDiskon, bahanPorsi, biayaLainPorsi)
    BarisAngka(stringResource(R.string.hpp_promo_harga), RupiahFormatter.format(hargaDiskon))
    BarisAngka(stringResource(R.string.hpp_promo_laba), RupiahFormatter.format(labaDiskon), merah = labaDiskon < 0)
    if (labaDiskon < 0) {
        Text(stringResource(R.string.hpp_rugi), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
    }
}

/** Segmented control 2 tab (design hpp.png): Hitung / Bahan, 40 dp, track radius penuh. */
@Composable
private fun SegmenTabHpp(tab: Int, pilih: (Int) -> Unit) {
    val label = listOf(stringResource(R.string.hpp_tab_hitung), stringResource(R.string.hpp_tab_bahan))
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(Modifier.fillMaxWidth()) {
            label.forEachIndexed { i, teks ->
                val aktif = tab == i
                Surface(
                    onClick = { pilih(i) },
                    shape = CircleShape,
                    color = if (aktif) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent,
                    contentColor = if (aktif) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f).padding(3.dp).heightIn(min = 40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(teks, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
            }
        }
    }
}

/** Satu kartu bagian layar (design hpp.png): badge nomor + judul + isi, kartu putih radius 12 dp. */
@Composable
internal fun KartuBagian(
    judul: String,
    nomor: Int = 0,
    isi: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = LocalWarnaPos.current.kartu,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (nomor > 0) {
                    Box(
                        modifier = Modifier.size(24.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            nomor.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                Text(judul, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            }
            isi()
        }
    }
}

/** Satu kartu bahan di daftar master: harga, stok, tombol Ubah/Beli/Nonaktifkan. */
@Composable
private fun KartuBahan(
    bahan: BahanBaku,
    onUbah: () -> Unit,
    onBeli: () -> Unit,
    onNonaktif: () -> Unit,
) {
    val faktor = bahan.faktorKonversiEfektif
    KartuPos(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(bahan.nama, style = MaterialTheme.typography.titleMedium)
            // Harga tampil per satuan beli dulu (seperti nota belanja), lalu per satuan pakai.
            Text(
                if (bahan.satuanBeliEfektif != bahan.satuan) {
                    RupiahFormatter.format((bahan.hargaPerSatuan * faktor).roundToLong()) + " / " + bahan.satuanBeliEfektif +
                        "  •  " + RupiahFormatter.format(bahan.hargaPerSatuan) + " / " + bahan.satuan
                } else {
                    RupiahFormatter.format(bahan.hargaPerSatuan) + " / " + bahan.satuan
                },
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                stringResource(R.string.bahan_stok) + ": " + formatJumlah(bahan.stok / faktor) + " " + bahan.satuanBeliEfektif +
                    if (bahan.stok <= bahan.stokMinimum) " — " + stringResource(R.string.produk_stok_menipis) else "",
                style = MaterialTheme.typography.bodySmall,
                color = if (bahan.stok <= bahan.stokMinimum) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onUbah) { Text(stringResource(R.string.edit)) }
                OutlinedButton(onClick = onBeli) { Text(stringResource(R.string.bahan_beli)) }
                OutlinedButton(onClick = onNonaktif) { Text(stringResource(R.string.bahan_nonaktif)) }
            }
        }
    }
}

/** Satu kartu riwayat pembelian bahan. */
@Composable
private fun KartuRiwayatBeli(
    pembelian: PembelianBahan,
    petaBahan: Map<String, BahanBaku>,
) {
    val namaBahan = petaBahan[pembelian.bahanId]?.nama ?: stringResource(R.string.bahan_judul)
    val satuanPakai = petaBahan[pembelian.bahanId]?.satuan ?: ""
    KartuPos(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                namaBahan + " — " + formatJumlah(pembelian.qtyBeli) + " " + pembelian.satuanBeli,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                stringResource(R.string.bahan_riwayat_total) + ": " +
                    RupiahFormatter.format(pembelian.totalHarga),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                stringResource(R.string.bahan_riwayat_harga_baru) + ": " +
                    RupiahFormatter.format(pembelian.hargaRataBaru) + " / " + satuanPakai,
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                TanggalFormatter.tanggal(pembelian.createdAt),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

/**
 * Satu baris tabel bahan: nama + total di atas, lalu jumlah (bisa diubah) ×
 * harga satuan. Teks jumlah diingat per (bahan, menu) supaya mengetik tidak reset.
 */
@Composable
internal fun BarisResepEdit(
    bahan: BahanBaku,
    qtyTampil: Double,
    kunci: String?,
    onQty: (Double) -> Unit,
    onHapus: () -> Unit,
) {
    var qtyTeks by remember(bahan.id, kunci) { mutableStateOf(formatJumlah(qtyTampil)) }
    val subtotal = hitungHppMenu(listOf(BarisResep(qtyTampil, bahan.hargaPerSatuan)))
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(bahan.nama, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Text(RupiahFormatter.format(subtotal), style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = onHapus) {
                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.hapus))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = qtyTeks,
                onValueChange = {
                    qtyTeks = saringDesimal(it)
                    parseJumlahDesimal(qtyTeks)?.let { qty -> onQty(qty) }
                },
                label = { Text(stringResource(R.string.hpp_tabel_jumlah)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.width(120.dp),
            )
            Text(
                bahan.satuan + " × " + RupiahFormatter.format(bahan.hargaPerSatuan),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/** Satu baris label + angka rata kanan; [merah] untuk angka rugi. */
@Composable
internal fun BarisAngka(label: String, nilai: String, merah: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(
            nilai,
            style = MaterialTheme.typography.titleMedium,
            color = if (merah) MaterialTheme.colorScheme.error else Color.Unspecified,
        )
    }
}

/**
 * Dialog beli bahan dari supplier: jumlah dalam satuan beli + harga per satuan beli.
 * Menampilkan total bayar dan harga rata-rata baru per satuan pakai sebelum disimpan.
 */
@Composable
private fun DialogBeliBahan(
    bahan: BahanBaku,
    onSimpan: (Double, Long) -> Unit,
    onBatal: () -> Unit,
) {
    var qty by remember { mutableStateOf("") }
    var harga by remember { mutableStateOf("") }
    val qtyVal = parseJumlahDesimal(qty) ?: 0.0
    val hargaVal = harga.toLongOrNull() ?: -1L
    val total = (qtyVal * hargaVal.coerceAtLeast(0)).roundToLong()
    val hargaRataBaru = if (qtyVal > 0 && hargaVal >= 0) {
        hitungHargaRataRata(
            bahan.stok, bahan.hargaPerSatuan,
            qtyVal * bahan.faktorKonversiEfektif,
            hargaVal.toDouble() / bahan.faktorKonversiEfektif,
        )
    } else {
        bahan.hargaPerSatuan
    }

    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text(stringResource(R.string.bahan_beli_judul) + " — " + bahan.nama) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.bahan_stok) + ": " + formatJumlah(bahan.stok) + " " + bahan.satuan +
                        " • " + RupiahFormatter.format(bahan.hargaPerSatuan) + " / " + bahan.satuan,
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedTextField(value = qty, onValueChange = { qty = saringDesimal(it) }, label = { Text(stringResource(R.string.bahan_beli_qty, bahan.satuanBeliEfektif)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = harga, onValueChange = { harga = it.filter(Char::isDigit) }, label = { Text(stringResource(R.string.bahan_beli_harga, bahan.satuanBeliEfektif)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                Text(
                    stringResource(R.string.bahan_beli_total) + ": " + RupiahFormatter.format(total),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    stringResource(R.string.bahan_beli_harga_baru) + ": " +
                        RupiahFormatter.format(hargaRataBaru) + " / " + bahan.satuan,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSimpan(qtyVal, hargaVal) },
                enabled = qtyVal > 0 && hargaVal >= 0,
            ) { Text(stringResource(R.string.simpan)) }
        },
        dismissButton = {
            TextButton(onClick = onBatal) { Text(stringResource(R.string.batal)) }
        },
    )
}

/** Baris laba kotor di bilah bawah (Stitch: "Rp8.500 (47%)"); null bila harga jual belum diisi. */
internal fun teksLabaKotorHpp(hppPorsi: Long, hargaJual: Long): String? {
    val margin = marginBersihDariHarga(hppPorsi, hargaJual) ?: return null
    return RupiahFormatter.format(hargaJual - hppPorsi) + " (" + formatPersen(margin) + ")"
}
