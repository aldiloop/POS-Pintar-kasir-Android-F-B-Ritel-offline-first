package com.pospintar.app.ui.screens.laporan

import androidx.compose.foundation.layout.Arrangement
import com.pospintar.app.ui.screens.ChipPilihan
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.ui.screens.auth.KerangkaLayar
import com.pospintar.app.ui.viewmodel.LaporanPajakViewModel
import com.pospintar.app.util.RupiahFormatter
import com.pospintar.app.util.SimulasiPph

private fun namaBulan(b: Int): String = com.pospintar.app.util.TanggalFormatter.tanggal(java.time.LocalDate.of(2000, b, 1)).split(" ")[1]

/**
 * Kelola → Laporan Pajak (R49-AC1): perkiraan PPh Final UMKM 0,5% dengan progress batas
 * omzet bebas Rp500 juta (Orang Pribadi) dan disclaimer wajib.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LaporanPajakScreen(onKembali: () -> Unit, vm: LaporanPajakViewModel = viewModel(factory = LaporanPajakViewModel.Factory)) {
    val hasil by vm.hasil.collectAsStateWithLifecycle()
    val jenis by vm.jenis.collectAsStateWithLifecycle()
    val lain by vm.omzetLain.collectAsStateWithLifecycle()
    var isianLain by remember(lain) { mutableStateOf(if (lain > 0) lain.toString() else "") }

    KerangkaLayar(stringResource(R.string.pajak_judul), onKembali) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Column(Modifier.padding(18.dp)) {
                    Text(stringResource(R.string.pajak_tahun, vm.tahun), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.pajak_jenis_wp), style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChipPilihan(
                            selected = jenis == SimulasiPph.JenisWp.ORANG_PRIBADI, onClick = { vm.setJenis(SimulasiPph.JenisWp.ORANG_PRIBADI) },
                            label = { Text(stringResource(R.string.pajak_wp_op)) },
                        )
                        ChipPilihan(
                            selected = jenis == SimulasiPph.JenisWp.BADAN, onClick = { vm.setJenis(SimulasiPph.JenisWp.BADAN) },
                            label = { Text(stringResource(R.string.pajak_wp_badan)) },
                        )
                    }
                    OutlinedTextField(
                        value = isianLain,
                        onValueChange = { v ->
                            isianLain = v.filter { it.isDigit() }.take(13)
                            vm.setOmzetLain(isianLain.toLongOrNull() ?: 0L)
                        },
                        label = { Text(stringResource(R.string.pajak_omzet_lain)) },
                        prefix = { Text(stringResource(R.string.rp)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            val h = hasil
            if (h == null) {
                CircularProgressIndicator()
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(R.string.pajak_omzet_total), style = MaterialTheme.typography.titleMedium)
                        Text(RupiahFormatter.format(h.totalOmzet), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                        BarisPajak(stringResource(R.string.pajak_omzet_aplikasi), RupiahFormatter.format(h.omzetAplikasi))
                        BarisPajak(stringResource(R.string.pajak_omzet_lain_singkat), RupiahFormatter.format(h.omzetLain))
                        if (jenis == SimulasiPph.JenisWp.ORANG_PRIBADI) {
                            LinearProgressIndicator(
                                progress = { h.rasioBatas },
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                color = if (h.rasioBatas >= 1f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            )
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (h.bulanLewatBatas != null) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    h.bulanLewatBatas?.let { stringResource(R.string.pajak_batas_lewat, namaBulan(it)) }
                                        ?: stringResource(R.string.pajak_sisa_bebas, RupiahFormatter.format(h.sisaBebas)),
                                    modifier = Modifier.padding(12.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (h.bulanLewatBatas != null) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        } else {
                            Text(stringResource(R.string.pajak_badan_ket), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.pajak_perkiraan_total), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text(RupiahFormatter.format(h.totalPajak), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
                // Disclaimer wajib tepat di bawah angka (R49-AC1).
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                ) {
                    Text(
                        stringResource(R.string.pajak_disclaimer),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(16.dp),
                    )
                }
                Text(stringResource(R.string.pajak_per_bulan), style = MaterialTheme.typography.titleLarge)
                h.perBulan.forEach { b ->
                    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(namaBulan(b.bulan), style = MaterialTheme.typography.titleSmall)
                            BarisPajak(stringResource(R.string.pajak_omzet_bulan), RupiahFormatter.format(b.omzet))
                            BarisPajak(
                                stringResource(R.string.pajak_kolom_nilai),
                                if (b.pajak > 0) RupiahFormatter.format(b.pajak) else stringResource(R.string.pajak_nol),
                            )
                        }
                    }
                }
                Text(stringResource(R.string.pajak_cara_hitung), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun BarisPajak(kiri: String, kanan: String, tebal: Boolean = false) {
    Row(Modifier.fillMaxWidth()) {
        val gaya = if (tebal) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium
        Text(kiri, style = gaya, modifier = Modifier.weight(1f))
        Text(kanan, style = gaya)
    }
}
