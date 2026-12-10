package com.pospintar.app.util

import java.math.BigInteger
import java.security.KeyFactory
import java.security.PublicKey
import java.security.Signature
import java.security.interfaces.ECPublicKey
import java.security.spec.X509EncodedKeySpec
import java.util.Base64

/**
 * Kode aktivasi (kunci gratis pengganti Play Store), hanya flavor prod.
 *
 * Cara kerja (offline, tanpa server): kode aktivasi adalah TANDA TANGAN DIGITAL
 * (ECDSA P-256, "SHA256withECDSA") atas teks `pospintar-aktivasi-v1:<Device ID>`.
 * - Pemilik (Aldi) menyimpan KUNCI PRIVAT di komputernya sendiri. Hanya kunci privat
 *   yang bisa membuat kode. Generator: `tools/aktivasi/BuatKodeAktivasi.java`.
 * - APK hanya berisi KUNCI PUBLIK (dari file `app/kunci-aktivasi-publik.txt` lewat
 *   `BuildConfig.AKTIVASI_KUNCI_PUBLIK`). Kunci publik hanya bisa MEMERIKSA kode, tidak
 *   bisa membuatnya. Jadi orang yang membongkar APK tetap tidak bisa membuat kode sendiri.
 *   (Skema lama memakai secret bersama di dalam APK, sehingga bisa dibongkar.)
 * - Kode terikat Device ID: kode untuk HP A tidak berlaku di HP B.
 *
 * Bila kunci publik belum diisi (masih `BELUM_DIISI`), aktivasi SELALU gagal (aman: tidak
 * ada jalan pintas). Build prod rilis juga sengaja digagalkan Gradle dalam keadaan itu.
 *
 * Format kode: tanda tangan mentah r||s (64 byte) ditulis base32 dengan alfabet tanpa
 * O/0/I/1, jadi 103 karakter. Tampilan untuk manusia: kelompok 4 karakter dipisah '-'.
 * Spasi, baris baru, dan '-' diabaikan saat memeriksa (aman untuk tempel dari WhatsApp).
 *
 * Kode lama 8 karakter (skema HMAC) TIDAK diterima lagi untuk aktivasi baru
 * ([HasilPeriksa.KODE_LAMA]). HP yang SUDAH aktif tetap aktif, karena status aktif
 * di DataStore (aktivasiSelesai + aktivasiDeviceId) tidak berubah dan tidak pernah
 * diperiksa ulang terhadap kode (lihat [statusAktifBerlaku]).
 */
object Aktivasi {

    /** Alfabet kode: 32 karakter, tanpa O/0/I/1. */
    const val ALFABET_KODE = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    /** Awalan teks yang ditandatangani. Harus sama persis dengan generator pemilik. */
    const val AWALAN_PESAN = "pospintar-aktivasi-v1:"

    /** Nilai pengganti di file kunci publik selama pemilik belum mengisinya. */
    const val KUNCI_PLACEHOLDER = "BELUM_DIISI"

    /** Panjang tanda tangan mentah r||s (2 x 32 byte). */
    const val PANJANG_TANDA_TANGAN = 64

    /** Panjang kode: ceil(64 byte x 8 bit / 5 bit) = 103 karakter. */
    const val PANJANG_KODE = 103

    /** Panjang kode skema lama (HMAC), hanya untuk dikenali dan ditolak dengan pesan jelas. */
    const val PANJANG_KODE_LAMA = 8

    private const val ALGORITMA = "SHA256withECDSA"

    /** Order (n) kurva P-256 / secp256r1. */
    private val ORDER_P256 = BigInteger(
        "FFFFFFFF00000000FFFFFFFFFFFFFFFFBCE6FAADA7179E84F3B9CAC2FC632551",
        16,
    )

    /** Hasil pemeriksaan kode, supaya layar bisa memberi pesan yang tepat. */
    enum class HasilPeriksa {
        BERHASIL,
        DEVICE_ID_KOSONG,
        KUNCI_BELUM_DIPASANG,
        KOSONG,
        KODE_LAMA,
        FORMAT_SALAH,
        TIDAK_COCOK,
    }

    /** Teks yang ditandatangani untuk [deviceId]. */
    fun pesan(deviceId: String): ByteArray =
        (AWALAN_PESAN + deviceId.trim()).toByteArray(Charsets.UTF_8)

    /**
     * Periksa [kode] untuk [deviceId] memakai kunci publik (base64 X.509).
     * Urutan pemeriksaan sengaja tetap supaya pesan ke pengguna konsisten.
     */
    fun periksa(deviceId: String, kunciPublikBase64: String, kode: String): HasilPeriksa {
        if (deviceId.isBlank()) return HasilPeriksa.DEVICE_ID_KOSONG
        val kunci = bacaKunciPublik(kunciPublikBase64) ?: return HasilPeriksa.KUNCI_BELUM_DIPASANG
        val bersih = normalisasiKode(kode)
        if (bersih.isEmpty()) return HasilPeriksa.KOSONG
        if (bersih.length == PANJANG_KODE_LAMA && bersih.all { it in ALFABET_KODE }) {
            return HasilPeriksa.KODE_LAMA
        }
        val mentah = dekode(bersih) ?: return HasilPeriksa.FORMAT_SALAH
        return try {
            val verifikasi = Signature.getInstance(ALGORITMA)
            verifikasi.initVerify(kunci)
            verifikasi.update(pesan(deviceId))
            if (verifikasi.verify(mentahKeDer(mentah))) {
                HasilPeriksa.BERHASIL
            } else {
                HasilPeriksa.TIDAK_COCOK
            }
        } catch (e: Exception) {
            // Tanda tangan rusak / tidak valid secara kriptografi: anggap tidak cocok.
            HasilPeriksa.TIDAK_COCOK
        }
    }

    /** true hanya bila [periksa] menghasilkan [HasilPeriksa.BERHASIL]. */
    fun kodeBenar(deviceId: String, kunciPublikBase64: String, kode: String): Boolean =
        periksa(deviceId, kunciPublikBase64, kode) == HasilPeriksa.BERHASIL

    /**
     * Status aktif yang tersimpan masih berlaku di HP ini?
     * Demo selalu true. Prod: tersimpan selesai DAN Device ID tersimpan sama dengan HP ini.
     * Kode tidak diperiksa ulang di sini, jadi HP yang sudah aktif dengan kode lama tetap aktif.
     */
    fun statusAktifBerlaku(
        isDemo: Boolean,
        selesai: Boolean,
        deviceIdTersimpan: String?,
        deviceIdSekarang: String,
    ): Boolean = isDemo ||
        (deviceIdSekarang.isNotBlank() && selesai && deviceIdTersimpan == deviceIdSekarang)

    /**
     * Baca kunci publik base64 (X.509 SubjectPublicKeyInfo). Hasil null bila kosong,
     * masih [KUNCI_PLACEHOLDER], base64 rusak, bukan kunci EC, atau bukan kurva P-256.
     */
    fun bacaKunciPublik(base64: String): PublicKey? {
        val teks = base64.trim()
        if (teks.isEmpty() || teks == KUNCI_PLACEHOLDER) return null
        return try {
            val byte = Base64.getDecoder().decode(teks)
            val kunci = KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(byte))
            val ec = kunci as? ECPublicKey ?: return null
            val params = ec.params
            if (params.curve.field.fieldSize != 256 || params.order != ORDER_P256) return null
            ec
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Normalisasi input pengguna: huruf besar, buang semua spasi (termasuk baris baru, tab,
     * spasi tak-putus U+00A0) dan '-'. Karakter lain TIDAK dibuang, supaya kode yang salah
     * ketik ditolak sebagai format salah, bukan diam-diam diubah.
     */
    fun normalisasiKode(input: String): String =
        input.uppercase().filterNot { it.isWhitespace() || it == '\u00A0' || it == '-' }

    /**
     * Teks hasil pindai kamera tampak seperti kode aktivasi (103 karakter alfabet kode setelah
     * normalisasi)? Dipakai supaya barcode produk yang ikut terbaca kamera diabaikan.
     * Tidak memeriksa tanda tangan; itu tetap tugas [periksa].
     */
    fun miripKode(teks: String): Boolean {
        val bersih = normalisasiKode(teks)
        return bersih.length == PANJANG_KODE && bersih.all { it in ALFABET_KODE }
    }

    /** Kode untuk ditampilkan: kelompok 4 karakter dipisah '-'. */
    fun formatTampil(kode: String): String =
        normalisasiKode(kode).chunked(4).joinToString("-")

    /** Base32 (MSB dulu) dengan [ALFABET_KODE]; bit sisa di karakter terakhir diisi nol. */
    fun enkode(data: ByteArray): String {
        val sb = StringBuilder((data.size * 8 + 4) / 5)
        var penampung = 0
        var jumlahBit = 0
        for (b in data) {
            penampung = (penampung shl 8) or (b.toInt() and 0xFF)
            jumlahBit += 8
            while (jumlahBit >= 5) {
                jumlahBit -= 5
                sb.append(ALFABET_KODE[(penampung shr jumlahBit) and 0x1F])
            }
            penampung = penampung and ((1 shl jumlahBit) - 1)
        }
        if (jumlahBit > 0) {
            sb.append(ALFABET_KODE[(penampung shl (5 - jumlahBit)) and 0x1F])
        }
        return sb.toString()
    }

    /**
     * Kebalikan [enkode] untuk kode tanda tangan (harus tepat [PANJANG_KODE] karakter).
     * null bila panjang salah, ada karakter di luar alfabet, atau bit sisa tidak nol.
     */
    fun dekode(kode: String): ByteArray? {
        if (kode.length != PANJANG_KODE) return null
        val hasil = ByteArray(PANJANG_TANDA_TANGAN)
        var penampung = 0
        var jumlahBit = 0
        var idx = 0
        for (c in kode) {
            val nilai = ALFABET_KODE.indexOf(c)
            if (nilai < 0) return null
            penampung = (penampung shl 5) or nilai
            jumlahBit += 5
            if (jumlahBit >= 8) {
                jumlahBit -= 8
                if (idx >= hasil.size) return null
                hasil[idx++] = ((penampung shr jumlahBit) and 0xFF).toByte()
            }
            penampung = penampung and ((1 shl jumlahBit) - 1)
        }
        // 103 x 5 = 515 bit = 64 byte + 3 bit sisa, yang wajib nol.
        if (idx != hasil.size || penampung != 0) return null
        return hasil
    }

    /** Tanda tangan mentah r||s (64 byte) ke format DER (dibutuhkan Signature.verify). */
    fun mentahKeDer(mentah: ByteArray): ByteArray {
        require(mentah.size == PANJANG_TANDA_TANGAN) { "Panjang tanda tangan harus 64 byte" }
        val r = intDer(mentah.copyOfRange(0, 32))
        val s = intDer(mentah.copyOfRange(32, 64))
        val isi = r + s
        return byteArrayOf(0x30, isi.size.toByte()) + isi
    }

    /** Tanda tangan DER ke mentah r||s (64 byte). null bila DER tidak sesuai. */
    fun derKeMentah(der: ByteArray): ByteArray? {
        try {
            if (der.size < 8 || der[0] != 0x30.toByte()) return null
            if (der[1].toInt() and 0xFF != der.size - 2) return null
            var pos = 2
            val hasil = ByteArray(PANJANG_TANDA_TANGAN)
            for (bagian in 0 until 2) {
                if (der[pos] != 0x02.toByte()) return null
                val panjang = der[pos + 1].toInt() and 0xFF
                pos += 2
                var angka = der.copyOfRange(pos, pos + panjang)
                pos += panjang
                // Buang nol di depan (penanda bilangan positif).
                var awal = 0
                while (awal < angka.size - 1 && angka[awal] == 0.toByte()) awal++
                angka = angka.copyOfRange(awal, angka.size)
                if (angka.size > 32) return null
                System.arraycopy(angka, 0, hasil, bagian * 32 + (32 - angka.size), angka.size)
            }
            if (pos != der.size) return null
            return hasil
        } catch (e: IndexOutOfBoundsException) {
            return null
        }
    }

    /** Satu bilangan 32 byte (tanpa tanda) ke INTEGER DER. */
    private fun intDer(angka: ByteArray): ByteArray {
        var awal = 0
        while (awal < angka.size - 1 && angka[awal] == 0.toByte()) awal++
        var isi = angka.copyOfRange(awal, angka.size)
        if (isi[0].toInt() and 0x80 != 0) isi = byteArrayOf(0) + isi
        return byteArrayOf(0x02, isi.size.toByte()) + isi
    }
}
