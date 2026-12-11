package com.pospintar.app.ui.screens.laporan

import androidx.compose.foundation.layout.Arrangement
import com.pospintar.app.ui.screens.ChipPilihan
import com.pospintar.app.ui.screens.KartuPos
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.pajak_tahun, vm.tahun), style = MaterialTheme.typography.titleMedium)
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
            val h = hasil
            if (h == null) {
                CircularProgressIndicator()
            } else {
                KartuPos(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        BarisPajak(stringResource(R.string.pajak_omzet_aplikasi), RupiahFormatter.format(h.omzetAplikasi))
                        BarisPajak(stringResource(R.string.pajak_omzet_lain_singkat), RupiahFormatter.format(h.omzetLain))
                        BarisPajak(stringResource(R.string.pajak_omzet_total), RupiahFormatter.format(h.totalOmzet), tebal = true)
                        if (jenis == SimulasiPph.JenisWp.ORANG_PRIBADI) {
                            LinearProgressIndicator(
                                progress = { h.rasioBatas },
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                color = if (h.rasioBatas >= 1f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                h.bulanLewatBatas?.let { stringResource(R.string.pajak_batas_lewat, namaBulan(it)) }
                                    ?: stringResource(R.string.pajak_sisa_bebas, RupiahFormatter.format(h.sisaBebas)),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        } else {
                            Text(stringResource(R.string.pajak_badan_ket), style = MaterialTheme.typography.bodySmall)
                        }
                        HorizontalDivider()
                        BarisPajak(stringResource(R.string.pajak_perkiraan_total), RupiahFormatter.format(h.totalPajak), tebal = true)
                    }
                }
                // Disclaimer wajib tepat di bawah angka (R49-AC1).
                KartuPos(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        stringResource(R.string.pajak_disclaimer),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp),
                    )
                }
                Text(stringResource(R.string.pajak_per_bulan), style = MaterialTheme.typography.titleSmall)
                BarisPajak(stringResource(R.string.pajak_kolom_bulan), stringResource(R.string.pajak_kolom_nilai))
                h.perBulan.forEach { b ->
                    BarisPajak(
                        namaBulan(b.bulan) + " • " + RupiahFormatter.format(b.omzet),
                        if (b.pajak > 0) RupiahFormatter.format(b.pajak) else stringResource(R.string.pajak_nol),
                    )
                }
                Text(stringResource(R.string.pajak_cara_hitung), style = MaterialTheme.typography.bodySmall)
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
