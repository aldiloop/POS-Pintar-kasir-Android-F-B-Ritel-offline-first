package com.pospintar.app.ui.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.data.Peran
import com.pospintar.app.data.User
import com.pospintar.app.ui.viewmodel.KunciSesiViewModel
import com.pospintar.app.ui.viewmodel.LoginViewModel
import com.pospintar.app.ui.viewmodel.TahapLogin

@Composable
fun namaPeran(p: Peran): String = stringResource(
    when (p) {
        Peran.OWNER -> R.string.peran_owner
        Peran.MANAGER -> R.string.peran_manager
        Peran.CASHIER -> R.string.peran_kasir
    }
)

/** Baris pilihan pengguna (chip, target ≥ 48 dp). */
@Composable
fun PilihPengguna(pengguna: List<User>, terpilih: User?, onPilih: (User) -> Unit) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 4.dp),
    ) {
        items(pengguna, key = { it.id }) { u ->
            FilterChip(
                selected = u.id == terpilih?.id,
                onClick = { onPilih(u) },
                label = {
                    Column(Modifier.padding(vertical = 8.dp)) {
                        Text(u.nama, style = MaterialTheme.typography.titleSmall)
                        Text(namaPeran(u.peran), style = MaterialTheme.typography.labelSmall)
                    }
                },
                modifier = Modifier.heightIn(min = 56.dp),
            )
        }
    }
}

/**
 * Layar login PIN (T5.3, R25-AC1): daftar pengguna aktif + papan angka 4–6 digit.
 * Menggantikan LoginKerangkaScreen batch 1. Juga menangani "Buat PIN Owner" (T5.9) dan
 * tautan "Lupa PIN Owner?" (T5A.4).
 */
@Composable
fun LoginScreen(
    onMasuk: () -> Unit,
    onLupaPin: () -> Unit,
    vm: LoginViewModel = viewModel(factory = LoginViewModel.Factory),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(s.berhasil) {
        if (s.berhasil) {
            vm.berhasilDitangani()
            onMasuk()
        }
    }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                stringResource(
                    when (s.tahap) {
                        TahapLogin.PIN -> R.string.login_judul
                        TahapLogin.BUAT_PIN -> R.string.login_buat_pin_owner
                        TahapLogin.ULANGI_PIN -> R.string.login_ulangi_pin
                    }
                ),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            if (s.pengguna.isEmpty()) {
                Text(stringResource(R.string.login_tidak_ada_pengguna), style = MaterialTheme.typography.bodyLarge)
            } else {
                Text(stringResource(R.string.login_pilih_pengguna), style = MaterialTheme.typography.titleSmall)
                PilihPengguna(s.pengguna, s.terpilih, vm::pilih)
            }
            s.terpilih?.let { u ->
                Text(u.nama, style = MaterialTheme.typography.titleMedium)
                IndikatorPin(s.panjangPin)
                TeksPesan(s.pesan)
                PapanPin(
                    onAngka = vm::tekan,
                    onHapus = vm::hapus,
                    onOk = vm::ok,
                    okAktif = s.panjangPin >= 4,
                    aktif = !s.terkunci && !s.sedangProses,
                    teksOk = if (s.tahap == TahapLogin.PIN) R.string.masuk else R.string.lanjut,
                )
            }
            TombolTeks(R.string.login_lupa_pin_owner, onLupaPin)
        }
    }
}

/**
 * Layar kunci sesi (T5.5, R25-AC5) yang menutupi seluruh layar di atas NavHost. Keranjang dan
 * isian layar di bawahnya tidak hilang. "Ganti pengguna" mengakhiri sesi.
 */
@Composable
fun KunciSesiOverlay(
    namaPengguna: String,
    vm: KunciSesiViewModel = viewModel(factory = KunciSesiViewModel.Factory),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    // Tombol Kembali tidak boleh menjalankan navigasi di bawah layar kunci.
    androidx.activity.compose.BackHandler(enabled = true) {}
    androidx.compose.material3.Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                stringResource(R.string.sesi_terkunci_judul),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            Text(stringResource(R.string.sesi_terkunci_pesan, namaPengguna), style = MaterialTheme.typography.bodyLarge)
            IndikatorPin(s.panjangPin)
            TeksPesan(s.pesan)
            PapanPin(
                onAngka = vm::tekan,
                onHapus = vm::hapus,
                onOk = vm::ok,
                okAktif = s.panjangPin >= 4,
                aktif = !s.sedangProses,
                teksOk = R.string.buka,
            )
            TombolTeks(R.string.ganti_pengguna, vm::gantiPengguna)
        }
    }
}

/** Dialog sederhana berisi papan PIN (dipakai Buat ulang kode dan persetujuan). */
@Composable
fun DialogPin(
    judul: String,
    pesanAtas: String?,
    panjangPin: Int,
    pesan: Pesan?,
    sedangProses: Boolean,
    onAngka: (Char) -> Unit,
    onHapus: () -> Unit,
    onOk: () -> Unit,
    onBatal: () -> Unit,
    isiTambahan: @Composable () -> Unit = {},
) {
    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text(judul) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            ) {
                pesanAtas?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                isiTambahan()
                IndikatorPin(panjangPin)
                TeksPesan(pesan)
                PapanPin(onAngka, onHapus, onOk, okAktif = panjangPin >= 4, aktif = !sedangProses, teksOk = R.string.ok)
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onBatal) { Text(stringResource(R.string.batal)) } },
    )
}
