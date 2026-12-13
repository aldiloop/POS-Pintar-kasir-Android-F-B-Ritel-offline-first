package com.pospintar.app.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Verified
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.data.DemoSeeder
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.Permission
import com.pospintar.app.data.RoleGuard
import com.pospintar.app.ui.adaptif.batasLebarKonten
import com.pospintar.app.ui.screens.DialogKetikKonfirmasi
import com.pospintar.app.ui.screens.KartuPos
import com.pospintar.app.ui.theme.LocalWarnaPos
import com.pospintar.app.ui.viewmodel.PengaturanViewModel
import com.pospintar.app.util.TanggalFormatter

/**
 * Layar Pengaturan utama (Stitch Screen 31: 31-pengaturan_pos_pintar).
 * Tampilan, Jenis usaha, Perangkat & Pembayaran, Sinkronisasi, Keamanan & Data, serta Reset Demo.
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
    /** Konfirmasi QRIS & foto bukti (bagian 1). */
    onKonfirmasiQris: () -> Unit = {},
    onBantuan: () -> Unit,
    onPrinter: () -> Unit,
    onResetDemoSelesai: () -> Unit,
    /** Status + perpanjang kode aktivasi; null = tidak ditampilkan (flavor demo). */
    onAktivasi: (() -> Unit)? = null,
    vm: PengaturanViewModel = viewModel(factory = PengaturanViewModel.Factory),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val peran by vm.peran.collectAsStateWithLifecycle()
    val temaGelap by vm.temaGelap.collectAsStateWithLifecycle()
    val jumlahPending by vm.jumlahPending.collectAsStateWithLifecycle()
    val syncTerakhir by vm.syncTerakhir.collectAsStateWithLifecycle()
    val resetSelesai by vm.resetSelesai.collectAsStateWithLifecycle()
    LaunchedEffect(resetSelesai) { if (resetSelesai) onResetDemoSelesai() }
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var tampilReset by rememberSaveable { mutableStateOf(false) }
    val skema = MaterialTheme.colorScheme

    LaunchedEffect(state.pesan) {
        state.pesan?.let {
            snackbar.showSnackbar(context.getString(it))
            vm.pesanDitampilkan()
        }
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            stringResource(R.string.pengaturan_judul),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onKembali) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = skema.background,
                        titleContentColor = skema.onSurface,
                    ),
                )
                HorizontalDivider(color = skema.outlineVariant.copy(alpha = 0.6f))
            }
        },
        containerColor = skema.background,
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .batasLebarKonten()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Card 1: Tampilan
            KartuPos(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(R.string.pengaturan_tampilan_judul),
                        style = MaterialTheme.typography.labelMedium,
                        color = skema.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(Icons.Filled.DarkMode, contentDescription = null, tint = skema.onSurfaceVariant)
                            Text(stringResource(R.string.pengaturan_tema_judul), style = MaterialTheme.typography.titleMedium)
                        }
                        Switch(checked = temaGelap, onCheckedChange = vm::setTemaGelap)
                    }
                }
            }

            // Card 2: Jenis usaha
            KartuPos(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        stringResource(R.string.pengaturan_mode_judul),
                        style = MaterialTheme.typography.labelMedium,
                        color = skema.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Opsi Ritel
                        val ritelDipilih = state.modeAktif == ModeUsaha.RETAIL
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 96.dp)
                                .clickable(role = Role.RadioButton) { vm.mintaGantiMode(ModeUsaha.RETAIL) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (ritelDipilih) skema.primaryContainer.copy(alpha = 0.35f) else LocalWarnaPos.current.kartu,
                            border = if (ritelDipilih) BorderStroke(2.dp, skema.primary) else BorderStroke(1.dp, skema.outlineVariant),
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        stringResource(R.string.mode_ritel),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Icon(
                                        Icons.Filled.ShoppingBag,
                                        contentDescription = null,
                                        tint = if (ritelDipilih) skema.primary else skema.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    stringResource(R.string.mode_ritel_keterangan),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = skema.onSurfaceVariant,
                                )
                            }
                        }

                        // Opsi F&B
                        val fnbDipilih = state.modeAktif == ModeUsaha.FNB
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 96.dp)
                                .clickable(role = Role.RadioButton) { vm.mintaGantiMode(ModeUsaha.FNB) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (fnbDipilih) skema.primaryContainer.copy(alpha = 0.35f) else LocalWarnaPos.current.kartu,
                            border = if (fnbDipilih) BorderStroke(2.dp, skema.primary) else BorderStroke(1.dp, skema.outlineVariant),
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        stringResource(R.string.mode_fnb),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Icon(
                                        Icons.Filled.Restaurant,
                                        contentDescription = null,
                                        tint = if (fnbDipilih) skema.primary else skema.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    stringResource(R.string.mode_fnb_keterangan),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = skema.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    Text(
                        stringResource(R.string.pengaturan_mode_keterangan),
                        style = MaterialTheme.typography.bodySmall,
                        color = skema.onSurfaceVariant,
                    )
                }
            }

            // Card 3: Perangkat & Pembayaran
            if (RoleGuard.boleh(peran, Permission.ATUR_PRINTER) || RoleGuard.boleh(peran, Permission.PENGATURAN_PEMBAYARAN)) {
                KartuPos(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text(
                            stringResource(R.string.pengaturan_grup_perangkat),
                            style = MaterialTheme.typography.labelMedium,
                            color = skema.onSurfaceVariant,
                            modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
                        )
                        if (RoleGuard.boleh(peran, Permission.ATUR_PRINTER)) {
                            BarisPengaturan(
                                ikon = Icons.Filled.Print,
                                judul = stringResource(R.string.printer_judul),
                                onKlik = onPrinter,
                            )
                        }
                        if (RoleGuard.boleh(peran, Permission.ATUR_PRINTER) && RoleGuard.boleh(peran, Permission.PENGATURAN_PEMBAYARAN)) {
                            HorizontalDivider(color = skema.outlineVariant.copy(alpha = 0.5f))
                        }
                        if (RoleGuard.boleh(peran, Permission.PENGATURAN_PEMBAYARAN)) {
                            BarisPengaturan(
                                ikon = Icons.Filled.AccountBalanceWallet,
                                judul = stringResource(R.string.pembayaran_judul),
                                onKlik = onPembayaran,
                            )
                            HorizontalDivider(color = skema.outlineVariant.copy(alpha = 0.5f))
                            BarisPengaturan(
                                ikon = Icons.Filled.QrCode2,
                                judul = stringResource(R.string.pengaturan_qris_judul),
                                onKlik = onKonfirmasiQris,
                            )
                        }
                    }
                }
            }

            // Card 4: Sinkronisasi
            if (RoleGuard.boleh(peran, Permission.PENGATURAN_SINKRONISASI)) {
                KartuPos(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text(
                            stringResource(R.string.pengaturan_grup_sinkronisasi),
                            style = MaterialTheme.typography.labelMedium,
                            color = skema.onSurfaceVariant,
                            modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                stringResource(R.string.sync_menunggu, jumlahPending),
                                style = MaterialTheme.typography.bodyMedium,
                                color = skema.onSurfaceVariant,
                            )
                            if (jumlahPending > 0) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = skema.secondaryContainer,
                                ) {
                                    Text(
                                        "$jumlahPending",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = skema.onSecondaryContainer,
                                    )
                                }
                            }
                        }
                        Text(
                            syncTerakhir?.let { stringResource(R.string.sync_terakhir, TanggalFormatter.tanggalJam(it)) }
                                ?: stringResource(R.string.sync_belum_pernah),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = skema.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        HorizontalDivider(color = skema.outlineVariant.copy(alpha = 0.5f))
                        BarisPengaturan(
                            ikon = Icons.Filled.Sync,
                            judul = stringResource(R.string.sync_judul),
                            onKlik = onSinkronisasi,
                            lencana = if (syncTerakhir != null) stringResource(R.string.sync_aktif_singkat) else null,
                        )
                    }
                }
            }

            // Card 5: Keamanan & Data
            KartuPos(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text(
                        stringResource(R.string.pengaturan_grup_keamanan),
                        style = MaterialTheme.typography.labelMedium,
                        color = skema.onSurfaceVariant,
                        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
                    )
                    if (RoleGuard.boleh(peran, Permission.BACKUP_RESTORE)) {
                        BarisPengaturan(
                            ikon = Icons.Filled.Backup,
                            judul = stringResource(R.string.backup_judul),
                            onKlik = onBackup,
                        )
                        HorizontalDivider(color = skema.outlineVariant.copy(alpha = 0.5f))
                    }
                    if (RoleGuard.boleh(peran, Permission.KODE_PEMULIHAN)) {
                        BarisPengaturan(
                            ikon = Icons.Filled.Lock,
                            judul = stringResource(R.string.keamanan_akun_judul),
                            onKlik = onKeamanan,
                        )
                        HorizontalDivider(color = skema.outlineVariant.copy(alpha = 0.5f))
                    }
                    BarisPengaturan(
                        ikon = Icons.Filled.Key,
                        judul = stringResource(R.string.ganti_pin_judul),
                        onKlik = onGantiPin,
                    )
                    HorizontalDivider(color = skema.outlineVariant.copy(alpha = 0.5f))
                    BarisPengaturan(
                        ikon = Icons.AutoMirrored.Filled.HelpOutline,
                        judul = stringResource(R.string.bantuan_judul),
                        onKlik = onBantuan,
                    )
                    if (onAktivasi != null) {
                        HorizontalDivider(color = skema.outlineVariant.copy(alpha = 0.5f))
                        BarisPengaturan(
                            ikon = Icons.Filled.Verified,
                            judul = stringResource(R.string.perpanjang_aktivasi_menu),
                            onKlik = onAktivasi,
                        )
                    }
                }
            }

            // Card 6: Reset Demo
            if (state.adaDataDemo && RoleGuard.boleh(peran, Permission.RESET_DATA_DEMO)) {
                KartuPos(
                    modifier = Modifier.fillMaxWidth(),
                    colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = skema.errorContainer.copy(alpha = 0.2f)),
                    border = BorderStroke(1.dp, skema.error.copy(alpha = 0.5f)),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            stringResource(R.string.pengaturan_demo_judul),
                            style = MaterialTheme.typography.titleMedium,
                            color = skema.error,
                            fontWeight = FontWeight.SemiBold,
                        )
                        OutlinedButton(
                            onClick = { tampilReset = true },
                            enabled = !state.sedangProses,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, skema.error),
                        ) {
                            Text(
                                stringResource(R.string.pengaturan_reset_demo),
                                color = skema.error,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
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
private fun BarisPengaturan(
    ikon: ImageVector,
    judul: String,
    onKlik: () -> Unit,
    lencana: String? = null,
) {
    val skema = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(role = Role.Button, onClick = onKlik)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
        ) {
            Icon(ikon, contentDescription = null, tint = skema.primary, modifier = Modifier.size(22.dp))
            Text(judul, style = MaterialTheme.typography.titleMedium)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (lencana != null) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = skema.primaryContainer,
                ) {
                    Text(
                        lencana,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = skema.onPrimaryContainer,
                    )
                }
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = skema.onSurfaceVariant)
        }
    }
}
