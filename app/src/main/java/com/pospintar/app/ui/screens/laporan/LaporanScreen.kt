package com.pospintar.app.ui.screens.laporan

import android.content.Intent
import com.pospintar.app.ui.screens.KartuPos
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.ui.screens.ChipPilihan
import com.pospintar.app.ui.adaptif.LocalUkuranLayar
import com.pospintar.app.ui.adaptif.batasLebarKonten
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.VerticalDivider
import com.pospintar.app.data.Expense
import com.pospintar.app.ui.screens.auth.teksPesan
import com.pospintar.app.ui.screens.kasir.metodeLabel
import com.pospintar.app.ui.viewmodel.LaporanViewModel
import com.pospintar.app.ui.viewmodel.PeriodeLaporan
import com.pospintar.app.util.RupiahFormatter
import com.pospintar.app.util.StatusFoodCost
import com.pospintar.app.util.TanggalFormatter
import com.pospintar.app.util.formatPersen
import com.pospintar.app.ui.theme.GayaUang
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.pospintar.app.util.statusFoodCost

/**
 * Laporan & analitik (T16, R22–R24): ringkasan (omzet − retur, laba kotor/bersih),
 * arus kas per metode, 10 produk terlaris, grafik omzet harian, pengeluaran,
 * ekspor CSV (dengan peringatan "File CSV tidak terenkripsi").
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LaporanScreen(
    onKembali: () -> Unit,
    vm: LaporanViewModel = viewModel(factory = LaporanViewModel.Factory),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val syncAktif by vm.syncAktif.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var tambahPengeluaran by remember { mutableStateOf(false) }
    var editPengeluaran by remember { mutableStateOf<Expense?>(null) }
    var hapusPengeluaran by remember { mutableStateOf<Expense?>(null) }
    var kustomDari by remember { mutableStateOf("") }
    var kustomSampai by remember { mutableStateOf("") }

    val simpanCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        val isi = state.csvSiap ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(isi.toByteArray(Charsets.UTF_8))
            }
            vm.csvDitulis()
        } catch (e: Exception) {
            // Gagal tulis: pengguna bisa mencoba lagi dari layar yang sama.
        }
    }

    // teksPesan adalah @Composable: hitung di scope composable, bukan di LaunchedEffect.
    val teksPesanSnackbar = state.pesan?.let { teksPesan(it) }

    LaunchedEffect(state.pesan) {
        teksPesanSnackbar?.let {
            snackbar.showSnackbar(it)
            vm.pesanDitampilkan()
        }
    }

    LaunchedEffect(state.csvSiap) {
        state.csvSiap?.let {
            simpanCsv.launch("laporan-pos-pintar-" + TanggalFormatter.yyyymmdd(java.time.LocalDate.now()) + ".csv")
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.laporan_judul)) },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        // Bagian kiri: periode + angka ringkasan; kanan: grafik, terlaris, pengeluaran, ekspor.
        // HP/tablet potret: satu kolom berurutan. Tablet landscape: dua kolom (R50-AC4).
        val bagianKiri: @Composable ColumnScope.() -> Unit = {
            // FlowRow: 4 tombol periode turun baris di HP 360 dp, tidak terpotong.
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ChipPilihan(
                    selected = state.periode == PeriodeLaporan.HARI_INI,
                    onClick = { vm.ubahPeriode(PeriodeLaporan.HARI_INI) },
                    label = { Text(stringResource(R.string.laporan_periode_hari_ini)) },
                )
                ChipPilihan(
                    selected = state.periode == PeriodeLaporan.MINGGU_INI,
                    onClick = { vm.ubahPeriode(PeriodeLaporan.MINGGU_INI) },
                    label = { Text(stringResource(R.string.laporan_periode_minggu_ini)) },
                )
                ChipPilihan(
                    selected = state.periode == PeriodeLaporan.BULAN_INI,
                    onClick = { vm.ubahPeriode(PeriodeLaporan.BULAN_INI) },
                    label = { Text(stringResource(R.string.laporan_periode_bulan_ini)) },
                )
                ChipPilihan(
                    selected = state.periode == PeriodeLaporan.KUSTOM,
                    onClick = { vm.ubahPeriode(PeriodeLaporan.KUSTOM) },
                    label = { Text(stringResource(R.string.laporan_periode_kustom)) },
                )
            }
            // Rentang kustom (T16.4): tanggal yyyy-MM-dd; tombol tampil hanya saat periode KUSTOM.
            if (state.periode == PeriodeLaporan.KUSTOM) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = kustomDari,
                        onValueChange = { kustomDari = it },
                        label = { Text(stringResource(R.string.laporan_kustom_dari)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = kustomSampai,
                        onValueChange = { kustomSampai = it },
                        label = { Text(stringResource(R.string.laporan_kustom_sampai)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                // Tombol di baris sendiri agar dua kolom tanggal cukup lebar di HP.
                Button(onClick = { vm.ubahKustom(kustomDari, kustomSampai) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.laporan_periode_kustom))
                }
            }

            if (vm.bolehSemuaOutlet) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = state.semuaOutlet, onCheckedChange = vm::ubahSemuaOutlet)
                    Text(stringResource(R.string.laporan_semua_outlet))
                }
                if (state.semuaOutlet && !syncAktif) {
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.errorContainer) {
                        Text(
                            stringResource(R.string.laporan_sync_belum_aktif),
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }
            }

            state.ringkasan?.let { r ->
                Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                    // Stitch terbaru Laporan: omzet besar tabular, angka lain baris label kiri – nilai kanan.
                    val warna = MaterialTheme.colorScheme.onPrimaryContainer
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.laporan_omzet), style = MaterialTheme.typography.bodyMedium, color = warna)
                        Text(RupiahFormatter.format(r.omzet), style = GayaUang.totalBesar, color = warna)
                        HorizontalDivider(color = warna.copy(alpha = 0.18f))
                        BarisLaporan(stringResource(R.string.laporan_jumlah_transaksi), r.jumlahTransaksi.toString(), warna)
                        BarisLaporan(stringResource(R.string.laporan_laba_kotor), RupiahFormatter.format(r.labaKotor), warna)
                        BarisLaporan(stringResource(R.string.laporan_laba_bersih), RupiahFormatter.format(r.labaBersih), warna)
                        Text(stringResource(R.string.laporan_laba_bersih_catatan), style = MaterialTheme.typography.bodySmall, color = warna)
                        if (r.service != 0L) {
                            BarisLaporan(stringResource(R.string.laporan_service), RupiahFormatter.format(r.service), warna)
                        }
                        if (r.pajak != 0L) {
                            BarisLaporan(stringResource(R.string.laporan_pajak), RupiahFormatter.format(r.pajak), warna)
                            Text(stringResource(R.string.laporan_pajak_keterangan), style = MaterialTheme.typography.bodySmall, color = warna)
                        }
                    }
                }
            }

            // Kartu Food Cost: HPP tercatat / omzet periode ini (target 30%).
            state.ringkasan?.let { r ->
                KartuPos(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.laporan_food_cost_judul), style = MaterialTheme.typography.titleMedium)
                        val persen = state.foodCostPersen
                        if (persen == null) {
                            Text(stringResource(R.string.laporan_food_cost_kosong), style = MaterialTheme.typography.bodyMedium)
                        } else {
                            val status = statusFoodCost(persen)
                            Text(
                                stringResource(R.string.laporan_food_cost_persen, formatPersen(persen)),
                                style = MaterialTheme.typography.titleMedium,
                                color = when (status) {
                                    StatusFoodCost.AMAN -> MaterialTheme.colorScheme.primary
                                    StatusFoodCost.WASPADA -> MaterialTheme.colorScheme.tertiary
                                    StatusFoodCost.TERLALU_TINGGI -> MaterialTheme.colorScheme.error
                                },
                            )
                            Text(
                                stringResource(
                                    when (status) {
                                        StatusFoodCost.AMAN -> R.string.laporan_food_cost_aman
                                        StatusFoodCost.WASPADA -> R.string.laporan_food_cost_waspada
                                        StatusFoodCost.TERLALU_TINGGI -> R.string.laporan_food_cost_tinggi
                                    }
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            BarisLaporan(stringResource(R.string.laporan_food_cost_hpp), RupiahFormatter.format(r.hpp))
                        }
                        Text(
                            stringResource(R.string.laporan_food_cost_catatan),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }

            // Setoran konsinyasi per penitip (R47-AC3): hanya tampil bila ada barang titipan terjual.
            if (state.konsinyasi.isNotEmpty()) {
                KartuPos(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.konsinyasi_laporan_judul), style = MaterialTheme.typography.titleMedium)
                        state.konsinyasi.forEach { k ->
                            Text(
                                stringResource(R.string.konsinyasi_laporan_baris, k.namaPenitip, k.qtyTerjual, RupiahFormatter.format(k.totalSetor)),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        Text(
                            stringResource(R.string.konsinyasi_laporan_total, RupiahFormatter.format(state.konsinyasi.sumOf { it.totalSetor })),
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                }
            }
            state.arusKas?.let { a ->
                KartuPos(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.laporan_arus_kas), style = MaterialTheme.typography.titleMedium)
                        a.perMetode.forEach { baris ->
                            BarisLaporan(stringResource(metodeLabel(baris.metode)), RupiahFormatter.format(baris.total))
                        }
                        HorizontalDivider()
                        BarisLaporan(stringResource(R.string.laporan_kas_masuk), RupiahFormatter.format(a.totalMasuk))
                        BarisLaporan(stringResource(R.string.laporan_kas_keluar), RupiahFormatter.format(a.totalKeluar))
                        BarisLaporan(stringResource(R.string.laporan_kas_bersih), RupiahFormatter.format(a.bersih), tebal = true)
                    }
                }
            }
        }
        val bagianKanan: @Composable ColumnScope.() -> Unit = {
            Text(stringResource(R.string.laporan_grafik), style = MaterialTheme.typography.titleMedium)
            GrafikBatangOmzet(data = state.omzetHarian, modifier = Modifier.fillMaxWidth())
            // Grafik per jam (T16.6): hanya periode hari ini.
            if (state.periode == PeriodeLaporan.HARI_INI) {
                Text(stringResource(R.string.laporan_grafik_per_jam), style = MaterialTheme.typography.titleMedium)
                GrafikBatangPerJam(data = state.omzetPerJam, modifier = Modifier.fillMaxWidth())
            }

            KartuPos(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(R.string.laporan_top_produk), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = { vm.ubahUrutQty(!state.urutQty) }) {
                            Text(
                                stringResource(
                                    if (state.urutQty) R.string.laporan_top_omzet else R.string.laporan_top_qty
                                )
                            )
                        }
                    }
                    if (state.topProduk.isEmpty()) {
                        Text(stringResource(R.string.produk_kosong))
                    } else {
                        state.topProduk.forEachIndexed { i, p ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        labelPeringkat(i, p.nama),
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        stringResource(R.string.laporan_terjual, p.qty),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(RupiahFormatter.format(p.omzet), style = GayaUang.nominal, modifier = Modifier.padding(start = 8.dp))
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            Button(
                onClick = { tambahPengeluaran = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.laporan_pengeluaran_tambah)) }
            if (state.pengeluaran.isNotEmpty()) {
                // Edit/hapus pengeluaran (T16.2).
                state.pengeluaran.forEach { e ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(e.kategori, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Text(RupiahFormatter.format(e.jumlah), style = GayaUang.nominal)
                        Row {
                            TextButton(onClick = { editPengeluaran = e }) { Text(stringResource(R.string.edit)) }
                            TextButton(onClick = { hapusPengeluaran = e }) { Text(stringResource(R.string.hapus)) }
                        }
                    }
                }
            }

            Text(
                stringResource(R.string.laporan_csv_peringatan),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = vm::siapkanCsv,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.laporan_ekspor_csv)) }
                // Bagikan ringkasan sebagai teks (T16.7, R23-AC4); bukan file, tanpa peringatan CSV.
                OutlinedButton(
                    onClick = {
                        val teks = vm.teksLaporan()
                        if (teks.isNotEmpty()) {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, teks)
                            }
                            context.startActivity(Intent.createChooser(intent, context.getString(R.string.laporan_bagikan)))
                        }
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.laporan_bagikan)) }
            }
        }
        if (LocalUkuranLayar.current.duaPanel) {
            Row(Modifier.fillMaxSize().padding(padding)) {
                Column(
                    Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = bagianKiri,
                )
                VerticalDivider()
                Column(
                    Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = bagianKanan,
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .batasLebarKonten()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                bagianKiri()
                bagianKanan()
            }
        }
    }

    if (tambahPengeluaran) {
        var kategori by remember { mutableStateOf("") }
        var jumlah by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { tambahPengeluaran = false },
            title = { Text(stringResource(R.string.laporan_pengeluaran_tambah)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = kategori, onValueChange = { kategori = it }, label = { Text(stringResource(R.string.laporan_pengeluaran_kategori)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = jumlah, onValueChange = { jumlah = it.filter(Char::isDigit) }, label = { Text(stringResource(R.string.laporan_pengeluaran_jumlah)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.catatPengeluaran(kategori, jumlah.toLongOrNull() ?: 0)
                        tambahPengeluaran = false
                    },
                    enabled = kategori.isNotBlank(),
                ) { Text(stringResource(R.string.simpan)) }
            },
            dismissButton = {
                TextButton(onClick = { tambahPengeluaran = false }) { Text(stringResource(R.string.batal)) }
            },
        )
    }

    // Ubah pengeluaran (T16.2).
    editPengeluaran?.let { lama ->
        var kategori by remember(lama.id) { mutableStateOf(lama.kategori) }
        var jumlah by remember(lama.id) { mutableStateOf(lama.jumlah.toString()) }
        AlertDialog(
            onDismissRequest = { editPengeluaran = null },
            title = { Text(stringResource(R.string.pengeluaran_edit)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = kategori, onValueChange = { kategori = it }, label = { Text(stringResource(R.string.laporan_pengeluaran_kategori)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = jumlah, onValueChange = { jumlah = it.filter(Char::isDigit) }, label = { Text(stringResource(R.string.laporan_pengeluaran_jumlah)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.ubahPengeluaran(lama.id, kategori, jumlah.toLongOrNull() ?: 0)
                        editPengeluaran = null
                    },
                    enabled = kategori.isNotBlank(),
                ) { Text(stringResource(R.string.simpan)) }
            },
            dismissButton = {
                TextButton(onClick = { editPengeluaran = null }) { Text(stringResource(R.string.batal)) }
            },
        )
    }

    // Hapus pengeluaran (T16.2).
    hapusPengeluaran?.let { target ->
        AlertDialog(
            onDismissRequest = { hapusPengeluaran = null },
            title = { Text(stringResource(R.string.pengeluaran_hapus)) },
            text = { Text(target.kategori + ": " + RupiahFormatter.format(target.jumlah)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.hapusPengeluaran(target.id)
                        hapusPengeluaran = null
                    },
                ) { Text(stringResource(R.string.hapus)) }
            },
            dismissButton = {
                TextButton(onClick = { hapusPengeluaran = null }) { Text(stringResource(R.string.batal)) }
            },
        )
    }
}

/** Label peringkat produk terlaris: "1. Es Kopi Susu" (indeks mulai 0). */
internal fun labelPeringkat(indeks: Int, nama: String): String = "${indeks + 1}. $nama"

/** Baris angka laporan (Stitch terbaru): label kiri, nilai kanan tabular. */
@Composable
private fun BarisLaporan(
    label: String,
    nilai: String,
    warna: Color = MaterialTheme.colorScheme.onSurface,
    tebal: Boolean = false,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = warna,
            fontWeight = if (tebal) FontWeight.SemiBold else null,
            modifier = Modifier.weight(1f),
        )
        Text(
            nilai,
            style = if (tebal) GayaUang.nominal else MaterialTheme.typography.bodyMedium,
            color = warna,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}
