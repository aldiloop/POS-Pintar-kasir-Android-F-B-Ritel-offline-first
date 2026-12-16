package com.pospintar.app.ui.screens.outlet

import com.pospintar.app.util.BiayaTambahan
import com.pospintar.app.ui.screens.KartuPos
import com.pospintar.app.data.JenisPajak
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.Outlet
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
    onStruk: () -> Unit = {},
    vm: OutletViewModel = viewModel(factory = OutletViewModel.Factory),
    laporanVm: LaporanViewModel = viewModel(factory = LaporanViewModel.Factory),
) {
    val outlet by vm.outlet.collectAsStateWithLifecycle()
    val aktifId by vm.outletAktifId.collectAsStateWithLifecycle()
    val syncTerakhir by vm.syncTerakhir.collectAsStateWithLifecycle()
    val ringkasanPerOutlet by vm.ringkasanPerOutlet.collectAsStateWithLifecycle()
    val stokMenipisPerOutlet by vm.stokMenipisPerOutlet.collectAsStateWithLifecycle()
    val pesan by vm.pesan.collectAsStateWithLifecycle()
    val laporan by laporanVm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var tambah by remember { mutableStateOf(false) }
    var editOutlet by remember { mutableStateOf<Outlet?>(null) }

    // teksPesan adalah @Composable: hitung di scope composable, bukan di LaunchedEffect.
    val teksPesanSnackbar = pesan?.let { teksPesan(it) }

    LaunchedEffect(pesan) {
        teksPesanSnackbar?.let {
            snackbar.showSnackbar(it)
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
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "dashboard-title") {
                Text(stringResource(R.string.outlet_dashboard), style = MaterialTheme.typography.titleLarge)
            }
            laporan.ringkasan?.let { r ->
                item(key = "dashboard-gabungan") {
                    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.outlet_total_gabungan), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text(stringResource(R.string.laporan_omzet), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text(RupiahFormatter.format(r.omzet), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(stringResource(R.string.laporan_laba_kotor), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                    Text(RupiahFormatter.format(r.labaKotor), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(stringResource(R.string.laporan_laba_bersih), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                    Text(RupiahFormatter.format(r.labaBersih), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(stringResource(R.string.laporan_jumlah_transaksi), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                    Text(r.jumlahTransaksi.toString(), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                            }
                        }
                    }
                }
            }
            if (outlet.isNotEmpty()) {
                item(key = "dashboard-outlet-title") {
                    Text(stringResource(R.string.outlet_daftar), style = MaterialTheme.typography.titleLarge)
                }
                items(outlet.filter { ringkasanPerOutlet[it.id] != null }, key = { "ringkasan-${it.id}" }) { o ->
                    val r = ringkasanPerOutlet[o.id] ?: return@items
                    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(o.nama, style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(stringResource(R.string.laporan_omzet), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(RupiahFormatter.format(r.omzet), style = MaterialTheme.typography.titleSmall)
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(stringResource(R.string.laporan_laba_bersih), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(RupiahFormatter.format(r.labaBersih), style = MaterialTheme.typography.titleSmall)
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(stringResource(R.string.laporan_jumlah_transaksi), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(r.jumlahTransaksi.toString(), style = MaterialTheme.typography.titleSmall)
                                }
                            }
                            val menipis = stokMenipisPerOutlet[o.id] ?: 0
                            if (menipis > 0) {
                                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.errorContainer) {
                                    Text(
                                        stringResource(R.string.beranda_stok_menipis_isi, menipis),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item(key = "outlet-sync") {
                Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Text(
                        syncTerakhir?.let { stringResource(R.string.outlet_sync_terakhir, TanggalFormatter.tanggalJam(it)) }
                            ?: stringResource(R.string.sync_belum_pernah),
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item(key = "outlet-struk") {
                KartuPos(onClick = onStruk, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.struk_pengaturan_judul), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.struk_pengaturan_sub), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item(key = "outlet-laporan") {
                OutlinedButton(onClick = onLaporan, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Text(stringResource(R.string.laporan_judul))
                }
            }
            item(key = "outlet-tambah") {
                Button(onClick = { tambah = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    Text(stringResource(R.string.outlet_tambah))
                }
            }
            if (outlet.isEmpty()) {
                item(key = "outlet-kosong") {
                    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                            Text(stringResource(R.string.outlet_kosong), modifier = Modifier.padding(24.dp), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                item(key = "outlet-daftar-title") {
                    Text(stringResource(R.string.outlet_kelola_daftar), style = MaterialTheme.typography.titleLarge)
                }
                items(outlet, key = { "kelola-${it.id}" }) { o ->
                    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(o.nama, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        if (o.mode == ModeUsaha.FNB) stringResource(R.string.produk_tipe_menu) else stringResource(R.string.produk_tipe_retail),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (o.id == aktifId) {
                                    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primaryContainer) {
                                        Text(
                                            stringResource(R.string.outlet_aktif),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    }
                                }
                            }
                            OutlinedButton(onClick = { editOutlet = o }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                Text(stringResource(R.string.edit))
                            }
                            if (o.id != aktifId) {
                                OutlinedButton(onClick = { vm.gantiOutletAktif(o.id) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                    Text(stringResource(R.string.outlet_ganti))
                                }
                            }
                            OutlinedButton(onClick = { vm.nonaktifkanOutlet(o.id) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                Text(stringResource(R.string.outlet_nonaktifkan))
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

    // Ubah outlet (T18.1, R27-AC1): nama, alamat, kode struk, mode.
    editOutlet?.let { lama ->
        var nama by remember(lama.id) { mutableStateOf(lama.nama) }
        var alamat by remember(lama.id) { mutableStateOf(lama.alamat ?: "") }
        var kodeStruk by remember(lama.id) { mutableStateOf(lama.kodeStruk) }
        var modeFnb by remember(lama.id) { mutableStateOf(lama.mode == ModeUsaha.FNB) }
        var service by remember(lama.id) { mutableStateOf(lama.servicePersen.toString()) }
        var pajak by remember(lama.id) { mutableStateOf(lama.pajakPersen.toString()) }
        var jenisPajak by remember(lama.id) { mutableStateOf(lama.jenisPajak) }
        var pembulatan by remember(lama.id) { mutableStateOf(lama.pembulatan) }
        val serviceAngka = service.toIntOrNull() ?: 0
        val pajakAngka = pajak.toIntOrNull() ?: 0
        val biayaValid = serviceAngka in 0..BiayaTambahan.PERSEN_MAKS && pajakAngka in 0..BiayaTambahan.PERSEN_MAKS
        // Stitch Outlet: form layar penuh, tombol Simpan sticky di bawah.
        Dialog(onDismissRequest = { editOutlet = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.outlet_edit), style = MaterialTheme.typography.titleLarge)
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                    OutlinedTextField(value = nama, onValueChange = { nama = it }, label = { Text(stringResource(R.string.outlet_nama)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = alamat, onValueChange = { alamat = it }, label = { Text(stringResource(R.string.outlet_alamat)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = kodeStruk, onValueChange = { kodeStruk = it }, label = { Text(stringResource(R.string.outlet_kode_struk)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = !modeFnb, onCheckedChange = { modeFnb = false })
                        Text(stringResource(R.string.produk_tipe_retail))
                        Checkbox(checked = modeFnb, onCheckedChange = { modeFnb = true })
                        Text(stringResource(R.string.produk_tipe_menu))
                    }
                    // Service charge + pajak (R45).
                    Text(stringResource(R.string.outlet_biaya_judul), style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = service,
                        onValueChange = { service = it.filter(Char::isDigit).take(2) },
                        label = { Text(stringResource(R.string.outlet_service_persen)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = jenisPajak == JenisPajak.PB1, onCheckedChange = { jenisPajak = JenisPajak.PB1 })
                        Text(stringResource(R.string.pajak_pb1))
                        Checkbox(checked = jenisPajak == JenisPajak.PPN, onCheckedChange = { jenisPajak = JenisPajak.PPN })
                        Text(stringResource(R.string.pajak_ppn))
                    }
                    OutlinedTextField(
                        value = pajak,
                        onValueChange = { pajak = it.filter(Char::isDigit).take(2) },
                        label = { Text(stringResource(R.string.outlet_pajak_persen)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    // Pembulatan total struk (R48-AC3).
                    Text(stringResource(R.string.outlet_pembulatan), style = MaterialTheme.typography.titleSmall)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        com.pospintar.app.util.Pembulatan.PILIHAN.forEach { n ->
                            Checkbox(checked = pembulatan == n, onCheckedChange = { pembulatan = n })
                            Text(if (n == 0) stringResource(R.string.outlet_pembulatan_mati) else com.pospintar.app.util.RupiahFormatter.format(n.toLong()))
                        }
                    }
                    Text(
                        stringResource(if (biayaValid) R.string.outlet_biaya_keterangan else R.string.outlet_biaya_tidak_valid),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (biayaValid) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                    )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { editOutlet = null }, modifier = Modifier.weight(1f).heightIn(min = 56.dp)) {
                    Text(stringResource(R.string.batal))
                }
                Button(
                    modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                    onClick = {
                        vm.ubahOutlet(
                            lama.id, nama, alamat, kodeStruk, if (modeFnb) ModeUsaha.FNB else ModeUsaha.RETAIL,
                            servicePersen = serviceAngka, pajakPersen = pajakAngka, jenisPajak = jenisPajak, pembulatan = pembulatan,
                        )
                        editOutlet = null
                    },
                    enabled = nama.isNotBlank() && kodeStruk.isNotBlank() && biayaValid,
                ) { Text(stringResource(R.string.simpan)) }
            }
        }
        }
        }
    }
}
