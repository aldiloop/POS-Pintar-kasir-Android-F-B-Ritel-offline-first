package com.pospintar.app.ui.screens.auth

import android.app.Activity
import com.pospintar.app.ui.screens.KartuPos
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.view.WindowManager
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pospintar.app.R

/**
 * Pesan UI dari ViewModel: id string + argumen opsional (tanpa teks hardcode, R3-AC1).
 * [arg] berupa [List] dipakai untuk string dengan lebih dari satu argumen (%1$s, %2$s, ...).
 */
data class Pesan(@StringRes val id: Int, val arg: Any? = null, val galat: Boolean = true)

@Composable
fun teksPesan(p: Pesan): String = when (val a = p.arg) {
    null -> stringResource(p.id)
    is List<*> -> stringResource(p.id, *a.map { it ?: "" }.toTypedArray())
    else -> stringResource(p.id, a)
}

/** Pesan "coba lagi dalam ..." untuk penguncian. */
fun pesanTerkunci(sisaMs: Long): Pesan {
    val detik = ((sisaMs + 999) / 1000).coerceAtLeast(1)
    return when {
        detik < 60 -> Pesan(R.string.terkunci_detik, detik.toInt())
        detik < 3600 -> Pesan(R.string.terkunci_menit, ((detik + 59) / 60).toInt())
        else -> Pesan(R.string.terkunci_jam, ((detik + 3599) / 3600).toInt())
    }
}

/**
 * Pasang `FLAG_SECURE` selama composable ini tampil (R41-AC2): kode tidak terekam di daftar
 * aplikasi terbaru atau tangkapan layar.
 */
@Composable
fun LayarAman() {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val window = context.cariActivity()?.window
        if (window != null) PenghitungLayarAman.pasang(window)
        onDispose { if (window != null) PenghitungLayarAman.lepas(window) }
    }
}

/** Hitungan pemakai FLAG_SECURE per window agar layar aman bersarang tidak saling melepas. */
private object PenghitungLayarAman {
    private val hitungan = java.util.WeakHashMap<android.view.Window, Int>()

    fun pasang(w: android.view.Window) {
        val n = (hitungan[w] ?: 0) + 1
        hitungan[w] = n
        if (n == 1) w.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }

    fun lepas(w: android.view.Window) {
        val n = (hitungan[w] ?: 1) - 1
        if (n <= 0) {
            hitungan.remove(w)
            w.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            hitungan[w] = n
        }
    }
}

fun Context.cariActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

/** Bagikan teks lewat share sheet (tanpa izin apa pun, R32-AC4). */
fun bagikanTeks(context: Context, teks: String, judul: String) {
    val kirim = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, teks)
    }
    context.startActivity(Intent.createChooser(kirim, judul).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

/** Titik PIN ala Stitch: terisi = primer penuh, kosong = cincin abu-abu. */
@Composable
fun IndikatorPin(panjang: Int, maks: Int = 6) {
    val deskripsi = stringResource(R.string.pin_terisi, panjang)
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.semantics { contentDescription = deskripsi },
    ) {
        repeat(maks) { i ->
            val terisi = i < panjang
            Surface(
                shape = CircleShape,
                color = if (terisi) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                border = if (terisi) null else BorderStroke(2.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.size(16.dp),
            ) {}
        }
    }
}

/**
 * Papan angka PIN ala Stitch (R25-AC1): tombol putih ber-garis tipis, sudut 12 dp, angka besar.
 * Baris bawah: Clear (hapus semua) | 0 | hapus satu digit. Tombol utama (Masuk/Buka/Lanjut)
 * dirender pemanggil sebagai tombol full width di bawah keypad, bukan di dalam papan ini.
 *
 * [isiTinggi] = true: papan mengisi tinggi yang diberikan pemanggil (dipakai [KolomPin]); tiap
 * baris berbagi rata tinggi itu (48–64 dp, lihat [TataLetakPin]). Selain itu tinggi tombol 64 dp.
 */
@Composable
fun PapanPin(
    onAngka: (Char) -> Unit,
    onHapus: () -> Unit,
    onBersihkan: (() -> Unit)? = null,
    aktif: Boolean = true,
    modifier: Modifier = Modifier,
    isiTinggi: Boolean = false,
) {
    val baris = listOf(listOf('1', '2', '3'), listOf('4', '5', '6'), listOf('7', '8', '9'))
    val jarak = TataLetakPin.JARAK_KEYPAD_DP.dp
    val modBaris: ColumnScope.() -> Modifier = {
        if (isiTinggi) Modifier.fillMaxWidth().weight(1f) else Modifier.fillMaxWidth().height(TataLetakPin.TOMBOL_MAKS_DP.dp)
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(jarak),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.widthIn(max = 400.dp),
    ) {
        baris.forEach { r ->
            Row(modBaris(), horizontalArrangement = Arrangement.spacedBy(jarak)) {
                r.forEach { c ->
                    TombolPapan(onClick = { onAngka(c) }, aktif = aktif, modifier = Modifier.weight(1f)) {
                        Text(c.toString(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
        Row(modBaris(), horizontalArrangement = Arrangement.spacedBy(jarak)) {
            if (onBersihkan != null) {
                TombolPapan(onClick = onBersihkan, aktif = aktif, modifier = Modifier.weight(1f), sekunder = true) {
                    Text(stringResource(R.string.pin_bersihkan), style = MaterialTheme.typography.titleMedium, maxLines = 1)
                }
            } else {
                Spacer(Modifier.weight(1f))
            }
            TombolPapan(onClick = { onAngka('0') }, aktif = aktif, modifier = Modifier.weight(1f)) {
                Text('0'.toString(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Medium)
            }
            TombolPapan(onClick = onHapus, aktif = aktif, modifier = Modifier.weight(1f), sekunder = true) {
                Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = stringResource(R.string.hapus_digit))
            }
        }
    }
}

@Composable
private fun TombolPapan(
    onClick: () -> Unit,
    aktif: Boolean,
    modifier: Modifier,
    sekunder: Boolean = false,
    isi: @Composable () -> Unit,
) {
    val bentuk: Shape = RoundedCornerShape(12.dp)
    Surface(
        onClick = onClick,
        enabled = aktif,
        shape = bentuk,
        color = if (sekunder) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceContainerLowest,
        contentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (aktif) 1f else 0.38f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxHeight().heightIn(min = TataLetakPin.TOMBOL_MIN_DP.dp),
    ) {
        Box(contentAlignment = Alignment.Center) { isi() }
    }
}

private const val ID_KEYPAD = "keypad-pin"
private const val ID_OPSIONAL = "opsional-pin"

/** Tandai anak [KolomPin] sebagai keypad (mengisi sisa tinggi). */
fun Modifier.keypadPin(): Modifier = layoutId(ID_KEYPAD)

/** Tandai anak [KolomPin] sebagai opsional (disembunyikan bila layar terlalu pendek). */
fun Modifier.opsionalPin(): Modifier = layoutId(ID_OPSIONAL)

/**
 * Kolom layar PIN yang selalu muat satu layar tanpa gulir (syarat desain Stitch terbaru):
 * semua anak diukur dulu, lalu keypad ([keypadPin]) mendapat sisa tinggi 48–64 dp per baris.
 * Bila kurang, anak [opsionalPin] disembunyikan lalu jarak dirapatkan ([TataLetakPin]).
 * Sisa ruang dibagi rata ke celah antarbagian (seperti justify-between pada desain Stitch).
 * [isiPenuh] = false: tinggi kolom mengikuti isi (dialog tablet), tanpa membagi sisa ruang.
 */
@Composable
fun KolomPin(
    modifier: Modifier = Modifier,
    jarak: Dp = 12.dp,
    isiPenuh: Boolean = true,
    isi: @Composable () -> Unit,
) {
    Layout(content = isi, modifier = modifier) { measurables, c ->
        val lebar = c.maxWidth
        val longgar = Constraints(minWidth = 0, maxWidth = lebar)
        val keypad = measurables.firstOrNull { it.layoutId == ID_KEYPAD }
        val lain = measurables.filter { it !== keypad }.map { it to it.measure(longgar) }
        val tetap = lain.filter { it.first.layoutId != ID_OPSIONAL }.map { it.second.height.toDp().value }
        val opsional = lain.filter { it.first.layoutId == ID_OPSIONAL }.map { it.second.height.toDp().value }
        val tinggiTersedia = if (c.hasBoundedHeight) c.maxHeight.toDp().value else Float.MAX_VALUE / 4
        val hasil = TataLetakPin.hitung(tinggiTersedia, tetap, opsional, jarak.value)
        val keypadPx = hasil.tinggiKeypad.dp.roundToPx()
        val keypadPlaceable = keypad?.measure(Constraints.fixed(lebar, keypadPx))
        val urutan = measurables.mapNotNull { m ->
            when {
                m === keypad -> keypadPlaceable
                m.layoutId == ID_OPSIONAL && !hasil.tampilOpsional -> null
                else -> lain.first { it.first === m }.second
            }
        }
        val celahDasar = hasil.jarak.dp.roundToPx()
        val tinggiIsi = urutan.sumOf { it.height } + celahDasar * (urutan.size - 1).coerceAtLeast(0)
        val sisaPx = if (isiPenuh && c.hasBoundedHeight) (c.maxHeight - tinggiIsi).coerceAtLeast(0) else 0
        // Sisa ruang: separuh di bawah kepala (anak pertama), separuh di atas keypad, sehingga
        // kepala tetap di atas dan keypad + tombol utama menempel di bawah seperti desain Stitch.
        val iKeypad = urutan.indexOf(keypadPlaceable).takeIf { it > 1 }
        val tinggi = if (isiPenuh && c.hasBoundedHeight) c.maxHeight else tinggiIsi.coerceIn(c.minHeight, c.maxHeight)
        layout(lebar, tinggi) {
            var y = 0
            urutan.forEachIndexed { i, p ->
                p.placeRelative((lebar - p.width) / 2, y)
                y += p.height + celahDasar
                if (iKeypad == null) {
                    if (i == 0) y += sisaPx
                } else {
                    if (i == 0) y += sisaPx / 2
                    if (i == iKeypad - 1) y += sisaPx - sisaPx / 2
                }
            }
        }
    }
}

/**
 * Isi layar "Simpan Kode Pemulihan" (T5A.3, R41-AC1, AC2). Tampil sekali; memakai FLAG_SECURE.
 * Lanjut hanya setelah 4 karakter terakhir diketik ulang ([onCocokkan] → true bila cocok).
 *
 * Tombol "Cetak" sementara memakai share sheet sampai printer Bluetooth (T9A) tersedia.
 */
@Composable
fun SimpanKodePemulihan(
    kode: String?,
    onCocokkan: (String) -> Boolean,
    modifier: Modifier = Modifier,
) {
    LayarAman()
    val context = LocalContext.current
    var isian by remember { mutableStateOf("") }
    var salah by remember { mutableStateOf(false) }
    val judulBagikan = stringResource(R.string.kode_pemulihan_bagikan_judul)
    val teksBagikan = kode?.let { stringResource(R.string.kode_pemulihan_teks_bagikan, it) }

    KartuPos(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.kode_pemulihan_judul), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.kode_pemulihan_penjelasan), style = MaterialTheme.typography.bodyMedium)
            if (kode == null) {
                Text(stringResource(R.string.memuat), style = MaterialTheme.typography.bodyMedium)
                return@Column
            }
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    kode,
                    style = MaterialTheme.typography.headlineSmall,
                    fontFamily = FontFamily.Monospace,
                )
            }
            Text(stringResource(R.string.kode_pemulihan_tulis_di_kertas), style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { teksBagikan?.let { bagikanTeks(context, it, judulBagikan) } },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.cetak)) }
                OutlinedButton(
                    onClick = { teksBagikan?.let { bagikanTeks(context, it, judulBagikan) } },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.bagikan)) }
            }
            Text(stringResource(R.string.kode_pemulihan_cetak_sementara), style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(
                value = isian,
                onValueChange = {
                    isian = it.take(4)
                    salah = false
                },
                singleLine = true,
                isError = salah,
                label = { Text(stringResource(R.string.kode_pemulihan_ketik_ulang)) },
                supportingText = if (salah) {
                    { Text(stringResource(R.string.kode_pemulihan_ketik_ulang_salah)) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { if (!onCocokkan(isian)) salah = true },
                enabled = isian.length == 4,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.kode_pemulihan_sudah_disimpan)) }
        }
    }
}

/** Kartu pesan galat/info sederhana. */
@Composable
fun TeksPesan(p: Pesan?) {
    if (p == null) return
    Text(
        teksPesan(p),
        color = if (p.galat) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        style = MaterialTheme.typography.bodyMedium,
    )
}

/** Tombol teks dengan target sentuh ≥ 48 dp. */
@Composable
fun TombolTeks(@StringRes teks: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    TextButton(onClick = onClick, modifier = modifier.heightIn(min = 48.dp)) { Text(stringResource(teks)) }
}

@Composable
fun Jarak(dp: Int) = Spacer(Modifier.size(dp.dp))
