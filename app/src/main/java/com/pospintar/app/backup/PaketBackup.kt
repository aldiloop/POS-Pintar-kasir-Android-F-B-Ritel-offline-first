package com.pospintar.app.backup

import com.pospintar.app.net.JsonSederhana
import com.pospintar.app.printer.OpsiCetak
import com.pospintar.app.printer.PengaturanPrinter
import com.pospintar.app.util.JsonRingkas
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FilterOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.security.DigestOutputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Paket pindah HP `.posbackup` (R49-AC3). Wadah ZIP berisi:
 * - `data.posbak`    : backup database terenkripsi (format R38, dibuat [BackupExporter]).
 * - `foto.posbak`    : ZIP foto produk, dienkripsi format `.posbak` dengan password yang sama.
 * - `printer.posbak` : pengaturan printer (JSON) terenkripsi.
 * - `manifest.json`  : versi + SHA-256 tiap entri (hanya hash ciphertext, tanpa data toko).
 * Tidak ada data tanpa enkripsi selain manifest. Integritas dicek (SHA-256 + tag AES-GCM +
 * validasi skema restorer) sebelum database aktif ditimpa. Murni JVM agar bisa diuji.
 */
object PaketBackup {
    const val FORMAT = "posbackup"
    const val VERSI = 1
    const val DATA = "data.posbak"
    const val FOTO = "foto.posbak"
    const val PRINTER = "printer.posbak"
    const val MANIFEST = "manifest.json"
    const val UKURAN_MAKS = 512L * 1024 * 1024
    private const val FOTO_MAKS = 64L * 1024 * 1024

    class PaketRusakException(pesan: String) : Exception(pesan)

    data class Tambahan(val foto: Map<String, ByteArray>, val printer: PengaturanPrinter?)

    /**
     * Tulis paket ke [tujuan]. [tulisData] menulis `.posbak` database ke stream yang diberikan
     * (stream itu tidak boleh menutup ZIP; sudah dibungkus). Stream [tujuan] ditutup di akhir.
     */
    suspend fun tulis(
        tujuan: OutputStream,
        password: CharArray,
        versiApp: String,
        dibuatPada: Long,
        foto: Map<String, ByteArray>,
        printer: PengaturanPrinter?,
        tulisData: suspend (OutputStream) -> Unit,
    ) {
        val hash = LinkedHashMap<String, String>()
        ZipOutputStream(tujuan).use { zip ->
            suspend fun entri(nama: String, blok: suspend (OutputStream) -> Unit) {
                zip.putNextEntry(ZipEntry(nama))
                val md = MessageDigest.getInstance("SHA-256")
                val keluar = TanpaTutup(DigestOutputStream(zip, md))
                blok(keluar)
                keluar.flush()
                zip.closeEntry()
                hash[nama] = hex(md.digest())
            }
            entri(DATA) { tulisData(it) }
            entri(FOTO) { out -> enkripsi(out, password, zipFoto(foto)) }
            entri(PRINTER) { out -> enkripsi(out, password, printer?.let { jsonPrinter(it) }?.toByteArray(Charsets.UTF_8) ?: ByteArray(0)) }
            zip.putNextEntry(ZipEntry(MANIFEST))
            val m = JsonRingkas().str("format", FORMAT).num("versi", VERSI.toLong()).str("versiApp", versiApp)
                .num("dibuatPada", dibuatPada)
            hash.forEach { (k, v) -> m.str("sha256_" + k.substringBefore('.'), v) }
            zip.write(m.selesai().toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
    }

    /** true bila [awal] (beberapa byte pertama file) adalah wadah ZIP `.posbackup`. */
    fun apakahPaket(awal: ByteArray): Boolean = awal.size >= 2 && awal[0] == 'P'.code.toByte() && awal[1] == 'K'.code.toByte()

    /**
     * Validasi integritas wadah di [file]: manifest ada, format/versi cocok, dan SHA-256 tiap
     * entri sama. Melempar [PaketRusakException] bila tidak.
     */
    fun validasi(file: File) {
        val dihitung = HashMap<String, String>()
        var manifest: Map<String, Any?>? = null
        ZipInputStream(file.inputStream().buffered()).use { zip ->
            var e = zip.nextEntry
            val terlihat = HashSet<String>()
            while (e != null) {
                // Nama ganda ditolak: entri yang divalidasi harus sama dengan yang dipulihkan.
                if (!terlihat.add(e.name)) throw PaketRusakException("entri ganda ${e.name}")
                if (e.name == MANIFEST) {
                    manifest = JsonSederhana.parseObjek(String(bacaTerbatas(zip, 64 * 1024), Charsets.UTF_8))
                } else if (e.name in setOf(DATA, FOTO, PRINTER)) {
                    val md = MessageDigest.getInstance("SHA-256")
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = zip.read(buf)
                        if (n < 0) break
                        md.update(buf, 0, n)
                    }
                    dihitung[e.name] = hex(md.digest())
                }
                e = zip.nextEntry
            }
        }
        val m = manifest ?: throw PaketRusakException("manifest tidak ada")
        if (JsonSederhana.str(m, "format") != FORMAT) throw PaketRusakException("bukan posbackup")
        if ((JsonSederhana.num(m, "versi") ?: 0) > VERSI) throw PaketRusakException("versi paket lebih baru")
        for (nama in listOf(DATA, FOTO, PRINTER)) {
            val harap = JsonSederhana.str(m, "sha256_" + nama.substringBefore('.'))
            if (harap == null || harap != dihitung[nama]) throw PaketRusakException("checksum $nama tidak cocok")
        }
    }

    /** Stream entri `data.posbak` dari wadah (untuk [BackupRestorer.siapkan]). */
    fun bukaData(file: File): InputStream {
        val zip = ZipInputStream(file.inputStream().buffered())
        var e = zip.nextEntry
        while (e != null) {
            if (e.name == DATA) return zip
            e = zip.nextEntry
        }
        zip.close()
        throw PaketRusakException("data tidak ada")
    }

    /** Dekripsi foto + printer. Password salah / data diubah → exception (tag AES-GCM). */
    fun bacaTambahan(file: File, password: CharArray): Tambahan {
        var foto: Map<String, ByteArray> = emptyMap()
        var printer: PengaturanPrinter? = null
        ZipInputStream(file.inputStream().buffered()).use { zip ->
            var e = zip.nextEntry
            while (e != null) {
                when (e.name) {
                    FOTO -> foto = bacaZipFoto(dekripsi(zip, password))
                    PRINTER -> printer = dekripsi(zip, password).takeIf { it.isNotEmpty() }?.let { bacaPrinter(String(it, Charsets.UTF_8)) }
                }
                e = zip.nextEntry
            }
        }
        return Tambahan(foto, printer)
    }

    // ---------------------------------------------------------------- pembantu

    private fun hex(b: ByteArray): String {
        val sb = StringBuilder(b.size * 2)
        for (x in b) {
            val v = x.toInt() and 0xFF
            sb.append("0123456789abcdef"[v ushr 4]).append("0123456789abcdef"[v and 0x0F])
        }
        return sb.toString()
    }

    private class TanpaTutup(out: OutputStream) : FilterOutputStream(out) {
        override fun write(b: ByteArray, off: Int, len: Int) = out.write(b, off, len)
        override fun close() = flush()
    }

    private fun enkripsi(out: OutputStream, password: CharArray, data: ByteArray) {
        val pos = PosbakFormat.penulis(out, password)
        pos.write(data)
        pos.selesai()
        pos.close() // TanpaTutup: tidak menutup ZIP
    }

    private fun dekripsi(sumber: InputStream, password: CharArray): ByteArray {
        val masuk = PosbakFormat.pembaca(TanpaTutupIn(sumber), password)
        return bacaTerbatas(masuk, FOTO_MAKS)
    }

    private class TanpaTutupIn(src: InputStream) : java.io.FilterInputStream(src) {
        override fun close() = Unit
    }

    private fun bacaTerbatas(input: InputStream, maks: Long): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(64 * 1024)
        var total = 0L
        while (true) {
            val n = input.read(buf)
            if (n < 0) break
            total += n
            if (total > maks) throw PaketRusakException("entri terlalu besar")
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    private fun namaAman(n: String) = File(n).name.filter { it.isLetterOrDigit() || it in "-_." }.take(80)

    fun zipFoto(foto: Map<String, ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z ->
            foto.forEach { (nama, data) ->
                z.putNextEntry(ZipEntry(namaAman(nama)))
                z.write(data)
                z.closeEntry()
            }
        }
        return out.toByteArray()
    }

    fun bacaZipFoto(data: ByteArray): Map<String, ByteArray> {
        if (data.isEmpty()) return emptyMap()
        val hasil = LinkedHashMap<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(data)).use { z ->
            var e = z.nextEntry
            while (e != null) {
                val nama = namaAman(e.name)
                // Hanya nama file sederhana (cegah path traversal "../").
                if (nama.isNotEmpty() && !e.isDirectory && nama == e.name) hasil[nama] = bacaTerbatas(z, 8L * 1024 * 1024)
                e = z.nextEntry
            }
        }
        return hasil
    }

    fun jsonPrinter(p: PengaturanPrinter): String = JsonRingkas().str("nama", p.nama).str("alamat", p.alamat)
        .num("kolom", p.kolom.toLong()).bool("potong", p.potong).bool("cetakOtomatis", p.cetakOtomatis)
        .bool("qrRaster", p.qrRaster).bool("qrNomorStruk", p.qrNomorStruk).selesai()

    fun bacaPrinter(teks: String): PengaturanPrinter? {
        val m = JsonSederhana.parseObjek(teks) ?: return null
        return PengaturanPrinter(
            nama = JsonSederhana.str(m, "nama"),
            alamat = JsonSederhana.str(m, "alamat"),
            kolom = JsonSederhana.num(m, "kolom")?.toInt()?.takeIf { it == OpsiCetak.KOLOM_58MM || it == OpsiCetak.KOLOM_80MM } ?: OpsiCetak.KOLOM_58MM,
            potong = JsonSederhana.bool(m, "potong") ?: true,
            cetakOtomatis = JsonSederhana.bool(m, "cetakOtomatis") ?: false,
            qrRaster = JsonSederhana.bool(m, "qrRaster") ?: false,
            qrNomorStruk = JsonSederhana.bool(m, "qrNomorStruk") ?: false,
        )
    }
}
