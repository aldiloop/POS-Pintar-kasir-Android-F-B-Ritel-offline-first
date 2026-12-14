package com.pospintar.app.ui.screens.settings

import android.Manifest
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.annotation.SuppressLint
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.printer.OpsiCetak
import com.pospintar.app.printer.PerangkatBluetooth
import com.pospintar.app.ui.screens.KartuPos
import com.pospintar.app.ui.screens.auth.teksPesan
import com.pospintar.app.ui.screens.kasir.KartuInfo
import com.pospintar.app.ui.viewmodel.PrinterViewModel
import com.pospintar.app.ui.viewmodel.StatusCetak

/**
 * Pengaturan → Printer (T9A.4; R42-AC1/AC2, R32-AC5/AC6). Izin Bluetooth diminta hanya saat layar
 * ini dibuka. Android 8–11: hanya perangkat terpasang (tanpa pencarian, tanpa izin lokasi).
 * Android 12+: juga pencarian perangkat terdekat dengan BLUETOOTH_SCAN `neverForLocation`.
 * Pairing dilakukan di Pengaturan Bluetooth HP, bukan di aplikasi.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrinterScreen(onKembali: () -> Unit, vm: PrinterViewModel = viewModel(factory = PrinterViewModel.Factory)) {
    val context = LocalContext.current
    val p by vm.pengaturan.collectAsStateWithLifecycle()
    val terpasang by vm.terpasang.collectAsStateWithLifecycle()
    val ditemukan by vm.ditemukan.collectAsStateWithLifecycle()
    val mencari by vm.mencari.collectAsStateWithLifecycle()
    val status by vm.status.collectAsStateWithLifecycle()
    val pesan by vm.pesan.collectAsStateWithLifecycle()
    var izinDitolak by remember { mutableStateOf(false) }
    var petunjukPasang by remember { mutableStateOf(false) }
    var panduan by remember { mutableStateOf(false) }
    val android12 = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { hasil ->
        izinDitolak = hasil.values.any { !it }
        vm.muatTerpasang()
    }
    LaunchedEffect(Unit) {
        if (android12 && !vm.izinConnect()) {
            launcher.launch(arrayOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN))
        } else {
            vm.muatTerpasang()
        }
    }

    if (android12) {
        DisposableEffect(Unit) {
            val penerima = object : BroadcastReceiver() {
                @SuppressLint("MissingPermission")
                override fun onReceive(c: Context, intent: Intent) {
                    when (intent.action) {
                        BluetoothDevice.ACTION_FOUND -> {
                            val d = IntentCompat.getParcelableExtra(intent, BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                            if (d != null) runCatching { vm.ditemukan(PerangkatBluetooth(d.name, d.address)) }
                        }
                        android.bluetooth.BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> vm.berhentiCari()
                    }
                }
            }
            val filter = IntentFilter().apply {
                addAction(BluetoothDevice.ACTION_FOUND)
                addAction(android.bluetooth.BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            }
            ContextCompat.registerReceiver(context, penerima, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            onDispose {
                vm.berhentiCari()
                runCatching { context.unregisterReceiver(penerima) }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.printer_judul)) },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                    }
                },
                actions = {
                    IconButton(onClick = vm::muatTerpasang) {
                        Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.printer_muat_ulang))
                    }
                },
            )
        },
        // Stitch terbaru Printer: tombol uji cetak sticky di bawah.
        bottomBar = {
            Surface(tonalElevation = 2.dp) {
                Row(
                    Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val bolehUji = bolehTesCetak(p.dipilih, status)
                    OutlinedButton(
                        onClick = vm::tesCetak,
                        enabled = bolehUji,
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                    ) { Text(stringResource(R.string.printer_tes_cetak), textAlign = TextAlign.Center) }
                    Button(
                        onClick = vm::tesCetakStruk,
                        enabled = bolehUji,
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                    ) { Text(stringResource(R.string.printer_tes_cetak_struk), textAlign = TextAlign.Center) }
                }
            }
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.printer_keterangan), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    OutlinedButton(onClick = { panduan = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        Text(stringResource(R.string.printer_panduan_judul))
                    }
                }
            }
            pesan?.let { KartuInfo(teksPesan(it), galat = it.galat) }
            when {
                !vm.adaBluetooth() -> KartuInfo(stringResource(R.string.cetak_gagal_tanpa_bluetooth), galat = true)
                izinDitolak || !vm.izinConnect() -> KartuInfo(stringResource(R.string.printer_izin_ditolak), galat = true)
                !vm.bluetoothAktif() -> KartuInfo(stringResource(R.string.printer_bluetooth_mati), galat = true)
            }

            // Stitch terbaru: kartu printer terpilih netral, ikon satu warna, alamat MAC monospace.
            KartuPos(modifier = Modifier.fillMaxWidth()) {
                Row(
                    Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Filled.Print,
                        contentDescription = null,
                        tint = if (p.dipilih) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            stringResource(R.string.printer_terpilih, p.nama ?: p.alamat ?: stringResource(R.string.printer_belum_dipilih)),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        p.alamat?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Text(stringResource(R.string.printer_terpasang), style = MaterialTheme.typography.titleLarge)
            if (terpasang.isEmpty()) {
                Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Text(stringResource(R.string.printer_terpasang_kosong), modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            for (d in terpasang) {
                BarisPerangkat(d, terpilih = d.alamat == p.alamat, onPilih = { vm.pilih(d) })
            }
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Text(stringResource(R.string.printer_petunjuk_pasang), modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) { Text(stringResource(R.string.printer_buka_bluetooth)) }
            }

            // Pencarian hanya Android 12+ (R32-AC6).
            if (android12) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { if (mencari) vm.berhentiCari() else vm.mulaiCari() },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    ) { Text(stringResource(if (mencari) R.string.printer_berhenti_cari else R.string.printer_cari)) }
                    if (mencari) CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally).padding(4.dp))
                }
                for (d in ditemukan) {
                    BarisPerangkat(d, terpilih = false, onPilih = { petunjukPasang = true })
                }
            }

            HorizontalDivider()
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.printer_lebar_kertas), style = MaterialTheme.typography.titleMedium)
                    // Stitch terbaru: 58 mm / 80 mm berdampingan; keterangan profil terpilih di bawahnya.
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PilihanRadio(
                            stringResource(R.string.printer_58mm), p.kolom == OpsiCetak.KOLOM_58MM,
                            onPilih = { vm.setKolom(OpsiCetak.KOLOM_58MM) },
                            modifier = Modifier.weight(1f),
                        )
                        PilihanRadio(
                            stringResource(R.string.printer_80mm), p.kolom == OpsiCetak.KOLOM_80MM,
                            onPilih = { vm.setKolom(OpsiCetak.KOLOM_80MM) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    keteranganProfil(p.kolom)?.let {
                        Text(stringResource(it), style = MaterialTheme.typography.bodyMedium)
                    }
                    Text(stringResource(R.string.printer_profil_saran), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    HorizontalDivider()
                    BarisSakelar(stringResource(R.string.printer_potong), p.potong, vm::setPotong)
                    BarisSakelar(stringResource(R.string.printer_cetak_otomatis), p.cetakOtomatis, vm::setCetakOtomatis)
                    BarisSakelar(stringResource(R.string.printer_qr_struk), p.qrNomorStruk, vm::setQrNomorStruk)
                    BarisSakelar(stringResource(R.string.printer_qr_raster), p.qrRaster, vm::setQrRaster)
                }
            }

            if (p.dipilih) {
                TextButton(onClick = vm::lupakan, modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.printer_lupakan))
                }
            }
            when (val s = status) {
                StatusCetak.Mencetak -> KartuInfo(stringResource(R.string.cetak_mencetak))
                StatusCetak.Berhasil -> KartuInfo(stringResource(R.string.cetak_berhasil), galat = false)
                is StatusCetak.Gagal -> KartuInfo(teksPesan(s.pesan), galat = true)
                StatusCetak.Diam -> Unit
            }
        }
    }

    if (panduan) {
        DialogPanduanBluetooth(
            onBukaBluetooth = {
                panduan = false
                runCatching {
                    context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            },
            onTutup = { panduan = false },
        )
    }

    if (petunjukPasang) {
        AlertDialog(
            onDismissRequest = { petunjukPasang = false },
            title = { Text(stringResource(R.string.printer_belum_terpasang)) },
            text = { Text(stringResource(R.string.printer_petunjuk_pasang)) },
            confirmButton = {
                TextButton(onClick = {
                    petunjukPasang = false
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }) { Text(stringResource(R.string.printer_buka_bluetooth)) }
            },
            dismissButton = { TextButton(onClick = { petunjukPasang = false }) { Text(stringResource(R.string.tutup)) } },
        )
    }
}

/** Tes cetak hanya bila printer sudah dipilih dan tidak sedang mencetak. */
internal fun bolehTesCetak(dipilih: Boolean, status: StatusCetak): Boolean =
    dipilih && status != StatusCetak.Mencetak

/** Keterangan profil kertas untuk jumlah kolom terpilih; null bila kolom tidak dikenal. */
internal fun keteranganProfil(kolom: Int): Int? = when (kolom) {
    OpsiCetak.KOLOM_58MM -> R.string.printer_profil_58
    OpsiCetak.KOLOM_80MM -> R.string.printer_profil_80
    else -> null
}

@Composable
private fun BarisPerangkat(d: PerangkatBluetooth, terpilih: Boolean, onPilih: () -> Unit) {
    PilihanRadio(d.nama ?: d.alamat, terpilih, onPilih, keterangan = d.alamat)
}

@Composable
private fun PilihanRadio(
    judul: String,
    terpilih: Boolean,
    onPilih: () -> Unit,
    keterangan: String? = null,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = if (terpilih) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 60.dp)
                .selectable(selected = terpilih, onClick = onPilih, role = Role.RadioButton)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(selected = terpilih, onClick = null)
            Column(Modifier.padding(start = 8.dp)) {
                Text(judul, style = MaterialTheme.typography.bodyLarge)
                if (keterangan != null && keterangan != judul) {
                    Text(keterangan, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun BarisSakelar(judul: String, nilai: Boolean, onUbah: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(judul, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = nilai, onCheckedChange = onUbah)
    }
}

/** Halaman mini "Panduan Koneksi Bluetooth" (R46-AC5): izin Android 12+, pairing, dan masalah umum. */
@Composable
private fun DialogPanduanBluetooth(onBukaBluetooth: () -> Unit, onTutup: () -> Unit) {
    AlertDialog(
        onDismissRequest = onTutup,
        title = { Text(stringResource(R.string.printer_panduan_judul)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    R.string.printer_panduan_1, R.string.printer_panduan_2, R.string.printer_panduan_3,
                    R.string.printer_panduan_4, R.string.printer_panduan_5,
                ).forEachIndexed { i, id ->
                    Text(stringResource(R.string.printer_panduan_nomor, i + 1, stringResource(id)), style = MaterialTheme.typography.bodyMedium)
                }
                Text(stringResource(R.string.printer_panduan_masalah_judul), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.printer_panduan_masalah), style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onClick = onBukaBluetooth) { Text(stringResource(R.string.printer_buka_bluetooth)) } },
        dismissButton = { TextButton(onClick = onTutup) { Text(stringResource(R.string.tutup)) } },
    )
}
