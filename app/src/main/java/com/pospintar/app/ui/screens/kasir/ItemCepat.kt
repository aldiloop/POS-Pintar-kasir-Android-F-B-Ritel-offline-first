package com.pospintar.app.ui.screens.kasir

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pospintar.app.R
import com.pospintar.app.ui.adaptif.AdaptiveSheetOrDialog
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Surface
import com.pospintar.app.data.repository.KeranjangUseCase

/** Chip kecil "+ Item Cepat" (R46-AC2). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChipItemCepat(onClick: () -> Unit, modifier: Modifier = Modifier) {
    AssistChip(
        onClick = onClick,
        label = { Text(stringResource(R.string.item_cepat_chip)) },
        leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) },
        modifier = modifier,
    )
}

/**
 * Isian item cepat / non-SKU (R46-AC2): nama, harga, qty. Tidak membuat produk di katalog.
 * Validasi akhir tetap di [KeranjangUseCase.tambahItemCepat].
 */
@Composable
fun DialogItemCepat(onSimpan: (nama: String, harga: Long, qty: Int) -> Unit, onBatal: () -> Unit) {
    var nama by rememberSaveable { mutableStateOf("") }
    var harga by rememberSaveable { mutableStateOf("") }
    var qty by rememberSaveable { mutableStateOf("1") }
    val hargaAngka = harga.toLongOrNull() ?: 0L
    val qtyAngka = qty.toIntOrNull() ?: 0
    val valid = nama.isNotBlank() && hargaAngka in 1..KeranjangUseCase.HARGA_CEPAT_MAKS &&
        qtyAngka in 1..KeranjangUseCase.QTY_CEPAT_MAKS
    // HP: bottom sheet; tablet: dialog maks 480 dp (R50-AC4).
    AdaptiveSheetOrDialog(onTutup = onBatal, judul = stringResource(R.string.item_cepat_judul)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    stringResource(R.string.item_cepat_keterangan),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = nama,
                    onValueChange = { nama = it.take(KeranjangUseCase.BATAS_NAMA_CEPAT) },
                    label = { Text(stringResource(R.string.item_cepat_nama)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = harga,
                    onValueChange = { harga = it.filter(Char::isDigit).take(9) },
                    label = { Text(stringResource(R.string.item_cepat_harga)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = qty,
                    onValueChange = { qty = it.filter(Char::isDigit).take(4) },
                    label = { Text(stringResource(R.string.item_cepat_qty)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onBatal, modifier = Modifier.weight(1f).heightIn(min = 56.dp)) {
                Text(stringResource(R.string.batal))
            }
            Button(
                onClick = { onSimpan(nama.trim(), hargaAngka, qtyAngka) },
                enabled = valid,
                modifier = Modifier.weight(1f).heightIn(min = 56.dp),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Text(stringResource(R.string.item_cepat_tambah))
            }
        }
    }
}
