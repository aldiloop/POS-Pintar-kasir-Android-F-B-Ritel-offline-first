package com.pospintar.app.ui.screens.beranda

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Permission
import com.pospintar.app.data.RoleGuard
import com.pospintar.app.ui.navigation.Sesi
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
    onHitungHpp: () -> Unit,
    onPembelian: () -> Unit,
    onLaporan: () -> Unit,
    onShift: () -> Unit,
    onOutlet: () -> Unit,
    onCrm: () -> Unit,
    onSinkronisasi: () -> Unit,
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
    /**
     * Palet pemula putih bersih hanya saat tema terang; saat tema gelap aktif,
     * Beranda mengikuti skema gelap (bukan putih) agar tetap terbaca.
     */
    val temaGelap = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val pemulaPutih = modePemula && !temaGelap
    val sesiAktif by vm.sesiAktif.collectAsStateWithLifecycle()
    var tampilLainnya by remember { mutableStateOf(false) }
    var tampilAkun by remember { mutableStateOf(false) }
    val context = LocalContext.current

    /** Buka kasir; Mode Pemula membuka shift modal Rp0 dulu bila belum ada shift. */
    val bukaKasir: () -> Unit = {
        if (modePemula && shiftTerbuka == null) vm.bukaKasirPemula(onKasir) else onKasir()
    }

    Scaffold(
        containerColor = if (pemulaPutih) PutihPemula else MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (pemulaPutih) PutihPemula else MaterialTheme.colorScheme.surface,
                    titleContentColor = if (pemulaPutih) TeksGelapPemula else MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = if (pemulaPutih) TeksGelapPemula else MaterialTheme.colorScheme.onSurfaceVariant,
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
                    // Menu akun pindah ke item "Akun" di bottom nav (tidak ada dua menu akun).
                },
            )
        },
        bottomBar = {
            BarNavigasiBawah(
                onKasir = bukaKasir,
                onProduk = onProduk,
                onLainnya = { tampilLainnya = true },
                onAkun = { tampilAkun = true },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (bannerPinDemo) {
                Banner(
                    teks = stringResource(R.string.banner_ganti_pin_demo),
                    tombol = stringResource(R.string.ganti_pin_judul),
                    onTombol = onGantiPin,
                    putih = pemulaPutih,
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
                            KartuPanduanPemula(putih = pemulaPutih)
                            // Mode Pemula: hanya Buka Kasir (besar) + Riwayat; tanpa scroll
                            // agar tombol utama bisa memenuhi lebar layar.
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = bukaKasir,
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
                                    border = if (pemulaPutih) BorderStroke(1.dp, Color(0xFFBDBDBD)) else null,
                                    colors = if (pemulaPutih) ButtonDefaults.outlinedButtonColors(contentColor = TeksGelapPemula) else ButtonDefaults.outlinedButtonColors(),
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
                        GridProduk(produk.filter { it.tipe == TipeProduk.RETAIL }, Modifier.weight(1f), putih = pemulaPutih)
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
                                colors = if (pemulaPutih) ButtonDefaults.buttonColors(
                                    containerColor = HijauTenangPemula,
                                    contentColor = Color.White,
                                ) else ButtonDefaults.buttonColors(),
                            ) {
                                Text(stringResource(R.string.meja_bawa_pulang))
                            }
                            OutlinedButton(
                                onClick = onKelolaMeja,
                                modifier = Modifier.heightIn(min = 48.dp),
                                border = if (pemulaPutih) BorderStroke(1.dp, Color(0xFFBDBDBD)) else null,
                                colors = if (pemulaPutih) ButtonDefaults.outlinedButtonColors(contentColor = TeksGelapPemula) else ButtonDefaults.outlinedButtonColors(),
                            ) {
                                Text(stringResource(R.string.meja_kelola))
                            }
                        }
                        GridMeja(ringkasan, Modifier.weight(1f), sekarang, onMeja, putih = pemulaPutih)
                    }
                }
            }
        }
    }

    // Lembar bawah bottom nav (hanya di Beranda).
    if (tampilLainnya) {
        LembarLainnya(
            modePemula = modePemula,
            peran = peran,
            onTutup = { tampilLainnya = false },
            onLaporan = { tampilLainnya = false; onLaporan() },
            onPembelian = { tampilLainnya = false; onPembelian() },
            onBahanBaku = { tampilLainnya = false; onBahanBaku() },
            onHitungHpp = { tampilLainnya = false; onHitungHpp() },
            onShift = { tampilLainnya = false; onShift() },
            onOutlet = { tampilLainnya = false; onOutlet() },
            onSinkronisasi = { tampilLainnya = false; onSinkronisasi() },
            onCrm = { tampilLainnya = false; onCrm() },
            onPengaturan = { tampilLainnya = false; onPengaturan() },
        )
    }
    if (tampilAkun) {
        LembarAkun(
            sesi = sesiAktif,
            peran = peran,
            modePemula = modePemula,
            onTutup = { tampilAkun = false },
            onGantiPin = { tampilAkun = false; onGantiPin() },
            onKunciLayar = { tampilAkun = false; vm.kunci() },
            onModePemula = vm::setModePemula,
            onKeluar = { tampilAkun = false; vm.keluar() },
        )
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

/** Kartu panduan 3 langkah Mode Pemula: putih bersih saat tema terang, skema saat gelap. */
@Composable
private fun KartuPanduanPemula(putih: Boolean = true) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (putih) PutihPemula else MaterialTheme.colorScheme.surface,
            contentColor = if (putih) TeksGelapPemula else MaterialTheme.colorScheme.onSurface,
        ),
        border = if (putih) BorderStroke(1.dp, AbuGarisPemula) else null,
        elevation = if (putih) CardDefaults.cardElevation(defaultElevation = 0.dp) else CardDefaults.cardElevation(),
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

/**
 * Bottom nav Beranda (5 item, kiri ke kanan): Beranda, Kasir, Produk, Lainnya, Akun.
 * Hanya di layar Beranda; warna mengikuti tema (putih saat terang, gelap saat gelap).
 * Item aktif (Beranda) memakai warna primer; label selalu tampil agar jelas bagi pemula.
 */
@Composable
private fun BarNavigasiBawah(
    onKasir: () -> Unit,
    onProduk: () -> Unit,
    onLainnya: () -> Unit,
    onAkun: () -> Unit,
) {
    NavigationBar {
        NavigationBarItem(
            selected = true,
            onClick = {},
            icon = { Icon(Icons.Filled.Home, contentDescription = null) },
            label = { Text(stringResource(R.string.nav_beranda)) },
        )
        NavigationBarItem(
            selected = false,
            onClick = onKasir,
            icon = { Icon(Icons.Filled.PointOfSale, contentDescription = null) },
            label = { Text(stringResource(R.string.nav_kasir)) },
        )
        NavigationBarItem(
            selected = false,
            onClick = onProduk,
            icon = { Icon(Icons.Filled.Inventory, contentDescription = null) },
            label = { Text(stringResource(R.string.nav_produk)) },
        )
        NavigationBarItem(
            selected = false,
            onClick = onLainnya,
            icon = { Icon(Icons.Filled.MoreHoriz, contentDescription = null) },
            label = { Text(stringResource(R.string.nav_lainnya)) },
        )
        NavigationBarItem(
            selected = false,
            onClick = onAkun,
            icon = { Icon(Icons.Filled.AccountCircle, contentDescription = null) },
            label = { Text(stringResource(R.string.nav_akun)) },
        )
    }
}

/** Satu baris menu di lembar bawah: ikon + teks, target tap min 48 dp. */
@Composable
private fun BarisLembar(
    ikon: ImageVector,
    teks: String,
    onKlik: () -> Unit,
    warnaTeks: Color = Color.Unspecified,
) {
    TextButton(
        onClick = onKlik,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        contentPadding = PaddingValues(horizontal = 4.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                ikon,
                contentDescription = null,
                tint = if (warnaTeks == Color.Unspecified) MaterialTheme.colorScheme.onSurface else warnaTeks,
            )
            Text(teks, color = warnaTeks, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

/**
 * Lembar "Lainnya": menu-menu lain. Mode Pemula hanya Laporan + Hitung HPP + Pengaturan.
 * Guard peran sama seperti dropdown lama; guard rute tetap berlaku saat dibuka.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LembarLainnya(
    modePemula: Boolean,
    peran: Peran?,
    onTutup: () -> Unit,
    onLaporan: () -> Unit,
    onPembelian: () -> Unit,
    onBahanBaku: () -> Unit,
    onHitungHpp: () -> Unit,
    onShift: () -> Unit,
    onOutlet: () -> Unit,
    onSinkronisasi: () -> Unit,
    onCrm: () -> Unit,
    onPengaturan: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onTutup) {
        Column(
            Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.nav_lainnya), style = MaterialTheme.typography.titleMedium)
            if (RoleGuard.boleh(peran, Permission.LAPORAN_OUTLET_SENDIRI)) {
                BarisLembar(Icons.Filled.Assessment, stringResource(R.string.menu_laporan), onLaporan)
            }
            // Hitung HPP tampil di Mode Pemula juga (alat sederhana, cocok buat pemula).
            if (RoleGuard.boleh(peran, Permission.KELOLA_INVENTORI)) {
                BarisLembar(Icons.Filled.Calculate, stringResource(R.string.hpp_judul), onHitungHpp)
            }
            if (!modePemula) {
                if (RoleGuard.boleh(peran, Permission.KELOLA_INVENTORI)) {
                    BarisLembar(Icons.Filled.Inventory, stringResource(R.string.menu_bahan_baku), onBahanBaku)
                    BarisLembar(Icons.Filled.ShoppingBag, stringResource(R.string.menu_pembelian), onPembelian)
                }
                BarisLembar(Icons.Filled.People, stringResource(R.string.menu_shift), onShift)
                if (RoleGuard.boleh(peran, Permission.PENGATURAN_OUTLET)) {
                    BarisLembar(Icons.Filled.Store, stringResource(R.string.menu_outlet), onOutlet)
                }
                BarisLembar(Icons.Filled.Sync, stringResource(R.string.sync_judul), onSinkronisasi)
                if (RoleGuard.boleh(peran, Permission.KELOLA_PROMO_PELANGGAN)) {
                    BarisLembar(Icons.Filled.Group, stringResource(R.string.menu_pelanggan), onCrm)
                    BarisLembar(Icons.Filled.LocalOffer, stringResource(R.string.menu_promo), onCrm)
                }
            }
            if (RoleGuard.boleh(peran, Permission.BUKA_PENGATURAN)) {
                BarisLembar(Icons.Filled.Settings, stringResource(R.string.pengaturan_judul), onPengaturan)
            }
        }
    }
}

/**
 * Lembar "Akun": info pengguna yang login, Ganti PIN, Kunci Layar, saklar Mode Pemula
 * (hanya Owner), Keluar. Menggantikan dropdown akun lama di TopAppBar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LembarAkun(
    sesi: Sesi?,
    peran: Peran?,
    modePemula: Boolean,
    onTutup: () -> Unit,
    onGantiPin: () -> Unit,
    onKunciLayar: () -> Unit,
    onModePemula: (Boolean) -> Unit,
    onKeluar: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onTutup) {
        Column(
            Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.nav_akun), style = MaterialTheme.typography.titleMedium)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    Icons.Filled.AccountCircle,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column {
                    Text(sesi?.nama ?: "", style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(
                            when (peran) {
                                Peran.OWNER -> R.string.peran_owner
                                Peran.MANAGER -> R.string.peran_manager
                                Peran.CASHIER -> R.string.peran_kasir
                                null -> R.string.peran_kasir
                            }
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            BarisLembar(Icons.Filled.Key, stringResource(R.string.ganti_pin_judul), onGantiPin)
            BarisLembar(Icons.Filled.Lock, stringResource(R.string.kunci_layar), onKunciLayar)
            if (peran == Peran.OWNER) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.pengaturan_mode_pemula_judul),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f).padding(end = 12.dp),
                    )
                    Switch(checked = modePemula, onCheckedChange = onModePemula)
                }
            }
            BarisLembar(
                Icons.Filled.Logout,
                stringResource(R.string.keluar),
                onKeluar,
                warnaTeks = MaterialTheme.colorScheme.error,
            )
        }
    }
}
