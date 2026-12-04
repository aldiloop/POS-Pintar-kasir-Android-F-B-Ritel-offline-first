package com.pospintar.app.ui.screens.outlet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.ui.screens.auth.teksPesan
import com.pospintar.app.ui.viewmodel.LaporanViewModel
import com.pospintar.app.ui.viewmodel.OutletViewModel
import com.pospintar.app.ui.viewmodel.PeriodeLaporan
import com.pospintar.app.util.RupiahFormatter
import com.pospintar.app.util.TanggalFormatter

/**
 * Outlet & Dashboard Owner (T18, R27): daftar outlet, tambah outlet, ganti outlet aktif,
 * dashboard gabungan (total semua outlet + per outlet) dengan label sinkron terakhir.
 * Hanya Owner (PENGATURAN_OUTLET).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OutletScreen(
    onKembali: () -> Unit,
    onLaporan: () -> Unit,
    vm: OutletViewModel = viewModel(factory = OutletViewModel.Factory),
    laporanVm: LaporanViewModel = viewModel(factory = LaporanViewModel.Factory),
) {
    val outlet by vm.outlet.collectAsStateWithLifecycle()
    val aktifId by vm.outletAktifId.collectAsStateWithLifecycle()
    val syncTerakhir by vm.syncTerakhir.collectAsStateWithLifecycle()
    val pesan by vm.pesan.collectAsStateWithLifecycle()
    val laporan by laporanVm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var tambah by remember { mutableStateOf(false) }

    LaunchedEffect(pesan) {
        pesan?.let {
            snackbar.showSnackbar(teksPesan(it))
            vm.pesanDitampilkan()
        }
    }
    LaunchedEffect(Unit) {
        laporanVm.ubahSemuaOutlet(true)
        laporanVm.ubahPeriode(PeriodeLaporan.HARI_INI)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.outlet_judul)) },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.outlet_dashboard), style = MaterialTheme.typography.titleMedium)
            laporan.ringkasan?.let { r ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.outlet_total_gabungan), style = MaterialTheme.typography.labelMedium)
                        Text(stringResource(R.string.laporan_omzet) + ": " + RupiahFormatter.format(r.omzet), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.laporan_laba_bersih) + ": " + RupiahFormatter.format(r.labaBersih))
                        Text(stringResource(R.string.laporan_jumlah_transaksi) + ": " + r.jumlahTransaksi)
                    }
                }
            }
            Text(
                syncTerakhir?.let { stringResource(R.string.outlet_sync_terakhir, TanggalFormatter.tanggalJam(it)) }
                    ?: stringResource(R.string.sync_belum_pernah),
                style = MaterialTheme.typography.bodySmall,
            )
            OutlinedButton(onClick = onLaporan, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.laporan_judul))
            }

            Button(
                onClick = { tambah = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.outlet_tambah)) }
            if (outlet.isEmpty()) {
                Text(stringResource(R.string.outlet_kosong))
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(outlet, key = { it.id }) { o ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(o.nama, style = MaterialTheme.typography.titleMedium)
                                    if (o.id == aktifId) {
                                        Text(
                                            stringResource(R.string.outlet_aktif),
                                            color = MaterialTheme.colorScheme.primary,
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    }
                                }
                                Text(
                                    if (o.mode == ModeUsaha.FNB) stringResource(R.string.produk_tipe_menu)
                                    else stringResource(R.string.produk_tipe_retail),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (o.id != aktifId) {
                                        OutlinedButton(onClick = { vm.gantiOutletAktif(o.id) }) {
                                            Text(stringResource(R.string.outlet_ganti))
                                        }
                                    }
                                    OutlinedButton(onClick = { vm.nonaktifkanOutlet(o.id) }) {
                                        Text(stringResource(R.string.outlet_nonaktifkan))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (tambah) {
        var nama by remember { mutableStateOf("") }
        var modeFnb by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { tambah = false },
            title = { Text(stringResource(R.string.outlet_tambah)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = nama, onValueChange = { nama = it }, label = { Text(stringResource(R.string.outlet_nama)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = !modeFnb, onCheckedChange = { modeFnb = false })
                        Text(stringResource(R.string.produk_tipe_retail))
                        Checkbox(checked = modeFnb, onCheckedChange = { modeFnb = true })
                        Text(stringResource(R.string.produk_tipe_menu))
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.tambahOutlet(nama, if (modeFnb) ModeUsaha.FNB else ModeUsaha.RETAIL)
                        tambah = false
                    },
                    enabled = nama.isNotBlank(),
                ) { Text(stringResource(R.string.simpan)) }
            },
            dismissButton = {
                TextButton(onClick = { tambah = false }) { Text(stringResource(R.string.batal)) }
            },
        )
    }
}
