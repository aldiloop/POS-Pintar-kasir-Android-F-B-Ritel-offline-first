package com.pospintar.app.ui.screens.laporan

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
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
import com.pospintar.app.ui.screens.auth.teksPesan
import com.pospintar.app.ui.viewmodel.LaporanViewModel
import com.pospintar.app.ui.viewmodel.PeriodeLaporan
import com.pospintar.app.util.RupiahFormatter
import com.pospintar.app.util.TanggalFormatter

/**
 * Laporan & analitik (T16, R22–R24): ringkasan (omzet − retur, laba kotor/bersih),
 * arus kas per metode, 10 produk terlaris, grafik omzet harian, pengeluaran,
 * ekspor CSV (dengan peringatan "File CSV tidak terenkripsi").
 */
@OptIn(ExperimentalMaterial3Api::class)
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

    LaunchedEffect(state.pesan) {
        state.pesan?.let {
            snackbar.showSnackbar(teksPesan(it))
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { vm.ubahPeriode(PeriodeLaporan.HARI_INI) },
                    enabled = state.periode != PeriodeLaporan.HARI_INI,
                ) { Text(stringResource(R.string.laporan_periode_hari_ini)) }
                OutlinedButton(
                    onClick = { vm.ubahPeriode(PeriodeLaporan.MINGGU_INI) },
                    enabled = state.periode != PeriodeLaporan.MINGGU_INI,
                ) { Text(stringResource(R.string.laporan_periode_minggu_ini)) }
                OutlinedButton(
                    onClick = { vm.ubahPeriode(PeriodeLaporan.BULAN_INI) },
                    enabled = state.periode != PeriodeLaporan.BULAN_INI,
                ) { Text(stringResource(R.string.laporan_periode_bulan_ini)) }
            }

            if (vm.bolehSemuaOutlet) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = state.semuaOutlet, onCheckedChange = vm::ubahSemuaOutlet)
                    Text(stringResource(R.string.laporan_semua_outlet))
                }
                if (state.semuaOutlet && !syncAktif) {
                    Text(
                        stringResource(R.string.laporan_sync_belum_aktif),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }

            state.ringkasan?.let { r ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.laporan_omzet) + ": " + RupiahFormatter.format(r.omzet), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.laporan_laba_kotor) + ": " + RupiahFormatter.format(r.labaKotor))
                        Text(stringResource(R.string.laporan_laba_bersih) + ": " + RupiahFormatter.format(r.labaBersih))
                        Text(stringResource(R.string.laporan_jumlah_transaksi) + ": " + r.jumlahTransaksi)
                    }
                }
            }

            state.arusKas?.let { a ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.laporan_arus_kas), style = MaterialTheme.typography.titleMedium)
                        a.perMetode.forEach { baris ->
                            Text(baris.metode.name + ": " + RupiahFormatter.format(baris.total))
                        }
                        Text(stringResource(R.string.laporan_kas_masuk) + ": " + RupiahFormatter.format(a.totalMasuk))
                        Text(stringResource(R.string.laporan_kas_keluar) + ": " + RupiahFormatter.format(a.totalKeluar))
                        Text(stringResource(R.string.laporan_kas_bersih) + ": " + RupiahFormatter.format(a.bersih))
                    }
                }
            }

            Text(stringResource(R.string.laporan_grafik), style = MaterialTheme.typography.titleMedium)
            GrafikBatangOmzet(data = state.omzetHarian, modifier = Modifier.fillMaxWidth())

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(R.string.laporan_top_produk), style = MaterialTheme.typography.titleMedium)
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
                            Text(
                                "${i + 1}. ${p.nama} — ${p.qty} × ${RupiahFormatter.format(p.omzet)}",
                                style = MaterialTheme.typography.bodyMedium,
                            )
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
                state.pengeluaran.forEach { e ->
                    Text(e.kategori + ": " + RupiahFormatter.format(e.jumlah), style = MaterialTheme.typography.bodyMedium)
                }
            }

            Text(
                stringResource(R.string.laporan_csv_peringatan),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
            Button(
                onClick = vm::siapkanCsv,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.laporan_ekspor_csv)) }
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
}
