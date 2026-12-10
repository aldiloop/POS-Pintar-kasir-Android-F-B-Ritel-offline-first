package com.pospintar.app.ui.adaptif

import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.staticCompositionLocalOf

/** Kelas lebar jendela Material 3: Compact < 600 dp, Medium 600–839 dp, Expanded ≥ 840 dp. */
enum class KelasLebar { COMPACT, MEDIUM, EXPANDED }

/** Kelas tinggi jendela Material 3: Compact < 480 dp, Medium 480–899 dp, Expanded ≥ 900 dp. */
enum class KelasTinggi { COMPACT, MEDIUM, EXPANDED }

/**
 * Ukuran layar untuk seluruh UI (R50). Hanya memengaruhi tata letak; ViewModel dan logika
 * bisnis sama untuk HP dan tablet. Dihitung di [com.pospintar.app.MainActivity] dari
 * `calculateWindowSizeClass` dan dibagikan lewat [LocalUkuranLayar].
 */
data class UkuranLayar(val lebar: KelasLebar, val tinggi: KelasTinggi) {
    /** HP potret: bottom nav, bottom sheet. */
    val ringkas: Boolean get() = lebar == KelasLebar.COMPACT

    /** ≥ 600 dp: NavigationRail di kiri, dialog sebagai pengganti bottom sheet. */
    val pakaiRail: Boolean get() = lebar != KelasLebar.COMPACT

    /** ≥ 840 dp: daftar di kiri + detail di kanan. */
    val duaPanel: Boolean get() = lebar == KelasLebar.EXPANDED

    /**
     * Kasir split-pane (katalog + keranjang permanen): lebar Expanded dan tinggi bukan Compact.
     * HP landscape (tinggi < 480 dp) tetap satu panel agar ringkasan keranjang tidak menutupi
     * daftar item.
     */
    val splitKasir: Boolean get() = lebar == KelasLebar.EXPANDED && tinggi != KelasTinggi.COMPACT

    companion object {
        val HP = UkuranLayar(KelasLebar.COMPACT, KelasTinggi.MEDIUM)

        fun dari(wsc: WindowSizeClass): UkuranLayar = UkuranLayar(
            lebar = when (wsc.widthSizeClass) {
                WindowWidthSizeClass.Expanded -> KelasLebar.EXPANDED
                WindowWidthSizeClass.Medium -> KelasLebar.MEDIUM
                else -> KelasLebar.COMPACT
            },
            tinggi = when (wsc.heightSizeClass) {
                WindowHeightSizeClass.Expanded -> KelasTinggi.EXPANDED
                WindowHeightSizeClass.Medium -> KelasTinggi.MEDIUM
                else -> KelasTinggi.COMPACT
            },
        )

        /** Ambang yang sama dengan Material 3, untuk preview dan unit test. */
        fun dariDp(lebarDp: Float, tinggiDp: Float): UkuranLayar = UkuranLayar(
            lebar = when {
                lebarDp >= 840f -> KelasLebar.EXPANDED
                lebarDp >= 600f -> KelasLebar.MEDIUM
                else -> KelasLebar.COMPACT
            },
            tinggi = when {
                tinggiDp >= 900f -> KelasTinggi.EXPANDED
                tinggiDp >= 480f -> KelasTinggi.MEDIUM
                else -> KelasTinggi.COMPACT
            },
        )
    }
}

/** Default HP potret: layar yang dirender tanpa provider (preview lama, test) tetap seperti dulu. */
val LocalUkuranLayar = staticCompositionLocalOf { UkuranLayar.HP }
