package com.pospintar.app.ui.screenshot

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.Peran
import com.pospintar.app.ui.navigation.Rute
import com.pospintar.app.ui.navigation.Sesi
import com.pospintar.app.ui.screens.auth.AkunIsi
import com.pospintar.app.ui.screens.kelola.KelolaIsi
import com.pospintar.app.ui.screens.kelola.menuKelola
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Acuan: design-fresh-stitch/kelola.png (design fresh ML AI Code, bukan design 104 layar). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = QUALIFIER_HP, application = Application::class)
class KelolaScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun kelola() {
        compose.setContent {
            BingkaiTab(Rute.KELOLA) {
                KelolaIsi(
                    seksiMenu = menuKelola(ModeUsaha.FNB, Peran.OWNER),
                    namaOutlet = "Kedai Kopi",
                    onMenu = {},
                )
            }
        }
        compose.rekam("kelola")
    }
}

/** Acuan: design-fresh-stitch/akun.png + akun-tema-gelap.png. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = QUALIFIER_HP, application = Application::class)
class AkunScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val sesi = Sesi(userId = "demo-owner", nama = "Aldi", peran = Peran.OWNER, outletId = "outlet-demo")

    @Test
    fun akun() {
        compose.setContent {
            BingkaiTab(Rute.AKUN) {
                AkunIsi(
                    sesi = sesi,
                    peran = Peran.OWNER,
                    namaOutlet = "Kedai Kopi",
                    modeGelap = false,
                    onModeGelap = {},
                    onGantiPin = {},
                    onBantuan = {},
                    onPengaturan = {},
                    onKunciLayar = {},
                    onKeluar = {},
                )
            }
        }
        compose.rekam("akun")
    }

    @Test
    fun akunTemaGelap() {
        compose.setContent {
            BingkaiTab(Rute.AKUN, gelap = true) {
                AkunIsi(
                    sesi = sesi,
                    peran = Peran.OWNER,
                    namaOutlet = "Kedai Kopi",
                    modeGelap = true,
                    onModeGelap = {},
                    onGantiPin = {},
                    onBantuan = {},
                    onPengaturan = {},
                    onKunciLayar = {},
                    onKeluar = {},
                )
            }
        }
        compose.rekam("akun-tema-gelap")
    }
}
