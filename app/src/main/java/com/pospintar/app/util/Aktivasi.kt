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
 * Flavor demo tidak memakai aktivasi sama sekali.
 *
 * Cara kerja (offline, tanpa server): kode aktivasi berisi TANDA TANGAN DIGITAL
 * (ECDSA P-256, "SHA256withECDSA") atas teks
 * `pospintar-aktivasi-v2:<Device ID>:<terbitHari>:<berlakuSampaiHari>`.
 * - Pemilik (Aldi) menyimpan KUNCI PRIVAT di komputernya sendiri. Hanya kunci privat
 *   yang bisa membuat kode. Generator: `tools/aktivasi/BuatKodeAktivasi.java`.
 * - APK hanya berisi KUNCI PUBLIK (dari file `app/kunci-aktivasi-publik.txt` lewat
 *   `BuildConfig.AKTIVASI_KUNCI_PUBLIK`). Kunci publik hanya bisa MEMERIKSA kode, tidak
 *   bisa membuatnya. Jadi orang yang membongkar APK tetap tidak bisa membuat kode sendiri.
 * - Kode terikat Device ID: kode untuk HP A tidak berlaku di HP B.
 * - Kode juga membawa MASA BERLAKU yang ikut ditandatangani, jadi tanggalnya tidak bisa
 *   diubah tanpa merusak tanda tangan.
 *
 * Bila kunci publik belum diisi (masih `BELUM_DIISI`), aktivasi SELALU gagal (aman: tidak
 * ada jalan pintas). Build prod rilis juga sengaja digagalkan Gradle dalam keadaan itu.
 *
 * Format kode v2 (68 byte, ditulis base32 dengan alfabet tanpa O/0/I/1 = 109 karakter):
 * - 2 byte terbitHari: tanggal kode dibuat, sebagai "epoch day" (jumlah hari sejak
 *   1970-01-01, sama dengan `LocalDate.toEpochDay()`), big-endian tanpa tanda.
 * - 2 byte berlakuSampaiHari: hari TERAKHIR kode masih berlaku (ikut dihitung), epoch day,
 *   big-endian tanpa tanda. Nilai 0 berarti selamanya.
 * - 64 byte tanda tangan mentah r||s.
 * 1 bit sisa di karakter terakhir wajib nol. Tampilan untuk manusia: kelompok 4 karakter
 * dipisah '-'. Spasi, baris baru, dan '-' diabaikan saat memeriksa (aman untuk tempel
 * dari WhatsApp). Kode v1 (103 karakter, tanpa masa berlaku) tidak pernah dibagikan,
 * jadi sekarang ditolak sebagai format salah.
 *
 * Masa berlaku (lihat [statusMasa]):
 * - Peringatan mulai H-7 (7 hari sebelum hari terakhir sampai hari terakhir).
 * - Tenggang 3 hari setelah hari terakhir: aplikasi masih bisa dipakai penuh.
 * - Setelah tenggang habis, hanya PENJUALAN BARU yang diblokir ([bolehPenjualan]).
 *   Data tidak dikunci: laporan, backup, dan riwayat tetap bisa dibuka.
 * - Jam mundur: bila jam HP lebih dari 1 hari di belakang waktu tertinggi yang pernah
 *   tercatat, atau tanggal HP lebih dari 1 hari sebelum tanggal terbit kode, statusnya
 *   [StatusMasa.JamMundur] dan penjualan baru juga diblokir sampai jam diperbaiki.
 * - Perpanjangan memakai kode baru; aturan penggantian ada di [bolehGanti].
 *
 * HP yang SUDAH aktif sebelum versi ini (tanpa data masa berlaku) tetap dianggap
 * SELAMANYA, karena status aktif di DataStore tidak diperiksa ulang terhadap kode
 * (lihat [statusAktifBerlaku]). Kode lama 8 karakter (skema HMAC) tidak diterima lagi
 * untuk aktivasi baru ([HasilPeriksa.KODE_LAMA]).
 */
object Aktivasi {

    /** Alfabet kode: 32 karakter, tanpa O/0/I/1. */
    const val ALFABET_KODE = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    /** Awalan teks yang ditandatangani. Harus sama persis dengan generator pemilik. */
    const val AWALAN_PESAN = "pospintar-aktivasi-v2:"

    /** Nilai pengganti di file kunci publik selama pemilik belum mengisinya. */
    const val KUNCI_PLACEHOLDER = "BELUM_DIISI"

    /** Panjang tanda tangan mentah r||s (2 x 32 byte). */
    const val PANJANG_TANDA_TANGAN = 64

    /** Panjang data kode: 2 byte terbit + 2 byte berlaku sampai + 64 byte tanda tangan. */
    const val PANJANG_DATA = 68

    /** Panjang kode: ceil(68 byte x 8 bit / 5 bit) = 109 karakter. */
    const val PANJANG_KODE = 109

    /** Panjang kode skema lama (HMAC), hanya untuk dikenali dan ditolak dengan pesan jelas. */
    const val PANJANG_KODE_LAMA = 8

    /** Nilai berlakuSampaiHari di dalam kode yang berarti selamanya. */
    const val HARI_SELAMANYA = 0L

    /** Nilai terbesar yang muat di 2 byte (sekitar tahun 2149). */
    const val HARI_MAKS = 0xFFFFL

    /** Peringatan mulai bila sisa hari (sampai hari terakhir) 7 atau kurang. */
    const val HARI_PERINGATAN = 7L

    /** Jumlah hari tenggang setelah hari terakhir masa berlaku. */
    const val HARI_TENGGANG = 3L

    /** Satu hari dalam milidetik. */
    const val MS_PER_HARI = 86_400_000L

    /** Jam HP boleh mundur paling banyak 1 hari dari waktu tertinggi sebelum dianggap curang. */
    const val TOLERANSI_MUNDUR_MS = MS_PER_HARI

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

        /** Kode asli, tetapi hari terakhirnya sudah lewat (tidak ada tenggang untuk kode lama). */
        KEDALUWARSA,

        /** Kode asli, tetapi masa berlakunya lebih pendek dari yang sedang aktif di HP ini. */
        LEBIH_PENDEK,
    }

    /**
     * Isi kode yang tanda tangannya sudah terbukti sah.
     * [berlakuSampaiHari] null berarti selamanya; selain itu hari terakhir (ikut dihitung).
     */
    data class IsiKode(val terbitHari: Long, val berlakuSampaiHari: Long?)

    /** Hasil [bacaKode]: [isi] hanya terisi bila [hasil] = [HasilPeriksa.BERHASIL]. */
    data class HasilKode(val hasil: HasilPeriksa, val isi: IsiKode?)

    /**
     * Status masa berlaku aktivasi di HP ini, dihitung oleh [statusMasa].
     * Semua hari memakai epoch day (lihat KDoc [Aktivasi]).
     */
    sealed class StatusMasa {
        /** Flavor demo: aktivasi tidak dipakai. */
        object TidakPerlu : StatusMasa()

        /** Kode selamanya, atau HP yang aktif sebelum ada masa berlaku. */
        object Selamanya : StatusMasa()

        /** Masih lebih dari 7 hari sampai hari terakhir. */
        data class Aktif(val berlakuSampaiHari: Long, val sisaHari: Long) : StatusMasa()

        /** H-7 sampai hari terakhir ([sisaHari] 7 sampai 0; 0 = hari ini hari terakhir). */
        data class Peringatan(val berlakuSampaiHari: Long, val sisaHari: Long) : StatusMasa()

        /**
         * 3 hari setelah hari terakhir. [sisaHariTenggang] = sisa hari tenggang termasuk
         * hari ini: 3 pada hari pertama setelah habis, 1 pada hari tenggang terakhir.
         */
        data class Tenggang(val berlakuSampaiHari: Long, val sisaHariTenggang: Long) : StatusMasa()

        /** Masa berlaku dan tenggang sudah habis: penjualan baru diblokir. */
        data class Habis(val berlakuSampaiHari: Long) : StatusMasa()

        /** Jam/tanggal HP terdeteksi mundur: penjualan baru diblokir sampai jam diperbaiki. */
        data class JamMundur(val berlakuSampaiHari: Long) : StatusMasa()
    }

    /**
     * Teks yang ditandatangani: Device ID, hari terbit, dan hari terakhir berlaku
     * ([berlakuSampaiHari] = [HARI_SELAMANYA] untuk selamanya).
     */
    fun pesan(deviceId: String, terbitHari: Long, berlakuSampaiHari: Long): ByteArray =
        (AWALAN_PESAN + deviceId.trim() + ":" + terbitHari + ":" + berlakuSampaiHari)
            .toByteArray(Charsets.UTF_8)

    /**
     * Susun kode dari tanda tangan mentah r||s (dipakai generator dan test).
     * [berlakuSampaiHari] null berarti selamanya.
     */
    fun susunKode(terbitHari: Long, berlakuSampaiHari: Long?, tandaTanganMentah: ByteArray): String {
        val berlaku = berlakuSampaiHari ?: HARI_SELAMANYA
        require(terbitHari in 0..HARI_MAKS && berlaku in 0..HARI_MAKS) { "Hari di luar jangkauan 2 byte" }
        require(tandaTanganMentah.size == PANJANG_TANDA_TANGAN) { "Panjang tanda tangan harus 64 byte" }
        val data = ByteArray(PANJANG_DATA)
        data[0] = (terbitHari shr 8).toByte()
        data[1] = terbitHari.toByte()
        data[2] = (berlaku shr 8).toByte()
        data[3] = berlaku.toByte()
        System.arraycopy(tandaTanganMentah, 0, data, 4, PANJANG_TANDA_TANGAN)
        return enkode(data)
    }

    /**
     * Periksa [kode] untuk [deviceId] memakai kunci publik (base64 X.509) dan kembalikan
     * isinya bila sah. Urutan pemeriksaan sengaja tetap supaya pesan ke pengguna konsisten.
     * Fungsi ini TIDAK memeriksa tanggal; itu tugas [bolehGanti] dan [statusMasa].
     */
    fun bacaKode(deviceId: String, kunciPublikBase64: String, kode: String): HasilKode {
        if (deviceId.isBlank()) return gagal(HasilPeriksa.DEVICE_ID_KOSONG)
        val kunci = bacaKunciPublik(kunciPublikBase64) ?: return gagal(HasilPeriksa.KUNCI_BELUM_DIPASANG)
        val bersih = normalisasiKode(kode)
        if (bersih.isEmpty()) return gagal(HasilPeriksa.KOSONG)
        if (bersih.length == PANJANG_KODE_LAMA && bersih.all { it in ALFABET_KODE }) {
            return gagal(HasilPeriksa.KODE_LAMA)
        }
        val data = dekode(bersih) ?: return gagal(HasilPeriksa.FORMAT_SALAH)
        val terbit = ((data[0].toLong() and 0xFF) shl 8) or (data[1].toLong() and 0xFF)
        val berlaku = ((data[2].toLong() and 0xFF) shl 8) or (data[3].toLong() and 0xFF)
        if (berlaku != HARI_SELAMANYA && berlaku < terbit) return gagal(HasilPeriksa.FORMAT_SALAH)
        val mentah = data.copyOfRange(4, PANJANG_DATA)
        return try {
            val verifikasi = Signature.getInstance(ALGORITMA)
            verifikasi.initVerify(kunci)
            verifikasi.update(pesan(deviceId, terbit, berlaku))
            if (verifikasi.verify(mentahKeDer(mentah))) {
                HasilKode(
                    HasilPeriksa.BERHASIL,
                    IsiKode(terbit, if (berlaku == HARI_SELAMANYA) null else berlaku),
                )
            } else {
                gagal(HasilPeriksa.TIDAK_COCOK)
            }
        } catch (e: Exception) {
            // Tanda tangan rusak / tidak valid secara kriptografi: anggap tidak cocok.
            gagal(HasilPeriksa.TIDAK_COCOK)
        }
    }

    private fun gagal(hasil: HasilPeriksa) = HasilKode(hasil, null)

    /** Sama dengan [bacaKode] tetapi hanya hasilnya (tanpa isi kode). */
    fun periksa(deviceId: String, kunciPublikBase64: String, kode: String): HasilPeriksa =
        bacaKode(deviceId, kunciPublikBase64, kode).hasil

    /** true hanya bila [periksa] menghasilkan [HasilPeriksa.BERHASIL]. */
    fun kodeBenar(deviceId: String, kunciPublikBase64: String, kode: String): Boolean =
        periksa(deviceId, kunciPublikBase64, kode) == HasilPeriksa.BERHASIL

    /**
     * Status aktif yang tersimpan masih berlaku di HP ini?
     * Demo selalu true. Prod: tersimpan selesai DAN Device ID tersimpan sama dengan HP ini.
     * Kode tidak diperiksa ulang di sini, jadi HP yang sudah aktif dengan kode lama tetap aktif.
     * Masa berlaku dihitung terpisah oleh [statusMasa].
     */
    fun statusAktifBerlaku(
        isDemo: Boolean,
        selesai: Boolean,
        deviceIdTersimpan: String?,
        deviceIdSekarang: String,
    ): Boolean = isDemo ||
        (deviceIdSekarang.isNotBlank() && selesai && deviceIdTersimpan == deviceIdSekarang)

    /**
     * Hitung status masa berlaku. Fungsi murni: waktu disuntikkan pemanggil.
     *
     * @param berlakuSampaiHari hari terakhir berlaku; null = selamanya (kode selamanya atau
     *   HP yang aktif sebelum ada masa berlaku). Selamanya tidak pernah diblokir dan tidak
     *   pernah dianggap jam mundur.
     * @param terbitHari hari terbit kode yang aktif; null bila tidak diketahui.
     * @param hariIni epoch day menurut jam dan zona waktu HP.
     * @param sekarangMs jam HP sekarang (milidetik sejak 1970).
     * @param waktuTertinggiMs jam HP tertinggi yang pernah tercatat (lihat [waktuTertinggiBaru]).
     *
     * Urutan: demo, selamanya, jam mundur, lalu sisa hari = berlakuSampaiHari - hariIni:
     * lebih dari 7 Aktif; 7 sampai 0 Peringatan; -1 sampai -3 Tenggang; kurang dari -3 Habis.
     */
    fun statusMasa(
        isDemo: Boolean,
        berlakuSampaiHari: Long?,
        terbitHari: Long?,
        hariIni: Long,
        sekarangMs: Long,
        waktuTertinggiMs: Long?,
    ): StatusMasa {
        if (isDemo) return StatusMasa.TidakPerlu
        val sampai = berlakuSampaiHari ?: return StatusMasa.Selamanya
        val mundurDariTertinggi = waktuTertinggiMs != null && sekarangMs < waktuTertinggiMs - TOLERANSI_MUNDUR_MS
        val sebelumTerbit = terbitHari != null && hariIni < terbitHari - 1
        if (mundurDariTertinggi || sebelumTerbit) return StatusMasa.JamMundur(sampai)
        val sisa = sampai - hariIni
        return when {
            sisa > HARI_PERINGATAN -> StatusMasa.Aktif(sampai, sisa)
            sisa >= 0 -> StatusMasa.Peringatan(sampai, sisa)
            sisa >= -HARI_TENGGANG -> StatusMasa.Tenggang(sampai, HARI_TENGGANG + sisa + 1)
            else -> StatusMasa.Habis(sampai)
        }
    }

    /** Penjualan baru boleh dibuat? false hanya untuk [StatusMasa.Habis] dan [StatusMasa.JamMundur]. */
    fun bolehPenjualan(status: StatusMasa): Boolean =
        status !is StatusMasa.Habis && status !is StatusMasa.JamMundur

    /**
     * Aturan menerima kode baru (aktivasi pertama atau perpanjangan). Dipanggil SETELAH
     * tanda tangan kode baru terbukti sah lewat [bacaKode].
     *
     * - Kode baru yang hari terakhirnya sudah lewat ([berlakuBaru] < [hariIni]) ditolak
     *   [HasilPeriksa.KEDALUWARSA]. Memasukkan kode lama tidak memberi tenggang baru.
     * - Belum aktif ([sudahAktif] false): kode yang belum lewat diterima.
     * - Sudah aktif: kode baru selamanya selalu diterima. Bila yang aktif selamanya
     *   ([berlakuLama] null) dan kode baru terbatas, ditolak [HasilPeriksa.LEBIH_PENDEK]
     *   (tidak boleh turun). Bila hari terakhir kode baru lebih awal dari yang aktif,
     *   ditolak [HasilPeriksa.LEBIH_PENDEK] (yang lebih lama berlaku menang). Sama atau
     *   lebih lama diterima.
     *
     * @param berlakuLama hari terakhir yang sedang aktif; null = selamanya atau belum ada.
     * @param berlakuBaru hari terakhir kode baru; null = selamanya.
     */
    fun bolehGanti(
        berlakuLama: Long?,
        sudahAktif: Boolean,
        berlakuBaru: Long?,
        hariIni: Long,
    ): HasilPeriksa = when {
        berlakuBaru != null && berlakuBaru < hariIni -> HasilPeriksa.KEDALUWARSA
        !sudahAktif -> HasilPeriksa.BERHASIL
        berlakuBaru == null -> HasilPeriksa.BERHASIL
        berlakuLama == null -> HasilPeriksa.LEBIH_PENDEK
        berlakuBaru < berlakuLama -> HasilPeriksa.LEBIH_PENDEK
        else -> HasilPeriksa.BERHASIL
    }

    /**
     * Penanda jam tertinggi yang pernah terlihat. Hanya naik, tidak pernah turun, supaya
     * jam HP yang dimundurkan bisa dikenali [statusMasa].
     */
    fun waktuTertinggiBaru(lama: Long?, sekarangMs: Long): Long = maxOf(lama ?: 0L, sekarangMs)

    /**
     * Penanda jam tertinggi setelah kode baru diterima: DISETEL ULANG ke
     * max([sekarangMs], awal hari [terbitHari] dalam UTC). Dengan begitu pemilik bisa
     * memulihkan HP yang jamnya pernah maju jauh (penanda ikut terlalu tinggi) cukup dengan
     * memberi kode baru. Selisih zona waktu (paling banyak 14 jam) masih di bawah
     * [TOLERANSI_MUNDUR_MS], jadi tidak memicu jam mundur.
     */
    fun waktuTertinggiSetelahKodeBaru(sekarangMs: Long, terbitHari: Long): Long =
        maxOf(sekarangMs, terbitHari * MS_PER_HARI)

    /** Hasil [terimaKode]: [hasil] BERHASIL berarti simpan dengan penanda [waktuTertinggiMs]. */
    data class KeputusanKode(val hasil: HasilPeriksa, val waktuTertinggiMs: Long?)

    /**
     * Keputusan lengkap saat kode bertanda tangan sah dimasukkan: aturan [bolehGanti] plus
     * penanda jam tertinggi yang akan disimpan.
     *
     * Penanda jam hanya boleh DITURUNKAN oleh kode yang benar-benar lebih baru, yaitu
     * [IsiKode.terbitHari] lebih besar dari [terbitLama] (atau belum ada kode tersimpan).
     * Hanya pemilik yang bisa membuat kode seperti itu, jadi pemulihan HP yang jamnya pernah
     * maju jauh tetap bisa. Untuk kode yang sama atau lebih lama (misalnya kode dari WhatsApp
     * yang ditempel ulang saat jam HP dimundurkan):
     * - tanggal dinilai memakai hari acuan = max([hariIni], [hariTertinggi]), jadi jam yang
     *   dimundurkan tidak membuat kode yang sudah lewat terlihat masih berlaku;
     * - penanda disimpan = max([waktuTertinggiLama], [sekarangMs]) (tidak pernah turun).
     *
     * @param terbitLama hari terbit kode yang tersimpan; null bila belum ada (atau versi lama).
     * @param waktuTertinggiLama penanda jam tertinggi tersimpan (milidetik).
     * @param hariTertinggi epoch day dari [waktuTertinggiLama] menurut zona HP.
     */
    fun terimaKode(
        isi: IsiKode,
        sudahAktif: Boolean,
        berlakuLama: Long?,
        terbitLama: Long?,
        waktuTertinggiLama: Long?,
        hariTertinggi: Long?,
        hariIni: Long,
        sekarangMs: Long,
    ): KeputusanKode {
        val lebihBaru = terbitLama == null || isi.terbitHari > terbitLama
        val hariAcuan = if (lebihBaru) hariIni else maxOf(hariIni, hariTertinggi ?: hariIni)
        val hasil = bolehGanti(berlakuLama, sudahAktif, isi.berlakuSampaiHari, hariAcuan)
        if (hasil != HasilPeriksa.BERHASIL) return KeputusanKode(hasil, null)
        val tertinggi = if (lebihBaru) {
            waktuTertinggiSetelahKodeBaru(sekarangMs, isi.terbitHari)
        } else {
            waktuTertinggiBaru(waktuTertinggiLama, sekarangMs)
        }
        return KeputusanKode(HasilPeriksa.BERHASIL, tertinggi)
    }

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
     * Teks hasil pindai kamera tampak seperti kode aktivasi (109 karakter alfabet kode setelah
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
     * Kebalikan [enkode] untuk kode aktivasi (harus tepat [PANJANG_KODE] karakter) menjadi
     * [PANJANG_DATA] byte. null bila panjang salah, ada karakter di luar alfabet, atau bit
     * sisa tidak nol.
     */
    fun dekode(kode: String): ByteArray? {
        if (kode.length != PANJANG_KODE) return null
        val hasil = ByteArray(PANJANG_DATA)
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
        // 109 x 5 = 545 bit = 68 byte + 1 bit sisa, yang wajib nol.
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
