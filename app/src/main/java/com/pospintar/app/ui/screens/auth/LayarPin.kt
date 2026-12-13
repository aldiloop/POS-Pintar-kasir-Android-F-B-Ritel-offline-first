package com.pospintar.app.ui.screens.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pospintar.app.data.User

/** Jarak antarbaris keypad PIN. */
internal const val JARAK_PIN_DP = 8f
/** Batas tinggi tombol keypad: tetap mudah disentuh (≥ 48 dp), tidak raksasa di tablet. */
internal const val TOMBOL_PIN_MIN_DP = 48f
internal const val TOMBOL_PIN_MAKS_DP = 64f
/** Di bawah tinggi ini (HP lanskap) layar PIN boleh digulir; selain itu wajib satu layar. */
internal const val TINGGI_MIN_SATU_LAYAR_DP = 480f

/**
 * Tinggi satu tombol keypad (dp) agar 4 baris + 3 jarak muat di [tersediaDp], dibatasi
 * [TOMBOL_PIN_MIN_DP]..[TOMBOL_PIN_MAKS_DP]. Murni, diuji di JVM.
 */
fun tinggiTombolPin(tersediaDp: Float, jarakDp: Float = JARAK_PIN_DP): Float =
    ((tersediaDp - jarakDp * 3) / 4).coerceIn(TOMBOL_PIN_MIN_DP, TOMBOL_PIN_MAKS_DP)

/**
 * Kerangka layar PIN tanpa gulir: [atas] (judul, pilihan pengguna, titik PIN, pesan), keypad
 * mengisi sisa tinggi ([papan] menerima tinggi tombol), lalu [bawah] (tombol utama + tautan).
 * Dengan begitu Login, Kunci layar, dan Ganti PIN muat utuh di HP 360×640 dp tanpa digeser.
 * Hanya bila tinggi layar < [TINGGI_MIN_SATU_LAYAR_DP] (HP diputar lanskap) isi digulir.
 */
@Composable
fun LayarPin(
    modifier: Modifier = Modifier,
    atas: @Composable ColumnScope.() -> Unit,
    papan: @Composable (tinggiTombol: Dp) -> Unit,
    bawah: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val isi = Modifier.widthIn(max = 420.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)
        if (maxHeight.value >= TINGGI_MIN_SATU_LAYAR_DP) {
            Column(
                isi.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                atas()
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    papan(tinggiTombolPin(maxHeight.value).dp)
                }
                bawah()
            }
        } else {
            Column(
                isi.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                atas()
                papan(TOMBOL_PIN_MIN_DP.dp)
                bawah()
            }
        }
    }
}

/**
 * Tinggi tombol keypad untuk dialog/bottom sheet PIN (isi sheet dapat digulir sehingga tinggi
 * sisa tidak bisa diukur): perkiraan dari tinggi layar dikurangi bagian lain dialog.
 */
@Composable
fun tinggiTombolPinDialog(cadanganDp: Float = 420f): Dp {
    val tinggi = LocalConfiguration.current.screenHeightDp.toFloat()
    return tinggiTombolPin(tinggi - cadanganDp).dp
}

/**
 * Pilihan pengguna satu baris yang bisa digeser (pengganti daftar bertumpuk): tetap satu baris
 * walau penggunanya banyak, jadi keypad PIN tidak terdorong ke bawah layar.
 */
@Composable
fun PilihPenggunaRingkas(pengguna: List<User>, terpilih: User?, onPilih: (User) -> Unit, modifier: Modifier = Modifier) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        contentPadding = PaddingValues(horizontal = 4.dp),
    ) {
        items(pengguna, key = { it.id }) { u ->
            val dipilih = u.id == terpilih?.id
            Surface(
                onClick = { onPilih(u) },
                shape = RoundedCornerShape(24.dp),
                color = if (dipilih) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    if (dipilih) 2.dp else 1.dp,
                    if (dipilih) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier.heightIn(min = 48.dp).semantics {
                    role = Role.RadioButton
                    selected = dipilih
                },
            ) {
                Row(
                    Modifier.padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        modifier = Modifier.size(32.dp),
                        shape = CircleShape,
                        color = if (dipilih) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                u.nama.firstOrNull()?.uppercase() ?: "?",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (dipilih) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                    Text(
                        u.nama,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 160.dp),
                    )
                }
            }
        }
    }
}
