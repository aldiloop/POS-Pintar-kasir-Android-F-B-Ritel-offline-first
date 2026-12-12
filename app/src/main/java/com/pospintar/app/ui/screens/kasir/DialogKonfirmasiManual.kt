package com.pospintar.app.ui.screens.kasir

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import com.pospintar.app.ui.screens.ChipPilihan
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pospintar.app.R
import com.pospintar.app.data.MetodeBayar
import com.pospintar.app.data.repository.ManualInput
import com.pospintar.app.data.repository.PaymentUseCase
import com.pospintar.app.ui.screens.auth.DialogPersetujuanManager
import com.pospintar.app.ui.adaptif.AdaptiveSheetOrDialog
import com.pospintar.app.util.RupiahFormatter

/** Label metode bayar (T13.1). */
fun metodeLabel(metode: MetodeBayar): Int = when (metode) {
    MetodeBayar.CASH -> R.string.metode_tunai
    MetodeBayar.CARD -> R.string.metode_kartu
    MetodeBayar.EWALLET -> R.string.metode_ewallet
    MetodeBayar.QRIS -> R.string.metode_qris
}

/**
 * Form konfirmasi manual (T13A.6, R39-AC7): nomor referensi (≥ 4 karakter), 4 digit
 * terakhir kartu/HP, alasan dari daftar (Lainnya → teks wajib). Tombol nonaktif sampai
 * lengkap; nomor kartu lengkap tidak pernah diminta. Bila total manual Order di atas
 * [batasManual], minta PIN Manager/Owner dulu (T13A.7, dialog T5.7).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DialogKonfirmasiManual(
    metode: MetodeBayar,
    jumlah: Long,
    batasManual: Long,
    totalManualSudahAda: Long,
    onKonfirmasi: (ManualInput, String?, String?) -> Unit,
    onBatal: () -> Unit,
) {
    var referensi by remember { mutableStateOf("") }
    var empatDigit by remember { mutableStateOf("") }
    var alasan by remember { mutableStateOf("") }
    var alasanLain by remember { mutableStateOf("") }
    var labelEwallet by remember { mutableStateOf("") }
    var tampilPin by remember { mutableStateOf(false) }

    val lengkap = referensi.trim().length >= 4 &&
        empatDigit.length == 4 && empatDigit.all { it.isDigit() } &&
        alasan in PaymentUseCase.ALASAN_MANUAL &&
        (alasan != "Lainnya" || alasanLain.trim().isNotEmpty()) &&
        (metode != MetodeBayar.EWALLET || labelEwallet.trim().isNotEmpty())
    val butuhPin = totalManualSudahAda + jumlah > batasManual
    val input = ManualInput(referensi.trim(), empatDigit, alasan, alasanLain.trim().ifEmpty { null })

    if (tampilPin) {
        DialogPersetujuanManager(
            alasan = stringResource(R.string.manual_butuh_manager),
            onDisetujui = { penyetuju ->
                onKonfirmasi(input, labelEwallet.trim().ifEmpty { null }, penyetuju.id)
            },
            onBatal = { tampilPin = false },
        )
        return
    }

    AdaptiveSheetOrDialog(
        onTutup = onBatal,
        judul = stringResource(R.string.manual_judul, stringResource(metodeLabel(metode))),
        jarak = 12.dp,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.manual_nominal_pembayaran), style = MaterialTheme.typography.labelLarge)
                Text(RupiahFormatter.format(jumlah), style = MaterialTheme.typography.headlineSmall)
            }
        }
        if (metode == MetodeBayar.QRIS) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.errorContainer,
            ) {
                Text(
                    stringResource(R.string.cek_mutasi_label),
                    modifier = Modifier.padding(14.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (metode == MetodeBayar.EWALLET) {
                    OutlinedTextField(
                        value = labelEwallet,
                        onValueChange = { labelEwallet = it.take(20) },
                        label = { Text(stringResource(R.string.manual_ewallet_nama)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedTextField(
                    value = referensi,
                    onValueChange = { referensi = it.take(30) },
                    label = { Text(stringResource(R.string.manual_referensi)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = empatDigit,
                    onValueChange = { empatDigit = it.filter { c -> c.isDigit() }.take(4) },
                    label = { Text(stringResource(R.string.manual_empat_digit)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(stringResource(R.string.manual_alasan), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (a in PaymentUseCase.ALASAN_MANUAL) {
                        ChipPilihan(selected = alasan == a, onClick = { alasan = a }, label = { Text(a) })
                    }
                }
                if (alasan == "Lainnya") {
                    OutlinedTextField(
                        value = alasanLain,
                        onValueChange = { alasanLain = it.take(60) },
                        label = { Text(stringResource(R.string.manual_alasan_lain)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        if (butuhPin) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.errorContainer,
            ) {
                Text(
                    stringResource(R.string.manual_pinjaman_pin, RupiahFormatter.format(batasManual)),
                    modifier = Modifier.padding(14.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onBatal, modifier = Modifier.weight(1f).heightIn(min = 52.dp)) {
                Text(stringResource(R.string.batal))
            }
            Button(
                onClick = { if (butuhPin) tampilPin = true else onKonfirmasi(input, labelEwallet.trim().ifEmpty { null }, null) },
                enabled = lengkap,
                modifier = Modifier.weight(1f).heightIn(min = 52.dp),
            ) { Text(stringResource(R.string.manual_konfirmasi)) }
        }
    }
}
