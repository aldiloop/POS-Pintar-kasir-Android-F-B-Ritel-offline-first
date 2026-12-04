package com.pospintar.app.ui.screens.beranda

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.backup.PengingatBackupAndroid
import com.pospintar.app.data.Permission
import com.pospintar.app.data.RoleGuard
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.Product
import com.pospintar.app.data.TipeProduk
import com.pospintar.app.data.StatusMeja
import com.pospintar.app.ui.screens.LayarMemuat
import com.pospintar.app.util.RupiahFormatter
import com.pospintar.app.ui.viewmodel.BerandaViewModel

/**
 * Palet eksplisit Beranda Mode Pemula: putih bersih, teks gelap, satu hijau tenang.
 * Hanya dipakai saat Mode Pemula ON; tema gelap aplikasi tidak diubah.
 */
private val PutihPemula = Color.White
private val TeksGelapPemula = Color(0xFF1A1A1A)
private val AbuGarisPemula = Color(0xFFE0E0E0)
private val HijauTenangPemula = Color(0xFF2E7D5B)

/**
 * Layar utama yang berganti sesuai mode (T2.8, R4-AC2/AC3).
 * Kerangka: grid produk Ritel (lengkap di T6) dan grid meja F&B (lengkap di T11).
 * Dashboard Owner: banner "Ganti PIN demo" (T5.8) dan banner pengingat backup bila notifikasi
 * tidak diizinkan (T4A.9).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BerandaScreen(
    onPengaturan: () -> Unit,
    onGantiPin: () -> Unit,
    onBackup: () -> Unit,
    onKasir: () -> Unit,
    onMeja: (String) -> Unit,
    onDitahan: () -> Unit,
    onRiwayat: () -> Unit,
    onKelolaMeja: () -> Unit,
    onBawaPulang: () -> Unit,
    onCekMutasi: () -> Unit,
    onProduk: () -> Unit,
    onBahanBaku: () -> Unit,
    onPembelian: () -> Unit,
    onLaporan: () -> Unit,
    onShift: () -> Unit,
    onOutlet: () -> Unit,
    onCrm: () -> Unit,
    vm: BerandaViewModel = viewModel(factory = BerandaViewModel.Factory),
) {
    val mode by vm.mode.collectAsStateWithLifecycle()
    val outlet by vm.outlet.collectAsStateWithLifecycle()
    val peran by vm.peran.collectAsStateWithLifecycle()
    val online by vm.online.collectAsStateWithLifecycle()
    val bannerPinDemo by vm.bannerGantiPinDemo.collectAsStateWithLifecycle()
    val pengingat by vm.pengingatBackup.collectAsStateWithLifecycle()
    val jumlahCekMutasi by vm.jumlahPerluCekMutasi.collectAsStateWithLifecycle()
    val jumlahStokMenipis by vm.jumlahStokMenipis.collectAsStateWithLifecycle()
    val syncAktif by vm.syncAktif.collectAsStateWithLifecycle()
    val shiftTerbuka by vm.shiftTerbuka.collectAsStateWithLifecycle()
    val modePemula by vm.modePemula.collectAsStateWithLifecycle()
    var menu by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Scaffold(
        containerColor = if (modePemula) PutihPemula else MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (modePemula) PutihPemula else MaterialTheme.colorScheme.surface,
                    titleContentColor = if (modePemula) TeksGelapPemula else MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = if (modePemula) TeksGelapPemula else MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                title = {
                    Column {
                        Text(
                            outlet?.nama ?: stringResource(R.string.app_name),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        mode?.let {
                            Text(
                                stringResource(if (it == ModeUsaha.RETAIL) R.string.mode_ritel else R.string.mode_fnb),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                },
                actions = {
                    // Indikator offline (T10.5): kasir tetap jalan offline; data menunggu sync.
                    if (!online) {
                        Text(
                            stringResource(R.string.sync_offline),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(end = 4.dp),
                        )
                    }
                    // Pemilih outlet di app bar (T18.2): disembunyikan saat Mode Pemula.
                    if (!modePemula && RoleGuard.boleh(peran, Permission.PENGATURAN_OUTLET)) {
                        IconButton(onClick = onOutlet) {
                            Icon(Icons.Filled.Store, contentDescription = stringResource(R.string.menu_outlet))
                        }
                    }
                    // Menu Pengaturan hanya untuk peran yang berhak (guard rute tetap berlaku).
                    if (RoleGuard.boleh(peran, Permission.BUKA_PENGATURAN)) {
                        IconButton(onClick = onPengaturan) {
                            Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.pengaturan_judul))
                        }
                    }
                    Box {
                        IconButton(onClick = { menu = true }) {
                            Icon(Icons.Filled.AccountCircle, contentDescription = stringResource(R.string.menu_akun))
                        }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.ganti_pin_judul)) },
                                onClick = { menu = false; onGantiPin() },
                            )
                            // Menu modul T14–T20; guard rute tetap berlaku saat dibuka.
                            // Mode Pemula: hanya Produk, Laporan, Pengaturan, Keluar (+ Ganti PIN di atas).
                            if (RoleGuard.boleh(peran, Permission.KELOLA_INVENTORI)) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.menu_produk)) },
                                    onClick = { menu = false; onProduk() },
                                )
                                if (!modePemula) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.menu_bahan_baku)) },
                                        onClick = { menu = false; onBahanBaku() },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.menu_pembelian)) },
                                        onClick = { menu = false; onPembelian() },
                                    )
                                }
                            }
                            if (RoleGuard.boleh(peran, Permission.LAPORAN_OUTLET_SENDIRI)) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.menu_laporan)) },
                                    onClick = { menu = false; onLaporan() },
                                )
                            }
                            if (!modePemula) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.menu_shift)) },
                                    onClick = { menu = false; onShift() },
                                )
                                if (RoleGuard.boleh(peran, Permission.PENGATURAN_OUTLET)) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.menu_outlet)) },
                                        onClick = { menu = false; onOutlet() },
                                    )
                                }
                                if (RoleGuard.boleh(peran, Permission.KELOLA_PROMO_PELANGGAN)) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.menu_pelanggan)) },
                                        onClick = { menu = false; onCrm() },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.menu_promo)) },
                                        onClick = { menu = false; onCrm() },
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.kunci_layar)) },
                                    onClick = { menu = false; vm.kunci() },
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.keluar)) },
                                onClick = { menu = false; vm.keluar() },
                            )
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (bannerPinDemo) {
                Banner(
                    teks = stringResource(R.string.banner_ganti_pin_demo),
                    tombol = stringResource(R.string.ganti_pin_judul),
                    onTombol = onGantiPin,
                    putih = modePemula,
                )
            }
            // Banner "Perlu Cek Mutasi" untuk Owner/Manager (T13A.9, R39-AC11).
            // Disembunyikan saat Mode Pemula.
            if (!modePemula && jumlahCekMutasi > 0 && RoleGuard.boleh(peran, Permission.TANDAI_CEK_MUTASI)) {
                Banner(
                    teks = stringResource(R.string.banner_cek_mutasi, jumlahCekMutasi),
                    tombol = stringResource(R.string.cek_mutasi_judul),
                    onTombol = onCekMutasi,
                )
            }
            // Banner "Buka shift dulu" (T17.2, R26-AC1): tanpa shift terbuka, kasir ditolak.
            // Disembunyikan saat Mode Pemula: tombol Buka Kasir membuka shift modal Rp0 sendiri.
            if (!modePemula && shiftTerbuka == null) {
                Banner(
                    teks = stringResource(R.string.shift_tidak_ada),
                    tombol = stringResource(R.string.shift_buka),
                    onTombol = onShift,
                )
            }
            val alasan = pengingat
            if (!modePemula && alasan != null && !vm.notifikasiDiizinkan()) {
                Banner(
                    teks = PengingatBackupAndroid.teks(context, alasan),
                    tombol = stringResource(R.string.backup_buat),
                    onTombol = onBackup,
                    tombolKedua = stringResource(R.string.pengingat_tunda),
                    onTombolKedua = vm::tundaPengingat,
                )
            }
            // Peringatan jujur (T18.6, R43-AC4): sinkronisasi antar perangkat belum aktif.
            // Disembunyikan saat Mode Pemula.
            if (!modePemula && !syncAktif && RoleGuard.boleh(peran, Permission.PENGATURAN_OUTLET)) {
                Banner(
                    teks = stringResource(R.string.outlet_sync_belum_aktif),
                    tombol = stringResource(R.string.backup_buat),
                    onTombol = onBackup,
                )
            }
            // Kartu stok menipis di dashboard (T14.5, R17-AC3): hanya bila ada yang menipis.
            // Disembunyikan saat Mode Pemula.
            if (!modePemula && jumlahStokMenipis > 0 && RoleGuard.boleh(peran, Permission.KELOLA_INVENTORI)) {
                Banner(
                    teks = stringResource(R.string.beranda_stok_menipis_judul) + ": " +
                        stringResource(R.string.beranda_stok_menipis_isi, jumlahStokMenipis),
                    tombol = stringResource(R.string.beranda_lihat_produk),
                    onTombol = onProduk,
                )
            }
            when (mode) {
                null -> LayarMemuat()
                ModeUsaha.RETAIL -> {
                    val produk by vm.produk.collectAsStateWithLifecycle()
                    Column(Modifier.fillMaxSize()) {
                        if (modePemula) {
                            KartuPanduanPemula()
                            // Mode Pemula: hanya Buka Kasir (besar) + Riwayat; tanpa scroll
                            // agar tombol utama bisa memenuhi lebar layar.
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = {
                                        if (shiftTerbuka == null) vm.bukaKasirPemula(onKasir) else onKasir()
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = HijauTenangPemula,
                                        contentColor = Color.White,
                                    ),
                                ) {
                                    Text(stringResource(R.string.beranda_buka_kasir))
                                }
                                OutlinedButton(
                                    onClick = onRiwayat,
                                    modifier = Modifier.heightIn(min = 56.dp),
                                    border = BorderStroke(1.dp, Color(0xFFBDBDBD)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TeksGelapPemula),
                                ) {
                                    Text(stringResource(R.string.riwayat_judul))
                                }
                            }
                        } else {
                            Row(
                                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(onClick = onKasir, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Text(stringResource(R.string.beranda_buka_kasir))
                                }
                                OutlinedButton(onClick = onDitahan, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Text(stringResource(R.string.ditahan_judul))
                                }
                                OutlinedButton(onClick = onRiwayat, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Text(stringResource(R.string.riwayat_judul))
                                }
                            }
                        }
                        GridProduk(produk.filter { it.tipe == TipeProduk.RETAIL }, Modifier.weight(1f), putih = modePemula)
                    }
                }
                ModeUsaha.FNB -> {
                    val ringkasan by vm.ringkasanMeja.collectAsStateWithLifecycle()
                    var sekarang by remember { mutableStateOf(System.currentTimeMillis()) }
                    LaunchedEffect(Unit) {
                        while (true) {
                            delay(30_000)
                            sekarang = System.currentTimeMillis()
                        }
                    }
                    Column(Modifier.fillMaxSize()) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = onBawaPulang,
                                modifier = Modifier.heightIn(min = 48.dp),
                                colors = if (modePemula) ButtonDefaults.buttonColors(
                                    containerColor = HijauTenangPemula,
                                    contentColor = Color.White,
                                ) else ButtonDefaults.buttonColors(),
                            ) {
                                Text(stringResource(R.string.meja_bawa_pulang))
                            }
                            OutlinedButton(
                                onClick = onKelolaMeja,
                                modifier = Modifier.heightIn(min = 48.dp),
                                border = if (modePemula) BorderStroke(1.dp, Color(0xFFBDBDBD)) else null,
                                colors = if (modePemula) ButtonDefaults.outlinedButtonColors(contentColor = TeksGelapPemula) else ButtonDefaults.outlinedButtonColors(),
                            ) {
                                Text(stringResource(R.string.meja_kelola))
                            }
                        }
                        GridMeja(ringkasan, Modifier.weight(1f), sekarang, onMeja, putih = modePemula)
                    }
                }
            }
        }
    }
}

@Composable
private fun Banner(
    teks: String,
    tombol: String,
    onTombol: () -> Unit,
    tombolKedua: String? = null,
    onTombolKedua: () -> Unit = {},
    putih: Boolean = false,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (putih) PutihPemula else MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = if (putih) TeksGelapPemula else MaterialTheme.colorScheme.onTertiaryContainer,
        ),
        border = if (putih) BorderStroke(1.dp, AbuGarisPemula) else null,
        elevation = if (putih) CardDefaults.cardElevation(defaultElevation = 0.dp) else CardDefaults.cardElevation(),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(teks, style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onTombol,
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = if (putih) ButtonDefaults.buttonColors(
                        containerColor = HijauTenangPemula,
                        contentColor = Color.White,
                    ) else ButtonDefaults.buttonColors(),
                ) { Text(tombol) }
                if (tombolKedua != null) {
                    TextButton(onClick = onTombolKedua, modifier = Modifier.heightIn(min = 48.dp)) { Text(tombolKedua) }
                }
            }
        }
    }
}

/** Kartu panduan 3 langkah Mode Pemula: putih bersih, garis abu-abu muda, tanpa hiasan. */
@Composable
private fun KartuPanduanPemula() {
    Card(
        colors = CardDefaults.cardColors(containerColor = PutihPemula, contentColor = TeksGelapPemula),
        border = BorderStroke(1.dp, AbuGarisPemula),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(R.string.beranda_panduan_pemula_judul),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                stringResource(R.string.beranda_panduan_pemula_isi),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun GridProduk(produk: List<Product>, modifier: Modifier, putih: Boolean = false) {
    if (produk.isEmpty()) {
        Text(
            stringResource(R.string.beranda_produk_kosong),
            color = if (putih) TeksGelapPemula else Color.Unspecified,
            modifier = modifier.padding(24.dp),
        )
        return
    }
    // Adaptif: ≥ 3 kolom di ponsel potret 360 dp (R5-AC1).
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 104.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(produk, key = { it.id }) { p ->
            Card(
                Modifier.fillMaxWidth().heightIn(min = 96.dp),
                colors = if (putih) CardDefaults.cardColors(
                    containerColor = PutihPemula,
                    contentColor = TeksGelapPemula,
                ) else CardDefaults.cardColors(),
                border = if (putih) BorderStroke(1.dp, AbuGarisPemula) else null,
                elevation = if (putih) CardDefaults.cardElevation(defaultElevation = 0.dp) else CardDefaults.cardElevation(),
            ) {
                Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(p.nama, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(RupiahFormatter.format(p.hargaJual), style = MaterialTheme.typography.bodyMedium)
                    if (p.lacakStok) {
                        Text(
                            stringResource(R.string.beranda_stok, p.stok),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GridMeja(
    ringkasan: List<com.pospintar.app.data.dao.RingkasanMeja>,
    modifier: Modifier,
    sekarang: Long,
    onMeja: (String) -> Unit,
    putih: Boolean = false,
) {
    if (ringkasan.isEmpty()) {
        Text(
            stringResource(R.string.beranda_meja_kosong),
            color = if (putih) TeksGelapPemula else Color.Unspecified,
            modifier = modifier.padding(24.dp),
        )
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 120.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(ringkasan, key = { it.mejaId }) { m ->
            val terisi = m.status == StatusMeja.OCCUPIED
            Card(
                onClick = { onMeja(m.mejaId) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 88.dp),
                colors = if (putih) {
                    CardDefaults.cardColors(containerColor = PutihPemula, contentColor = TeksGelapPemula)
                } else if (terisi) {
                    CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                } else {
                    CardDefaults.cardColors()
                },
                border = if (putih) BorderStroke(1.dp, AbuGarisPemula) else null,
                elevation = if (putih) CardDefaults.cardElevation(defaultElevation = 0.dp) else CardDefaults.cardElevation(),
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(m.nama, style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(if (terisi) R.string.meja_terisi else R.string.meja_kosong),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (terisi) {
                        Text(RupiahFormatter.format(m.total), style = MaterialTheme.typography.bodyMedium)
                        m.dibukaPada?.let { dibuka ->
                            Text(durasiMeja(sekarang - dibuka), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

private fun durasiMeja(ms: Long): String {
    val menit = (ms / 60_000).toInt().coerceAtLeast(0)
    return if (menit < 60) "$menit mnt" else "${menit / 60} jam ${menit % 60} mnt"
}
