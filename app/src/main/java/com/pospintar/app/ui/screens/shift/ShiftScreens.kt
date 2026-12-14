package com.pospintar.app.ui.screens.shift

import kotlinx.coroutines.launch
import com.pospintar.app.ui.screens.KartuPos
import com.pospintar.app.util.PecahanKas
import com.pospintar.app.printer.CetakRingkasanShift
import com.pospintar.app.data.repository.RingkasanShift
import com.pospintar.app.data.MetodeBayar
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Switch
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import android.app.TimePickerDialog
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.data.JenisKas
import com.pospintar.app.data.AksiAkun
import com.pospintar.app.data.KebijakanAkun
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Permission
import com.pospintar.app.data.PutusanAkun
import com.pospintar.app.data.RoleGuard
import com.pospintar.app.data.User
import com.pospintar.app.shift.EvaluasiTutupShift
import com.pospintar.app.ui.screens.auth.namaPeran
import com.pospintar.app.ui.screens.inisialNama
import com.pospintar.app.ui.screens.auth.teksPesan
import com.pospintar.app.ui.viewmodel.KaryawanViewModel
import com.pospintar.app.ui.viewmodel.ShiftViewModel
import com.pospintar.app.util.RupiahFormatter
import com.pospintar.app.util.TanggalFormatter

/**
 * Shift & Karyawan (T17, R25–R26): buka shift (modal awal), kas masuk/keluar,
 * tutup shift (kas seharusnya + selisih), riwayat shift; tambah/nonaktifkan karyawan,
 * reset PIN, ubah peran. Guard rute: KELOLA_KARYAWAN / TRANSAKSI (shift sendiri).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShiftScreen(
    onKembali: () -> Unit,
    vm: ShiftViewModel = viewModel(factory = ShiftViewModel.Factory),
    karyawanVm: KaryawanViewModel = viewModel(factory = KaryawanViewModel.Factory),
) {
    val shift by vm.shiftTerbuka.collectAsStateWithLifecycle()
    val riwayat by vm.riwayat.collectAsStateWithLifecycle()
    val ringkasan by vm.ringkasan.collectAsStateWithLifecycle()
    val pecahan by vm.pecahan.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val pesan by vm.pesan.collectAsStateWithLifecycle()
    val karyawan by karyawanVm.karyawan.collectAsStateWithLifecycle()
    val pesanKaryawan by karyawanVm.pesan.collectAsStateWithLifecycle()
    // C-01: tab Karyawan hanya untuk Owner/Manager; penegak utamanya tetap KaryawanRepository.
    val peranAktif by karyawanVm.peran.collectAsStateWithLifecycle()
    val bolehKelolaAkun = RoleGuard.boleh(peranAktif, Permission.KELOLA_KASIR)
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var bukaDialog by remember { mutableStateOf(false) }
    var tutupDialog by remember { mutableStateOf(false) }
    var kasDialog by remember { mutableStateOf(false) }
    // Tombol Kas Masuk / Kas Keluar di kartu shift membuka dialog catat kas yang sama dengan jenis terpilih.
    var kasMasukAwal by remember { mutableStateOf(true) }
    var tambahKaryawan by remember { mutableStateOf(false) }
    var resetPinUser by remember { mutableStateOf<User?>(null) }
    var modalDialog by remember { mutableStateOf(false) }
    val mintaTutup by vm.mintaTutup.collectAsStateWithLifecycle()
    val bukaOtomatis by vm.bukaOtomatis.collectAsStateWithLifecycle()
    val jamTutup by vm.jamTutup.collectAsStateWithLifecycle()

    // Dari pop-up pengingat tutup shift (R26-AC8): langsung buka dialog tutup (kas akhir tetap diisi).
    LaunchedEffect(mintaTutup, shift) {
        val s = shift
        if (mintaTutup && s != null) {
            vm.muatRingkasan(s.id)
            tutupDialog = true
            vm.mintaTutupDitangani()
        }
    }
    DisposableEffect(Unit) { onDispose { vm.mintaTutupDitangani() } }

    // teksPesan adalah @Composable: hitung di scope composable, bukan di LaunchedEffect.
    val teksPesanSnackbar = pesan?.let { teksPesan(it) }

    LaunchedEffect(pesan) {
        teksPesanSnackbar?.let {
            snackbar.showSnackbar(it)
            vm.pesanDitampilkan()
        }
    }
    // teksPesan adalah @Composable: hitung di scope composable, bukan di LaunchedEffect.
    val teksPesanKaryawan = pesanKaryawan?.let { teksPesan(it) }

    LaunchedEffect(pesanKaryawan) {
        teksPesanKaryawan?.let {
            snackbar.showSnackbar(it)
            karyawanVm.pesanDitampilkan()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.shift_judul)) },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            // Stitch: satu tombol utama Tutup Kasir menempel di bawah selama shift terbuka.
            if (shift != null && (tab == 0 || !bolehKelolaAkun)) {
                Surface(tonalElevation = 3.dp, shadowElevation = 3.dp) {
                    Button(
                        onClick = { vm.muatRingkasan(shift!!.id); vm.resetPecahan(); tutupDialog = true },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp).heightIn(min = 56.dp),
                    ) { Text(stringResource(R.string.shift_tutup)) }
                }
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (bolehKelolaAkun) {
                TabRow(selectedTabIndex = tab) {
                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(stringResource(R.string.shift_tab_shift)) })
                    Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(stringResource(R.string.shift_tab_karyawan)) })
                }
            }
            if (tab == 0 || !bolehKelolaAkun) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (shift == null) item(key = "tanpa-shift") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Ringkasan tutup kasir terakhir (R47-AC4): cetak atau bagikan.
                            ringkasan?.takeIf { it.shift.selesai != null }?.let { r ->
                                KartuHasilTutup(
                                    r = r,
                                    onCetak = vm::cetakRingkasan,
                                    onBagikan = {
                                        scope.launch {
                                            vm.teksRingkasan(null)?.let { teks ->
                                                val intent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, teks)
                                                }
                                                context.startActivity(Intent.createChooser(intent, context.getString(R.string.shift_bagikan)))
                                            }
                                        }
                                    },
                                )
                            }
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                            ) {
                                Column(
                                    Modifier.fillMaxWidth().padding(24.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(stringResource(R.string.shift_tidak_ada), style = MaterialTheme.typography.titleMedium)
                                    Button(onClick = { bukaDialog = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                                        Text(stringResource(R.string.shift_buka))
                                    }
                                }
                            }
                        }
                    } else item(key = "shift-berjalan") {
                        KartuShiftBerjalan(
                            mulai = shift!!.mulai,
                            modalAwal = shift!!.modalAwal,
                            ringkasan = ringkasan,
                            onUbahModal = { modalDialog = true },
                            onKasMasuk = { kasMasukAwal = true; kasDialog = true },
                            onKasKeluar = { kasMasukAwal = false; kasDialog = true },
                        )
                    }
                    if (vm.bolehAturShift()) item(key = "pengaturan") {
                        PengaturanShift(
                            bukaOtomatis = bukaOtomatis,
                            jamTutup = jamTutup,
                            onBukaOtomatis = vm::setBukaOtomatis,
                            onAturJam = {
                                val awal = jamTutup ?: (21 * 60)
                                TimePickerDialog(context, { _, j, m -> vm.setJamTutup(j * 60 + m) }, awal / 60, awal % 60, true).show()
                            },
                            onMatikanJam = { vm.setJamTutup(null) },
                        )
                    }
                    item(key = "judul-riwayat") {
                        Text(stringResource(R.string.shift_riwayat), style = MaterialTheme.typography.titleMedium)
                    }
                    items(riwayat, key = { it.id }) { s ->
                        KartuPos(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(TanggalFormatter.tanggalJam(s.mulai), style = MaterialTheme.typography.titleMedium)
                                    s.selesai?.let {
                                        Text(
                                            stringResource(R.string.shift_selisih) + ": " + RupiahFormatter.format(s.selisih ?: 0),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceVariant) {
                                    Text(
                                        stringResource(if (s.selesai == null) R.string.shift_status_terbuka else R.string.shift_status_selesai),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Stitch terbaru Karyawan: jumlah akun di atas, daftar, Tambah Karyawan sticky di bawah.
                Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (karyawan.isNotEmpty()) {
                        Text(
                            stringResource(R.string.karyawan_jumlah, karyawan.size),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (karyawan.isEmpty()) {
                        Surface(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                Text(
                                    stringResource(R.string.karyawan_kosong),
                                    modifier = Modifier.padding(24.dp),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(karyawan, key = { it.id }) { u ->
                                KartuPos(modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            Surface(modifier = Modifier.size(44.dp), shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceVariant) {
                                                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        inisialNama(u.nama),
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = if (u.aktif) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(
                                                    u.nama,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    maxLines = 1,
                                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                                )
                                                // Akun aktif: peran di chip kanan; nonaktif: chip Nonaktif, peran di sini.
                                                if (!u.aktif) {
                                                    Text(namaPeran(u.peran), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                            if (u.aktif) {
                                                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceVariant) {
                                                    Text(
                                                        namaPeran(u.peran),
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        style = MaterialTheme.typography.labelSmall,
                                                    )
                                                }
                                            } else {
                                                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.errorContainer) {
                                                    Text(
                                                        stringResource(R.string.karyawan_nonaktif),
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                                        style = MaterialTheme.typography.labelSmall,
                                                    )
                                                }
                                            }
                                        }
                                        // Tombol hanya untuk akun yang boleh dikelola pelaku (C-01).
                                        val sendiri = u.id == karyawanVm.userIdAktif
                                        val bolehReset = KebijakanAkun.putuskan(peranAktif, AksiAkun.RESET_PIN, u.peran, targetAdalahPelaku = sendiri) == PutusanAkun.BOLEH
                                        val bolehNonaktif = KebijakanAkun.putuskan(peranAktif, AksiAkun.NONAKTIFKAN, u.peran, targetAdalahPelaku = sendiri, jumlahOwnerAktif = Int.MAX_VALUE) == PutusanAkun.BOLEH
                                        if (bolehReset || bolehNonaktif) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                if (bolehReset) {
                                                    OutlinedButton(onClick = { resetPinUser = u }) {
                                                        Text(stringResource(R.string.karyawan_reset_pin))
                                                    }
                                                }
                                                if (bolehNonaktif) {
                                                    OutlinedButton(onClick = { karyawanVm.nonaktifkan(u.id) }) {
                                                        Text(stringResource(R.string.karyawan_nonaktifkan))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Button(
                        onClick = { tambahKaryawan = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    ) { Text(stringResource(R.string.karyawan_tambah)) }
                }
            }
        }
    }

    if (bukaDialog) {
        var modal by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { bukaDialog = false },
            title = { Text(stringResource(R.string.shift_buka)) },
            text = {
                OutlinedTextField(
                    value = modal,
                    onValueChange = { modal = it.filter(Char::isDigit) },
                    label = { Text(stringResource(R.string.shift_modal_awal)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = { vm.bukaShift(modal.toLongOrNull() ?: 0); bukaDialog = false }) {
                    Text(stringResource(R.string.shift_buka))
                }
            },
            dismissButton = {
                TextButton(onClick = { bukaDialog = false }) { Text(stringResource(R.string.batal)) }
            },
        )
    }
    if (modalDialog && shift != null) {
        var modal by remember { mutableStateOf(shift!!.modalAwal.toString()) }
        AlertDialog(
            onDismissRequest = { modalDialog = false },
            title = { Text(stringResource(R.string.shift_ubah_modal_judul)) },
            text = {
                OutlinedTextField(
                    value = modal,
                    onValueChange = { modal = it.filter(Char::isDigit).take(12) },
                    label = { Text(stringResource(R.string.shift_modal_awal)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = { vm.ubahModalAwal(modal.toLongOrNull() ?: 0); modalDialog = false }) {
                    Text(stringResource(R.string.simpan))
                }
            },
            dismissButton = {
                TextButton(onClick = { modalDialog = false }) { Text(stringResource(R.string.batal)) }
            },
        )
    }
    if (tutupDialog && shift != null) {
        SheetTutupKasir(
            ringkasan = ringkasan,
            pecahan = pecahan,
            onPecahan = vm::ubahPecahan,
            onBagikan = { kasAkhir ->
                scope.launch {
                    vm.teksRingkasan(kasAkhir)?.let { teks ->
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, teks)
                        }
                        context.startActivity(Intent.createChooser(intent, context.getString(R.string.shift_bagikan)))
                    }
                }
            },
            onTutupKasir = { kasAkhir -> vm.tutupShift(kasAkhir); tutupDialog = false },
            onBatal = { tutupDialog = false },
        )
    }
    if (kasDialog) {
        var jumlah by remember { mutableStateOf("") }
        var alasan by remember { mutableStateOf("") }
        var masuk by remember { mutableStateOf(kasMasukAwal) }
        AlertDialog(
            onDismissRequest = { kasDialog = false },
            title = { Text(stringResource(R.string.shift_catat_kas)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = masuk, onCheckedChange = { masuk = true })
                        Text(stringResource(R.string.shift_kas_masuk))
                        Checkbox(checked = !masuk, onCheckedChange = { masuk = false })
                        Text(stringResource(R.string.shift_kas_keluar))
                    }
                    OutlinedTextField(
                        value = jumlah,
                        onValueChange = { jumlah = it.filter(Char::isDigit) },
                        label = { Text(stringResource(R.string.shift_jumlah)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = alasan,
                        onValueChange = { alasan = it },
                        label = { Text(stringResource(R.string.produk_alasan)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.catatKas(if (masuk) JenisKas.IN else JenisKas.OUT, jumlah.toLongOrNull() ?: 0, alasan)
                        kasDialog = false
                    },
                    enabled = alasan.isNotBlank(),
                ) { Text(stringResource(R.string.simpan)) }
            },
            dismissButton = {
                TextButton(onClick = { kasDialog = false }) { Text(stringResource(R.string.batal)) }
            },
        )
    }
    if (tambahKaryawan) {
        var nama by remember { mutableStateOf("") }
        var pin by remember { mutableStateOf("") }
        var peranKasir by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { tambahKaryawan = false },
            title = { Text(stringResource(R.string.karyawan_tambah)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = nama, onValueChange = { nama = it }, label = { Text(stringResource(R.string.karyawan_nama)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { pin = it.filter(Char::isDigit).take(6) },
                        label = { Text(stringResource(R.string.karyawan_pin)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    // Manager hanya boleh menambah Kasir (R25-AC2): pilihan Manager khusus Owner.
                    if (peranAktif == Peran.OWNER) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = peranKasir, onCheckedChange = { peranKasir = true })
                            Text(namaPeran(Peran.CASHIER))
                            Checkbox(checked = !peranKasir, onCheckedChange = { peranKasir = false })
                            Text(namaPeran(Peran.MANAGER))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        karyawanVm.tambah(nama, if (peranKasir || peranAktif != Peran.OWNER) Peran.CASHIER else Peran.MANAGER, pin.toCharArray())
                        tambahKaryawan = false
                    },
                    enabled = nama.isNotBlank(),
                ) { Text(stringResource(R.string.simpan)) }
            },
            dismissButton = {
                TextButton(onClick = { tambahKaryawan = false }) { Text(stringResource(R.string.batal)) }
            },
        )
    }
    resetPinUser?.let { u ->
        var pinBaru by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { resetPinUser = null },
            title = { Text(stringResource(R.string.karyawan_reset_pin)) },
            text = {
                OutlinedTextField(
                    value = pinBaru,
                    onValueChange = { pinBaru = it.filter(Char::isDigit).take(6) },
                    label = { Text(stringResource(R.string.karyawan_pin_baru)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = { karyawanVm.resetPin(u.id, pinBaru.toCharArray()); resetPinUser = null }) {
                    Text(stringResource(R.string.simpan))
                }
            },
            dismissButton = {
                TextButton(onClick = { resetPinUser = null }) { Text(stringResource(R.string.batal)) }
            },
        )
    }
}

/**
 * Bottom sheet "Tutup Kasir" (R47-AC4): rincian saldo seharusnya, input uang di laci (langsung
 * atau lewat hitung pecahan), selisih (+/−) otomatis sebelum konfirmasi.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SheetTutupKasir(
    ringkasan: RingkasanShift?,
    pecahan: Map<Long, Int>,
    onPecahan: (Long, Int) -> Unit,
    onBagikan: (Long?) -> Unit,
    onTutupKasir: (Long) -> Unit,
    onBatal: () -> Unit,
) {
    var kasAkhir by remember { mutableStateOf("") }
    var pakaiPecahan by remember { mutableStateOf(false) }
    val totalPecahan = PecahanKas.total(pecahan)
    val uangLaci = if (pakaiPecahan) totalPecahan else kasAkhir.toLongOrNull()
    ModalBottomSheet(onDismissRequest = onBatal) {
      Column(Modifier.fillMaxWidth()) {
        Column(
            Modifier.weight(1f, fill = false).padding(horizontal = 16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(stringResource(R.string.shift_tutup), style = MaterialTheme.typography.titleLarge)
            if (ringkasan == null) {
                CircularProgressIndicator()
            } else {
                BarisNilai(stringResource(R.string.shift_modal_awal_singkat), RupiahFormatter.format(ringkasan.shift.modalAwal))
                BarisNilai(stringResource(R.string.shift_penjualan_tunai), "+" + RupiahFormatter.format(ringkasan.tunaiBersih))
                BarisNilai(stringResource(R.string.shift_kas_masuk_termasuk), "+" + RupiahFormatter.format(ringkasan.kasMasuk))
                BarisNilai(stringResource(R.string.shift_kas_keluar), "-" + RupiahFormatter.format(ringkasan.kasKeluar))
                if (ringkasan.retur > 0) BarisNilai(stringResource(R.string.shift_retur_tunai), "-" + RupiahFormatter.format(ringkasan.retur))
                HorizontalDivider()
                BarisNilai(stringResource(R.string.shift_kas_seharusnya), RupiahFormatter.format(ringkasan.kasSeharusnya), tebal = true)
                ringkasan.penjualanPerMetode.filter { it.metode != MetodeBayar.CASH && it.total != 0L }.takeIf { it.isNotEmpty() }?.let { nt ->
                    Text(stringResource(R.string.shift_non_tunai), style = MaterialTheme.typography.bodySmall)
                    nt.forEach { BarisNilai(CetakRingkasanShift.label(it.metode), RupiahFormatter.format(it.total)) }
                }
                Text(stringResource(R.string.shift_jumlah_transaksi, ringkasan.jumlahTransaksi), style = MaterialTheme.typography.bodySmall)
            }
            HorizontalDivider()
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.shift_hitung_pecahan), modifier = Modifier.weight(1f))
                Switch(checked = pakaiPecahan, onCheckedChange = { pakaiPecahan = it })
            }
            if (pakaiPecahan) {
                PecahanKas.NOMINAL.forEach { n ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(RupiahFormatter.format(n), modifier = Modifier.weight(1f))
                        OutlinedTextField(
                            value = pecahan[n]?.takeIf { it > 0 }?.toString() ?: "",
                            onValueChange = { v -> onPecahan(n, v.filter(Char::isDigit).take(4).toIntOrNull() ?: 0) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.width(96.dp),
                        )
                    }
                }
                BarisNilai(stringResource(R.string.shift_total_pecahan), RupiahFormatter.format(totalPecahan), tebal = true)
            } else {
                OutlinedTextField(
                    value = kasAkhir,
                    onValueChange = { kasAkhir = it.filter(Char::isDigit).take(12) },
                    label = { Text(stringResource(R.string.shift_kas_akhir)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (ringkasan != null && uangLaci != null) {
                KotakSelisih(selisihKas(uangLaci, ringkasan.kasSeharusnya))
            }
        }
        // Stitch: tombol utama tetap terlihat di bawah sheet walau isi digulir.
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Button(
                onClick = { uangLaci?.let(onTutupKasir) },
                enabled = ringkasan != null && uangLaci != null,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) { Text(stringResource(R.string.shift_tutup)) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onBagikan(uangLaci) }, enabled = ringkasan != null, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.shift_bagikan))
                }
                TextButton(onClick = onBatal, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text(stringResource(R.string.batal)) }
            }
        }
      }
    }
}

/** Hasil cocok kas laci vs sistem: pas, kurang, atau lebih (nominal selalu positif). */
enum class JenisSelisih { PAS, KURANG, LEBIH }

data class SelisihKas(val jenis: JenisSelisih, val nominal: Long)

fun selisihKas(uangLaci: Long, kasSeharusnya: Long): SelisihKas {
    val s = uangLaci - kasSeharusnya
    return when {
        s == 0L -> SelisihKas(JenisSelisih.PAS, 0)
        s < 0 -> SelisihKas(JenisSelisih.KURANG, -s)
        else -> SelisihKas(JenisSelisih.LEBIH, s)
    }
}

@Composable
private fun teksSelisih(s: SelisihKas): String = when (s.jenis) {
    JenisSelisih.PAS -> stringResource(R.string.shift_selisih_pas)
    JenisSelisih.KURANG -> stringResource(R.string.shift_selisih_kurang, RupiahFormatter.format(s.nominal))
    JenisSelisih.LEBIH -> stringResource(R.string.shift_selisih_lebih, RupiahFormatter.format(s.nominal))
}

/** Kotak selisih kas (Stitch Tutup Kasir): label di kiri, keterangan tabular di kanan. */
@Composable
private fun KotakSelisih(s: SelisihKas) {
    val kurang = s.jenis == JenisSelisih.KURANG
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = if (kurang) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val warna = if (kurang) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer
            Text(stringResource(R.string.shift_selisih), style = MaterialTheme.typography.labelLarge, color = warna)
            Text(
                teksSelisih(s),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                color = warna,
                textAlign = TextAlign.End,
            )
        }
    }
}

/**
 * Kartu shift berjalan (Stitch Shift): kas seharusnya di laci besar, rincian modal, penjualan
 * tunai, kas masuk/keluar, lalu dua tombol Kas masuk / Kas keluar.
 */
@Composable
private fun KartuShiftBerjalan(
    mulai: Long,
    modalAwal: Long,
    ringkasan: RingkasanShift?,
    onUbahModal: () -> Unit,
    onKasMasuk: () -> Unit,
    onKasKeluar: () -> Unit,
) {
    val tnum = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum")
    KartuPos(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.shift_terbuka, TanggalFormatter.tanggalJam(mulai)), style = MaterialTheme.typography.titleMedium)
            ringkasan?.let { r ->
                Text(
                    stringResource(R.string.shift_jumlah_transaksi, r.jumlahTransaksi),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HorizontalDivider()
                Text(stringResource(R.string.shift_kas_seharusnya), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(RupiahFormatter.format(r.kasSeharusnya), style = tnum, color = MaterialTheme.colorScheme.primary)
            }
            HorizontalDivider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.shift_modal_awal_singkat), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                Text(RupiahFormatter.format(modalAwal), style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = onUbahModal, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.shift_ubah_modal)) }
            }
            ringkasan?.let { r ->
                BarisNilai(stringResource(R.string.shift_penjualan_tunai), RupiahFormatter.format(r.tunaiBersih))
                BarisNilai(stringResource(R.string.shift_kas_masuk), "+" + RupiahFormatter.format(r.kasMasuk))
                BarisNilai(stringResource(R.string.shift_kas_keluar), "-" + RupiahFormatter.format(r.kasKeluar))
                BarisNilai(stringResource(R.string.shift_selisih), RupiahFormatter.format(r.selisih))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onKasMasuk, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.shift_kas_masuk), modifier = Modifier.padding(start = 6.dp))
                }
                OutlinedButton(onClick = onKasKeluar, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(Icons.Filled.Remove, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.shift_kas_keluar), modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
    }
}

@Composable
private fun BarisNilai(kiri: String, kanan: String, tebal: Boolean = false) {
    Row(Modifier.fillMaxWidth()) {
        Text(kiri, modifier = Modifier.weight(1f), style = if (tebal) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium)
        Text(kanan, style = if (tebal) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium)
    }
}

/** Hasil tutup kasir terakhir dengan tombol cetak dan bagikan (R47-AC4). */
@Composable
private fun KartuHasilTutup(r: RingkasanShift, onCetak: () -> Unit, onBagikan: () -> Unit) {
    val selisih = r.shift.selisih ?: 0L // selisih tercatat = uang laci − seharusnya
    KartuPos(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.shift_hasil_tutup), style = MaterialTheme.typography.titleMedium)
            BarisNilai(stringResource(R.string.shift_kas_seharusnya), RupiahFormatter.format(r.shift.kasAkhirSistem ?: r.kasSeharusnya))
            BarisNilai(stringResource(R.string.shift_uang_laci), RupiahFormatter.format(r.shift.kasAkhirTercatat ?: 0))
            KotakSelisih(selisihKas(selisih, 0))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onCetak, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.shift_cetak_ringkasan)) }
                OutlinedButton(onClick = onBagikan, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.shift_bagikan)) }
            }
        }
    }
}

/** Pengaturan shift untuk Owner/Manager (R26-AC7/AC8). */
@Composable
private fun PengaturanShift(
    bukaOtomatis: Boolean,
    jamTutup: Int?,
    onBukaOtomatis: (Boolean) -> Unit,
    onAturJam: () -> Unit,
    onMatikanJam: () -> Unit,
) {
    KartuPos(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.shift_pengaturan_judul), style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.shift_buka_otomatis), style = MaterialTheme.typography.bodyLarge)
                    Text(stringResource(R.string.shift_buka_otomatis_keterangan), style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = bukaOtomatis, onCheckedChange = onBukaOtomatis)
            }
            Text(
                jamTutup?.let { stringResource(R.string.shift_pengingat_jam, EvaluasiTutupShift.teksJam(it)) }
                    ?: stringResource(R.string.shift_pengingat_mati),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(stringResource(R.string.shift_pengingat_keterangan), style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onAturJam, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.shift_pengingat_atur))
                }
                if (jamTutup != null) {
                    OutlinedButton(onClick = onMatikanJam, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.shift_pengingat_matikan))
                    }
                }
            }
        }
    }
}
