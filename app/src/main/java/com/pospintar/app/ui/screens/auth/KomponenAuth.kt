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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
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

/** Titik PIN ala BigPOS Locked: besar (20 dp), terisi = primer penuh, kosong = cincin abu-abu. */
@Composable
fun IndikatorPin(panjang: Int, maks: Int = 6) {
    val deskripsi = stringResource(R.string.pin_terisi, panjang)
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.semantics { contentDescription = deskripsi },
    ) {
        repeat(maks) { i ->
            val terisi = i < panjang
            Surface(
                shape = CircleShape,
                color = if (terisi) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                border = if (terisi) null else BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.size(20.dp),
            ) {}
        }
    }
}

/**
 * Papan angka PIN ala BigPOS Locked (R25-AC1): tombol abu-abu muda bentuk persegi membulat,
 * angka hitam besar, tinggi min 64 dp, jarak lega. Baris bawah: Clear (hapus semua) | 0 |
 * hapus satu digit. Tombol utama (Masuk/Buka/Lanjut) dirender pemanggil sebagai tombol
 * full width di bawah keypad, bukan di dalam papan ini.
 */
@Composable
fun PapanPin(
    onAngka: (Char) -> Unit,
    onHapus: () -> Unit,
    onBersihkan: (() -> Unit)? = null,
    aktif: Boolean = true,
    gayaLogin: Boolean = false,
    /** Tinggi tombol; layar PIN menghitungnya dari ruang tersisa (lihat [LayarPin]). */
    tinggiTombol: androidx.compose.ui.unit.Dp = 64.dp,
) {
    val baris = listOf(listOf('1', '2', '3'), listOf('4', '5', '6'), listOf('7', '8', '9'))
    val bentukTombol: Shape = if (gayaLogin) RoundedCornerShape(50) else RoundedCornerShape(12.dp)
    Column(
        verticalArrangement = Arrangement.spacedBy(JARAK_PIN_DP.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.widthIn(max = 360.dp),
    ) {
        baris.forEach { r ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                r.forEach { c -> TombolAngka(c, aktif, onAngka, Modifier.weight(1f).height(tinggiTombol), bentukTombol) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (onBersihkan != null) {
                Button(
                    onClick = onBersihkan,
                    enabled = aktif,
                    modifier = Modifier.weight(1f).height(tinggiTombol),
                    shape = bentukTombol,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                ) { Text(stringResource(R.string.pin_bersihkan), style = MaterialTheme.typography.titleMedium) }
            } else {
                Spacer(Modifier.weight(1f))
            }
            TombolAngka('0', aktif, onAngka, Modifier.weight(1f).height(tinggiTombol), bentukTombol)
            Button(
                onClick = onHapus,
                enabled = aktif,
                modifier = Modifier.weight(1f).height(tinggiTombol),
                shape = bentukTombol,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
            ) {
                Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = stringResource(R.string.hapus_digit))
            }
        }
    }
}

@Composable
private fun TombolAngka(c: Char, aktif: Boolean, onAngka: (Char) -> Unit, modifier: Modifier, bentuk: Shape) {
    Button(
        onClick = { onAngka(c) },
        enabled = aktif,
        modifier = modifier,
        shape = bentuk,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Text(
            c.toString(),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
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
