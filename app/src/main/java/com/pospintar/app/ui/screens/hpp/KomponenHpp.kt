package com.pospintar.app.ui.screens.hpp

import androidx.compose.foundation.Canvas
import com.pospintar.app.ui.screens.ChipPilihan
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pospintar.app.R
import com.pospintar.app.data.BahanBaku
import com.pospintar.app.data.faktorKonversiEfektif
import com.pospintar.app.data.satuanBeliEfektif
import com.pospintar.app.util.RupiahFormatter
import com.pospintar.app.util.bulatGenap
import com.pospintar.app.util.formatJumlah
import com.pospintar.app.util.formatPersen
import com.pospintar.app.util.parseJumlahDesimal

/** Satuan beli yang umum (tinggal ketuk). Nama satuan bukan teks terjemahan. */
internal val SATUAN_BELI = listOf("kg", "gram", "liter", "ml", "pcs", "butir", "pack", "dus", "ikat", "botol")

/** Satuan pakai di resep yang umum. */
internal val SATUAN_PAKAI = listOf("gram", "ml", "pcs", "butir", "sdm", "sdt", "lembar", "siung", "kg", "liter")

/** Konversi pasti antar satuan (1 [beli] = N [pakai]); null = tidak diketahui, tanya pengguna. */
internal fun konversiStandar(beli: String, pakai: String): Double? {
    val b = beli.trim().lowercase()
    val p = pakai.trim().lowercase()
    if (b.isEmpty() || p.isEmpty()) return null
    if (b == p) return 1.0
    return when (b to p) {
        "kg" to "gram" -> 1000.0
        "liter" to "ml" -> 1000.0
        "gram" to "kg" -> 0.001
        "ml" to "liter" -> 0.001
        else -> null
    }
}

/** Saran satuan pakai saat satuan beli dipilih (kg → gram, liter → ml, dus → pcs, …). */
internal fun saranSatuanPakai(beli: String): String = when (beli.trim().lowercase()) {
    "kg", "gram" -> "gram"
    "liter", "ml", "botol" -> "ml"
    "butir" -> "butir"
    else -> "pcs"
}

/** Deretan chip pilihan tunggal (ketuk untuk memilih). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun <T> BarisChip(
    pilihan: List<T>,
    terpilih: T?,
    label: @Composable (T) -> String,
    onPilih: (T) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        pilihan.forEach { p ->
            ChipPilihan(
                selected = p == terpilih,
                onClick = { onPilih(p) },
                label = { Text(label(p)) },
            )
        }
    }
}

/** Pilih satuan lewat chip; "Lainnya" membuka kolom ketik untuk satuan di luar daftar. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PilihSatuan(
    judul: String,
    pilihan: List<String>,
    nilai: String,
    onUbah: (String) -> Unit,
) {
    val diDaftar = pilihan.any { it.equals(nilai.trim(), ignoreCase = true) }
    var pilihLainnya by remember { mutableStateOf(false) }
    // Kolom ketik tampil bila "Lainnya" diketuk, atau nilainya memang di luar daftar.
    val ketikSendiri = !diDaftar && (pilihLainnya || nilai.isNotBlank())
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(judul, style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            pilihan.forEach { s ->
                ChipPilihan(
                    selected = !ketikSendiri && s.equals(nilai.trim(), ignoreCase = true),
                    onClick = { pilihLainnya = false; onUbah(s) },
                    label = { Text(s) },
                )
            }
            ChipPilihan(
                selected = ketikSendiri,
                onClick = { pilihLainnya = true; if (diDaftar) onUbah("") },
                label = { Text(stringResource(R.string.bahan_satuan_lain)) },
            )
        }
        if (ketikSendiri) {
            OutlinedTextField(
                value = nilai,
                onValueChange = onUbah,
                label = { Text(stringResource(R.string.bahan_satuan_ketik)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Filter input angka desimal (koma/titik). */
internal fun saringDesimal(teks: String): String = teks.filter { it.isDigit() || it == ',' || it == '.' }

/**
 * Form tambah/ubah bahan baku, versi ketuk-pilih: satuan beli & pakai lewat chip,
 * konversi kg→gram / liter→ml otomatis, harga diisi per satuan BELI (seperti di
 * nota belanja) lalu aplikasi menghitung harga per satuan pakai. Stok juga diisi
 * dalam satuan beli. Di database tetap: harga per satuan pakai + stok satuan pakai.
 */
@Composable
internal fun DialogBahan(
    ada: BahanBaku?,
    onSimpan: (String, String, String, Double, Long, Double, Double) -> Unit,
    onBatal: () -> Unit,
) {
    val faktorAwal = ada?.faktorKonversiEfektif ?: 1.0
    var nama by remember { mutableStateOf(ada?.nama ?: "") }
    var satuanBeli by remember { mutableStateOf(ada?.satuanBeliEfektif ?: "kg") }
    var satuan by remember { mutableStateOf(ada?.satuan ?: "gram") }
    var faktorKetik by remember { mutableStateOf(ada?.let { formatJumlah(faktorAwal) } ?: "") }
    var hargaBeli by remember {
        mutableStateOf(ada?.let { bulatGenap(it.hargaPerSatuan * faktorAwal).toString() } ?: "")
    }
    var stok by remember { mutableStateOf(ada?.let { formatJumlah(it.stok / faktorAwal) } ?: "") }
    var stokMin by remember { mutableStateOf(ada?.let { formatJumlah(it.stokMinimum / faktorAwal) } ?: "") }

    val faktorPasti = konversiStandar(satuanBeli, satuan)
    val faktor = faktorPasti ?: parseJumlahDesimal(faktorKetik)
    val hargaBeliVal = hargaBeli.toLongOrNull()
    val hargaPakai = if (faktor != null && hargaBeliVal != null) bulatGenap(hargaBeliVal / faktor) else null
    val stokPakai = (parseJumlahDesimal(stok) ?: 0.0) * (faktor ?: 1.0)
    val stokMinPakai = (parseJumlahDesimal(stokMin) ?: 0.0) * (faktor ?: 1.0)
    val satuanBeliT = satuanBeli.trim()
    val satuanT = satuan.trim()
    val bisaSimpan = nama.isNotBlank() && satuanBeliT.isNotEmpty() && satuanT.isNotEmpty() &&
        faktor != null && hargaPakai != null

    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text(stringResource(if (ada == null) R.string.bahan_tambah else R.string.bahan_edit_judul)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = nama,
                    onValueChange = { nama = it },
                    label = { Text(stringResource(R.string.bahan_nama)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                PilihSatuan(
                    judul = stringResource(R.string.bahan_beli_dalam),
                    pilihan = SATUAN_BELI,
                    nilai = satuanBeli,
                    onUbah = { baru ->
                        satuanBeli = baru
                        if (baru in SATUAN_BELI) satuan = saranSatuanPakai(baru)
                    },
                )
                PilihSatuan(
                    judul = stringResource(R.string.bahan_pakai_dalam),
                    pilihan = SATUAN_PAKAI,
                    nilai = satuan,
                    onUbah = { satuan = it },
                )
                if (satuanBeliT.isNotEmpty() && satuanT.isNotEmpty()) {
                    if (faktorPasti != null) {
                        if (faktorPasti != 1.0) {
                            Text(
                                stringResource(R.string.bahan_konversi_otomatis, satuanBeliT, formatJumlah(faktorPasti), satuanT),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    } else {
                        OutlinedTextField(
                            value = faktorKetik,
                            onValueChange = { faktorKetik = saringDesimal(it) },
                            label = { Text(stringResource(R.string.bahan_isi_per, satuanBeliT, satuanT)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                OutlinedTextField(
                    value = hargaBeli,
                    onValueChange = { hargaBeli = it.filter(Char::isDigit) },
                    label = { Text(stringResource(R.string.bahan_harga_beli, satuanBeliT)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    supportingText = if (hargaPakai != null && faktor != 1.0) {
                        { Text(stringResource(R.string.bahan_harga_hasil, RupiahFormatter.format(hargaPakai), satuanT)) }
                    } else null,
                )
                OutlinedTextField(
                    value = stok,
                    onValueChange = { stok = saringDesimal(it) },
                    label = { Text(stringResource(R.string.bahan_stok_dalam, satuanBeliT)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    supportingText = if (stokPakai > 0 && faktor != 1.0) {
                        { Text(stringResource(R.string.bahan_stok_hasil, formatJumlah(stokPakai), satuanT)) }
                    } else null,
                )
                OutlinedTextField(
                    value = stokMin,
                    onValueChange = { stokMin = saringDesimal(it) },
                    label = { Text(stringResource(R.string.bahan_stok_min_dalam, satuanBeliT)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSimpan(
                        nama, satuanT, satuanBeliT, faktor ?: 1.0, hargaPakai ?: -1,
                        stokPakai, stokMinPakai,
                    )
                },
                enabled = bisaSimpan,
            ) { Text(stringResource(R.string.simpan)) }
        },
        dismissButton = {
            TextButton(onClick = onBatal) { Text(stringResource(R.string.batal)) }
        },
    )
}

/** Jumlah cepat untuk ditambahkan ke resep, sesuai jenis satuan. */
private fun jumlahCepat(satuan: String): List<Double> = when (satuan.trim().lowercase()) {
    "gram", "ml" -> listOf(5.0, 10.0, 25.0, 50.0, 100.0, 250.0, 500.0, 1000.0)
    "kg", "liter" -> listOf(0.25, 0.5, 1.0, 2.0, 5.0)
    else -> listOf(1.0, 2.0, 3.0, 4.0, 5.0, 10.0)
}

/** Dialog jumlah bahan saat chip bahan diketuk: chip jumlah cepat + kolom ketik. */
@Composable
internal fun DialogJumlahBahan(
    bahan: BahanBaku,
    onTambah: (Double) -> Unit,
    onBatal: () -> Unit,
) {
    var qty by remember { mutableStateOf("") }
    val qtyVal = parseJumlahDesimal(qty)
    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text(stringResource(R.string.hpp_jumlah_bahan_judul, bahan.nama)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                BarisChip(
                    pilihan = jumlahCepat(bahan.satuan),
                    terpilih = qtyVal,
                    label = { formatJumlah(it) + " " + bahan.satuan },
                    onPilih = { qty = formatJumlah(it) },
                )
                OutlinedTextField(
                    value = qty,
                    onValueChange = { qty = saringDesimal(it) },
                    label = { Text(stringResource(R.string.hpp_jumlah_bahan_label, bahan.satuan)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    RupiahFormatter.format(bahan.hargaPerSatuan) + " / " + bahan.satuan +
                        (qtyVal?.let { "  →  " + stringResource(R.string.hpp_subtotal, RupiahFormatter.format(bulatGenap(it * bahan.hargaPerSatuan))) } ?: ""),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { qtyVal?.let(onTambah) }, enabled = qtyVal != null) {
                Text(stringResource(R.string.hpp_tambah))
            }
        },
        dismissButton = {
            TextButton(onClick = onBatal) { Text(stringResource(R.string.batal)) }
        },
    )
}

/**
 * Donat analisa margin: porsi HPP vs untung terhadap harga jual (seperti
 * spreadsheet HPP). Persen di tengah = margin (untung ÷ harga jual).
 */
@Composable
internal fun DonatMargin(hpp: Long, hargaJual: Long) {
    val warnaHpp = MaterialTheme.colorScheme.secondary
    val warnaUntung = MaterialTheme.colorScheme.primary
    val warnaRugi = MaterialTheme.colorScheme.error
    val untung = hargaJual - hpp
    val rugi = untung < 0
    val bagianHpp = if (hargaJual > 0) (hpp.toFloat() / hargaJual).coerceIn(0f, 1f) else 1f
    val margin = if (hargaJual > 0) untung.toDouble() / hargaJual * 100.0 else 0.0
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(Modifier.size(132.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(132.dp)) {
                val tebal = 26.dp.toPx()
                val inset = tebal / 2
                val ukuran = Size(size.width - tebal, size.height - tebal)
                val pojok = Offset(inset, inset)
                if (rugi) {
                    drawArc(warnaRugi, -90f, 360f, false, pojok, ukuran, style = Stroke(tebal))
                } else {
                    val sudutHpp = 360f * bagianHpp
                    drawArc(warnaHpp, -90f, sudutHpp, false, pojok, ukuran, style = Stroke(tebal))
                    drawArc(warnaUntung, -90f + sudutHpp, 360f - sudutHpp, false, pojok, ukuran, style = Stroke(tebal))
                }
            }
            Text(
                formatPersen(margin),
                style = MaterialTheme.typography.titleLarge,
                color = if (rugi) warnaRugi else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Legenda(warnaHpp, stringResource(R.string.hpp_legend_hpp, formatPersen(bagianHpp * 100.0)))
            if (rugi) {
                Legenda(warnaRugi, stringResource(R.string.hpp_legend_rugi, RupiahFormatter.format(-untung)))
            } else {
                Legenda(warnaUntung, stringResource(R.string.hpp_legend_untung, formatPersen(margin)))
            }
        }
    }
}

@Composable
private fun Legenda(warna: Color, teks: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(12.dp).background(warna, CircleShape))
        Text(teks, style = MaterialTheme.typography.bodyMedium)
    }
}

/** Grafik batang sederhana: HPP vs harga jual per porsi. */
@Composable
internal fun GrafikHppVsHarga(hpp: Long, hargaJual: Long) {
    val maks = maxOf(hpp, hargaJual, 1L).toFloat()
    val tinggiMaks = 120.dp
    Row(
        modifier = Modifier.fillMaxWidth().height(tinggiMaks + 48.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom,
    ) {
        Batang(stringResource(R.string.hpp_hpp_judul), hpp, hpp / maks, MaterialTheme.colorScheme.secondary, tinggiMaks)
        Batang(stringResource(R.string.hpp_ringkasan_harga_jual), hargaJual, hargaJual / maks, MaterialTheme.colorScheme.primary, tinggiMaks)
    }
}

@Composable
private fun Batang(label: String, nilai: Long, rasio: Float, warna: Color, tinggiMaks: androidx.compose.ui.unit.Dp) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(RupiahFormatter.format(nilai), style = MaterialTheme.typography.labelLarge)
        Box(Modifier.width(56.dp).height(tinggiMaks * rasio.coerceIn(0.02f, 1f)).background(warna))
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}
