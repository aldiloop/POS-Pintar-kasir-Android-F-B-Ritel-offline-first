package com.pospintar.app.ui.screens.kasir

import androidx.compose.foundation.layout.Arrangement
import com.pospintar.app.ui.screens.ChipPilihan
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pospintar.app.R
import com.pospintar.app.ui.adaptif.AdaptiveSheetOrDialog
import com.pospintar.app.data.Product
import com.pospintar.app.util.PilihModifier
import com.pospintar.app.util.RupiahFormatter

/**
 * Bottom sheet pilihan modifier/topping saat produk diketuk di kasir (R48-AC1, mode F&B).
 * Harga per porsi = harga produk + Σ tambahan opsi terpilih.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SheetModifier(
    p: Product,
    muat: suspend () -> List<PilihModifier.Grup>,
    onTambah: (PilihModifier.Hasil?, Int) -> Unit,
    onTutup: () -> Unit,
) {
    var grup by remember { mutableStateOf<List<PilihModifier.Grup>?>(null) }
    var pilihan by remember { mutableStateOf<Map<String, Set<String>>>(emptyMap()) }
    var qty by remember { mutableIntStateOf(1) }
    LaunchedEffect(p.id) {
        val g = muat()
        grup = g
        // Grup wajib pilih-satu: pilihan pertama terpilih otomatis agar cukup 1 ketukan.
        pilihan = g.filter { it.wajib && it.maks <= 1 && it.opsi.isNotEmpty() }.associate { it.id to setOf(it.opsi.first().id) }
    }
    // HP: bottom sheet; tablet: dialog maks 480 dp (R50-AC4).
    AdaptiveSheetOrDialog(onTutup = onTutup, judul = p.nama, jarak = 10.dp) {
        val g = grup
        if (g == null) {
            CircularProgressIndicator()
        } else {
            g.forEach { grp ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            grp.nama + (if (grp.wajib) " *" else "") +
                                (if (grp.maks > 1) " " + stringResource(R.string.modifier_maks, grp.maks) else ""),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            grp.opsi.forEach { o ->
                                val dipilih = o.id in pilihan[grp.id].orEmpty()
                                ChipPilihan(
                                    selected = dipilih,
                                    onClick = { pilihan = pilihan + (grp.id to PilihModifier.ketuk(grp, pilihan[grp.id].orEmpty(), o.id)) },
                                    label = { Text(o.nama + if (o.harga > 0) " +" + RupiahFormatter.format(o.harga) else "") },
                                )
                            }
                        }
                    }
                }
            }
            val hasil = PilihModifier.ringkas(g, pilihan)
            val valid = PilihModifier.valid(g, pilihan)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(stringResource(R.string.item_cepat_qty), style = MaterialTheme.typography.titleSmall)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { if (qty > 1) qty-- }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(stringResource(R.string.tombol_kurang))
                        }
                        Text(qty.toString(), style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(onClick = { if (qty < 99) qty++ }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(stringResource(R.string.tombol_tambah))
                        }
                    }
                }
            }
            if (!valid) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                ) {
                    Text(
                        stringResource(R.string.modifier_wajib),
                        modifier = Modifier.padding(12.dp),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Button(
                onClick = { onTambah(hasil, qty) },
                enabled = valid,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) {
                Text(stringResource(R.string.modifier_tambah, RupiahFormatter.format((p.hargaJual + (hasil?.tambahan ?: 0)) * qty)))
            }
        }
    }
}
