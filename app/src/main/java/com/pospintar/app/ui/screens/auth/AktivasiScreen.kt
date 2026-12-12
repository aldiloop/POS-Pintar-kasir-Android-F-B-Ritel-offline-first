package com.pospintar.app.ui.screens.auth

import androidx.compose.foundation.layout.Arrangement
import com.pospintar.app.ui.screens.KartuPos
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.ui.viewmodel.AktivasiViewModel

/**
 * Layar aktivasi (hanya flavor prod, sebelum onboarding/login).
 *
 * Pembeli mengirim Device ID di bawah ini ke Aldi; Aldi membalas kode aktivasi
 * 8 karakter yang hanya berlaku di HP ini. Setelah berhasil, status aktif disimpan
 * di DataStore — buka berikutnya langsung masuk tanpa aktivasi ulang. Bila data
 * aplikasi dihapus, aktivasi diulang dengan kode yang sama (Device ID tidak berubah).
 */
@Composable
fun AktivasiScreen(
    onSelesai: () -> Unit,
    vm: AktivasiViewModel = viewModel(factory = AktivasiViewModel.Factory),
) {
    val kode by vm.kode.collectAsStateWithLifecycle()
    val galat by vm.galat.collectAsStateWithLifecycle()
    val memproses by vm.memproses.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    var disalin by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.aktivasi_judul),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.aktivasi_penjelasan),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        KartuPos(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(R.string.aktivasi_device_id),
                    style = MaterialTheme.typography.labelLarge,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = vm.deviceId.ifBlank { "-" },
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(vm.deviceId))
                        disalin = true
                    },
                    enabled = vm.deviceId.isNotBlank(),
                ) {
                    Text(
                        stringResource(
                            if (disalin) R.string.aktivasi_disalin else R.string.aktivasi_salin_id,
                        ),
                    )
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(
            value = kode,
            onValueChange = vm::ubahKode,
            label = { Text(stringResource(R.string.aktivasi_kode)) },
            placeholder = { Text(stringResource(R.string.aktivasi_kode_contoh)) },
            singleLine = true,
            isError = galat,
            supportingText = if (galat) {
                { Text(stringResource(R.string.aktivasi_kode_salah)) }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                keyboardType = KeyboardType.Text,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { vm.aktifkan(onSelesai) },
            enabled = !memproses && kode.length >= 8 && vm.deviceId.isNotBlank(),
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) {
            Text(stringResource(R.string.aktivasi_tombol))
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.aktivasi_bantuan),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
