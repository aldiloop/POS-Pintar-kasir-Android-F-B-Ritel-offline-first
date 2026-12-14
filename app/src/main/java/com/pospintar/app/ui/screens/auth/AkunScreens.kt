package com.pospintar.app.ui.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.ui.adaptif.batasLebarKonten
import com.pospintar.app.data.User
import com.pospintar.app.ui.viewmodel.GantiPinViewModel
import com.pospintar.app.ui.viewmodel.KeamananAkunViewModel
import com.pospintar.app.ui.viewmodel.LupaPinViewModel
import com.pospintar.app.ui.viewmodel.PersetujuanViewModel
import com.pospintar.app.ui.viewmodel.TahapGantiPin
import com.pospintar.app.ui.viewmodel.TahapLupaPin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KerangkaLayar(judul: String, onKembali: () -> Unit, isi: @Composable () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(judul) },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                // Tablet (R50): isi form maks 720 dp di tengah, tidak melebar ke seluruh layar.
                .batasLebarKonten()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) { isi() }
    }
}

/**
 * Kerangka layar PIN dengan top bar (Ganti PIN): isi memakai [KolomPin] sehingga muat satu
 * layar tanpa gulir di 360×640 huruf 1,3× (syarat desain Stitch terbaru).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KerangkaLayarPin(judul: String, onKembali: () -> Unit, isi: @Composable () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(judul) },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            KolomPin(
                Modifier
                    .fillMaxHeight()
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) { isi() }
        }
    }
}

/** Ganti PIN sendiri (T5.8): PIN lama → PIN baru → ulangi. Muat satu layar tanpa gulir. */
@Composable
fun GantiPinScreen(
    onSelesai: () -> Unit,
    vm: GantiPinViewModel = viewModel(factory = GantiPinViewModel.Factory),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    if (s.tahap != TahapGantiPin.SELESAI) {
        KerangkaLayarPin(stringResource(R.string.ganti_pin_judul), onSelesai) {
            Text(
                stringResource(
                    when (s.tahap) {
                        TahapGantiPin.LAMA -> R.string.ganti_pin_lama
                        TahapGantiPin.BARU -> R.string.ganti_pin_baru
                        else -> R.string.ganti_pin_ulangi
                    }
                ),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            if (s.tahap != TahapGantiPin.LAMA) {
                Text(
                    stringResource(R.string.pin_aturan_baru),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().opsionalPin(),
                )
            }
            TitikDanPesan(s.panjangPin, s.pesan)
            PapanPin(
                vm::tekan,
                vm::hapus,
                vm::bersihkan,
                aktif = !s.sedangProses,
                modifier = Modifier.keypadPin(),
                isiTinggi = true,
            )
            Button(
                onClick = vm::ok,
                enabled = !s.sedangProses && s.panjangPin >= 4,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) { Text(stringResource(R.string.lanjut)) }
        }
        return
    }
    KerangkaLayar(stringResource(R.string.ganti_pin_judul), onSelesai) {
        Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TeksPesan(s.pesan)
                Button(onClick = onSelesai, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    Text(stringResource(R.string.selesai))
                }
            }
        }
    }
}

/** Alur "Lupa PIN Owner?" (T5A.4): pilih Owner → kode → PIN baru dua kali → konfirmasi → kode baru. */
@Composable
fun LupaPinScreen(
    onSelesai: () -> Unit,
    vm: LupaPinViewModel = viewModel(factory = LupaPinViewModel.Factory),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    LayarAman()
    LaunchedEffect(s.tahap) { if (s.tahap == TahapLupaPin.SELESAI) onSelesai() }

    KerangkaLayar(stringResource(R.string.lupa_pin_judul), onSelesai) {
        Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                when (s.tahap) {
                    TahapLupaPin.PILIH_OWNER, TahapLupaPin.KODE -> {
                        Text(stringResource(R.string.lupa_pin_pilih_owner), style = MaterialTheme.typography.titleLarge)
                        if (s.owner.isEmpty()) Text(stringResource(R.string.login_tidak_ada_pengguna))
                        PilihPengguna(s.owner, s.terpilih, vm::pilih)
                        Text(stringResource(R.string.lupa_pin_hanya_owner), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (s.terpilih != null) {
                            OutlinedTextField(
                                value = s.isianKode,
                                onValueChange = vm::ubahKode,
                                singleLine = true,
                                enabled = !s.terkunci,
                                label = { Text(stringResource(R.string.lupa_pin_label_kode)) },
                                supportingText = { Text(stringResource(R.string.lupa_pin_bantuan_kode)) },
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            TeksPesan(s.pesan)
                            Button(
                                onClick = vm::periksaKode,
                                enabled = !s.terkunci && !s.sedangProses && s.isianKode.isNotBlank(),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            ) { Text(stringResource(R.string.lanjut)) }
                        }
                    }
                    TahapLupaPin.PIN_BARU, TahapLupaPin.ULANGI_PIN, TahapLupaPin.KONFIRMASI -> {
                        Text(
                            stringResource(if (s.tahap == TahapLupaPin.PIN_BARU) R.string.ganti_pin_baru else R.string.ganti_pin_ulangi),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(stringResource(R.string.pin_aturan_baru), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        IndikatorPin(s.panjangPin)
                        TeksPesan(s.pesan)
                        PapanPin(vm::tekan, vm::hapus, vm::bersihkan, aktif = !s.sedangProses)
                        Button(
                            onClick = vm::okPin,
                            enabled = !s.sedangProses && s.panjangPin >= 4,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                        ) { Text(stringResource(R.string.lanjut)) }
                    }
                    TahapLupaPin.KODE_BARU, TahapLupaPin.SELESAI -> {
                        Text(stringResource(R.string.lupa_pin_berhasil), style = MaterialTheme.typography.titleLarge)
                        SimpanKodePemulihan(kode = s.kodeBaru, onCocokkan = vm::cocokkanKodeBaru)
                    }
                }
            }
        }
    }

    if (s.tahap == TahapLupaPin.KONFIRMASI) {
        AlertDialog(
            onDismissRequest = vm::batalKonfirmasi,
            title = { Text(stringResource(R.string.lupa_pin_konfirmasi_judul, s.terpilih?.nama ?: "")) },
            text = { Text(stringResource(R.string.lupa_pin_konfirmasi_pesan)) },
            confirmButton = {
                TextButton(onClick = vm::konfirmasiReset, enabled = !s.sedangProses) {
                    Text(stringResource(R.string.lupa_pin_reset), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = vm::batalKonfirmasi) { Text(stringResource(R.string.batal)) } },
        )
    }
}

/** Pengaturan → Keamanan (T5A.6, R41-AC7): buat ulang kode pemulihan setelah PIN Owner. */
@Composable
fun KeamananAkunScreen(
    onKembali: () -> Unit,
    onGantiPin: () -> Unit,
    vm: KeamananAkunViewModel = viewModel(factory = KeamananAkunViewModel.Factory),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    val kode by vm.kode.tampil.collectAsStateWithLifecycle()

    KerangkaLayar(stringResource(R.string.keamanan_akun_judul), onKembali) {
        if (kode != null) {
            SimpanKodePemulihan(kode = kode, onCocokkan = vm::cocokkanKode)
            return@KerangkaLayar
        }
        if (s.kodeDisimpan) {
            Text(stringResource(R.string.kode_pemulihan_baru_tersimpan), style = MaterialTheme.typography.bodyLarge)
        }
        Text(stringResource(R.string.keamanan_akun_kode_judul), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.keamanan_akun_kode_keterangan), style = MaterialTheme.typography.bodyMedium)
        Button(onClick = vm::mulaiBuatUlang, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(stringResource(R.string.keamanan_akun_buat_ulang))
        }
        OutlinedButton(onClick = onGantiPin, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(stringResource(R.string.ganti_pin_judul))
        }
    }

    if (s.tampilDialogPin) {
        DialogPin(
            judul = stringResource(R.string.keamanan_akun_buat_ulang),
            pesanAtas = stringResource(R.string.keamanan_akun_masukkan_pin),
            panjangPin = s.panjangPin,
            pesan = s.pesan,
            sedangProses = s.sedangProses,
            onAngka = vm::tekan,
            onHapus = vm::hapus,
            onOk = vm::ok,
            onBatal = vm::batal,
        )
    }
}

/**
 * Dialog "Persetujuan PIN Manager" yang dapat dipakai ulang (T5.7) untuk aksi terbatas kasir
 * (void/retur, kurangi item ronde, konfirmasi manual di atas batas). Hanya PIN Owner/Manager yang
 * diterima. [onDisetujui] menerima pengguna penyetuju untuk dicatat (contoh `disetujuiOleh`).
 */
@Composable
fun DialogPersetujuanManager(
    alasan: String?,
    onDisetujui: (User) -> Unit,
    onBatal: () -> Unit,
    vm: PersetujuanViewModel = viewModel(key = "persetujuan-manager", factory = PersetujuanViewModel.Factory),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.muat() }
    LaunchedEffect(s.disetujuiOleh) {
        s.disetujuiOleh?.let {
            vm.reset()
            onDisetujui(it)
        }
    }
    DialogPin(
        judul = stringResource(R.string.persetujuan_judul),
        pesanAtas = alasan ?: stringResource(R.string.persetujuan_keterangan),
        panjangPin = s.panjangPin,
        pesan = s.pesan,
        sedangProses = s.sedangProses,
        onAngka = vm::tekan,
        onHapus = vm::hapus,
        onOk = vm::ok,
        onBatal = {
            vm.reset()
            onBatal()
        },
        isiTambahan = {
            if (s.penyetuju.isEmpty()) {
                Text(stringResource(R.string.persetujuan_tidak_ada), style = MaterialTheme.typography.bodyMedium)
            } else {
                PilihPenggunaRingkas(s.penyetuju, s.terpilih, vm::pilih)
            }
        },
    )
}
