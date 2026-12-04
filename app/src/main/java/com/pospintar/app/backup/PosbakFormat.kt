package com.pospintar.app.backup

import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Semua kegagalan membaca `.posbak` (password salah, file rusak/dipotong/diubah, bukan .posbak).
 * Sengaja satu jenis agar UI hanya menampilkan "Password salah atau file rusak" (R38-AC6).
 */
class PosbakRusakException(alasanInternal: String, penyebab: Throwable? = null) :
    IOException(alasanInternal, penyebab)

/**
 * Format kontainer `.posbak` versi 1 (T4A.1, T4A.2, R38-AC2, AC3). Hanya `javax.crypto` bawaan.
 *
 * Header (tanpa enkripsi, 38 byte, hanya parameter kripto):
 * ```
 * magic "POSBAK" (6) | versi format (1) | id KDF (1) | iterasi PBKDF2 (4, big-endian)
 * | panjang salt (1) | salt (16) | panjang prefiks nonce (1) | prefiks nonce (8)
 * ```
 * Badan: urutan segmen AES-256-GCM (tag 128 bit). Plaintext tiap segmen tepat [UKURAN_SEGMEN]
 * kecuali segmen terakhir (0..[UKURAN_SEGMEN] byte), sehingga di disk segmen non-terakhir
 * berukuran tetap `UKURAN_SEGMEN + 16` dan segmen terakhir dikenali dari akhir file.
 *
 * - Nonce 12 byte = prefiks acak 8 byte + nomor segmen 4 byte big-endian (unik per segmen).
 * - AAD = seluruh header + nomor segmen (4 byte) + penanda segmen terakhir (1 byte).
 *   Menukar urutan segmen mengubah nonce/AAD; memotong file di batas segmen membuat segmen yang
 *   kini terakhir didekripsi dengan penanda "terakhir" yang salah. Keduanya gagal verifikasi tag.
 * - Plaintext segmen baru dilepas ke pembaca setelah tag-nya terverifikasi.
 */
object PosbakFormat {
    val MAGIC: ByteArray = "POSBAK".toByteArray(Charsets.US_ASCII)
    const val VERSI_FORMAT: Int = 1
    const val KDF_PBKDF2_SHA256: Int = 1
    const val ITERASI_MINIMUM: Int = 600_000
    const val ITERASI_DEFAULT: Int = 600_000
    /** Batas atas agar file rusak/berbahaya tidak membuat HP menghitung KDF berjam-jam. */
    const val ITERASI_MAKSIMUM: Int = 10_000_000
    const val PANJANG_SALT: Int = 16
    const val PANJANG_PREFIKS_NONCE: Int = 8
    const val PANJANG_TAG_BIT: Int = 128
    const val PANJANG_TAG: Int = PANJANG_TAG_BIT / 8
    const val UKURAN_SEGMEN: Int = 1 shl 20
    const val PANJANG_HEADER: Int = 6 + 1 + 1 + 4 + 1 + PANJANG_SALT + 1 + PANJANG_PREFIKS_NONCE

    const val PASSWORD_MIN: Int = 8
    const val PASSWORD_MAKS: Int = 128

    private const val ALGORITMA_KDF = "PBKDF2WithHmacSHA256"
    private const val TRANSFORMASI = "AES/GCM/NoPadding"
    private const val PANJANG_KUNCI_BIT = 256

    enum class GalatPassword { TERLALU_PENDEK, TERLALU_PANJANG, TIDAK_SAMA }

    /** Validasi password backup (R38-AC1): 8–128 karakter, dua isian harus sama. null = valid. */
    fun validasiPassword(password: CharArray, ulangi: CharArray): GalatPassword? = when {
        password.size < PASSWORD_MIN -> GalatPassword.TERLALU_PENDEK
        password.size > PASSWORD_MAKS -> GalatPassword.TERLALU_PANJANG
        !password.contentEquals(ulangi) -> GalatPassword.TIDAK_SAMA
        else -> null
    }

    class Header(
        val versi: Int,
        val iterasi: Int,
        val salt: ByteArray,
        val prefiksNonce: ByteArray,
    ) {
        fun keBytes(): ByteArray {
            val bos = ByteArrayOutputStream(PANJANG_HEADER)
            DataOutputStream(bos).apply {
                write(MAGIC)
                writeByte(versi)
                writeByte(KDF_PBKDF2_SHA256)
                writeInt(iterasi)
                writeByte(salt.size)
                write(salt)
                writeByte(prefiksNonce.size)
                write(prefiksNonce)
                flush()
            }
            return bos.toByteArray()
        }
    }

    /** Baca dan validasi header (tahap 1 urutan validasi R38-AC6: magic dan versi format). */
    fun bacaHeader(input: InputStream): Header {
        val buf = ByteArray(PANJANG_HEADER)
        try {
            DataInputStream(input).readFully(buf)
        } catch (e: EOFException) {
            throw PosbakRusakException("header terpotong", e)
        }
        val d = DataInputStream(buf.inputStream())
        val magic = ByteArray(MAGIC.size).also { d.readFully(it) }
        if (!magic.contentEquals(MAGIC)) throw PosbakRusakException("bukan file posbak")
        val versi = d.readUnsignedByte()
        if (versi != VERSI_FORMAT) throw PosbakRusakException("versi format tidak dikenal")
        if (d.readUnsignedByte() != KDF_PBKDF2_SHA256) throw PosbakRusakException("KDF tidak dikenal")
        val iterasi = d.readInt()
        if (iterasi < ITERASI_MINIMUM || iterasi > ITERASI_MAKSIMUM) throw PosbakRusakException("iterasi di luar batas")
        if (d.readUnsignedByte() != PANJANG_SALT) throw PosbakRusakException("panjang salt")
        val salt = ByteArray(PANJANG_SALT).also { d.readFully(it) }
        if (d.readUnsignedByte() != PANJANG_PREFIKS_NONCE) throw PosbakRusakException("panjang nonce")
        val prefiks = ByteArray(PANJANG_PREFIKS_NONCE).also { d.readFully(it) }
        return Header(versi, iterasi, salt, prefiks)
    }

    /** Turunkan kunci AES-256 dari password (PBKDF2WithHmacSHA256). Lambat secara sengaja. */
    fun turunkanKunci(password: CharArray, salt: ByteArray, iterasi: Int): SecretKeySpec {
        val spec = PBEKeySpec(password, salt, iterasi, PANJANG_KUNCI_BIT)
        try {
            val mentah = SecretKeyFactory.getInstance(ALGORITMA_KDF).generateSecret(spec).encoded
            try {
                return SecretKeySpec(mentah, "AES")
            } finally {
                mentah.fill(0)
            }
        } finally {
            spec.clearPassword()
        }
    }

    /**
     * Mulai menulis `.posbak` ke [tujuan]. Header ditulis langsung. Data yang ditulis ke stream
     * hasil dienkripsi per segmen. WAJIB panggil [PosbakOutputStream.selesai] untuk menulis segmen
     * terakhir; `close()` tanpa `selesai()` sengaja menghasilkan file yang tidak valid sehingga
     * backup yang terhenti di tengah tidak pernah terbaca sebagai backup utuh.
     */
    fun penulis(
        tujuan: OutputStream,
        password: CharArray,
        random: SecureRandom = SecureRandom(),
        iterasi: Int = ITERASI_DEFAULT,
    ): PosbakOutputStream {
        require(iterasi in ITERASI_MINIMUM..ITERASI_MAKSIMUM)
        val salt = ByteArray(PANJANG_SALT).also { random.nextBytes(it) }
        val prefiks = ByteArray(PANJANG_PREFIKS_NONCE).also { random.nextBytes(it) }
        val header = Header(VERSI_FORMAT, iterasi, salt, prefiks)
        val kunci = turunkanKunci(password, salt, iterasi)
        val bytesHeader = header.keBytes()
        tujuan.write(bytesHeader)
        return PosbakOutputStream(tujuan, kunci, bytesHeader, prefiks)
    }

    /** Buka `.posbak` untuk dibaca. Melempar [PosbakRusakException] bila header tidak valid. */
    fun pembaca(sumber: InputStream, password: CharArray): PosbakInputStream {
        val header = bacaHeader(sumber)
        val kunci = turunkanKunci(password, header.salt, header.iterasi)
        return PosbakInputStream(sumber, kunci, header.keBytes(), header.prefiksNonce)
    }

    internal fun nonce(prefiks: ByteArray, nomor: Int): ByteArray {
        val n = ByteArray(PANJANG_PREFIKS_NONCE + 4)
        System.arraycopy(prefiks, 0, n, 0, PANJANG_PREFIKS_NONCE)
        n[8] = (nomor ushr 24).toByte()
        n[9] = (nomor ushr 16).toByte()
        n[10] = (nomor ushr 8).toByte()
        n[11] = nomor.toByte()
        return n
    }

    internal fun aad(header: ByteArray, nomor: Int, terakhir: Boolean): ByteArray {
        val a = ByteArray(header.size + 5)
        System.arraycopy(header, 0, a, 0, header.size)
        val p = header.size
        a[p] = (nomor ushr 24).toByte()
        a[p + 1] = (nomor ushr 16).toByte()
        a[p + 2] = (nomor ushr 8).toByte()
        a[p + 3] = nomor.toByte()
        a[p + 4] = if (terakhir) 1 else 0
        return a
    }

    internal fun cipher(mode: Int, kunci: SecretKeySpec, prefiks: ByteArray, nomor: Int, aad: ByteArray): Cipher =
        Cipher.getInstance(TRANSFORMASI).apply {
            init(mode, kunci, GCMParameterSpec(PANJANG_TAG_BIT, nonce(prefiks, nomor)))
            updateAAD(aad)
        }
}

/** Stream penulis segmen terenkripsi. Lihat [PosbakFormat.penulis]. */
class PosbakOutputStream internal constructor(
    private val tujuan: OutputStream,
    private val kunci: SecretKeySpec,
    private val header: ByteArray,
    private val prefiks: ByteArray,
) : OutputStream() {
    private val buffer = ByteArray(PosbakFormat.UKURAN_SEGMEN)
    private var terisi = 0
    private var nomor = 0
    private var selesai = false
    private var ditutup = false

    override fun write(b: Int) {
        write(byteArrayOf(b.toByte()), 0, 1)
    }

    override fun write(b: ByteArray, off: Int, len: Int) {
        check(!selesai && !ditutup) { "stream sudah ditutup" }
        var o = off
        var sisa = len
        while (sisa > 0) {
            // Segmen penuh baru dienkripsi saat ADA data berikutnya; segmen penuh terakhir ditangani selesai().
            if (terisi == buffer.size) tulisSegmen(terakhir = false)
            val n = minOf(sisa, buffer.size - terisi)
            System.arraycopy(b, o, buffer, terisi, n)
            terisi += n
            o += n
            sisa -= n
        }
    }

    /** Tulis segmen terakhir lalu flush. Setelah ini stream tidak dapat ditulis lagi. */
    fun selesai() {
        check(!selesai && !ditutup)
        tulisSegmen(terakhir = true)
        selesai = true
        tujuan.flush()
    }

    private fun tulisSegmen(terakhir: Boolean) {
        check(nomor != -1) { "jumlah segmen melebihi batas" }
        val c = PosbakFormat.cipher(
            Cipher.ENCRYPT_MODE, kunci, prefiks, nomor, PosbakFormat.aad(header, nomor, terakhir),
        )
        val hasil = c.doFinal(buffer, 0, terisi)
        tujuan.write(hasil)
        buffer.fill(0, 0, terisi)
        terisi = 0
        nomor++
    }

    override fun flush() {
        tujuan.flush()
    }

    override fun close() {
        if (ditutup) return
        ditutup = true
        buffer.fill(0)
        tujuan.close()
    }
}

/** Stream pembaca segmen; setiap segmen diverifikasi tag-nya sebelum isinya dilepas. */
class PosbakInputStream internal constructor(
    sumber: InputStream,
    private val kunci: SecretKeySpec,
    private val header: ByteArray,
    private val prefiks: ByteArray,
) : InputStream() {
    private val masuk = java.io.PushbackInputStream(sumber, 1)
    private val bacaan = ByteArray(PosbakFormat.UKURAN_SEGMEN + PosbakFormat.PANJANG_TAG)
    private var plain: ByteArray = ByteArray(0)
    private var posisi = 0
    private var nomor = 0
    private var habis = false

    /** Jumlah byte terenkripsi yang sudah dibaca (untuk indikator progres). */
    var byteDibaca: Long = PosbakFormat.PANJANG_HEADER.toLong()
        private set

    override fun read(): Int {
        val satu = ByteArray(1)
        val n = read(satu, 0, 1)
        return if (n <= 0) -1 else satu[0].toInt() and 0xFF
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int {
        if (len == 0) return 0
        while (posisi >= plain.size) {
            if (habis) return -1
            bacaSegmen()
        }
        val n = minOf(len, plain.size - posisi)
        System.arraycopy(plain, posisi, b, off, n)
        posisi += n
        return n
    }

    private fun bacaSegmen() {
        var total = 0
        while (total < bacaan.size) {
            val n = masuk.read(bacaan, total, bacaan.size - total)
            if (n < 0) break
            total += n
        }
        if (total < PosbakFormat.PANJANG_TAG) throw PosbakRusakException("segmen terpotong")
        byteDibaca += total
        // Segmen terakhir = tidak ada byte lagi setelahnya.
        val berikut = masuk.read()
        val terakhir = berikut < 0
        if (!terakhir) masuk.unread(berikut)
        if (!terakhir && total != bacaan.size) throw PosbakRusakException("ukuran segmen")
        try {
            val c = PosbakFormat.cipher(
                Cipher.DECRYPT_MODE, kunci, prefiks, nomor, PosbakFormat.aad(header, nomor, terakhir),
            )
            plain.fill(0)
            plain = c.doFinal(bacaan, 0, total)
        } catch (e: GeneralSecurityException) {
            throw PosbakRusakException("tag segmen tidak valid", e)
        } finally {
            bacaan.fill(0, 0, total)
        }
        posisi = 0
        nomor++
        if (nomor == 0) throw PosbakRusakException("jumlah segmen melebihi batas")
        if (terakhir) habis = true
    }

    override fun close() {
        plain.fill(0)
        masuk.close()
    }
}
