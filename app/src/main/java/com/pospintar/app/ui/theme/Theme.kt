package com.pospintar.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val SkemaTerang = lightColorScheme(
    primary = HijauUtama,
    onPrimary = PadaHijauUtama,
    primaryContainer = WadahHijau,
    onPrimaryContainer = PadaWadahHijau,
    secondary = OranyeSekunder,
    onSecondary = PadaOranyeSekunder,
    secondaryContainer = WadahOranye,
    onSecondaryContainer = PadaWadahOranye,
    tertiary = BiruTersier,
    onTertiary = PadaBiruTersier,
    tertiaryContainer = WadahBiru,
    onTertiaryContainer = PadaWadahBiru,
    error = MerahGalat,
    onError = PadaMerahGalat,
    errorContainer = WadahMerah,
    onErrorContainer = PadaWadahMerah,
    background = LatarTerang,
    onBackground = PadaLatarTerang,
    surface = LatarTerang,
    onSurface = PadaLatarTerang,
    surfaceVariant = PermukaanVarianTerang,
    onSurfaceVariant = PadaPermukaanVarianTerang,
    outline = GarisTerang,
)

private val SkemaGelap = darkColorScheme(
    primary = HijauUtamaGelap,
    onPrimary = PadaHijauUtamaGelap,
    primaryContainer = WadahHijauGelap,
    onPrimaryContainer = PadaWadahHijauGelap,
    secondary = OranyeSekunderGelap,
    onSecondary = PadaOranyeSekunderGelap,
    secondaryContainer = WadahOranyeGelap,
    onSecondaryContainer = PadaWadahOranyeGelap,
    tertiary = BiruTersierGelap,
    onTertiary = PadaBiruTersierGelap,
    tertiaryContainer = WadahBiruGelap,
    onTertiaryContainer = PadaWadahBiruGelap,
    error = MerahGalatGelap,
    onError = PadaMerahGalatGelap,
    errorContainer = WadahMerahGelap,
    onErrorContainer = PadaWadahMerahGelap,
    background = LatarGelap,
    onBackground = PadaLatarGelap,
    surface = LatarGelap,
    onSurface = PadaLatarGelap,
    surfaceVariant = PermukaanVarianGelap,
    onSurfaceVariant = PadaPermukaanVarianGelap,
    outline = GarisGelap,
)

/**
 * Tipografi: font sistem (tanpa file font tambahan demi ukuran APK). Ukuran memakai `sp`
 * sehingga mengikuti pengaturan font besar sistem (R37-AC5). Angka nominal memakai titleLarge+.
 */
private val Dasar = Typography()
val TipografiPosPintar = Typography(
    displaySmall = Dasar.displaySmall.copy(fontWeight = FontWeight.SemiBold),
    headlineMedium = Dasar.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
    headlineSmall = Dasar.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
    titleLarge = Dasar.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = Dasar.titleMedium.copy(fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontFamily = FontFamily.Default, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.Default, fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = Dasar.labelLarge.copy(fontWeight = FontWeight.SemiBold),
)

/** Bentuk: sudut membulat sedang agar tombol besar mudah dikenali. */
val BentukPosPintar = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/**
 * Tema Material 3 POS Pintar (T2.1, R37-AC6): default TERANG (putih bersih), tema gelap
 * hanya aktif bila pengguna mengaktifkannya di Pengaturan — tidak lagi mengikuti
 * pengaturan sistem HP. Warna dinamis (Material You) sengaja tidak dipakai agar
 * identitas warna konsisten di semua HP. Skema gelap tidak diubah, hanya jadi pilihan.
 */
@Composable
fun PosPintarTheme(
    gelap: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (gelap) SkemaGelap else SkemaTerang,
        typography = TipografiPosPintar,
        shapes = BentukPosPintar,
        content = content,
    )
}
