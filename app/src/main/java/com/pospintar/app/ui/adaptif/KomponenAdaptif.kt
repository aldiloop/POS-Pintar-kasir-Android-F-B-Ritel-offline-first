package com.pospintar.app.ui.adaptif

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** Lebar maksimal isi layar form/pengaturan di tablet agar kolom isian tidak melebar 1.000+ dp. */
val LEBAR_KONTEN_MAKS: Dp = 720.dp

/** Lebar maksimal dialog pengganti bottom sheet di Medium/Expanded. */
val LEBAR_DIALOG_MAKS: Dp = 480.dp

/**
 * Batasi lebar isi dan taruh di tengah. Di HP (< 720 dp) tidak berpengaruh. Pasang setelah
 * `padding(padding)`/`fillMaxSize()` dan sebelum `verticalScroll`.
 */
fun Modifier.batasLebarKonten(maks: Dp = LEBAR_KONTEN_MAKS): Modifier =
    this.fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = maks)

/**
 * Bottom sheet di Compact, Dialog (lebar maks 480 dp) di Medium/Expanded (R50-AC4). Isi sama
 * persis di kedua bentuk, sudah dapat digulir; jangan taruh LazyColumn di dalamnya.
 * Dipakai untuk Modifier, Item Cepat, Split Bayar, PIN, dan menu Kelola/Akun.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdaptiveSheetOrDialog(
    onTutup: () -> Unit,
    judul: String? = null,
    jarak: Dp = 8.dp,
    isi: @Composable ColumnScope.() -> Unit,
) {
    val ukuran = LocalUkuranLayar.current
    if (ukuran.ringkas) {
        ModalBottomSheet(
            onDismissRequest = onTutup,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 720.dp)
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp + jarakBilahNavigasi()),
                verticalArrangement = Arrangement.spacedBy(jarak),
            ) {
                judul?.let { Text(it, style = MaterialTheme.typography.titleLarge) }
                Column(
                    Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(jarak),
                ) {
                    isi()
                }
            }
        }
    } else {
        Dialog(onDismissRequest = onTutup, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                tonalElevation = 6.dp,
                modifier = Modifier.padding(24.dp).widthIn(max = LEBAR_DIALOG_MAKS).fillMaxWidth().heightIn(max = 720.dp),
            ) {
                Column(
                    Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(jarak),
                ) {
                    judul?.let { Text(it, style = MaterialTheme.typography.titleLarge) }
                    Column(
                        Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(jarak),
                    ) {
                        isi()
                    }
                }
            }
        }
    }
}

/**
 * Tinggi bilah navigasi sistem untuk isi bottom sheet. Material3 1.2 tidak meneruskan inset ke
 * jendela sheet bila Activity tidak edge-to-edge, sehingga tombol terbawah tertutup bilah
 * navigasi/taskbar (terlihat di tangkapan emulator R50). Dibaca dari inset platform jendela
 * sheet; bila Compose sudah melihat inset itu, tidak ditambah lagi (tidak dobel).
 */
@Composable
private fun jarakBilahNavigasi(): Dp {
    val view = LocalView.current
    val density = LocalDensity.current
    val dariCompose = WindowInsets.navigationBars.getBottom(density)
    var px by remember { mutableIntStateOf(0) }
    LaunchedEffect(view) {
        // Tunggu satu frame: jendela sheet baru menerima inset setelah terpasang.
        withFrameNanos { }
        px = ViewCompat.getRootWindowInsets(view)?.getInsets(WindowInsetsCompat.Type.navigationBars())?.bottom ?: 0
    }
    return if (dariCompose > 0) 0.dp else with(density) { px.toDp() }
}

/**
 * Daftar (kiri) + detail (kanan) untuk layar Expanded (R50-AC4). Pemanggil hanya memakai ini
 * bila [UkuranLayar.duaPanel]; di HP alur lama (navigasi/dialog) tetap berlaku.
 */
@Composable
fun DaftarDetail(
    modifier: Modifier = Modifier,
    bobotDaftar: Float = 0.42f,
    daftar: @Composable (Modifier) -> Unit,
    detail: @Composable (Modifier) -> Unit,
) {
    Row(modifier.fillMaxSize()) {
        daftar(Modifier.weight(bobotDaftar).fillMaxHeight())
        VerticalDivider()
        detail(Modifier.weight(1f - bobotDaftar).fillMaxHeight())
    }
}

/** Isi panel detail saat belum ada yang dipilih. */
@Composable
fun DetailKosong(teks: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(
            teks,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
