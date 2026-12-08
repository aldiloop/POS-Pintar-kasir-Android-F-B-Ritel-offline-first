package com.pospintar.app.util

/**
 * Simulasi PPh Final UMKM 0,5% (R49-AC1). Hanya perkiraan pencatatan internal.
 *
 * - Orang Pribadi: omzet kumulatif sampai Rp500 juta dalam satu tahun pajak tidak dikenai;
 *   pajak bulan = 0,5% × bagian omzet bulan itu yang berada di atas batas kumulatif.
 * - Badan: 0,5% × omzet setiap bulan (tanpa batas bebas).
 * - Omzet usaha lain (di luar aplikasi) dianggap sudah terjadi sejak awal tahun sehingga
 *   memakai batas bebas lebih dulu (perkiraan konservatif).
 * Pembulatan ke bawah ke Rupiah penuh.
 */
object SimulasiPph {
    const val BATAS_BEBAS = 500_000_000L
    /** 0,5% = 5 per mil. */
    private const val TARIF_PER_MIL = 5L

    enum class JenisWp { ORANG_PRIBADI, BADAN }

    data class Bulan(val bulan: Int, val omzet: Long, val kumulatif: Long, val kenaPajak: Long, val pajak: Long)

    data class Hasil(
        val perBulan: List<Bulan>,
        val omzetAplikasi: Long,
        val omzetLain: Long,
        val totalOmzet: Long,
        /** Sisa batas bebas (Orang Pribadi); 0 bila terlewati atau Badan. */
        val sisaBebas: Long,
        val totalPajak: Long,
        /** 0..1 untuk progress bar batas Rp500 juta. */
        val rasioBatas: Float,
        /** Bulan pertama (1–12) omzet melewati batas; null bila belum. */
        val bulanLewatBatas: Int?,
    )

    /** [omzetPerBulan] indeks 0 = Januari, panjang ≤ 12 (sampai bulan berjalan). */
    fun hitung(omzetPerBulan: List<Long>, omzetLain: Long, jenis: JenisWp): Hasil {
        val lain = omzetLain.coerceAtLeast(0)
        var kumulatif = lain
        var lewat: Int? = if (jenis == JenisWp.ORANG_PRIBADI && lain > BATAS_BEBAS) 0 else null
        // Bagian omzet lain di atas batas ikut dihitung pajaknya di bulan pertama (konservatif).
        var pajakLain = if (jenis == JenisWp.ORANG_PRIBADI) (lain - BATAS_BEBAS).coerceAtLeast(0) * TARIF_PER_MIL / 1000 else lain * TARIF_PER_MIL / 1000
        val bulan = omzetPerBulan.take(12).mapIndexed { i, o0 ->
            val o = o0.coerceAtLeast(0)
            val sebelum = kumulatif
            kumulatif += o
            val kena = when (jenis) {
                JenisWp.BADAN -> o
                JenisWp.ORANG_PRIBADI -> (kumulatif - maxOf(sebelum, BATAS_BEBAS)).coerceAtLeast(0)
            }
            if (jenis == JenisWp.ORANG_PRIBADI && lewat == null && kumulatif > BATAS_BEBAS) lewat = i + 1
            var pajak = kena * TARIF_PER_MIL / 1000
            if (i == 0) { pajak += pajakLain; pajakLain = 0 }
            Bulan(i + 1, o, kumulatif, kena, pajak)
        }
        val total = lain + omzetPerBulan.take(12).sumOf { it.coerceAtLeast(0) }
        return Hasil(
            perBulan = bulan,
            omzetAplikasi = total - lain,
            omzetLain = lain,
            totalOmzet = total,
            sisaBebas = if (jenis == JenisWp.ORANG_PRIBADI) (BATAS_BEBAS - total).coerceAtLeast(0) else 0,
            totalPajak = bulan.sumOf { it.pajak } + pajakLain,
            rasioBatas = (total.toDouble() / BATAS_BEBAS).coerceIn(0.0, 1.0).toFloat(),
            bulanLewatBatas = lewat?.takeIf { it > 0 } ?: if (lewat == 0) 1 else null,
        )
    }
}
