package com.pospintar.app.ui.screens.crm

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.pospintar.app.R

/**
 * Info tujuan pemrosesan data + centang persetujuan pelanggan (R49-AC1, UU PDP). Dipakai di
 * form tambah pelanggan (menu Pelanggan) dan sheet pelanggan kasir. Tanpa centang, tombol
 * simpan tidak aktif.
 */
@Composable
fun PersetujuanDataPelanggan(setuju: Boolean, onUbah: (Boolean) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.pelanggan_tujuan_data), style = MaterialTheme.typography.bodySmall)
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .toggleable(value = setuju, role = Role.Checkbox, onValueChange = onUbah),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = setuju, onCheckedChange = null)
            Text(stringResource(R.string.pelanggan_persetujuan), style = MaterialTheme.typography.bodyMedium)
        }
    }
}
