package com.pospintar.app.backup

/**
 * Aturan pengingat backup (T4A.9, R38-AC10). Disimpan di DataStore (tidak sensitif).
 */
data class AturanPengingat(
    val aktif: Boolean = true,
    /** Ambang N hari tanpa backup: 1, 3, atau 7. */
    val hari: Int = HARI_DEFAULT,
    /** Ambang M transaksi PAID sejak backup terakhir. */
    val transaksi: Int = TRANSAKSI_DEFAULT,
    /** Pengingat ditunda sampai waktu ini (epoch millis). */
    val tundaSampai: Long = 0L,
) {
    companion object {
        const val HARI_DEFAULT = 1
        const val TRANSAKSI_DEFAULT = 50
        val PILIHAN_HARI = listOf(1, 3, 7)
        const val TRANSAKSI_MIN = 1
        const val TRANSAKSI_MAKS = 10_000
    }
}

/** Alasan pengingat. Teks notifikasi tidak memuat data sensitif. */
sealed interface AlasanPengingat {
    data class Transaksi(val jumlah: Int) : AlasanPengingat
    data class Hari(val hari: Long) : AlasanPengingat
    data object BelumPernah : AlasanPengingat
}

/** Logika pengingat yang murni (diuji unit). */
object EvaluasiPengingat {
    const val HARI_MS = 24L * 60 * 60 * 1000

    /**
     * @param backupTerakhir waktu backup sukses terakhir, null bila belum pernah.
     * @param acuanAwal waktu data mulai dipakai (outlet pertama dibuat), dipakai bila belum pernah backup.
     * @param hanyaTransaksi true untuk pemeriksaan setelah checkout (hanya syarat b).
     */
    fun periksa(
        aturan: AturanPengingat,
        sekarang: Long,
        backupTerakhir: Long?,
        acuanAwal: Long?,
        transaksiSejak: Int,
        hanyaTransaksi: Boolean = false,
    ): AlasanPengingat? {
        if (!aturan.aktif || sekarang < aturan.tundaSampai) return null
        if (transaksiSejak >= aturan.transaksi) return AlasanPengingat.Transaksi(transaksiSejak)
        if (hanyaTransaksi) return null
        val acuan = backupTerakhir ?: acuanAwal ?: return null
        val lewat = (sekarang - acuan) / HARI_MS
        if (lewat < aturan.hari) return null
        return if (backupTerakhir == null) AlasanPengingat.BelumPernah else AlasanPengingat.Hari(lewat)
    }

    fun tundaSatuHari(sekarang: Long): Long = sekarang + HARI_MS
}
