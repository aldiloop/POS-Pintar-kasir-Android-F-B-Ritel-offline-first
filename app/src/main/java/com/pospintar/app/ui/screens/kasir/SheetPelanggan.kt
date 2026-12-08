package com.pospintar.app.ui.screens.kasir

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pospintar.app.R
import com.pospintar.app.data.Customer
import com.pospintar.app.ui.screens.crm.PersetujuanDataPelanggan
import kotlinx.coroutines.delay

/**
 * Bottom sheet pilih atau tambah pelanggan (R47-AC1, kasbon wajib pelanggan). Pencarian lokal
 * (nama/HP) dengan jeda ketik 300 ms; tambah pelanggan cukup nama + HP opsional + persetujuan
 * data (R49-AC1, tombol simpan aktif hanya setelah dicentang).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SheetPelanggan(
    cari: suspend (String) -> List<Customer>,
    onPilih: (Customer) -> Unit,
    onTambah: (nama: String, telepon: String) -> Unit,
    onTutup: () -> Unit,
) {
    var kata by remember { mutableStateOf("") }
    var hasil by remember { mutableStateOf<List<Customer>>(emptyList()) }
    var modeTambah by remember { mutableStateOf(false) }
    var nama by remember { mutableStateOf("") }
    var telepon by remember { mutableStateOf("") }
    var setuju by remember { mutableStateOf(false) }
    LaunchedEffect(kata) {
        if (kata.isNotBlank()) delay(300)
        hasil = cari(kata.trim())
    }
    ModalBottomSheet(onDismissRequest = onTutup) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.kasbon_pilih_pelanggan), style = MaterialTheme.typography.titleMedium)
            if (!modeTambah) {
                OutlinedTextField(
                    value = kata,
                    onValueChange = { kata = it.take(40) },
                    label = { Text(stringResource(R.string.kasbon_cari_pelanggan)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                hasil.take(8).forEach { c ->
                    Column(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onPilih(c) }.padding(vertical = 6.dp),
                    ) {
                        Text(c.nama, style = MaterialTheme.typography.bodyLarge)
                        c.telepon?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    }
                    HorizontalDivider()
                }
                if (hasil.isEmpty() && kata.isNotBlank()) {
                    Text(stringResource(R.string.kasbon_pelanggan_tidak_ada), style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = { modeTambah = true; nama = kata.trim() }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.kasbon_tambah_pelanggan))
                }
            } else {
                OutlinedTextField(
                    value = nama,
                    onValueChange = { nama = it.take(60) },
                    label = { Text(stringResource(R.string.kasbon_nama_pelanggan)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = telepon,
                    onValueChange = { v -> telepon = v.filter { it.isDigit() }.take(15) },
                    label = { Text(stringResource(R.string.kasbon_telepon_pelanggan)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(stringResource(R.string.kasbon_telepon_saran), style = MaterialTheme.typography.bodySmall)
                PersetujuanDataPelanggan(setuju = setuju, onUbah = { setuju = it })
                Button(
                    onClick = { onTambah(nama, telepon) },
                    enabled = nama.isNotBlank() && setuju,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.kasbon_simpan_pelanggan)) }
                TextButton(onClick = { modeTambah = false }) { Text(stringResource(R.string.kembali)) }
            }
        }
    }
}
