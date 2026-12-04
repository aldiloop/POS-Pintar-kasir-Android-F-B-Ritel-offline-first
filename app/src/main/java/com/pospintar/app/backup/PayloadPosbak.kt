package com.pospintar.app.backup

import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.DigestInputStream
import java.security.DigestOutputStream
import java.security.MessageDigest

/*
 * Isi terenkripsi `.posbak` (T4A.3, R38-AC3). Murni JVM (tanpa org.json/Android) agar dapat
 * diuji unit. Ditulis/dibaca sebagai aliran: tidak ada salinan tanpa enkripsi di disk.
 *
 * Tata letak:
 *   "PPAY" | versi payload (int)
 *   'P' pembuka: versiSkema (int), versiAplikasi (str), dibuatPada (long)
 *   per tabel: 'T' nama, ddl, jumlah indeks + ddl indeks, jumlah kolom + nama kolom,
 *              lalu 'R' + nilai per baris, diakhiri 'E'
 *   'S' rahasia: jumlah + (kunci, nilai)   — hanya hash PIN & hash kode pemulihan
 *   'M' manifest (lihat [ManifestBackup]) | 'Z'
 *
 * SHA-256 payload = semua byte dari awal sampai dan termasuk tag 'M'.
 * SHA-256 tabel = nama kolom + baris dalam penyandian kanonik [Penyandi]; dihitung ulang dari
 * database sementara saat restore untuk membuktikan isi DB sama persis dengan backup (R38-AC8).
 */

/** Versi skema di backup lebih baru dari aplikasi (R38-AC6: "Perbarui aplikasi dulu"). */
class SkemaLebihBaruException(val versiBackup: Int) : IOException("skema lebih baru")

data class PembukaBackup(val versiSkema: Int, val versiAplikasi: String, val dibuatPada: Long)

data class SkemaTabel(val nama: String, val ddl: String, val indeks: List<String>, val kolom: List<String>)

class InfoTabel(val nama: String, val jumlah: Long, val sha256: ByteArray) {
    fun samaDengan(lain: InfoTabel): Boolean =
        nama == lain.nama && jumlah == lain.jumlah && MessageDigest.isEqual(sha256, lain.sha256)
}

data class OutletRingkas(val id: String, val nama: String)

class ManifestBackup(
    val versiAplikasi: String,
    val versiSkema: Int,
    val dibuatPada: Long,
    val outlet: List<OutletRingkas>,
    val tabel: List<InfoTabel>,
    val jumlahRahasia: Int,
    val sha256Payload: ByteArray,
)

/** Tag bagian payload (huruf ASCII P, T, R, E, S, M, Z). */
internal object Tag {
    const val PEMBUKA = 0x50
    const val TABEL = 0x54
    const val BARIS = 0x52
    const val AKHIR_TABEL = 0x45
    const val RAHASIA = 0x53
    const val MANIFEST = 0x4D
    const val SELESAI = 0x5A
}

/** Penyandian nilai kolom yang deterministik (dipakai menulis, membaca, dan menghitung hash). */
object Penyandi {
    private const val NULL = 0
    private const val INTEGER = 1
    private const val REAL = 2
    private const val TEKS = 3
    private const val BLOB = 4

    fun tulisNilai(out: DataOutputStream, v: Any?) {
        when (v) {
            null -> out.writeByte(NULL)
            is Long -> { out.writeByte(INTEGER); out.writeLong(v) }
            is Int -> { out.writeByte(INTEGER); out.writeLong(v.toLong()) }
            is Double -> { out.writeByte(REAL); out.writeLong(java.lang.Double.doubleToRawLongBits(v)) }
            is String -> { out.writeByte(TEKS); tulisTeks(out, v) }
            is ByteArray -> { out.writeByte(BLOB); out.writeInt(v.size); out.write(v) }
            else -> throw IllegalArgumentException("tipe kolom tidak didukung")
        }
    }

    fun bacaNilai(inp: DataInputStream): Any? = when (inp.readUnsignedByte()) {
        NULL -> null
        INTEGER -> inp.readLong()
        REAL -> java.lang.Double.longBitsToDouble(inp.readLong())
        TEKS -> bacaTeks(inp, BATAS_NILAI)
        BLOB -> ByteArray(panjang(inp, BATAS_NILAI)).also { inp.readFully(it) }
        else -> throw PosbakRusakException("tipe nilai")
    }

    fun tulisTeks(out: DataOutputStream, s: String) {
        val b = s.toByteArray(Charsets.UTF_8)
        out.writeInt(b.size)
        out.write(b)
    }

    fun bacaTeks(inp: DataInputStream, batas: Int): String {
        val b = ByteArray(panjang(inp, batas))
        inp.readFully(b)
        return String(b, Charsets.UTF_8)
    }

    fun panjang(inp: DataInputStream, batas: Int): Int {
        val n = inp.readInt()
        if (n < 0 || n > batas) throw PosbakRusakException("panjang di luar batas")
        return n
    }

    /** Sandikan satu baris (tag 'R' + nilai) ke [buf] yang dipakai ulang. */
    fun sandiBaris(nilai: Array<Any?>, buf: ByteArrayOutputStream): ByteArray {
        buf.reset()
        val d = DataOutputStream(buf)
        d.writeByte(Tag.BARIS)
        for (v in nilai) tulisNilai(d, v)
        d.flush()
        return buf.toByteArray()
    }

    fun sandiKolom(kolom: List<String>): ByteArray {
        val buf = ByteArrayOutputStream()
        val d = DataOutputStream(buf)
        d.writeInt(kolom.size)
        kolom.forEach { tulisTeks(d, it) }
        d.flush()
        return buf.toByteArray()
    }

    const val BATAS_NILAI = 64 shl 20
    const val BATAS_NAMA = 4096
    const val BATAS_DDL = 1 shl 20
}

/** Penghitung jumlah record + SHA-256 per tabel dalam penyandian kanonik. */
class HashTabel(private val nama: String, kolom: List<String>) {
    private val md = MessageDigest.getInstance("SHA-256").apply { update(Penyandi.sandiKolom(kolom)) }
    private val buf = ByteArrayOutputStream(256)
    var jumlah = 0L
        private set

    /** Tambah satu baris; mengembalikan byte kanonik baris (agar penulis tidak menyandi dua kali). */
    fun tambah(nilai: Array<Any?>): ByteArray {
        val b = Penyandi.sandiBaris(nilai, buf)
        md.update(b)
        jumlah++
        return b
    }

    fun hasil(): InfoTabel = InfoTabel(nama, jumlah, md.digest())
}

object NamaSql {
    private val POLA = Regex("^[A-Za-z_][A-Za-z0-9_]{0,127}$")
    fun aman(nama: String): Boolean = POLA.matches(nama)
    fun kutip(nama: String): String {
        require(aman(nama)) { "nama SQL tidak aman" }
        return "\"$nama\""
    }

    /** DDL dari backup hanya boleh CREATE TABLE / CREATE [UNIQUE] INDEX satu pernyataan. */
    fun ddlAman(ddl: String, indeks: Boolean): Boolean {
        val t = ddl.trimStart().uppercase()
        if (ddl.contains(';')) return false
        return if (indeks) t.startsWith("CREATE INDEX ") || t.startsWith("CREATE UNIQUE INDEX ")
        else t.startsWith("CREATE TABLE ")
    }
}

/** Penulis payload. Urutan pemanggilan: pembuka → (mulaiTabel → baris* → selesaiTabel)* → rahasia → selesai. */
class PenulisPayload(keluar: OutputStream) {
    private val mdPayload = MessageDigest.getInstance("SHA-256")
    private val digestOut = DigestOutputStream(keluar, mdPayload)
    private val out = DataOutputStream(java.io.BufferedOutputStream(digestOut, 64 * 1024))
    private val infoTabel = ArrayList<InfoTabel>()
    private var hashTabel: HashTabel? = null
    private var pembuka: PembukaBackup? = null
    private var jumlahRahasia = 0

    init {
        out.write(PayloadPosbak.MAGIC)
        out.writeInt(PayloadPosbak.VERSI)
    }

    fun tulisPembuka(p: PembukaBackup) {
        check(pembuka == null)
        pembuka = p
        out.writeByte(Tag.PEMBUKA)
        out.writeInt(p.versiSkema)
        Penyandi.tulisTeks(out, p.versiAplikasi)
        out.writeLong(p.dibuatPada)
    }

    fun mulaiTabel(s: SkemaTabel) {
        check(pembuka != null && hashTabel == null)
        require(NamaSql.aman(s.nama) && s.kolom.all { NamaSql.aman(it) })
        out.writeByte(Tag.TABEL)
        Penyandi.tulisTeks(out, s.nama)
        Penyandi.tulisTeks(out, s.ddl)
        out.writeInt(s.indeks.size)
        s.indeks.forEach { Penyandi.tulisTeks(out, it) }
        out.write(Penyandi.sandiKolom(s.kolom))
        hashTabel = HashTabel(s.nama, s.kolom)
    }

    fun tulisBaris(nilai: Array<Any?>) {
        val h = checkNotNull(hashTabel)
        out.write(h.tambah(nilai))
    }

    fun selesaiTabel(): InfoTabel {
        val h = checkNotNull(hashTabel)
        out.writeByte(Tag.AKHIR_TABEL)
        hashTabel = null
        return h.hasil().also { infoTabel.add(it) }
    }

    fun tulisRahasia(rahasia: Map<String, String>) {
        check(hashTabel == null)
        out.writeByte(Tag.RAHASIA)
        out.writeInt(rahasia.size)
        for ((k, v) in rahasia) {
            Penyandi.tulisTeks(out, k)
            Penyandi.tulisTeks(out, v)
        }
        jumlahRahasia = rahasia.size
    }

    /** Tulis manifest + penutup. Stream di bawahnya di-flush, tidak ditutup. */
    fun selesai(versiAplikasi: String, outlet: List<OutletRingkas>): ManifestBackup {
        val p = checkNotNull(pembuka)
        check(hashTabel == null)
        out.writeByte(Tag.MANIFEST)
        out.flush()
        val shaPayload = mdPayload.digest()
        digestOut.on(false)
        val m = ManifestBackup(versiAplikasi, p.versiSkema, p.dibuatPada, outlet, infoTabel.toList(), jumlahRahasia, shaPayload)
        PayloadPosbak.tulisManifest(out, m)
        out.writeByte(Tag.SELESAI)
        out.flush()
        return m
    }
}

/** Penerima data saat membaca payload (restorer menulis ke DB sementara). */
interface PenerimaPayload {
    fun pembuka(p: PembukaBackup)
    fun mulaiTabel(s: SkemaTabel)
    fun baris(nilai: Array<Any?>)
    fun selesaiTabel(nama: String)
    fun rahasia(isi: Map<String, String>)
}

object PayloadPosbak {
    val MAGIC: ByteArray = "PPAY".toByteArray(Charsets.US_ASCII)
    const val VERSI = 1
    private const val BATAS_TABEL = 512
    private const val BATAS_KOLOM = 1024
    private const val BATAS_RAHASIA = 100_000
    private const val BATAS_OUTLET = 10_000

    internal fun tulisManifest(out: DataOutputStream, m: ManifestBackup) {
        Penyandi.tulisTeks(out, m.versiAplikasi)
        out.writeInt(m.versiSkema)
        out.writeLong(m.dibuatPada)
        out.writeInt(m.outlet.size)
        m.outlet.forEach { Penyandi.tulisTeks(out, it.id); Penyandi.tulisTeks(out, it.nama) }
        out.writeInt(m.tabel.size)
        m.tabel.forEach {
            Penyandi.tulisTeks(out, it.nama)
            out.writeLong(it.jumlah)
            out.write(it.sha256)
        }
        out.writeInt(m.jumlahRahasia)
        out.write(m.sha256Payload)
    }

    private fun bacaManifest(d: DataInputStream): ManifestBackup {
        val versiApp = Penyandi.bacaTeks(d, Penyandi.BATAS_NAMA)
        val versiSkema = d.readInt()
        val dibuat = d.readLong()
        val jOutlet = d.readInt()
        if (jOutlet !in 0..BATAS_OUTLET) throw PosbakRusakException("jumlah outlet")
        val outlet = List(jOutlet) {
            OutletRingkas(Penyandi.bacaTeks(d, Penyandi.BATAS_NAMA), Penyandi.bacaTeks(d, Penyandi.BATAS_NAMA))
        }
        val jTabel = d.readInt()
        if (jTabel !in 0..BATAS_TABEL) throw PosbakRusakException("jumlah tabel")
        val tabel = List(jTabel) {
            val nama = Penyandi.bacaTeks(d, Penyandi.BATAS_NAMA)
            val jumlah = d.readLong()
            val sha = ByteArray(32).also { d.readFully(it) }
            InfoTabel(nama, jumlah, sha)
        }
        val jRahasia = d.readInt()
        val sha = ByteArray(32).also { d.readFully(it) }
        return ManifestBackup(versiApp, versiSkema, dibuat, outlet, tabel, jRahasia, sha)
    }

    /**
     * Baca seluruh payload, teruskan ke [penerima], lalu cocokkan jumlah record dan SHA-256 per
     * tabel serta SHA-256 payload dengan manifest (tahap 3 urutan validasi R38-AC6).
     * Melempar [PosbakRusakException] bila struktur atau hash tidak cocok. Galat dekripsi segmen
     * dari [PosbakInputStream] diteruskan apa adanya (juga [PosbakRusakException]).
     */
    fun bacaSemua(masuk: InputStream, penerima: PenerimaPayload): ManifestBackup {
        val mdPayload = MessageDigest.getInstance("SHA-256")
        val digestIn = DigestInputStream(java.io.BufferedInputStream(masuk, 64 * 1024), mdPayload)
        val d = DataInputStream(digestIn)
        try {
            val magic = ByteArray(MAGIC.size).also { d.readFully(it) }
            if (!magic.contentEquals(MAGIC)) throw PosbakRusakException("magic payload")
            if (d.readInt() != VERSI) throw PosbakRusakException("versi payload")
            if (d.readUnsignedByte() != Tag.PEMBUKA) throw PosbakRusakException("pembuka hilang")
            val pembuka = PembukaBackup(d.readInt(), Penyandi.bacaTeks(d, Penyandi.BATAS_NAMA), d.readLong())
            penerima.pembuka(pembuka)

            val dihitung = ArrayList<InfoTabel>()
            val namaDilihat = HashSet<String>()
            var rahasiaDiterima = -1
            while (true) {
                when (d.readUnsignedByte()) {
                    Tag.TABEL -> {
                        if (rahasiaDiterima >= 0) throw PosbakRusakException("urutan bagian")
                        if (dihitung.size >= BATAS_TABEL) throw PosbakRusakException("terlalu banyak tabel")
                        val s = bacaSkema(d)
                        if (!namaDilihat.add(s.nama)) throw PosbakRusakException("tabel ganda")
                        penerima.mulaiTabel(s)
                        val h = HashTabel(s.nama, s.kolom)
                        loop@ while (true) {
                            when (d.readUnsignedByte()) {
                                Tag.BARIS -> {
                                    val nilai = arrayOfNulls<Any?>(s.kolom.size)
                                    for (i in nilai.indices) nilai[i] = Penyandi.bacaNilai(d)
                                    h.tambah(nilai)
                                    penerima.baris(nilai)
                                }
                                Tag.AKHIR_TABEL -> break@loop
                                else -> throw PosbakRusakException("tag baris")
                            }
                        }
                        dihitung.add(h.hasil())
                        penerima.selesaiTabel(s.nama)
                    }
                    Tag.RAHASIA -> {
                        if (rahasiaDiterima >= 0) throw PosbakRusakException("rahasia ganda")
                        val n = d.readInt()
                        if (n !in 0..BATAS_RAHASIA) throw PosbakRusakException("jumlah rahasia")
                        val isi = LinkedHashMap<String, String>()
                        repeat(n) {
                            isi[Penyandi.bacaTeks(d, Penyandi.BATAS_NAMA)] = Penyandi.bacaTeks(d, Penyandi.BATAS_NAMA)
                        }
                        rahasiaDiterima = isi.size
                        penerima.rahasia(isi)
                    }
                    Tag.MANIFEST -> {
                        val shaDihitung = mdPayload.digest()
                        digestIn.on(false)
                        val m = bacaManifest(d)
                        if (d.readUnsignedByte() != Tag.SELESAI) throw PosbakRusakException("penutup hilang")
                        if (d.read() != -1) throw PosbakRusakException("data setelah penutup")
                        cocokkan(m, pembuka, dihitung, rahasiaDiterima, shaDihitung)
                        return m
                    }
                    else -> throw PosbakRusakException("tag bagian")
                }
            }
        } catch (e: EOFException) {
            throw PosbakRusakException("payload terpotong", e)
        }
    }

    /**
     * Tahap 4 validasi (R38-AC6), dijalankan SETELAH [bacaSemua] sukses: skema lebih baru dari
     * aplikasi ditolak ("Perbarui aplikasi dulu"); skema lebih lama diterima (dimigrasi Room).
     */
    fun validasiVersiSkema(m: ManifestBackup, versiAplikasi: Int) {
        if (m.versiSkema < 1) throw PosbakRusakException("versi skema")
        if (m.versiSkema > versiAplikasi) throw SkemaLebihBaruException(m.versiSkema)
    }

    private fun bacaSkema(d: DataInputStream): SkemaTabel {
        val nama = Penyandi.bacaTeks(d, Penyandi.BATAS_NAMA)
        val ddl = Penyandi.bacaTeks(d, Penyandi.BATAS_DDL)
        val jIndeks = d.readInt()
        if (jIndeks !in 0..BATAS_KOLOM) throw PosbakRusakException("jumlah indeks")
        val indeks = List(jIndeks) { Penyandi.bacaTeks(d, Penyandi.BATAS_DDL) }
        val jKolom = d.readInt()
        if (jKolom !in 1..BATAS_KOLOM) throw PosbakRusakException("jumlah kolom")
        val kolom = List(jKolom) { Penyandi.bacaTeks(d, Penyandi.BATAS_NAMA) }
        if (!NamaSql.aman(nama) || !kolom.all { NamaSql.aman(it) }) throw PosbakRusakException("nama tidak aman")
        if (kolom.toSet().size != kolom.size) throw PosbakRusakException("kolom ganda")
        if (!NamaSql.ddlAman(ddl, indeks = false) || !indeks.all { NamaSql.ddlAman(it, indeks = true) }) {
            throw PosbakRusakException("ddl tidak diizinkan")
        }
        return SkemaTabel(nama, ddl, indeks, kolom)
    }

    private fun cocokkan(
        m: ManifestBackup,
        p: PembukaBackup,
        dihitung: List<InfoTabel>,
        rahasia: Int,
        shaPayload: ByteArray,
    ) {
        if (!MessageDigest.isEqual(m.sha256Payload, shaPayload)) throw PosbakRusakException("sha payload")
        if (m.versiSkema != p.versiSkema || m.dibuatPada != p.dibuatPada) throw PosbakRusakException("pembuka vs manifest")
        if (m.jumlahRahasia != maxOf(rahasia, 0)) throw PosbakRusakException("jumlah rahasia")
        if (m.tabel.size != dihitung.size) throw PosbakRusakException("jumlah tabel")
        for (i in dihitung.indices) {
            if (!m.tabel[i].samaDengan(dihitung[i])) throw PosbakRusakException("hash tabel")
        }
    }
}
