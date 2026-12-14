package com.pospintar.app.ui.screens.kasir

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material.icons.filled.Info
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
            prefix = { Text(stringResource(R.string.item_cepat_awalan_rp)) },
            singleLine = true,
            textStyle = MaterialTheme.typography.headlineSmall.copy(textAlign = TextAlign.End),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                stringResource(R.string.item_cepat_qty),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
            )
            OutlinedIconButton(onClick = { qty = ubahQtyItemCepat(qty, -1) }, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.modifier_kurangi_jumlah))
            }
            OutlinedTextField(
                value = qty,
                onValueChange = { qty = it.filter(Char::isDigit).take(4) },
                singleLine = true,
                textStyle = MaterialTheme.typography.titleMedium.copy(textAlign = TextAlign.Center),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.width(88.dp),
            )
            OutlinedIconButton(onClick = { qty = ubahQtyItemCepat(qty, 1) }, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.modifier_tambah_jumlah))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                stringResource(R.string.item_cepat_keterangan),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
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


/** Tombol ?/+ jumlah item cepat: tetap dalam 1..[KeranjangUseCase.QTY_CEPAT_MAKS]; isian kosong dianggap 1. */
internal fun ubahQtyItemCepat(qty: String, langkah: Int): String =
    ((qty.toIntOrNull() ?: 1) + langkah).coerceIn(1, KeranjangUseCase.QTY_CEPAT_MAKS).toString()
