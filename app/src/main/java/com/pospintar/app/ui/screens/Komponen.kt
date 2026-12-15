package com.pospintar.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.unit.dp
import com.pospintar.app.R

/** Kartu pilihan tunggal bertarget sentuh besar (≥ 48 dp, R37-AC5). */
@Composable
fun KartuPilihan(
    judul: String,
    keterangan: String?,
    terpilih: Boolean,
    onPilih: () -> Unit,
    modifier: Modifier = Modifier,
) {
    KartuPos(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .selectable(selected = terpilih, onClick = onPilih, role = Role.RadioButton),
        colors = if (terpilih) {
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        } else {
            KartuPosDefaults.warna()
        },
        // Terpilih: garis hijau tegas (Stitch "selected tile"), bukan hanya beda warna isi.
        border = if (terpilih) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else KartuPosDefaults.garis(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(selected = terpilih, onClick = null)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(judul, style = MaterialTheme.typography.titleMedium)
                if (keterangan != null) {
                    Text(keterangan, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
fun LayarMemuat() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

/**
 * Dialog konfirmasi berbahaya yang mewajibkan mengetik kata tertentu (contoh RESET, HAPUS).
 * Tombol konfirmasi aktif hanya bila isian persis sama dengan [kataKunci].
 */
@Composable
fun DialogKetikKonfirmasi(
    judul: String,
    pesan: String,
    kataKunci: String,
    teksTombol: String,
    onKonfirmasi: (String) -> Unit,
    onBatal: () -> Unit,
) {
    var isian by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onBatal,
        icon = { Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
        title = { Text(judul) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(pesan)
                OutlinedTextField(
                    value = isian,
                    onValueChange = { isian = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.ketik_untuk_konfirmasi, kataKunci)) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onKonfirmasi(isian) },
                enabled = ketikanCocok(isian, kataKunci),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(teksTombol) }
        },
        dismissButton = {
            TextButton(onClick = onBatal) { Text(stringResource(R.string.batal)) }
        },
    )
}

/** Layar pesan sederhana dengan satu tombol, dipakai layar kerangka dan layar galat. */
@Composable
fun LayarPesan(
    judul: String,
    pesan: String,
    teksTombol: String?,
    onTombol: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(judul, style = MaterialTheme.typography.headlineSmall)
        Text(pesan, style = MaterialTheme.typography.bodyLarge)
        if (detail != null) {
            // vc6: detail galat teknis (class + pesan + Caused by) agar sebab di HP pengguna
            // bisa di-screenshot; scrollable + monospace agar rantai panjang tetap terbaca.
            val arahGulir = rememberScrollState()
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall
                    .copy(fontFamily = FontFamily.Monospace),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(max = 280.dp)
                    .verticalScroll(arahGulir),
            )
        }
        if (teksTombol != null) {
            androidx.compose.material3.Button(
                onClick = onTombol,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) { Text(teksTombol) }
        }
    }
}

/** Inisial avatar (Stitch terbaru Karyawan, Pelanggan): huruf pertama dua kata pertama, huruf besar. */
fun inisialNama(nama: String): String {
    val kata = nama.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (kata.isEmpty()) return "?"
    return kata.take(2).joinToString("") { it.first().uppercase() }
}

/** Tombol bahaya [DialogKetikKonfirmasi] aktif hanya bila isian persis sama dengan kata kunci. */
internal fun ketikanCocok(isian: String, kataKunci: String): Boolean = isian == kataKunci
