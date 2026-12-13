package com.pospintar.app.payment

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.pospintar.app.PosPintarApp
import kotlinx.coroutines.launch

/**
 * Deteksi pembayaran otomatis lewat notifikasi (tahap lanjutan, opt-in, default mati).
 *
 * Android hanya menyambungkan layanan ini bila pengguna memberi "Akses notifikasi" di pengaturan
 * HP (diminta lewat layar penjelasan di Pengaturan → Konfirmasi QRIS). Walau akses diberikan,
 * notifikasi diabaikan selama sakelar fitur mati. Teks notifikasi hanya dibaca di memori untuk
 * mengambil nominal; tidak disimpan, tidak dicatat di log, tidak dikirim ke mana pun.
 */
class NotifikasiBayarService : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val n = sbn ?: return
        if (n.packageName == packageName || n.isOngoing) return
        val ekstra = n.notification?.extras ?: return
        val teks = listOfNotNull(
            ekstra.getCharSequence(Notification.EXTRA_TITLE),
            ekstra.getCharSequence(Notification.EXTRA_TEXT),
            ekstra.getCharSequence(Notification.EXTRA_BIG_TEXT),
        ).joinToString(" ")
        val nominal = PencocokNotifikasi.bacaNominal(teks) ?: return
        val container = (application as? PosPintarApp)?.container ?: return
        val waktu = n.postTime
        val paket = n.packageName
        val kunci = n.key + "@" + waktu
        container.appScope.launch {
            runCatching { container.pencocokPembayaran.notifikasiMasuk(nominal, waktu, paket, kunci) }
        }
    }
}
