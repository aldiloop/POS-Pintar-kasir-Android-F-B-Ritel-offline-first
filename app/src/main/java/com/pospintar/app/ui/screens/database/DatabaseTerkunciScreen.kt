package com.pospintar.app.ui.screens.database

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.pospintar.app.R
import com.pospintar.app.ui.screens.DialogKetikKonfirmasi
import com.pospintar.app.ui.viewmodel.StartupViewModel

/**
 * Layar "Database tidak dapat dibuka di HP ini" (T3.10, R40-AC5). Tampil bila kunci database
 * tidak terbaca. Database tidak pernah dihapus diam-diam.
 *
 * - "Pulihkan dari file backup" → alur restore `.posbak` (T4A.10, [onPulihkan]).
 * - "Mulai dari kosong" → wajib ketik HAPUS; file lama dipindahkan, bukan dihapus.
 */
@Composable
fun DatabaseTerkunciScreen(
    onPulihkan: () -> Unit,
    onMulaiDariKosong: (String) -> Boolean,
) {
    var tampilKonfirmasi by rememberSaveable { mutableStateOf(false) }

    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Icon(
                    Icons.Filled.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(40.dp),
                )
                Text(
                    stringResource(R.string.db_terkunci_judul),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.semantics { heading() },
                )
                Text(stringResource(R.string.db_terkunci_pesan), style = MaterialTheme.typography.bodyLarge)
                Text(stringResource(R.string.db_terkunci_kode_pemulihan), style = MaterialTheme.typography.bodyMedium)
            }
            // Stitch: tombol tetap di bawah, isi di atas boleh digulir saat huruf besar.
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onPulihkan,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                ) { Text(stringResource(R.string.db_terkunci_pulihkan)) }
                OutlinedButton(
                    onClick = { tampilKonfirmasi = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                ) { Text(stringResource(R.string.db_terkunci_mulai_kosong)) }
            }
        }
    }

    if (tampilKonfirmasi) {
        DialogKetikKonfirmasi(
            judul = stringResource(R.string.db_terkunci_mulai_kosong),
            pesan = stringResource(R.string.db_terkunci_konfirmasi_pesan),
            kataKunci = StartupViewModel.KONFIRMASI_HAPUS,
            teksTombol = stringResource(R.string.db_terkunci_konfirmasi_tombol),
            onKonfirmasi = { isian -> if (onMulaiDariKosong(isian)) tampilKonfirmasi = false },
            onBatal = { tampilKonfirmasi = false },
        )
    }
}
