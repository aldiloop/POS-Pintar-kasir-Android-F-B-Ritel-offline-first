package com.pospintar.app.ui.screens.kasir

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
    ModalBottomSheet(onDismissRequest = onTutup) {
        Column(
            Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(p.nama, style = MaterialTheme.typography.titleLarge)
            val g = grup
            if (g == null) {
                CircularProgressIndicator()
            } else {
            g.forEach { grp ->
                Text(
                    grp.nama + (if (grp.wajib) " *" else "") +
                        (if (grp.maks > 1) " " + stringResource(R.string.modifier_maks, grp.maks) else ""),
                    style = MaterialTheme.typography.titleSmall,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    grp.opsi.forEach { o ->
                        val dipilih = o.id in pilihan[grp.id].orEmpty()
                        FilterChip(
                            selected = dipilih,
                            onClick = { pilihan = pilihan + (grp.id to PilihModifier.ketuk(grp, pilihan[grp.id].orEmpty(), o.id)) },
                            label = { Text(o.nama + if (o.harga > 0) " +" + RupiahFormatter.format(o.harga) else "") },
                        )
                    }
                }
            }
            val hasil = PilihModifier.ringkas(g, pilihan)
            val valid = PilihModifier.valid(g, pilihan)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { if (qty > 1) qty-- }) { Text(stringResource(R.string.tombol_kurang)) }
                Text(qty.toString(), style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = { if (qty < 99) qty++ }) { Text(stringResource(R.string.tombol_tambah)) }
            }
            if (!valid) Text(stringResource(R.string.modifier_wajib), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            Button(
                onClick = { onTambah(hasil, qty) },
                enabled = valid,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            ) {
                Text(stringResource(R.string.modifier_tambah, RupiahFormatter.format((p.hargaJual + (hasil?.tambahan ?: 0)) * qty)))
            }
            }
        }
    }
}
