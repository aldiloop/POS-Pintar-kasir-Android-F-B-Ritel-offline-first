package com.pospintar.app.util

/**
 * Status penguncian percobaan (PIN login R25-AC4, kode pemulihan R41-AC5).
 *
 * Disimpan sebagai teks pendek di SecureStore agar bertahan setelah aplikasi dimulai ulang.
 * Tidak berisi PIN, hash, atau kode.
 */
data class StatusKunci(
    val gagalBeruntun: Int = 0,
    /** Epoch millis saat kunci berakhir; 0 = tidak terkunci. */
    val terkunciSampai: Long = 0L,
    /** Durasi kunci terakhir; dasar penggandaan untuk kegagalan berikutnya. */
    val durasiTerakhirMs: Long = 0L,
) {
    fun keTeks(): String = "$gagalBeruntun;$terkunciSampai;$durasiTerakhirMs"

    companion object {
        val AWAL = StatusKunci()

        fun dariTeks(teks: String?): StatusKunci {
            if (teks.isNullOrEmpty()) return AWAL
            val b = teks.split(';')
            if (b.size != 3) return AWAL
            val gagal = b[0].toIntOrNull() ?: return AWAL
            val sampai = b[1].toLongOrNull() ?: return AWAL
            val durasi = b[2].toLongOrNull() ?: return AWAL
            return StatusKunci(gagal.coerceAtLeast(0), sampai.coerceAtLeast(0), durasi.coerceAtLeast(0))
        }
    }
}

/**
 * Kebijakan penguncian: setelah [ambang] kegagalan berturut-turut, terkunci [durasiAwalMs].
 * Setiap kegagalan berikutnya (setelah kunci berakhir) mengunci lagi dengan durasi dua kali lipat,
 * maksimal [durasiMaksMs]. Berhasil = status kembali [StatusKunci.AWAL].
 */
class KebijakanKunci(
    val ambang: Int,
    val durasiAwalMs: Long,
    val durasiMaksMs: Long,
) {
    init {
        require(ambang > 0 && durasiAwalMs > 0 && durasiMaksMs >= durasiAwalMs)
    }

    /**
     * Sisa waktu kunci. Dibatasi [StatusKunci.durasiTerakhirMs] agar memundurkan jam HP
     * tidak memperpanjang kunci tanpa batas.
     */
    fun sisaMs(s: StatusKunci, sekarang: Long): Long {
        if (s.terkunciSampai <= 0L) return 0L
        val sisa = s.terkunciSampai - sekarang
        if (sisa <= 0L) return 0L
        return minOf(sisa, s.durasiTerakhirMs.coerceAtLeast(durasiAwalMs))
    }

    fun catatGagal(s: StatusKunci, sekarang: Long): StatusKunci {
        val gagal = s.gagalBeruntun + 1
        if (gagal < ambang) return s.copy(gagalBeruntun = gagal)
        val durasi = if (s.durasiTerakhirMs <= 0L) durasiAwalMs else minOf(s.durasiTerakhirMs * 2, durasiMaksMs)
        return StatusKunci(gagalBeruntun = gagal, terkunciSampai = sekarang + durasi, durasiTerakhirMs = durasi)
    }

    /** Sisa percobaan sebelum kunci pertama; 0 bila sudah pernah mencapai ambang. */
    fun sisaPercobaan(s: StatusKunci): Int = (ambang - s.gagalBeruntun).coerceAtLeast(0)

    companion object {
        private const val DETIK = 1_000L
        private const val MENIT = 60 * DETIK
        private const val JAM = 60 * MENIT

        /** PIN login: 5 kali salah → 30 detik, lalu berlipat ganda (R25-AC4). */
        val PIN = KebijakanKunci(ambang = 5, durasiAwalMs = 30 * DETIK, durasiMaksMs = 24 * JAM)

        /** Kode pemulihan: 5 kali salah → 5 menit, berlipat ganda maksimal 24 jam (R41-AC5). */
        val KODE_PEMULIHAN = KebijakanKunci(ambang = 5, durasiAwalMs = 5 * MENIT, durasiMaksMs = 24 * JAM)
    }
}
