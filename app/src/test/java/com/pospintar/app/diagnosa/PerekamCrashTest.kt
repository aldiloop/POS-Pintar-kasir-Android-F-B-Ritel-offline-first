package com.pospintar.app.diagnosa

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.pospintar.app.PosPintarApp
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Regresi perekam crash startup (vc5): laporan harus memuat kelas, pesan, rantai penyebab, dan
 * info HP supaya penyebab force close bisa dibaca dari layar/berkas tanpa ADB.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class PerekamCrashTest {

    private var handlerLama: Thread.UncaughtExceptionHandler? = null

    @Before
    fun simpanHandler() {
        handlerLama = Thread.getDefaultUncaughtExceptionHandler()
    }

    @After
    fun pulihkanHandler() {
        Thread.setDefaultUncaughtExceptionHandler(handlerLama)
    }

    private val info = PerekamCrash.Info(
        paket = "com.pospintar.app.demo",
        versi = "1.0.0",
        kodeVersi = 5,
        demo = true,
        hp = "samsung SM-A125F",
        abi = "arm64-v8a",
        android = "14 (SDK 34)",
    )

    @Test
    fun `laporan memuat kelas pesan rantai penyebab dan info HP`() {
        val galat = UnsatisfiedLinkError("dlopen failed: library \"libsqlcipher.so\" not found")
        galat.initCause(IllegalStateException("akibat"))

        val teks = PerekamCrash.ringkasLaporan(
            info = info,
            thread = Thread.currentThread(),
            error = galat,
            asal = null,
            waktuMs = 0L,
        )

        assertTrue("judul crash", teks.contains("CRASH"))
        assertTrue("kelas error", teks.contains("java.lang.UnsatisfiedLinkError"))
        assertTrue("pesan error", teks.contains("libsqlcipher.so"))
        assertTrue("rantai penyebab", teks.contains("Caused by"))
        assertTrue("penyebab", teks.contains("IllegalStateException"))
        assertTrue("versi", teks.contains("1.0.0 (kode 5)"))
        assertTrue("penanda demo", teks.contains("[DEMO]"))
        assertTrue("info HP", teks.contains("samsung SM-A125F"))
        assertTrue("android", teks.contains("Android  : 14 (SDK 34)"))
    }

    @Test
    fun `galat tertangani ditulis ke berkas crash di filesDir`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        PerekamCrash.pasang(app)

        val tertulis = PerekamCrash.catat(RuntimeException("database gagal"), "bukaInternal")

        assertTrue("catat harus berhasil", tertulis)
        val berkas = PerekamCrash.berkas(app)
        assertEquals(PosPintarApp.NAMA_BERKAS_CRASH, berkas.name)
        assertTrue("berkas harus ada", berkas.isFile)
        val isi = berkas.readText()
        assertTrue("asal galat", isi.contains("GALAT DITANGANI — bukaInternal"))
        assertTrue("pesan galat", isi.contains("database gagal"))
    }

    @Test
    fun `pasang tidak melempar dan menyimpan satu handler`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        PerekamCrash.pasang(app)
        val pertama = Thread.getDefaultUncaughtExceptionHandler()
        PerekamCrash.pasang(app)
        assertEquals("pasang harus idempoten", pertama, Thread.getDefaultUncaughtExceptionHandler())
    }
}
