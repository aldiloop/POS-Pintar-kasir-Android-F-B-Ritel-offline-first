package com.pospintar.app.backup

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Random
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * T4A.12 (R38-AC2, AC3, AC6, AC14): format `.posbak` + payload di JVM, tanpa Android/SQLite.
 *
 * Pola "tanpa perubahan data" ditiru dengan [pulihkanKe]: isi dibaca ke staging dan baru
 * menggantikan data aktif bila SEMUA validasi lolos, sama seperti BackupRestorer yang memakai
 * database sementara.
 */
class PosbakFormatTest {

    /** Penerima yang menampung isi backup di memori (pengganti DB sementara). */
    private class Staging : PenerimaPayload {
        var pembuka: PembukaBackup? = null
        val tabel = LinkedHashMap<String, MutableList<Array<Any?>>>()
        val skema = LinkedHashMap<String, SkemaTabel>()
        var rahasia: Map<String, String> = emptyMap()
        private var aktif: String? = null

        override fun pembuka(p: PembukaBackup) { pembuka = p }
        override fun mulaiTabel(s: SkemaTabel) {
            skema[s.nama] = s
            tabel[s.nama] = ArrayList()
            aktif = s.nama
        }
        override fun baris(nilai: Array<Any?>) { tabel.getValue(aktif!!).add(nilai) }
        override fun selesaiTabel(nama: String) { aktif = null }
        override fun rahasia(isi: Map<String, String>) { rahasia = isi }
    }

    /** Hasil sukses: manifest + staging; galat: exception dilempar dan [aktif] tidak berubah. */
    private fun pulihkanKe(
        aktif: MutableMap<String, List<Array<Any?>>>,
        file: ByteArray,
        password: CharArray,
        versiAplikasi: Int = VERSI_APP,
    ): Pair<ManifestBackup, Staging> {
        val staging = Staging()
        val m = PosbakFormat.pembaca(ByteArrayInputStream(file), password).use { PayloadPosbak.bacaSemua(it, staging) }
        PayloadPosbak.validasiVersiSkema(m, versiAplikasi)
        aktif.clear()
        aktif.putAll(staging.tabel)
        return m to staging
    }

    private fun assertDitolak(file: ByteArray, password: CharArray = PASSWORD, versiAplikasi: Int = VERSI_APP) {
        val aktif = dataAktif()
        val sebelum = salin(aktif)
        try {
            pulihkanKe(aktif, file, password, versiAplikasi)
            fail("file seharusnya ditolak")
        } catch (e: PosbakRusakException) {
            // diharapkan: satu jenis galat untuk "Password salah atau file rusak"
        }
        assertSama(sebelum, aktif)
    }

    @Test fun roundTripDatasetKecil() {
        val aktif = dataAktif()
        val (m, st) = pulihkanKe(aktif, kecil, PASSWORD)
        assertEquals(VERSI_APP, m.versiSkema)
        assertEquals(DIBUAT, m.dibuatPada)
        assertEquals(listOf(OutletRingkas("o1", NAMA_OUTLET)), m.outlet)
        assertEquals(DATASET.keys.toList(), m.tabel.map { it.nama })
        DATASET.forEach { (nama, baris) ->
            assertEquals(baris.size.toLong(), m.tabel.first { it.nama == nama }.jumlah)
        }
        assertSama(DATASET, st.tabel)
        assertSama(DATASET, aktif)
        assertEquals(RAHASIA, st.rahasia)
        assertEquals(RAHASIA.size, m.jumlahRahasia)
        assertEquals(listOf(INDEKS_UJI), st.skema.getValue("orders").indeks)
    }

    @Test fun headerTidakMemuatDataUsaha() {
        val header = kecil.copyOfRange(0, PosbakFormat.PANJANG_HEADER)
        assertArrayEquals(PosbakFormat.MAGIC, header.copyOfRange(0, 6))
        assertFalse(String(header, Charsets.ISO_8859_1).contains(NAMA_OUTLET))
        // Seluruh file terenkripsi: nama outlet, nilai teks, dan hash PIN tidak terbaca polos.
        val isi = String(kecil, Charsets.ISO_8859_1)
        assertFalse(isi.contains(NAMA_OUTLET))
        assertFalse(isi.contains("NILAI-UNIK-123"))
        assertFalse(isi.contains("pbkdf2-sha256"))
    }

    @Test fun iterasiDanSaltTercatatDiHeader() {
        val h = PosbakFormat.bacaHeader(ByteArrayInputStream(kecil))
        assertTrue(h.iterasi >= 600_000)
        assertEquals(16, h.salt.size)
        assertEquals(8, h.prefiksNonce.size)
    }

    @Test fun passwordSalahDitolak() = assertDitolak(kecil, "password-lain-99".toCharArray())

    @Test fun satuByteDiubahDiTengahDitolak() {
        val rusak = besar.copyOf()
        rusak[rusak.size / 2] = (rusak[rusak.size / 2].toInt() xor 0x01).toByte()
        assertDitolak(rusak)
    }

    @Test fun satuByteHeaderDiubahDitolak() {
        val rusak = kecil.copyOf()
        rusak[20] = (rusak[20].toInt() xor 0x01).toByte() // di dalam salt
        assertDitolak(rusak)
    }

    @Test fun fileDipotongDiTengahSegmenDitolak() = assertDitolak(besar.copyOf(besar.size - 10))

    @Test fun fileDipotongTepatDiBatasSegmenDitolak() {
        val satuSegmen = PosbakFormat.PANJANG_HEADER + PosbakFormat.UKURAN_SEGMEN + PosbakFormat.PANJANG_TAG
        assertTrue(besar.size > satuSegmen * 2)
        assertDitolak(besar.copyOf(satuSegmen))
    }

    @Test fun duaSegmenDitukarDitolak() {
        val seg = PosbakFormat.UKURAN_SEGMEN + PosbakFormat.PANJANG_TAG
        val awal = PosbakFormat.PANJANG_HEADER
        val tukar = besar.copyOf()
        System.arraycopy(besar, awal + seg, tukar, awal, seg)
        System.arraycopy(besar, awal, tukar, awal + seg, seg)
        assertDitolak(tukar)
    }

    @Test fun bukanFilePosbakDitolak() {
        assertDitolak("SQLite format 3\u0000 bukan backup".toByteArray())
        assertDitolak(ByteArray(0))
        assertDitolak(ByteArray(4096).also { Random(7).nextBytes(it) })
    }

    @Test fun headerSajaTanpaSegmenDitolak() = assertDitolak(kecil.copyOf(PosbakFormat.PANJANG_HEADER))

    @Test fun backupTerhentiTanpaSelesaiDitolak() {
        val bos = ByteArrayOutputStream()
        val pos = PosbakFormat.penulis(bos, PASSWORD)
        val w = PenulisPayload(pos)
        w.tulisPembuka(PembukaBackup(VERSI_APP, "1.0.0", DIBUAT))
        pos.close() // galat di tengah ekspor: tanpa selesai() → tanpa segmen terakhir
        assertDitolak(bos.toByteArray())
    }

    @Test fun isiPayloadDiubahSebelumEnkripsiTerdeteksiManifest() {
        // Payload diubah (satu karakter nilai teks) lalu dienkripsi ulang dengan sah:
        // tag segmen lolos, tetapi SHA-256 tabel/payload tidak cocok dengan manifest.
        val polos = ByteArrayOutputStream()
        tulisPayload(polos, DATASET, VERSI_APP)
        val bytes = polos.toByteArray()
        val target = "NILAI-UNIK-123".toByteArray()
        val i = indeksDari(bytes, target)
        assertTrue(i >= 0)
        bytes[i] = 'X'.code.toByte()
        val bos = ByteArrayOutputStream()
        PosbakFormat.penulis(bos, PASSWORD).apply { write(bytes); selesai(); close() }
        assertDitolak(bos.toByteArray())
    }

    @Test fun skemaLebihBaruDitolakSetelahValidasiUtuh() {
        val aktif = dataAktif()
        val sebelum = salin(aktif)
        try {
            pulihkanKe(aktif, skemaBaru, PASSWORD)
            fail("skema lebih baru harus ditolak")
        } catch (e: SkemaLebihBaruException) {
            assertEquals(VERSI_APP + 1, e.versiBackup)
        }
        assertSama(sebelum, aktif)
    }

    @Test fun skemaLebihLamaDiterima() {
        val (m, _) = pulihkanKe(dataAktif(), kecil, PASSWORD, versiAplikasi = VERSI_APP + 1)
        assertEquals(VERSI_APP, m.versiSkema)
    }

    @Test fun validasiPassword() {
        assertEquals(PosbakFormat.GalatPassword.TERLALU_PENDEK, PosbakFormat.validasiPassword("1234567".toCharArray(), "1234567".toCharArray()))
        assertNull(PosbakFormat.validasiPassword("12345678".toCharArray(), "12345678".toCharArray()))
        val maks = CharArray(128) { 'a' }
        assertNull(PosbakFormat.validasiPassword(maks, maks.copyOf()))
        val lebih = CharArray(129) { 'a' }
        assertEquals(PosbakFormat.GalatPassword.TERLALU_PANJANG, PosbakFormat.validasiPassword(lebih, lebih.copyOf()))
        assertEquals(PosbakFormat.GalatPassword.TIDAK_SAMA, PosbakFormat.validasiPassword("password-a".toCharArray(), "password-b".toCharArray()))
    }

    @Test fun ddlSelainCreateTableDitolak() {
        assertTrue(NamaSql.ddlAman("CREATE TABLE `x` (`id` TEXT NOT NULL, PRIMARY KEY(`id`))", indeks = false))
        assertTrue(NamaSql.ddlAman("CREATE UNIQUE INDEX `i` ON `x` (`id`)", indeks = true))
        assertFalse(NamaSql.ddlAman("CREATE TRIGGER t AFTER INSERT ON x BEGIN DELETE FROM x; END", indeks = false))
        assertFalse(NamaSql.ddlAman("CREATE TABLE x (id TEXT); DROP TABLE y", indeks = false))
        assertFalse(NamaSql.aman("x\"; DROP"))
    }

    companion object {
        private val PASSWORD = "password-uji-123".toCharArray()
        private const val VERSI_APP = 1
        private const val DIBUAT = 1_733_300_000_000L
        private const val NAMA_OUTLET = "Toko Uji Rahasia"
        private const val INDEKS_UJI = "CREATE INDEX `index_orders_n` ON `orders` (`n`)"
        private val RAHASIA = mapOf("pin_hash_u1" to "pbkdf2-sha256\$120000\$c2FsdA==\$aGFzaA==")
        private val KOLOM = listOf("id", "n", "x", "b", "t")

        private val DATASET: Map<String, List<Array<Any?>>> = linkedMapOf(
            "outlets" to listOf(arrayOf<Any?>("o1", 1L, null, null, NAMA_OUTLET)),
            "orders" to listOf(
                arrayOf<Any?>("a", 12_500L, 1.5, byteArrayOf(1, 2, 3), "NILAI-UNIK-123"),
                arrayOf<Any?>("b", -3L, null, null, "Teh Manis ☕"),
                arrayOf<Any?>("c", Long.MAX_VALUE, -0.0, ByteArray(0), null),
            ),
            "kosong" to emptyList(),
        )

        private fun ddl(nama: String) =
            "CREATE TABLE `$nama` (`id` TEXT NOT NULL, `n` INTEGER, `x` REAL, `b` BLOB, `t` TEXT, PRIMARY KEY(`id`))"

        private fun tulisPayload(out: java.io.OutputStream, data: Map<String, List<Array<Any?>>>, versiSkema: Int) {
            val w = PenulisPayload(out)
            w.tulisPembuka(PembukaBackup(versiSkema, "1.0.0", DIBUAT))
            for ((nama, baris) in data) {
                w.mulaiTabel(SkemaTabel(nama, ddl(nama), if (nama == "orders") listOf(INDEKS_UJI) else emptyList(), KOLOM))
                baris.forEach { w.tulisBaris(it) }
                w.selesaiTabel()
            }
            w.tulisRahasia(RAHASIA)
            w.selesai("1.0.0", listOf(OutletRingkas("o1", NAMA_OUTLET)))
        }

        private fun buat(data: Map<String, List<Array<Any?>>>, versiSkema: Int = VERSI_APP): ByteArray {
            val bos = ByteArrayOutputStream()
            val pos = PosbakFormat.penulis(bos, PASSWORD)
            tulisPayload(pos, data, versiSkema)
            pos.selesai()
            pos.close()
            return bos.toByteArray()
        }

        /** PBKDF2 600.000 iterasi lambat: file uji dibuat sekali. */
        private val kecil: ByteArray by lazy { buat(DATASET) }
        private val skemaBaru: ByteArray by lazy { buat(DATASET, VERSI_APP + 1) }

        /** ±2,6 MiB → tiga segmen (dua penuh + terakhir), untuk uji tukar/potong segmen. */
        private val besar: ByteArray by lazy {
            val acak = Random(42)
            val baris = List(5) { i ->
                arrayOf<Any?>("blob-$i", i.toLong(), null, ByteArray(520 * 1024).also { acak.nextBytes(it) }, null)
            }
            buat(linkedMapOf("lampiran" to baris))
        }

        private fun dataAktif(): MutableMap<String, List<Array<Any?>>> =
            linkedMapOf("outlets" to listOf(arrayOf<Any?>("lama", 9L, null, null, "Data HP saat ini")))

        private fun salin(m: Map<String, List<Array<Any?>>>): Map<String, List<Array<Any?>>> =
            m.mapValues { (_, v) -> v.map { it.copyOf() } }

        private fun assertSama(a: Map<String, List<Array<Any?>>>, b: Map<String, List<Array<Any?>>>) {
            assertEquals(a.keys, b.keys)
            for (k in a.keys) {
                val x = a.getValue(k)
                val y = b.getValue(k)
                assertEquals(x.size, y.size)
                for (i in x.indices) {
                    assertEquals(x[i].size, y[i].size)
                    for (j in x[i].indices) {
                        val p = x[i][j]
                        val q = y[i][j]
                        if (p is ByteArray) assertArrayEquals(p, q as ByteArray)
                        else if (p is Double) assertEquals(java.lang.Double.doubleToRawLongBits(p), java.lang.Double.doubleToRawLongBits(q as Double))
                        else assertEquals(p, q)
                    }
                }
            }
        }

        private fun indeksDari(data: ByteArray, cari: ByteArray): Int {
            outer@ for (i in 0..data.size - cari.size) {
                for (j in cari.indices) if (data[i + j] != cari[j]) continue@outer
                return i
            }
            return -1
        }
    }
}
