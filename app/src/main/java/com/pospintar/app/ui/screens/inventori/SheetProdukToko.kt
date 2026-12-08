package com.pospintar.app.ui.screens.inventori

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pospintar.app.R
import com.pospintar.app.data.Product
import com.pospintar.app.util.HargaGrosir
import com.pospintar.app.util.RupiahFormatter

private data class IsianTier(val minQty: String, val harga: String)

/**
 * Bottom sheet "Grosir & satuan" per produk (R47-AC2, mode Ritel saja): satuan dasar, satuan
 * besar (contoh 1 dus = 24 pcs), dan sampai 5 tier harga grosir per satuan dasar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SheetGrosir(
    p: Product,
    muatTier: suspend () -> List<HargaGrosir.Tier>,
    onSimpan: (satuanDasar: String?, satuanBesar: String?, isi: Int, hargaBesar: Long, tier: List<HargaGrosir.Tier>) -> Unit,
    onTutup: () -> Unit,
) {
    var satuan by remember { mutableStateOf(p.satuan ?: "") }
    var satuanBesar by remember { mutableStateOf(p.satuanBesar ?: "") }
    var isi by remember { mutableStateOf(if (p.isiSatuanBesar > 1) p.isiSatuanBesar.toString() else "") }
    var hargaBesar by remember { mutableStateOf(if (p.hargaSatuanBesar > 0) p.hargaSatuanBesar.toString() else "") }
    val tier = remember { mutableStateListOf<IsianTier>() }
    LaunchedEffect(p.id) {
        tier.clear()
        tier.addAll(muatTier().map { IsianTier(it.minQty.toString(), it.harga.toString()) })
    }
    val tierAngka = tier.mapNotNull { t -> t.minQty.toIntOrNull()?.let { m -> t.harga.toLongOrNull()?.let { HargaGrosir.Tier(m, it) } } }
    val isiAngka = isi.toIntOrNull() ?: 0
    val valid = tierAngka.size == tier.size && HargaGrosir.valid(p.hargaJual, tierAngka) && (isi.isEmpty() || isiAngka in 2..HargaGrosir.ISI_MAKS)
    val labelDasar = satuan.ifBlank { stringResource(R.string.grosir_satuan_default) }

    ModalBottomSheet(onDismissRequest = onTutup) {
        Column(
            Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.grosir_judul, p.nama), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.grosir_harga_dasar, RupiahFormatter.format(p.hargaJual), labelDasar), style = MaterialTheme.typography.bodyMedium)
            KolomTeks(satuan, { satuan = it.take(20) }, R.string.grosir_satuan_dasar)
            HorizontalDivider()
            Text(stringResource(R.string.grosir_satuan_besar_judul), style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) { KolomTeks(satuanBesar, { satuanBesar = it.take(20) }, R.string.grosir_nama_satuan_besar) }
                Column(Modifier.weight(1f)) { KolomAngka(isi, { isi = it.take(5) }, R.string.grosir_isi) }
            }
            KolomAngka(hargaBesar, { hargaBesar = it.take(10) }, R.string.grosir_harga_besar)
            if (isiAngka > 1) {
                Text(
                    stringResource(
                        R.string.grosir_contoh_besar, satuanBesar.ifBlank { "-" }, isiAngka, labelDasar,
                        RupiahFormatter.format(HargaGrosir.hargaSatuanBesar(p.hargaJual, isiAngka, hargaBesar.toLongOrNull() ?: 0)),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            HorizontalDivider()
            Text(stringResource(R.string.grosir_tier_judul), style = MaterialTheme.typography.titleSmall)
            Text(stringResource(R.string.grosir_tier_keterangan, labelDasar), style = MaterialTheme.typography.bodySmall)
            tier.forEachIndexed { i, t ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f)) { KolomAngka(t.minQty, { tier[i] = t.copy(minQty = it.take(5)) }, R.string.grosir_min_qty) }
                    Column(Modifier.weight(1f)) { KolomAngka(t.harga, { tier[i] = t.copy(harga = it.take(10)) }, R.string.grosir_harga_tier) }
                    TextButton(onClick = { tier.removeAt(i) }) { Text(stringResource(R.string.hapus)) }
                }
            }
            if (tier.size < HargaGrosir.TIER_MAKS) {
                TextButton(onClick = { tier.add(IsianTier("", "")) }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.grosir_tambah_tier))
                }
            }
            if (!valid) Text(stringResource(R.string.grosir_tidak_valid), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            Button(
                onClick = {
                    onSimpan(satuan, satuanBesar, if (isi.isEmpty()) 0 else isiAngka, hargaBesar.toLongOrNull() ?: 0, tierAngka)
                },
                enabled = valid,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.simpan)) }
        }
    }
}

/** Bottom sheet "Barang titipan (konsinyasi)" (R47-AC3): penitip + harga setor per unit. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SheetKonsinyasi(p: Product, onSimpan: (aktif: Boolean, penitip: String?, hargaSetor: Long) -> Unit, onTutup: () -> Unit) {
    var aktif by remember { mutableStateOf(p.isKonsinyasi) }
    var penitip by remember { mutableStateOf(p.namaPenitip ?: "") }
    var setor by remember { mutableStateOf(if (p.hpp > 0) p.hpp.toString() else "") }
    ModalBottomSheet(onDismissRequest = onTutup) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.konsinyasi_judul, p.nama), style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.konsinyasi_aktif), modifier = Modifier.weight(1f))
                Switch(checked = aktif, onCheckedChange = { aktif = it })
            }
            if (aktif) {
                KolomTeks(penitip, { penitip = it.take(40) }, R.string.konsinyasi_penitip)
                KolomAngka(setor, { setor = it.take(10) }, R.string.konsinyasi_harga_setor)
                Text(stringResource(R.string.konsinyasi_keterangan), style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = { onSimpan(aktif, penitip, setor.toLongOrNull() ?: 0) },
                enabled = !aktif || penitip.isNotBlank(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.simpan)) }
        }
    }
}

@Composable
private fun KolomTeks(nilai: String, onUbah: (String) -> Unit, label: Int) {
    OutlinedTextField(value = nilai, onValueChange = onUbah, label = { Text(stringResource(label)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun KolomAngka(nilai: String, onUbah: (String) -> Unit, label: Int) {
    OutlinedTextField(
        value = nilai,
        onValueChange = { v -> onUbah(v.filter { it.isDigit() }) },
        label = { Text(stringResource(label)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )
}
