package com.pospintar.app.util

import com.pospintar.app.util.Aktivasi.HasilPeriksa
import java.io.File
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * Uji ujung-ke-ujung generator pemilik (tools/aktivasi/BuatKodeAktivasi.java): alat
 * dijalankan sungguhan dengan `java`, lalu kodenya diperiksa memakai Aktivasi.kt yang sama
 * dengan aplikasi. Kunci yang dibuat hanya kunci uji sekali pakai di folder sementara
 * (dihapus otomatis oleh TemporaryFolder) dan isi kunci privat tidak pernah dicetak.
 */
class AktivasiAlatTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val deviceA = "a1b2c3d4e5f60718"
    private val deviceB = "9988776655443322"

    private class Hasil(val keluar: Int, val stdout: String, val stderr: String)

    private val alat: File by lazy { cariAlat() }

    /** Cari tools/aktivasi/BuatKodeAktivasi.java dari folder kerja test (biasanya app/) ke atas. */
    private fun cariAlat(): File {
        val relatif = File("../tools/aktivasi/BuatKodeAktivasi.java")
        if (relatif.isFile) return relatif.absoluteFile
        var dir: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        while (dir != null) {
            val f = File(dir, "tools/aktivasi/BuatKodeAktivasi.java")
            if (f.isFile) return f
            dir = dir.parentFile
        }
        fail("tools/aktivasi/BuatKodeAktivasi.java tidak ditemukan dari ${System.getProperty("user.dir")}")
        throw IllegalStateException()
    }

    private fun jalankan(vararg argumen: String): Hasil {
        val java = File(System.getProperty("java.home"), "bin/java")
        val out = File(tmp.root, "keluar-${System.nanoTime()}.txt")
        val err = File(tmp.root, "galat-${System.nanoTime()}.txt")
        val proses = ProcessBuilder(listOf(java.path, alat.path) + argumen)
            .directory(tmp.root)
            .redirectOutput(out)
            .redirectError(err)
            .start()
        if (!proses.waitFor(60, TimeUnit.SECONDS)) {
            proses.destroyForcibly()
            fail("Alat tidak selesai dalam 60 detik: ${argumen.toList()}\n${err.readText()}")
        }
        val hasil = Hasil(proses.exitValue(), out.readText(), err.readText())
        out.delete()
        err.delete()
        return hasil
    }

    private fun wajibSukses(h: Hasil, langkah: String) {
        if (h.keluar != 0) fail("$langkah gagal (keluar ${h.keluar}):\n${h.stdout}\n${h.stderr}")
    }

    @Test
    fun `alat pemilik membuat kode yang diterima aplikasi`() {
        val folder = tmp.newFolder("kunci")

        val kunci = jalankan("buat-kunci", "--folder", folder.path)
        wajibSukses(kunci, "buat-kunci")
        val filePrivat = File(folder, "kunci-privat-aktivasi.pem")
        val filePublik = File(folder, "kunci-publik-aktivasi.txt")
        assertTrue(filePrivat.isFile)
        assertTrue(filePublik.isFile)
        // Kunci privat tidak pernah dicetak ke layar.
        assertFalse(kunci.stdout.contains("PRIVATE KEY"))
        assertFalse(kunci.stderr.contains("PRIVATE KEY"))
        val isiPrivat = filePrivat.readLines().filterNot { it.startsWith("-----") }.joinToString("")
        assertFalse(kunci.stdout.contains(isiPrivat.take(40)))
        val publik = filePublik.readText().trim()
        assertTrue("kunci publik dicetak", kunci.stdout.contains(publik))
        assertTrue(Aktivasi.bacaKunciPublik(publik) != null)

        // Tidak boleh menimpa kunci yang sudah ada.
        val ulang = jalankan("buat-kunci", "--folder", folder.path)
        assertNotEquals(0, ulang.keluar)
        assertEquals(publik, filePublik.readText().trim())

        val kode = jalankan("buat-kode", deviceA, "--masa", "30h", "--kunci", filePrivat.path)
        wajibSukses(kode, "buat-kode")
        val kodeA = ambilKode(kode)
        assertEquals(Aktivasi.PANJANG_KODE, kodeA.length)
        assertEquals(HasilPeriksa.BERHASIL, Aktivasi.periksa(deviceA, publik, kodeA))
        assertEquals(HasilPeriksa.TIDAK_COCOK, Aktivasi.periksa(deviceB, publik, kodeA))
        // Teks tampilan (dengan '-') juga diterima aplikasi.
        assertEquals(HasilPeriksa.BERHASIL, Aktivasi.periksa(deviceA, publik, Aktivasi.formatTampil(kodeA)))
        assertTrue(kode.stdout.contains(Aktivasi.formatTampil(kodeA)))
        assertFalse(kode.stdout.contains("PRIVATE KEY"))

        // Perintah periksa: COCOK keluar 0, TIDAK COCOK keluar 1.
        val cocok = jalankan("periksa", deviceA, kodeA, "--kunci-publik", filePublik.path)
        assertEquals(cocok.stdout + cocok.stderr, 0, cocok.keluar)
        assertTrue(cocok.stdout.trim().startsWith("COCOK"))
        val isiA = checkNotNull(Aktivasi.bacaKode(deviceA, publik, kodeA).isi)
        assertTrue(cocok.stdout, cocok.stdout.contains("Berlaku sampai: " + LocalDate.ofEpochDay(isiA.berlakuSampaiHari!!)))
        assertTrue(cocok.stdout, cocok.stdout.contains("Terbit: " + LocalDate.ofEpochDay(isiA.terbitHari)))
        val tidak = jalankan("periksa", deviceB, kodeA, "--kunci-publik", filePublik.path)
        assertEquals(tidak.stdout + tidak.stderr, 1, tidak.keluar)
        assertTrue(tidak.stdout.contains("TIDAK COCOK"))
        val tampil = jalankan("periksa", deviceA, Aktivasi.formatTampil(kodeA).lowercase(), "--kunci-publik", filePublik.path)
        assertEquals(tampil.stdout + tampil.stderr, 0, tampil.keluar)
    }

    private fun ambilKode(h: Hasil): String {
        val baris = checkNotNull(h.stdout.lines().firstOrNull { it.startsWith("KODE: ") }) {
            "Baris 'KODE: ' tidak ada:\n${h.stdout}"
        }
        return baris.removePrefix("KODE: ").trim()
    }

    @Test
    fun `device ID kosong atau berspasi ditolak alat`() {
        val folder = tmp.newFolder("kunci2")
        wajibSukses(jalankan("buat-kunci", "--folder", folder.path), "buat-kunci")
        val privat = File(folder, "kunci-privat-aktivasi.pem").path
        assertNotEquals(0, jalankan("buat-kode", " ", "--masa", "7h", "--kunci", privat).keluar)
        assertNotEquals(0, jalankan("buat-kode", "ab cd", "--masa", "7h", "--kunci", privat).keluar)
        assertNotEquals(
            0,
            jalankan("buat-kode", deviceA, "--masa", "7h", "--kunci", File(folder, "tidak-ada.pem").path).keluar,
        )
    }

    @Test
    fun `setiap pilihan masa menghasilkan kode dengan hari terakhir yang benar`() {
        val folder = tmp.newFolder("kunci3")
        wajibSukses(jalankan("buat-kunci", "--folder", folder.path), "buat-kunci")
        val privat = File(folder, "kunci-privat-aktivasi.pem").path
        val publik = File(folder, "kunci-publik-aktivasi.txt").readText().trim()
        val tambahan = mapOf("7h" to 7L, "30h" to 30L, "1t" to 365L, "selamanya" to null)
        for ((masa, hari) in tambahan) {
            // Hari ini dihitung sebelum dan sesudah alat jalan, untuk berjaga bila lewat tengah malam.
            val sebelum = LocalDate.now().toEpochDay()
            val h = jalankan("buat-kode", deviceA, "--masa", masa, "--kunci", privat)
            val sesudah = LocalDate.now().toEpochDay()
            wajibSukses(h, "buat-kode --masa $masa")
            val kode = ambilKode(h)
            assertEquals(masa, Aktivasi.PANJANG_KODE, kode.length)
            val hasil = Aktivasi.bacaKode(deviceA, publik, kode)
            assertEquals(masa, HasilPeriksa.BERHASIL, hasil.hasil)
            val isi = checkNotNull(hasil.isi)
            assertTrue("$masa terbit ${isi.terbitHari}", isi.terbitHari in sebelum..sesudah)
            if (hari == null) {
                assertEquals(masa, null, isi.berlakuSampaiHari)
                assertTrue(h.stdout, h.stdout.contains("Berlaku: selamanya"))
            } else {
                assertEquals(masa, isi.terbitHari + hari, isi.berlakuSampaiHari)
                val teks = "Berlaku sampai: " + LocalDate.ofEpochDay(isi.berlakuSampaiHari!!)
                assertTrue(h.stdout, h.stdout.contains(teks))
            }
            assertEquals(HasilPeriksa.TIDAK_COCOK, Aktivasi.periksa(deviceB, publik, kode))
        }
        // Huruf besar juga diterima.
        wajibSukses(jalankan("buat-kode", deviceA, "--masa", "30H", "--kunci", privat), "buat-kode --masa 30H")

        // periksa kode selamanya mencetak "Berlaku: selamanya".
        val selamanya = ambilKode(jalankan("buat-kode", deviceA, "--masa", "selamanya", "--kunci", privat))
        val cek = jalankan("periksa", deviceA, selamanya, "--kunci-publik", File(folder, "kunci-publik-aktivasi.txt").path)
        assertEquals(cek.stdout + cek.stderr, 0, cek.keluar)
        assertTrue(cek.stdout, cek.stdout.contains("Berlaku: selamanya"))
    }

    @Test
    fun `tanpa masa atau masa tidak dikenal tidak membuat kode`() {
        val folder = tmp.newFolder("kunci4")
        wajibSukses(jalankan("buat-kunci", "--folder", folder.path), "buat-kunci")
        val privat = File(folder, "kunci-privat-aktivasi.pem").path
        val tanpa = jalankan("buat-kode", deviceA, "--kunci", privat)
        assertNotEquals(0, tanpa.keluar)
        assertFalse(tanpa.stdout, tanpa.stdout.contains("KODE:"))
        assertTrue(tanpa.stderr, tanpa.stderr.contains("--masa"))
        assertTrue(tanpa.stderr, tanpa.stderr.contains("selamanya"))
        for (salah in listOf("", "7", "1h", "2t", "1b", "forever", "-1h")) {
            val h = jalankan("buat-kode", deviceA, "--masa", salah, "--kunci", privat)
            assertNotEquals("masa '$salah'", 0, h.keluar)
            assertFalse("masa '$salah'", h.stdout.contains("KODE:"))
        }
        // Opsi --masa tanpa nilai juga ditolak.
        val kosong = jalankan("buat-kode", deviceA, "--kunci", privat, "--masa")
        assertNotEquals(0, kosong.keluar)
        assertFalse(kosong.stdout.contains("KODE:"))
    }
}
