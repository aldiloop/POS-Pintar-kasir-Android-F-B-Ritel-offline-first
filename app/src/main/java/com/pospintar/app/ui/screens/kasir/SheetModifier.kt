package com.pospintar.app.ui.screens.kasir

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.RadioButton
import androidx.compose.ui.text.style.TextAlign
import com.pospintar.app.ui.screens.KartuPos
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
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
@OptIn(ExperimentalMaterial3Api::class)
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    stringResource(R.string.modifier_harga_dasar),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    RupiahFormatter.format(p.hargaJual),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            g.forEach { grp ->
                KartuPos(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(vertical = 8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                grp.nama + if (grp.wajib) " *" else "",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            val aturan = aturanGrupModifier(grp)
                            Text(
                                when (aturan) {
                                    AturanGrupModifier.WAJIB_SATU -> stringResource(R.string.modifier_wajib_pilih_satu)
                                    AturanGrupModifier.WAJIB_MAKS -> stringResource(R.string.modifier_wajib_maks, grp.maks)
                                    AturanGrupModifier.OPSIONAL_SATU -> stringResource(R.string.modifier_opsional)
                                    AturanGrupModifier.OPSIONAL_MAKS -> stringResource(R.string.modifier_opsional_maks, grp.maks)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (grp.wajib) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        grp.opsi.forEach { o ->
                            val dipilih = o.id in pilihan[grp.id].orEmpty()
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { pilihan = pilihan + (grp.id to PilihModifier.ketuk(grp, pilihan[grp.id].orEmpty(), o.id)) }
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (grp.maks <= 1) {
                                    RadioButton(selected = dipilih, onClick = null, modifier = Modifier.padding(8.dp))
                                } else {
                                    Checkbox(checked = dipilih, onCheckedChange = null, modifier = Modifier.padding(8.dp))
                                }
                                Text(o.nama, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    teksHargaOpsi(o.harga),
                                    modifier = Modifier.padding(end = 8.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
            val hasil = PilihModifier.ringkas(g, pilihan)
            val valid = PilihModifier.valid(g, pilihan)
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedIconButton(onClick = { if (qty > 1) qty-- }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.modifier_kurangi_jumlah))
                }
                Text(
                    qty.toString(),
                    modifier = Modifier.widthIn(min = 32.dp),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
                OutlinedIconButton(onClick = { if (qty < 99) qty++ }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.modifier_tambah_jumlah))
                }
                Button(
                    onClick = { onTambah(hasil, qty) },
                    enabled = valid,
                    modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                ) {
                    Text(stringResource(R.string.modifier_tambah, RupiahFormatter.format((p.hargaJual + (hasil?.tambahan ?: 0)) * qty)))
                }
            }
        }
    }
}

/** Aturan grup modifier untuk label kanan judul grup (Stitch: "Wajib pilih 1" / "Opsional"). */
internal enum class AturanGrupModifier { WAJIB_SATU, WAJIB_MAKS, OPSIONAL_SATU, OPSIONAL_MAKS }

internal fun aturanGrupModifier(g: PilihModifier.Grup): AturanGrupModifier = when {
    g.wajib && g.maks <= 1 -> AturanGrupModifier.WAJIB_SATU
    g.wajib -> AturanGrupModifier.WAJIB_MAKS
    g.maks <= 1 -> AturanGrupModifier.OPSIONAL_SATU
    else -> AturanGrupModifier.OPSIONAL_MAKS
}

/** Harga tambahan opsi rata kanan: "+Rp4.000"; opsi gratis tanpa angka. */
internal fun teksHargaOpsi(harga: Long): String = if (harga > 0) "+" + RupiahFormatter.format(harga) else ""
