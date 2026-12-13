package com.pospintar.app.ui.screens.laporan

import android.content.Intent
import com.pospintar.app.ui.screens.KartuPos
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import com.pospintar.app.ui.theme.GayaUang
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
        val skema = MaterialTheme.colorScheme
        val bagianKiri: @Composable ColumnScope.() -> Unit = {
            // Pilihan periode: chip satu baris yang bisa digeser (Stitch).
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val pilihan = listOf(
                    PeriodeLaporan.HARI_INI to R.string.laporan_periode_hari_ini,
                    PeriodeLaporan.MINGGU_INI to R.string.laporan_periode_minggu_ini,
                    PeriodeLaporan.BULAN_INI to R.string.laporan_periode_bulan_ini,
                    PeriodeLaporan.KUSTOM to R.string.laporan_periode_kustom,
                )
                items(pilihan.size) { i ->
                    val (p, label) = pilihan[i]
                    ChipPilihan(
                        selected = state.periode == p,
                        onClick = { vm.ubahPeriode(p) },
                        label = { Text(stringResource(label)) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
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
                Button(onClick = { vm.ubahKustom(kustomDari, kustomSampai) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.laporan_periode_kustom))
                }
            }

            if (vm.bolehSemuaOutlet) {
                KartuPos(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(horizontal = 8.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = state.semuaOutlet, onCheckedChange = vm::ubahSemuaOutlet)
                        Text(stringResource(R.string.laporan_semua_outlet), style = MaterialTheme.typography.titleSmall)
                    }
                }
                if (state.semuaOutlet && !syncAktif) {
                    KotakPeringatan(stringResource(R.string.laporan_sync_belum_aktif))
                }
            }

            state.ringkasan?.let { r ->
                // Kartu utama: omzet besar hijau.
                KartuPos(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LabelKartu(stringResource(R.string.laporan_omzet))
                        Text(RupiahFormatter.format(r.omzet), style = GayaUang.totalBesar, color = skema.primary)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KartuAngka(stringResource(R.string.laporan_jumlah_transaksi), r.jumlahTransaksi.toString(), Modifier.weight(1f))
                    KartuAngka(
                        stringResource(R.string.laporan_rata_rata),
                        RupiahFormatter.format(if (r.jumlahTransaksi > 0) r.omzet / r.jumlahTransaksi else 0L),
                        Modifier.weight(1f),
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KartuAngka(stringResource(R.string.laporan_laba_kotor), RupiahFormatter.format(r.labaKotor), Modifier.weight(1f))
                    KartuAngka(
                        stringResource(R.string.laporan_laba_bersih),
                        RupiahFormatter.format(r.labaBersih),
                        Modifier.weight(1f),
                        warna = if (r.labaBersih < 0) skema.error else skema.onSurface,
                    )
                }
                Text(stringResource(R.string.laporan_laba_bersih_catatan), style = MaterialTheme.typography.bodySmall, color = skema.onSurfaceVariant)
                if (r.service != 0L || r.pajak != 0L) {
                    KartuPos(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (r.service != 0L) BarisNilai(stringResource(R.string.laporan_service), RupiahFormatter.format(r.service))
                            if (r.pajak != 0L) {
                                BarisNilai(stringResource(R.string.laporan_pajak), RupiahFormatter.format(r.pajak))
                                Text(stringResource(R.string.laporan_pajak_keterangan), style = MaterialTheme.typography.bodySmall, color = skema.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // Sorotan produk terlaris (data sama dengan daftar di bawah).
            state.topProduk.firstOrNull()?.let { p ->
                KartuPos(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.size(44.dp).clip(CircleShape).background(skema.secondaryContainer), contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = skema.onSecondaryContainer)
                        }
                        Column(Modifier.weight(1f)) {
                            LabelKartu(stringResource(R.string.laporan_top_produk))
                            Text(
                                stringResource(R.string.laporan_terlaris_sorot, p.nama, p.qty),
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Sumber pesanan (bagian 4): tampil bila ada transaksi self-order di periode ini.
            if (state.perSumber.any { it.sumber == com.pospintar.app.data.SumberPesanan.SELF_ORDER }) {
                KartuPos(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(stringResource(R.string.laporan_sumber_judul), style = MaterialTheme.typography.titleMedium)
                        state.perSumber.forEach { s ->
                            Row(Modifier.fillMaxWidth()) {
                                Text(
                                    stringResource(
                                        if (s.sumber == com.pospintar.app.data.SumberPesanan.SELF_ORDER) R.string.laporan_sumber_self_order
                                        else R.string.laporan_sumber_kasir,
                                        s.jumlah,
                                    ),
                                    modifier = Modifier.weight(1f),
                                )
                                Text(RupiahFormatter.format(s.omzet), style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
            }

            // Kartu Food Cost: HPP tercatat / omzet periode ini (target 30%).
            state.ringkasan?.let { r ->
                KartuPos(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(stringResource(R.string.laporan_food_cost_judul), style = MaterialTheme.typography.titleMedium)
                        val persen = state.foodCostPersen
                        if (persen == null) {
                            Text(stringResource(R.string.laporan_food_cost_kosong), style = MaterialTheme.typography.bodyMedium)
                        } else {
                            val status = statusFoodCost(persen)
                            val (wadah, isi) = when (status) {
                                StatusFoodCost.AMAN -> skema.primaryContainer to skema.onPrimaryContainer
                                StatusFoodCost.WASPADA -> skema.secondaryContainer to skema.onSecondaryContainer
                                StatusFoodCost.TERLALU_TINGGI -> skema.errorContainer to skema.onErrorContainer
                            }
                            Text(
                                stringResource(R.string.laporan_food_cost_persen, formatPersen(persen)),
                                style = GayaUang.totalSedang,
                                color = when (status) {
                                    StatusFoodCost.AMAN -> skema.primary
                                    StatusFoodCost.WASPADA -> skema.secondary
                                    StatusFoodCost.TERLALU_TINGGI -> skema.error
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
                                style = MaterialTheme.typography.labelLarge,
                                color = isi,
                                modifier = Modifier.clip(CircleShape).background(wadah).padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                            BarisNilai(stringResource(R.string.laporan_food_cost_hpp), RupiahFormatter.format(r.hpp))
                        }
                        Text(stringResource(R.string.laporan_food_cost_catatan), style = MaterialTheme.typography.bodySmall, color = skema.onSurfaceVariant)
                    }
                }
            }

            state.arusKas?.let { a ->
                KartuPos(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(stringResource(R.string.laporan_arus_kas), style = MaterialTheme.typography.titleMedium)
                        a.perMetode.forEach { baris ->
                            BarisNilai(stringResource(metodeLabel(baris.metode)), RupiahFormatter.format(baris.total))
                        }
                        HorizontalDivider(color = skema.outlineVariant)
                        BarisNilai(stringResource(R.string.laporan_kas_masuk), RupiahFormatter.format(a.totalMasuk))
                        BarisNilai(stringResource(R.string.laporan_kas_keluar), RupiahFormatter.format(a.totalKeluar))
                        BarisNilai(stringResource(R.string.laporan_kas_bersih), RupiahFormatter.format(a.bersih), tebal = true)
                    }
                }
            }

            // Setoran konsinyasi per penitip (R47-AC3): hanya tampil bila ada barang titipan terjual.
            if (state.konsinyasi.isNotEmpty()) {
                KartuPos(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
        }
        val bagianKanan: @Composable ColumnScope.() -> Unit = {
            // Grafik omzet per hari: selalu N hari terakhir sampai hari ini (hari kosong = 0),
            // terlepas dari periode ringkasan di atas. Pilihan 7/30 hari.
            KartuPos(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.laporan_grafik),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                        )
                        for (n in com.pospintar.app.util.DataGrafik.PILIHAN_HARI) {
                            ChipPilihan(
                                selected = state.hariGrafik == n,
                                onClick = { vm.ubahHariGrafik(n) },
                                label = { Text(stringResource(R.string.laporan_grafik_n_hari, n)) },
                                modifier = Modifier.padding(start = 6.dp),
                            )
                        }
                    }
                    GrafikBatangOmzet(
                        titik = state.grafikHarian,
                        judulTotal = stringResource(
                            R.string.laporan_grafik_total, state.hariGrafik,
                            RupiahFormatter.format(state.grafikHarian.sumOf { it.nilai }),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            // Grafik per jam (T16.6): hanya periode hari ini; jam operasional, jam kosong = 0.
            if (state.periode == PeriodeLaporan.HARI_INI) {
                KartuPos(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.laporan_grafik_per_jam), style = MaterialTheme.typography.titleMedium)
                        GrafikBatangOmzet(
                            titik = state.grafikPerJam,
                            judulTotal = stringResource(
                                R.string.laporan_grafik_total_hari_ini,
                                RupiahFormatter.format(state.grafikPerJam.sumOf { it.nilai }),
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            KartuPos(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.laporan_top_produk), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        TextButton(onClick = { vm.ubahUrutQty(!state.urutQty) }) {
                            Text(stringResource(if (state.urutQty) R.string.laporan_top_omzet else R.string.laporan_top_qty))
                        }
                    }
                    if (state.topProduk.isEmpty()) {
                        Text(stringResource(R.string.produk_kosong), color = skema.onSurfaceVariant)
                    } else {
                        state.topProduk.forEachIndexed { i, p ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(
                                    Modifier.size(28.dp).clip(CircleShape)
                                        .background(if (i == 0) skema.secondaryContainer else skema.surfaceContainer),
                                    contentAlignment = Alignment.Center,
                                ) { Text((i + 1).toString(), style = MaterialTheme.typography.labelMedium) }
                                Column(Modifier.weight(1f)) {
                                    Text(p.nama, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(stringResource(R.string.laporan_terjual, p.qty), style = MaterialTheme.typography.bodySmall, color = skema.onSurfaceVariant)
                                }
                                Text(RupiahFormatter.format(p.omzet), style = GayaUang.nominal)
                            }
                        }
                    }
                }
            }

            KartuPos(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.laporan_pengeluaran_judul), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        TextButton(onClick = { tambahPengeluaran = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(4.dp))
                            Text(stringResource(R.string.laporan_pengeluaran_tambah))
                        }
                    }
                    // Edit/hapus pengeluaran (T16.2).
                    state.pengeluaran.forEach { e ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(e.kategori, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(RupiahFormatter.format(e.jumlah), style = GayaUang.nominal, color = skema.error)
                            }
                            TextButton(onClick = { editPengeluaran = e }) { Text(stringResource(R.string.edit)) }
                            TextButton(onClick = { hapusPengeluaran = e }) { Text(stringResource(R.string.hapus), color = skema.error) }
                        }
                    }
                }
            }

            // Aksi bawah (Stitch): bagikan + ekspor CSV, dengan peringatan CSV tidak terenkripsi.
            FilledTonalButton(
                onClick = {
                    // Bagikan ringkasan sebagai teks (T16.7, R23-AC4); bukan file, tanpa peringatan CSV.
                    val teks = vm.teksLaporan()
                    if (teks.isNotEmpty()) {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, teks)
                        }
                        context.startActivity(Intent.createChooser(intent, context.getString(R.string.laporan_bagikan)))
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text(stringResource(R.string.laporan_bagikan))
            }
            OutlinedButton(onClick = vm::siapkanCsv, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Icon(Icons.Filled.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text(stringResource(R.string.laporan_ekspor_csv))
            }
            KotakPeringatan(stringResource(R.string.laporan_csv_peringatan))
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

/** Label kecil di atas angka kartu. */
@Composable
private fun LabelKartu(teks: String) {
    Text(teks, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** Kartu angka setengah lebar: label + nilai tebal. */
@Composable
private fun KartuAngka(label: String, nilai: String, modifier: Modifier = Modifier, warna: Color = MaterialTheme.colorScheme.onSurface) {
    KartuPos(modifier) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            LabelKartu(label)
            Text(nilai, style = GayaUang.nominal.copy(fontSize = MaterialTheme.typography.titleLarge.fontSize), color = warna, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Baris label kiri, nominal kanan. */
@Composable
private fun BarisNilai(label: String, nilai: String, tebal: Boolean = false) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = if (tebal) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(nilai, style = if (tebal) GayaUang.nominal else MaterialTheme.typography.bodyMedium)
    }
}

/** Kotak peringatan oranye dengan ikon (Stitch). */
@Composable
private fun KotakPeringatan(teks: String) {
    KartuPos(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Text(teks, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
        }
    }
}
