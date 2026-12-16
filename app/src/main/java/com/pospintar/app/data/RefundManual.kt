package com.pospintar.app.data

/**
 * Status refund non-tunai (QRIS statis/kartu/e-wallet) yang dicatat saat void/retur.
 * POS tidak punya rel refund QRIS: status tetap "Refund dicatat - kembalikan dana manual"
 * sampai Owner/Manager memverifikasi bukti pengembalian lewat audit VERIFIKASI_REFUND
 * (append-only, detail berisi total non-tunai yang sudah diverifikasi).
 */
object RefundManual {
    private val POLA_VOID = Regex("uangKembaliNonTunai=(\\d+)")
    private val POLA_RETUR = Regex("nonTunai=(\\d+)")
    private val POLA_VERIFIKASI = Regex("nonTunaiTerverifikasi=(\\d+)")

    /** Total refund non-tunai yang tercatat dari audit VOID/RETUR order ini. */
    fun totalNonTunai(logs: List<AuditLog>): Long = logs.sumOf { l ->
        val pola = when (l.aksi) {
            AksiAudit.VOID_TRANSAKSI -> POLA_VOID
            AksiAudit.RETUR -> POLA_RETUR
            else -> return@sumOf 0L
        }
        pola.find(l.detail.orEmpty())?.groupValues?.get(1)?.toLongOrNull() ?: 0L
    }

    /** true bila bukti pengembalian sudah diverifikasi untuk seluruh refund non-tunai order ini. */
    fun terverifikasi(logs: List<AuditLog>): Boolean {
        val total = totalNonTunai(logs)
        if (total <= 0) return false
        val sudah = logs.filter { it.aksi == AksiAudit.VERIFIKASI_REFUND }.maxOfOrNull { l ->
            POLA_VERIFIKASI.find(l.detail.orEmpty())?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        } ?: 0L
        return sudah >= total
    }
}
