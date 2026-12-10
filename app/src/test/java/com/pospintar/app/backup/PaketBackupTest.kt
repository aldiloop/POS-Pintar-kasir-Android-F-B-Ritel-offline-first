package com.pospintar.app.backup

import com.pospintar.app.printer.OpsiCetak
import com.pospintar.app.printer.PengaturanPrinter
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** R49-AC3: paket `.posbackup` (database + foto + printer) dan validasi integritasnya. */
class PaketBackupTest {
    private val password = "Rahasia-Toko-2026".toCharArray()
    private val dataDb = ByteArray(200_000) { (it * 31 % 251).toByte() }
    private val foto = mapOf("prod-1.jpg" to ByteArray(5_000) { 7 }, "prod-2.jpg" to byteArrayOf(1, 2, 3))
    private val printer = PengaturanPrinter(nama = "RPP02N", alamat = "00:11:22:33:44:55", kolom = OpsiCetak.KOLOM_80MM, potong = false, cetakOtomatis = true)

    private fun buatPaket(): File {
        val f = File.createTempFile("uji", ".posbackup")
        f.deleteOnExit()
        runBlocking {
            PaketBackup.tulis(f.outputStream(), password, "1.0.0", 1_765_000_000_000L, foto, printer) { out ->
                out.write(dataDb)
                out.close() // stream data dibungkus: menutupnya tidak boleh menutup ZIP
            }
        }
        return f
    }

    @Test fun roundTripDataFotoPrinter() {
        val f = buatPaket()
        assertTrue(PaketBackup.apakahPaket(f.readBytes().copyOf(4)))
        PaketBackup.validasi(f)
        assertArrayEquals(dataDb, PaketBackup.bukaData(f).use { it.readBytes() })
        val t = PaketBackup.bacaTambahan(f, password)
        assertEquals(foto.keys, t.foto.keys)
        foto.forEach { (k, v) -> assertArrayEquals(v, t.foto[k]) }
        assertEquals(printer, t.printer)
    }

    @Test fun byteDiubahGagalChecksum() {
        val f = buatPaket()
        // Ubah satu byte di dalam entri foto (bukan header ZIP) lalu tulis ulang wadahnya.
        val entri = bacaEntri(f).toMutableMap()
        val fotoEnc = entri.getValue(PaketBackup.FOTO).clone()
        fotoEnc[fotoEnc.size / 2] = (fotoEnc[fotoEnc.size / 2].toInt() xor 0x01).toByte()
        entri[PaketBackup.FOTO] = fotoEnc
        val rusak = tulisEntri(entri)
        try {
            PaketBackup.validasi(rusak)
            fail("paket yang diubah harus ditolak")
        } catch (e: PaketBackup.PaketRusakException) {
            assertTrue(e.message!!.contains(PaketBackup.FOTO))
        }
    }

    @Test fun manifestHilangDitolak() {
        val entri = bacaEntri(buatPaket()) - PaketBackup.MANIFEST
        try {
            PaketBackup.validasi(tulisEntri(entri))
            fail("tanpa manifest harus ditolak")
        } catch (e: PaketBackup.PaketRusakException) {
            // ok
        }
    }

    @Test fun entriGandaDitolak() {
        val f = buatPaket()
        val asli = bacaEntri(f)
        // ZipOutputStream menolak nama ganda: tulis nama pengganti sepanjang sama lalu tambal byte-nya.
        val pengganti = "data.posbaX"
        assertEquals(PaketBackup.DATA.length, pengganti.length)
        val bos = ByteArrayOutputStream()
        ZipOutputStream(bos).use { z ->
            z.putNextEntry(ZipEntry(pengganti)); z.write(byteArrayOf(9, 9, 9)); z.closeEntry()
            asli.forEach { (k, v) -> z.putNextEntry(ZipEntry(k)); z.write(v); z.closeEntry() }
        }
        val teks = String(bos.toByteArray(), Charsets.ISO_8859_1).replace(pengganti, PaketBackup.DATA)
        val out = File.createTempFile("ganda", ".posbackup").apply { deleteOnExit() }
        out.writeBytes(teks.toByteArray(Charsets.ISO_8859_1))
        try {
            PaketBackup.validasi(out)
            fail("entri ganda harus ditolak")
        } catch (e: PaketBackup.PaketRusakException) {
            // ok
        }
    }

    @Test fun passwordSalahGagalDekripsi() {
        val f = buatPaket()
        try {
            PaketBackup.bacaTambahan(f, "salah-password-123".toCharArray())
            fail("password salah harus gagal")
        } catch (e: Exception) {
            // AES-GCM menolak kunci yang salah
        }
    }

    @Test fun zipFotoMenolakPathTraversal() {
        val bos = ByteArrayOutputStream()
        ZipOutputStream(bos).use { z ->
            z.putNextEntry(ZipEntry("../../shared_prefs/x.xml")); z.write(byteArrayOf(1)); z.closeEntry()
            z.putNextEntry(ZipEntry("aman.jpg")); z.write(byteArrayOf(2)); z.closeEntry()
        }
        val hasil = PaketBackup.bacaZipFoto(bos.toByteArray())
        assertEquals(setOf("aman.jpg"), hasil.keys)
    }

    @Test fun bukanZipBukanPaket() {
        assertTrue(!PaketBackup.apakahPaket("POSBAK".toByteArray()))
    }

    private fun bacaEntri(f: File): Map<String, ByteArray> {
        val m = LinkedHashMap<String, ByteArray>()
        ZipInputStream(f.inputStream()).use { z ->
            var e = z.nextEntry
            while (e != null) {
                m[e.name] = z.readBytes()
                e = z.nextEntry
            }
        }
        return m
    }

    private fun tulisEntri(m: Map<String, ByteArray>): File {
        val f = File.createTempFile("ubah", ".posbackup").apply { deleteOnExit() }
        ZipOutputStream(f.outputStream()).use { z ->
            m.forEach { (k, v) -> z.putNextEntry(ZipEntry(k)); z.write(v); z.closeEntry() }
        }
        return f
    }
}
