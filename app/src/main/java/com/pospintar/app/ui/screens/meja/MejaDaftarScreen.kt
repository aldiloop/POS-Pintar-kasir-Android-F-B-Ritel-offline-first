package com.pospintar.app.ui.screens.meja

import androidx.compose.foundation.layout.Arrangement
import com.pospintar.app.ui.screens.KartuPosDefaults
import com.pospintar.app.ui.screens.KartuPos
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.data.StatusMeja
import com.pospintar.app.data.dao.RingkasanMeja
import com.pospintar.app.ui.viewmodel.MejaDaftarViewModel
import com.pospintar.app.util.RupiahFormatter
import kotlinx.coroutines.delay

/**
 * Daftar meja F&B (pengganti grid meja di Beranda yang dihapus). Dibuka dari lembar
 * Lainnya → Meja saat mode F&B. Mengetuk meja membuka bill-nya.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MejaDaftarScreen(
    onKembali: () -> Unit,
    onMeja: (String) -> Unit,
    vm: MejaDaftarViewModel = viewModel(factory = MejaDaftarViewModel.Factory),
) {
    val ringkasan by vm.ringkasanMeja.collectAsStateWithLifecycle()
    var sekarang by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            sekarang = System.currentTimeMillis()
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.meja_judul)) },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                    }
                },
            )
        },
    ) { padding ->
        GridMeja(ringkasan, Modifier.padding(padding), sekarang, onMeja)
    }
}

@Composable
private fun GridMeja(
    ringkasan: List<RingkasanMeja>,
    modifier: Modifier,
    sekarang: Long,
    onMeja: (String) -> Unit,
) {
    if (ringkasan.isEmpty()) {
        Text(
            stringResource(R.string.beranda_meja_kosong),
            modifier = modifier.padding(24.dp),
        )
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 120.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(ringkasan, key = { it.mejaId }) { m ->
            val terisi = m.status == StatusMeja.OCCUPIED
            KartuPos(
                onClick = { onMeja(m.mejaId) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 88.dp),
                colors = if (terisi) {
                    CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                } else {
                    KartuPosDefaults.warna()
                },
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(m.nama, style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(if (terisi) R.string.meja_terisi else R.string.meja_kosong),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (terisi) {
                        Text(RupiahFormatter.format(m.total), style = MaterialTheme.typography.bodyMedium)
                        m.dibukaPada?.let { dibuka ->
                            Text(durasiMeja(sekarang - dibuka), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

private fun durasiMeja(ms: Long): String {
    val menit = (ms / 60_000).toInt().coerceAtLeast(0)
    return if (menit < 60) "$menit mnt" else "${menit / 60} jam ${menit % 60} mnt"
}
