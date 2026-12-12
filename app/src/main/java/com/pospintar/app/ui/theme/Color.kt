package com.pospintar.app.ui.theme

import androidx.compose.ui.graphics.Color

// Palet POS Pintar (T2.1): hijau tua sebagai warna utama, oranye sebagai aksen (contoh meja Terisi).
// Pasangan warna dipilih agar kontras teks memenuhi pedoman Material 3 (R37-AC5).

// Terang
val HijauUtama = Color(0xFF1B6C4A)
val PadaHijauUtama = Color(0xFFFFFFFF)
val WadahHijau = Color(0xFFA6F2C6)
val PadaWadahHijau = Color(0xFF002113)
val OranyeSekunder = Color(0xFF8A5100)
val PadaOranyeSekunder = Color(0xFFFFFFFF)
val WadahOranye = Color(0xFFFFDCBE)
val PadaWadahOranye = Color(0xFF2C1600)
val BiruTersier = Color(0xFF3A6473)
val PadaBiruTersier = Color(0xFFFFFFFF)
val WadahBiru = Color(0xFFBEE9FB)
val PadaWadahBiru = Color(0xFF001F28)
val MerahGalat = Color(0xFFBA1A1A)
val PadaMerahGalat = Color(0xFFFFFFFF)
val WadahMerah = Color(0xFFFFDAD6)
val PadaWadahMerah = Color(0xFF410002)
// Netral terang mengikuti design system Google Stitch (docs/desain-stitch-pos-pintar.md,
// bagian "Colors"). Wadah permukaan diisi eksplisit agar dialog, menu, dan lembar bawah
// memakai abu kehijauan yang sama, bukan abu keunguan bawaan Material 3.
val LatarTerang = Color(0xFFF6FBF5)
val PadaLatarTerang = Color(0xFF181D1A)
val PermukaanVarianTerang = Color(0xFFDBE5DC)
val PadaPermukaanVarianTerang = Color(0xFF3F4942)
val GarisTerang = Color(0xFF6F7A72)
val GarisVarianTerang = Color(0xFFBFC9C0)
val WadahPermukaanTerendahTerang = Color(0xFFFFFFFF)
val WadahPermukaanRendahTerang = Color(0xFFF1F5EF)
val WadahPermukaanTerang = Color(0xFFEBEFEA)
val WadahPermukaanTinggiTerang = Color(0xFFE6E9E4)
val WadahPermukaanTertinggiTerang = Color(0xFFE0E4DF)
val PermukaanTerbalikTerang = Color(0xFF2D312E)
val PadaPermukaanTerbalikTerang = Color(0xFFEEF2EC)
val PrimerTerbalikTerang = Color(0xFF8AD5AB)

/** Kartu & bar navigasi: putih bersih di atas latar mint (Stitch "surface"). */
val KartuTerang = Color(0xFFFFFFFF)

// Gelap
val HijauUtamaGelap = Color(0xFF8AD5AB)
val PadaHijauUtamaGelap = Color(0xFF003822)
val WadahHijauGelap = Color(0xFF005235)
val PadaWadahHijauGelap = Color(0xFFA6F2C6)
val OranyeSekunderGelap = Color(0xFFFFB871)
val PadaOranyeSekunderGelap = Color(0xFF4A2800)
val WadahOranyeGelap = Color(0xFF693C00)
val PadaWadahOranyeGelap = Color(0xFFFFDCBE)
val BiruTersierGelap = Color(0xFFA2CDDE)
val PadaBiruTersierGelap = Color(0xFF033543)
val WadahBiruGelap = Color(0xFF214C5A)
val PadaWadahBiruGelap = Color(0xFFBEE9FB)
val MerahGalatGelap = Color(0xFFFFB4AB)
val PadaMerahGalatGelap = Color(0xFF690005)
val WadahMerahGelap = Color(0xFF93000A)
val PadaWadahMerahGelap = Color(0xFFFFDAD6)
val LatarGelap = Color(0xFF0F1511)
val PadaLatarGelap = Color(0xFFDEE4DE)
val PermukaanVarianGelap = Color(0xFF404943)
val PadaPermukaanVarianGelap = Color(0xFFC0C9C1)
val GarisGelap = Color(0xFF8A938B)
// Stitch hanya memberi palet terang; nada gelap di bawah mengikuti tangga nada Material 3
// untuk palet hijau yang sama (nilai latar & teks gelap di atas tidak diubah).
val GarisVarianGelap = Color(0xFF404943)
val WadahPermukaanTerendahGelap = Color(0xFF0A0F0C)
val WadahPermukaanRendahGelap = Color(0xFF171D19)
val WadahPermukaanGelap = Color(0xFF1B211D)
val WadahPermukaanTinggiGelap = Color(0xFF252B27)
val WadahPermukaanTertinggiGelap = Color(0xFF303632)
val PermukaanTerbalikGelap = Color(0xFFDEE4DE)
val PadaPermukaanTerbalikGelap = Color(0xFF2C322E)
val PrimerTerbalikGelap = Color(0xFF1B6C4A)

/** Kartu & bar navigasi gelap: satu tingkat lebih terang dari latar. */
val KartuGelap = Color(0xFF1B211D)
