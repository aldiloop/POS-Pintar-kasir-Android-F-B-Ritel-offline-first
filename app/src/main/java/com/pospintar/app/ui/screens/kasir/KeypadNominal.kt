package com.pospintar.app.ui.screens.kasir

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pospintar.app.R

/** Tombol keypad nominal checkout (desain Stitch: 1–9, 00, 0, hapus). */
enum class TombolNominal(val teks: String) {
    SATU("1"), DUA("2"), TIGA("3"),
    EMPAT("4"), LIMA("5"), ENAM("6"),
    TUJUH("7"), DELAPAN("8"), SEMBILAN("9"),
    NOL_NOL("00"), NOL("0"), HAPUS(""),
}

/** Batas digit sama dengan isian manual (CheckoutViewModel.ubahDiterima). */
const val MAKS_DIGIT_NOMINAL = 12

/**
 * Hasil menekan [tombol] pada nominal [diterima] (null = kosong). Mengembalikan teks digit
 * baru untuk `CheckoutViewModel.ubahDiterima` ("" = kosongkan). Nol di depan diabaikan, digit
 * dibatasi [MAKS_DIGIT_NOMINAL].
 */
fun ketikNominal(diterima: Long?, tombol: TombolNominal): String {
    val sekarang = diterima?.takeIf { it > 0 }?.toString() ?: ""
    val baru = when (tombol) {
        TombolNominal.HAPUS -> sekarang.dropLast(1)
        else -> (sekarang + tombol.teks).trimStart('0')
    }
    return if (baru.length > MAKS_DIGIT_NOMINAL) sekarang else baru
}

/**
 * Keypad nominal besar 3×4 (checklist Checkout: tombol 56–64 dp) untuk uang diterima tunai.
 * Tidak memunculkan keyboard sistem, jadi kasir bisa mengetik satu tangan.
 */
@Composable
fun PapanNominal(onTekan: (TombolNominal) -> Unit, aktif: Boolean = true, modifier: Modifier = Modifier) {
    val baris = TombolNominal.entries.chunked(3)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        baris.forEach { r ->
            Row(Modifier.fillMaxWidth().height(56.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                r.forEach { t ->
                    Surface(
                        onClick = { onTekan(t) },
                        enabled = aktif,
                        shape = RoundedCornerShape(12.dp),
                        color = if (t == TombolNominal.HAPUS) {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLowest
                        },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (t == TombolNominal.HAPUS) {
                                Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = stringResource(R.string.hapus_digit))
                            } else {
                                Text(t.teks, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        }
    }
}
