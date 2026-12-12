package com.pospintar.app.ui.screens.onboarding

import androidx.compose.foundation.layout.Arrangement
import com.pospintar.app.ui.screens.KartuPos
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.ui.screens.auth.SimpanKodePemulihan
import com.pospintar.app.ui.viewmodel.KeamananViewModel

/**
 * Layar keamanan satu kali setelah langkah 3 onboarding (T2.9, R2-AC1). Bukan langkah onboarding.
 *
 * - Peringatan kunci database (R40-AC6) dengan centang "Saya mengerti" yang wajib.
 * - "Simpan Kode Pemulihan" (R41, T5A.3) di slot [slotKodePemulihan]: wajib ketik ulang 4 karakter
 *   terakhir kode sebelum Lanjut.
 */
@Composable
fun KeamananScreen(
    onLanjut: () -> Unit,
    vm: KeamananViewModel = viewModel(factory = KeamananViewModel.Factory),
    slotKodePemulihan: @Composable () -> Unit = { SlotKodePemulihan(vm) },
) {
    val dimengerti by vm.dimengerti.collectAsStateWithLifecycle()
    val kodeDisimpan by vm.kodeDisimpan.collectAsStateWithLifecycle()

    Scaffold(
        bottomBar = {
            Button(
                onClick = { vm.selesai(onLanjut) },
                enabled = dimengerti && kodeDisimpan,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.lanjut)) }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                stringResource(R.string.keamanan_judul),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )

            slotKodePemulihan()

            KartuPos(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                ),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.keamanan_kunci_judul), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.keamanan_peringatan_kunci_db), style = MaterialTheme.typography.bodyLarge)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(value = dimengerti, onValueChange = vm::ubahDimengerti, role = Role.Checkbox),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = dimengerti, onCheckedChange = null)
                Spacer(Modifier.width(12.dp))
                Text(stringResource(R.string.keamanan_saya_mengerti), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

/** Slot "Simpan Kode Pemulihan" (T5A.3): kode tampil sekali, lalu diganti tanda sudah disimpan. */
@Composable
fun SlotKodePemulihan(vm: KeamananViewModel) {
    val kode by vm.kode.tampil.collectAsStateWithLifecycle()
    val disimpan by vm.kodeDisimpan.collectAsStateWithLifecycle()
    val galat by vm.galat.collectAsStateWithLifecycle()
    when {
        disimpan -> OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.kode_pemulihan_judul), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.kode_pemulihan_baru_tersimpan), style = MaterialTheme.typography.bodyMedium)
            }
        }
        galat -> OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.kode_pemulihan_gagal), style = MaterialTheme.typography.bodyMedium)
                Button(onClick = vm::buatKode, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.coba_lagi))
                }
            }
        }
        else -> SimpanKodePemulihan(kode = kode, onCocokkan = vm::cocokkanKode)
    }
}
