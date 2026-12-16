package com.pospintar.app.ui.screenshot

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.pospintar.app.ui.navigation.BarNavigasiUtama
import com.pospintar.app.ui.navigation.Rute
import com.pospintar.app.ui.theme.PosPintarTheme
import java.io.File

/**
 * Ukuran layar screenshot = ukuran frame desain Stitch (lebar 390 dp) pada mdpi, sehingga PNG
 * hasil render berukuran piksel sama dengan PNG acuan di docs/screenshot/stitch dan bisa
 * dibandingkan berdampingan.
 */
const val QUALIFIER_HP = "w390dp-h884dp-port-mdpi"

/** Bingkai layar tab: isi layar + bottom nav utama, seperti di PosNavHost. */
@Composable
fun BingkaiTab(
    ruteAktif: Rute,
    gelap: Boolean = false,
    isi: @Composable () -> Unit,
) {
    PosPintarTheme(gelap = gelap) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxWidth()) { isi() }
                BarNavigasiUtama(
                    ruteAktif = ruteAktif,
                    onKasir = {},
                    onProduk = {},
                    onHpp = {},
                    onLainnya = {},
                    onAkun = {},
                )
            }
        }
    }
}

/** Simpan PNG ke docs/screenshot/app/<nama>.png (hanya saat -PrekamScreenshot=true). */
fun ComposeContentTestRule.rekam(nama: String) {
    val folder = System.getProperty("posPintar.folderScreenshot") ?: "build/screenshot"
    val file = File(folder, "$nama.png")
    file.parentFile?.mkdirs()
    onRoot().captureRoboImage(file.path)
}
