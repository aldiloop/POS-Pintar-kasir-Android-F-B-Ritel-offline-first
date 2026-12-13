package com.pospintar.app.payment

import com.pospintar.app.data.MetodeBayar
import com.pospintar.app.data.StatusBayar
import com.pospintar.app.data.SettingsStore
import com.pospintar.app.data.Verifikasi
import com.pospintar.app.data.crypto.DatabaseManager
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first

/** Permintaan konfirmasi otomatis untuk QR yang sedang tampil di layar kasir. */
data class KonfirmasiOtomatisQr(val orderId: String, val nominal: Long, val sumber: String)

/**
 * Pencocok notifikasi pembayaran ↔ transaksi yang menunggu.
 *
 * NONAKTIF di APK ini: pembaca notifikasi (NotificationListenerService) dihapus karena Google Play
 * Protect memblokir pemasangan APK sideload yang memakainya. Tanpa pemanggil [notifikasiMasuk],
 * tidak ada yang ditandai otomatis; logika pencocokan dipertahankan untuk build distribusi lewat
 * Play Store di masa depan.
 *
 * Kandidat: QR statis yang sedang tampil di layar kasir, transaksi kasir "Verifikasi nanti", dan
 * pesanan self-order yang menunggu ([sumberTambahan]). Penandaan otomatis hanya bila
 * [PencocokNotifikasi.pilih] menemukan TEPAT SATU kandidat dengan nominal sama dan waktu di
 * dalam jendela; selain itu tidak ada yang berubah dan tombol manual tetap dipakai.
 * Isi notifikasi tidak disimpan: yang sampai ke sini hanya nominal, waktu, dan nama paket.
 */
class PencocokPembayaran(
    private val settings: SettingsStore,
    private val databaseManager: DatabaseManager,
    private val repositori: () -> com.pospintar.app.Repositori,
) {
    private data class QrAktif(val orderId: String, val nominal: Long, val sejak: Long)

    private val qrAktif = ConcurrentHashMap<String, QrAktif>()
    private val _otomatis = MutableSharedFlow<KonfirmasiOtomatisQr>(extraBufferCapacity = 8)

    /** Dikumpulkan layar QRIS: QR yang cocok dikonfirmasi otomatis (VERIFIED_AUTO). */
    val konfirmasiOtomatis: SharedFlow<KonfirmasiOtomatisQr> = _otomatis.asSharedFlow()

    /**
     * Kandidat tambahan dari modul lain (self-order). Dipanggil dengan (outletId, waktu notifikasi);
     * aksi kandidat terpilih dijalankan lewat [aksiTambahan].
     */
    @Volatile var sumberTambahan: (suspend (String, Long) -> List<KandidatBayar>)? = null
    @Volatile var aksiTambahan: (suspend (KandidatBayar, String) -> Unit)? = null

    fun daftarkanQr(orderId: String, nominal: Long, sejak: Long = System.currentTimeMillis()) {
        qrAktif[orderId] = QrAktif(orderId, nominal, sejak)
    }

    fun hapusQr(orderId: String) {
        qrAktif.remove(orderId)
    }

    private val sudahDiproses = java.util.Collections.synchronizedSet(LinkedHashSet<String>())

    /**
     * Dipanggil pembaca notifikasi (saat ini tidak ada) untuk notifikasi uang masuk yang nominalnya terbaca.
     * [kunci] = key notifikasi + waktu posting (penyaring kiriman ulang).
     */
    suspend fun notifikasiMasuk(nominal: Long, waktu: Long, sumber: String, kunci: String) {
        if (!settings.deteksiNotifikasiAktif.first()) return
        val tepercaya = settings.sumberNotifikasiTepercaya.first()
        if (sumber !in tepercaya) {
            // Calon sumber dicatat (nama paket saja) agar Owner bisa memilih di Pengaturan.
            settings.catatSumberNotifikasiTerlihat(sumber)
            return
        }
        synchronized(sudahDiproses) {
            if (!PencocokNotifikasi.bolehDiproses(sumber, tepercaya, kunci, sudahDiproses)) return
            sudahDiproses += kunci
            while (sudahDiproses.size > 200) sudahDiproses.remove(sudahDiproses.first())
        }
        if (databaseManager.buka() !is DatabaseManager.Status.Siap) return
        val outletId = settings.outletAktifId.first() ?: return
        val repo = repositori()
        val kandidat = buildList {
            for (q in qrAktif.values) {
                add(KandidatBayar(q.orderId, JenisKandidat.QR_KASIR, q.nominal, q.sejak - TOLERANSI_MS, q.sejak + JENDELA_MS))
            }
            for (o in repo.db.orderDao().daftarPendingVerifikasi(outletId, waktu - JENDELA_MS, waktu + TOLERANSI_MS)) {
                val dikonfirmasi = o.dikonfirmasiPada ?: continue
                val qris = repo.db.orderDao().ambilPayment(o.id).filter {
                    it.metode == MetodeBayar.QRIS && it.status == StatusBayar.SUCCESS &&
                        (it.verifikasi == Verifikasi.MANUAL || it.verifikasi == Verifikasi.DEMO)
                }
                if (qris.isEmpty()) continue
                add(
                    KandidatBayar(
                        o.id, JenisKandidat.PENDING_KASIR, qris.sumOf { it.jumlah - it.kembalian },
                        dikonfirmasi - JENDELA_MS, dikonfirmasi + JENDELA_MS,
                    ),
                )
            }
            sumberTambahan?.let { addAll(it(outletId, waktu)) }
        }
        val pilih = PencocokNotifikasi.pilih(kandidat, nominal, waktu) ?: return
        when (pilih.jenis) {
            JenisKandidat.QR_KASIR -> _otomatis.emit(KonfirmasiOtomatisQr(pilih.id, nominal, sumber))
            JenisKandidat.PENDING_KASIR -> repo.payment.verifikasiOtomatis(pilih.id, nominal, sumber)
            JenisKandidat.SELF_ORDER -> aksiTambahan?.invoke(pilih, sumber)
        }
    }

    companion object {
        /** Jendela waktu pencocokan (notifikasi biasanya masuk beberapa detik–menit setelah bayar). */
        const val JENDELA_MS = 15 * 60_000L
        /** Toleransi selisih jam (notifikasi sedikit lebih dulu dari QR/konfirmasi tercatat). */
        const val TOLERANSI_MS = 60_000L
    }
}
