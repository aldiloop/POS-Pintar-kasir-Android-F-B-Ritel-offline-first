package com.pospintar.app.ui.screens.backup

import androidx.activity.compose.rememberLauncherForActivityResult
import com.pospintar.app.ui.screens.KartuPos
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.ui.screens.auth.KerangkaLayar
import com.pospintar.app.ui.screens.auth.Pesan
import com.pospintar.app.ui.screens.auth.TeksPesan
import com.pospintar.app.ui.viewmodel.PaketBackupViewModel

/**
 * Kelola → Backup & Pindah HP (R49-AC3): paket `.posbackup` terenkripsi + pulihkan di HP baru.
 * Tidak ada unggahan otomatis: file disimpan ke lokasi pilihan pengguna lewat SAF.
 */
@Composable
fun PaketBackupScreen(
    onKembali: () -> Unit,
    onPulihkan: () -> Unit,
    onBackupBiasa: () -> Unit,
    vm: PaketBackupViewModel = viewModel(factory = PaketBackupViewModel.Factory),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    val simpan = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { vm.lokasiDipilih(it) }
    LaunchedEffect(s.mintaLokasi) {
        s.mintaLokasi?.let { vm.lokasiDitangani(); simpan.launch(it) }
    }
    KerangkaLayar(stringResource(R.string.paket_judul), onKembali) {
        KartuPos(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.paket_isi_judul), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.paket_isi), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.paket_privasi), style = MaterialTheme.typography.bodySmall)
            }
        }
        TeksPesan(s.pesan)
        if (s.sedangProses) CircularProgressIndicator()
        Button(onClick = vm::bukaDialog, enabled = !s.sedangProses, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
            Text(stringResource(R.string.paket_buat))
        }
        OutlinedButton(onClick = onPulihkan, enabled = !s.sedangProses, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(stringResource(R.string.paket_pulihkan))
        }
        Text(stringResource(R.string.paket_pulihkan_ket), style = MaterialTheme.typography.bodySmall)
        TextButton(onClick = onBackupBiasa) { Text(stringResource(R.string.paket_backup_biasa)) }
    }
    if (s.dialogPassword) DialogPasswordPaket(s.pesanDialog, vm::konfirmasiPassword, vm::tutupDialog)
}

@Composable
private fun DialogPasswordPaket(pesan: Pesan?, onOk: (CharArray, CharArray) -> Unit, onBatal: () -> Unit) {
    var pw by remember { mutableStateOf("") }
    var ulangi by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text(stringResource(R.string.paket_buat)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.backup_peringatan_password), style = MaterialTheme.typography.bodyMedium)
                listOf(pw to R.string.backup_password_label, ulangi to R.string.backup_password_ulangi).forEachIndexed { i, (nilai, label) ->
                    OutlinedTextField(
                        value = nilai,
                        onValueChange = { v -> if (i == 0) pw = v.take(129) else ulangi = v.take(129) },
                        label = { Text(stringResource(label)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Text(stringResource(R.string.backup_password_aturan), style = MaterialTheme.typography.bodySmall)
                TeksPesan(pesan)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val a = pw.toCharArray()
                    val b = ulangi.toCharArray()
                    pw = ""
                    ulangi = ""
                    onOk(a, b)
                },
                enabled = pw.isNotEmpty() && ulangi.isNotEmpty(),
            ) { Text(stringResource(R.string.paket_simpan_file)) }
        },
        dismissButton = { TextButton(onClick = onBatal) { Text(stringResource(R.string.batal)) } },
    )
}
