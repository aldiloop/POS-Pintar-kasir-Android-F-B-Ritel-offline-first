package com.pospintar.app.ui.screens.kasir

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
        Column(
            Modifier.fillMaxWidth().heightIn(max = 720.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(if (modeTambah) R.string.kasbon_pelanggan_baru else R.string.kasbon_pilih_pelanggan),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.headlineSmall,
                )
                IconButton(onClick = onTutup) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.tutup))
                }
            }
            if (!modeTambah) {
                OutlinedTextField(
                    value = kata,
                    onValueChange = { kata = it.take(40) },
                    label = { Text(stringResource(R.string.kasbon_cari_pelanggan)) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                hasil.take(8).forEach { c ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { onPilih(c) },
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(modifier = Modifier.size(44.dp), shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        c.nama.firstOrNull()?.uppercase() ?: "?",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(c.nama, style = MaterialTheme.typography.titleMedium)
                                c.telepon?.let {
                                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                if (hasil.isEmpty() && kata.isNotBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Text(
                            stringResource(R.string.kasbon_pelanggan_tidak_ada),
                            modifier = Modifier.padding(20.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Button(
                    onClick = { modeTambah = true; nama = kata.trim() },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Text(stringResource(R.string.kasbon_tambah_pelanggan))
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        ) { Text(stringResource(R.string.kasbon_simpan_dan_pilih)) }
                        TextButton(onClick = { modeTambah = false }, modifier = Modifier.align(Alignment.End)) {
                            Text(stringResource(R.string.batal))
                        }
                    }
                }
            }
        }
    }
}
