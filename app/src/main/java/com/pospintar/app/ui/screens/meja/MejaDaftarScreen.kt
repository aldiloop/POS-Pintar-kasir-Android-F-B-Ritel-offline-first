package com.pospintar.app.ui.screens.meja

import androidx.compose.foundation.layout.Arrangement
import com.pospintar.app.ui.screens.KartuPosDefaults
import com.pospintar.app.ui.screens.KartuPos
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
                title = {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(stringResource(R.string.meja_daftar_judul), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.meja_daftar_bantuan),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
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
    Column(modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LegendaStatusMeja(
                label = stringResource(R.string.meja_kosong),
                warna = MaterialTheme.colorScheme.surfaceVariant,
                warnaTeks = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LegendaStatusMeja(
                label = stringResource(R.string.meja_terisi_label),
                warna = MaterialTheme.colorScheme.primaryContainer,
                warnaTeks = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        if (ringkasan.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(R.string.beranda_meja_kosong),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(ringkasan, key = { it.mejaId }) { m ->
                    val terisi = m.status == StatusMeja.OCCUPIED
                    KartuPos(
                        onClick = { onMeja(m.mejaId) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 132.dp),
                        colors = if (terisi) {
                            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        } else {
                            KartuPosDefaults.warna()
                        },
                    ) {
                        Column(
                            Modifier.fillMaxSize().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    m.nama,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (terisi) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                ) {
                                    Text(
                                        stringResource(if (terisi) R.string.meja_terisi_label else R.string.meja_kosong),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (terisi) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (terisi) {
                                Text(
                                    RupiahFormatter.format(m.total),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                m.dibukaPada?.let { dibuka ->
                                    Text(
                                        durasiMeja(sekarang - dibuka),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendaStatusMeja(label: String, warna: androidx.compose.ui.graphics.Color, warnaTeks: androidx.compose.ui.graphics.Color) {
    Surface(
        shape = RoundedCornerShape(50),
        color = warna,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(modifier = Modifier.size(8.dp), shape = CircleShape, color = warnaTeks) {}
            Text(label, style = MaterialTheme.typography.labelMedium, color = warnaTeks)
        }
    }
}

private fun durasiMeja(ms: Long): String {
    val menit = (ms / 60_000).toInt().coerceAtLeast(0)
    return if (menit < 60) "$menit mnt" else "${menit / 60} jam ${menit % 60} mnt"
}
