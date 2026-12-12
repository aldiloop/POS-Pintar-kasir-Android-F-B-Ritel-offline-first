package com.pospintar.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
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
    inversePrimary = PrimerTerbalikTerang,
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
    // surface sengaja sama dengan latar agar app bar menyatu dengan latar (seperti header
    // Stitch). Warna putih kartu ada di WarnaPos.kartu.
    surface = LatarTerang,
    onSurface = PadaLatarTerang,
    surfaceVariant = PermukaanVarianTerang,
    onSurfaceVariant = PadaPermukaanVarianTerang,
    surfaceTint = HijauUtama,
    inverseSurface = PermukaanTerbalikTerang,
    inverseOnSurface = PadaPermukaanTerbalikTerang,
    outline = GarisTerang,
    outlineVariant = GarisVarianTerang,
    surfaceBright = LatarTerang,
    surfaceDim = WadahPermukaanTertinggiTerang,
    surfaceContainerLowest = WadahPermukaanTerendahTerang,
    surfaceContainerLow = WadahPermukaanRendahTerang,
    surfaceContainer = WadahPermukaanTerang,
    surfaceContainerHigh = WadahPermukaanTinggiTerang,
    surfaceContainerHighest = WadahPermukaanTertinggiTerang,
)

private val SkemaGelap = darkColorScheme(
    primary = HijauUtamaGelap,
    onPrimary = PadaHijauUtamaGelap,
    primaryContainer = WadahHijauGelap,
    onPrimaryContainer = PadaWadahHijauGelap,
    inversePrimary = PrimerTerbalikGelap,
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
    surfaceTint = HijauUtamaGelap,
    inverseSurface = PermukaanTerbalikGelap,
    inverseOnSurface = PadaPermukaanTerbalikGelap,
    outline = GarisGelap,
    outlineVariant = GarisVarianGelap,
    surfaceBright = WadahPermukaanTertinggiGelap,
    surfaceDim = LatarGelap,
    surfaceContainerLowest = WadahPermukaanTerendahGelap,
    surfaceContainerLow = WadahPermukaanRendahGelap,
    surfaceContainer = WadahPermukaanGelap,
    surfaceContainerHigh = WadahPermukaanTinggiGelap,
    surfaceContainerHighest = WadahPermukaanTertinggiGelap,
)

/**
 * Warna tambahan yang tidak punya peran Material 3 yang pas (design system Stitch):
 * [kartu] = permukaan kartu, chip, dan bar navigasi (putih di tema terang).
 */
@Immutable
data class WarnaPos(val kartu: Color)

private val WarnaPosTerang = WarnaPos(kartu = KartuTerang)
private val WarnaPosGelap = WarnaPos(kartu = KartuGelap)

val LocalWarnaPos = staticCompositionLocalOf { WarnaPosTerang }

/**
 * Tipografi (Stitch "Typography"): font sistem Roboto, tanpa file font tambahan demi ukuran
 * APK. Ukuran memakai `sp` agar mengikuti font besar sistem (R37-AC5). Semua gaya memakai
 * angka tabular ("tnum") supaya kolom nominal Rupiah rata dan tidak bergeser saat berubah.
 */
private const val ANGKA_TABULAR = "tnum"
private val Dasar = Typography()
private fun TextStyle.tabular() = copy(fontFeatureSettings = ANGKA_TABULAR)

val TipografiPosPintar = Typography(
    displayLarge = Dasar.displayLarge.tabular(),
    displayMedium = Dasar.displayMedium.tabular(),
    displaySmall = Dasar.displaySmall.copy(fontWeight = FontWeight.SemiBold).tabular(),
    headlineLarge = Dasar.headlineLarge.copy(fontWeight = FontWeight.SemiBold).tabular(),
    headlineMedium = Dasar.headlineMedium.copy(fontWeight = FontWeight.SemiBold).tabular(),
    headlineSmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 32.sp).tabular(),
    titleLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 28.sp).tabular(),
    titleMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.15.sp).tabular(),
    titleSmall = Dasar.titleSmall.copy(fontWeight = FontWeight.SemiBold).tabular(),
    bodyLarge = TextStyle(fontFamily = FontFamily.Default, fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.15.sp).tabular(),
    bodyMedium = TextStyle(fontFamily = FontFamily.Default, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp).tabular(),
    bodySmall = Dasar.bodySmall.tabular(),
    labelLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp).tabular(),
    labelMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp).tabular(),
    labelSmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 0.5.sp).tabular(),
)

/**
 * Gaya nominal uang (Stitch total-lg, total-md, money-md): tebal + angka tabular.
 * Dipakai untuk total checkout/keranjang dan harga di kartu.
 */
object GayaUang {
    val totalBesar = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 40.sp, letterSpacing = (-0.5).sp, fontFeatureSettings = ANGKA_TABULAR)
    val totalSedang = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 36.sp, letterSpacing = (-0.25).sp, fontFeatureSettings = ANGKA_TABULAR)
    val nominal = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 24.sp, fontFeatureSettings = ANGKA_TABULAR)
}

/**
 * Bentuk (Stitch "Shapes"): 4/8 dp elemen kecil, 12 dp kartu, 16 dp lembar bawah & dialog.
 * Tombol tetap bulat penuh (bawaan Material 3).
 */
val BentukPosPintar = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(16.dp),
)

/**
 * Tema Material 3 POS Pintar (T2.1, R37-AC6): default TERANG, tema gelap hanya aktif bila
 * pengguna mengaktifkannya di Pengaturan — tidak mengikuti pengaturan sistem HP. Warna
 * dinamis (Material You) sengaja tidak dipakai agar identitas warna konsisten di semua HP.
 */
@Composable
fun PosPintarTheme(
    gelap: Boolean = false,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalWarnaPos provides if (gelap) WarnaPosGelap else WarnaPosTerang) {
        MaterialTheme(
            colorScheme = if (gelap) SkemaGelap else SkemaTerang,
            typography = TipografiPosPintar,
            shapes = BentukPosPintar,
            content = content,
        )
    }
}
