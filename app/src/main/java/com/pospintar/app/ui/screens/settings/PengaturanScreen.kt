package com.pospintar.app.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.data.DemoSeeder
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Permission
import com.pospintar.app.data.RoleGuard
import com.pospintar.app.ui.screens.DialogKetikKonfirmasi
import com.pospintar.app.ui.screens.KartuPilihan
import com.pospintar.app.util.TanggalFormatter
import com.pospintar.app.ui.viewmodel.PengaturanViewModel

/**
 * Pengaturan: mode usaha (T2.8, R4; Owner/Manager), Backup & Pulihkan (T4A.8, Owner), Keamanan
 * (T5A.6, Owner), Ganti PIN, dan Reset Data Demo (T4.6, Owner). Menu ditampilkan sesuai
 * [RoleGuard]; rute dan ViewModel tetap memeriksa ulang (R25-AC3). Menu lain (pembayaran,
 * printer, sinkronisasi) ditambahkan di tugas masing-masing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PengaturanScreen(
    onKembali: () -> Unit,
    onBackup: () -> Unit,
    onKeamanan: () -> Unit,
    onGantiPin: () -> Unit,
    onSinkronisasi: () -> Unit,
    onPembayaran: () -> Unit,
    onResetDemoSelesai: () -> Unit,
    vm: PengaturanViewModel = viewModel(factory = PengaturanViewModel.Factory),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val peran by vm.peran.collectAsStateWithLifecycle()
    val modePemula by vm.modePemula.collectAsStateWithLifecycle()
    val temaGelap by vm.temaGelap.collectAsStateWithLifecycle()
    val jumlahPending by vm.jumlahPending.collectAsStateWithLifecycle()
    val syncTerakhir by vm.syncTerakhir.collectAsStateWithLifecycle()
    val resetSelesai by vm.resetSelesai.collectAsStateWithLifecycle()
    LaunchedEffect(resetSelesai) { if (resetSelesai) onResetDemoSelesai() }
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var tampilReset by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.pesan) {
        state.pesan?.let {
            snackbar.showSnackbar(context.getString(it))
            vm.pesanDitampilkan()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.pengaturan_judul)) },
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
            if (RoleGuard.boleh(peran, Permission.BACKUP_RESTORE)) {
                MenuPengaturan(stringResource(R.string.backup_judul), onBackup)
            }
            if (RoleGuard.boleh(peran, Permission.KODE_PEMULIHAN)) {
                MenuPengaturan(stringResource(R.string.keamanan_akun_judul), onKeamanan)
            }
            if (RoleGuard.boleh(peran, Permission.PENGATURAN_SINKRONISASI)) {
                MenuPengaturan(stringResource(R.string.sync_judul), onSinkronisasi)
            }
            if (RoleGuard.boleh(peran, Permission.PENGATURAN_PEMBAYARAN)) {
                MenuPengaturan(stringResource(R.string.pembayaran_judul), onPembayaran)
            }
            MenuPengaturan(stringResource(R.string.ganti_pin_judul), onGantiPin)
            HorizontalDivider()

            // Tampilan (semua peran): tema gelap pilihan, default putih/terang.
            Text(stringResource(R.string.pengaturan_tampilan_judul), style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.pengaturan_tema_keterangan),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                )
                Switch(checked = temaGelap, onCheckedChange = vm::setTemaGelap)
            }
            HorizontalDivider()

            Text(stringResource(R.string.pengaturan_mode_judul), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.pengaturan_mode_keterangan), style = MaterialTheme.typography.bodyMedium)
            KartuPilihan(
                judul = stringResource(R.string.mode_ritel),
                keterangan = stringResource(R.string.mode_ritel_keterangan),
                terpilih = state.modeAktif == ModeUsaha.RETAIL,
                onPilih = { vm.mintaGantiMode(ModeUsaha.RETAIL) },
            )
            KartuPilihan(
                judul = stringResource(R.string.mode_fnb),
                keterangan = stringResource(R.string.mode_fnb_keterangan),
                terpilih = state.modeAktif == ModeUsaha.FNB,
                onPilih = { vm.mintaGantiMode(ModeUsaha.FNB) },
            )

            // Mode Pemula (Owner saja): Beranda jadi putih bersih + menu lanjutan disembunyikan.
            if (peran == Peran.OWNER) {
                HorizontalDivider()
                Text(stringResource(R.string.pengaturan_mode_pemula_judul), style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.pengaturan_mode_pemula_keterangan),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f).padding(end = 12.dp),
                    )
                    Switch(checked = modePemula, onCheckedChange = vm::setModePemula)
                }
            }

            // Status sinkronisasi (T10.5, T10A.11): jujur — tanpa konfigurasi, data hanya di HP ini.
            HorizontalDivider()
            Text(stringResource(R.string.sync_judul), style = MaterialTheme.typography.titleMedium)
            Text(
                if (syncTerakhir == null) stringResource(R.string.sync_belum_aktif)
                else stringResource(R.string.sync_aktif_singkat),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                stringResource(R.string.sync_menunggu, jumlahPending),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                syncTerakhir?.let { stringResource(R.string.sync_terakhir, TanggalFormatter.tanggalJam(it)) }
                    ?: stringResource(R.string.sync_belum_pernah),
                style = MaterialTheme.typography.bodyMedium,
            )

            if (state.adaDataDemo && RoleGuard.boleh(peran, Permission.RESET_DATA_DEMO)) {
                HorizontalDivider()
                Text(stringResource(R.string.pengaturan_demo_judul), style = MaterialTheme.typography.titleMedium)
                OutlinedButton(
                    onClick = { tampilReset = true },
                    enabled = !state.sedangProses,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.pengaturan_reset_demo)) }
            }
        }
    }

    state.modeMenunggu?.let { modeBaru ->
        AlertDialog(
            onDismissRequest = vm::batalGantiMode,
            title = { Text(stringResource(R.string.pengaturan_bill_terbuka_judul)) },
            text = { Text(stringResource(R.string.pengaturan_bill_terbuka_pesan, state.jumlahBillTerbuka)) },
            confirmButton = {
                TextButton(onClick = vm::konfirmasiGantiMode) {
                    Text(
                        stringResource(
                            if (modeBaru == ModeUsaha.RETAIL) R.string.pengaturan_ganti_ke_ritel
                            else R.string.pengaturan_ganti_ke_fnb
                        )
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = vm::batalGantiMode) { Text(stringResource(R.string.batal)) }
            },
        )
    }

    if (tampilReset) {
        DialogKetikKonfirmasi(
            judul = stringResource(R.string.pengaturan_reset_demo),
            pesan = stringResource(R.string.pengaturan_reset_pesan),
            kataKunci = DemoSeeder.KONFIRMASI_RESET,
            teksTombol = stringResource(R.string.pengaturan_reset_tombol),
            onKonfirmasi = { isian -> if (vm.resetDataDemo(isian)) tampilReset = false },
            onBatal = { tampilReset = false },
        )
    }
}

@Composable
private fun MenuPengaturan(judul: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
    ) { Text(judul) }
}
