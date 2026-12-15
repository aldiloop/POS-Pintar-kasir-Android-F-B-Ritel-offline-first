package com.pospintar.app.data.crypto

import androidx.test.core.app.ApplicationProvider
import com.pospintar.app.util.SecureStore
import android.app.Application
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Regresi crash startup rilis (vc5): pustaka native SQLCipher tidak bisa dimuat di JVM, sama
 * seperti HP yang `libsqlcipher.so`-nya gagal dibuka. Dulu [DatabaseManager.buka] membiarkan
 * `UnsatisfiedLinkError` (turunan `Error`, lolos dari `catch (e: Exception)`) keluar dari
 * coroutine startup sehingga aplikasi mati sebelum layar pertama. Sekarang hasilnya harus
 * [DatabaseManager.Status.Gagal] — layar gagal, bukan proses terbunuh.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class DatabaseManagerGalatTest {

    private class PenyimpananKosong : SecureStore {
        private val isi = mutableMapOf<String, ByteArray>()
        override fun ambilString(kunci: String): String? = isi[kunci]?.toString(Charsets.ISO_8859_1)
        override fun simpanString(kunci: String, nilai: String) {
            isi[kunci] = nilai.toByteArray(Charsets.ISO_8859_1)
        }
        override fun ambilBytes(kunci: String): ByteArray? = isi[kunci]
        override fun simpanBytes(kunci: String, nilai: ByteArray) {
            isi[kunci] = nilai
        }
        override fun hapus(kunci: String) {
            isi.remove(kunci)
        }
        override fun ada(kunci: String): Boolean = isi.containsKey(kunci)
        override fun hapusSemua() = isi.clear()
    }

    @Test
    fun `pustaka native gagal dimuat menghasilkan Gagal bukan crash`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val penyimpanan = PenyimpananKosong()
        val manager = DatabaseManager(app, penyimpanan, DatabaseKeyProvider(penyimpanan))

        val status = manager.buka()

        assertEquals(DatabaseManager.Status.Gagal::class, status::class)
        val gagal = status as DatabaseManager.Status.Gagal
        assertNotNull(
            "layar gagal vc6 harus memuat rantai galat (class + pesan)",
            gagal.detail,
        )
        org.junit.Assert.assertTrue(
            "detail harus menyebut asal (muatLibraryNative) dan class galat",
            gagal.detail!!.contains("muatLibraryNative") &&
                gagal.detail!!.contains("UnsatisfiedLinkError"),
        )
    }

    @Test
    fun `memuat ulang setelah gagal tetap tidak melempar`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val penyimpanan = PenyimpananKosong()
        val manager = DatabaseManager(app, penyimpanan, DatabaseKeyProvider(penyimpanan))

        manager.buka()

        val ulang = manager.buka()
        assertEquals(DatabaseManager.Status.Gagal::class, ulang::class)
    }
}
