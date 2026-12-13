package com.pospintar.app.selforder

import com.pospintar.app.data.Order
import com.pospintar.app.data.StatusOrder

/**
 * Aturan murni mode self-order (bagian 4), diuji di JVM.
 *
 * Pencocokan tanpa gateway: nominal QR = total pesanan persis (tanpa kode unik/pembulatan),
 * jadi satu tablet hanya boleh punya SATU QR aktif agar pembayaran masuk bisa dipasangkan ke
 * pesanan yang benar. Nominal kembar antar-tablet ditandai di layar kasir.
 */
object AturanSelfOrder {
    /** Status menunggu (QR aktif / menunggu kasir). */
    val MENUNGGU = setOf(StatusOrder.AWAITING_PAYMENT, StatusOrder.AWAITING_CASHIER_CONFIRM)

    /** Batas waktu bayar default (menit) dan rentang yang boleh diatur. */
    const val BATAS_MENIT_DEFAULT = 5
    val RENTANG_MENIT = 1..30

    /** Tidak ada aktivitas selama ini di layar menu/ringkasan → keranjang dibuang, kembali ke awal. */
    const val IDLE_MS = 60_000L

    /** Layar "pesanan terkonfirmasi" kembali ke awal setelah ini. */
    const val SELESAI_MS = 8_000L

    /**
     * Transisi status pesanan self-order yang sah:
     * - AWAITING_PAYMENT → AWAITING_CASHIER_CONFIRM / PAID / EXPIRED / CANCELLED
     * - AWAITING_CASHIER_CONFIRM → PAID / EXPIRED / CANCELLED
     * - EXPIRED → PAID (ditinjau: uang ternyata masuk). EXPIRED tidak pernah kembali menunggu.
     * - PAID dan CANCELLED final.
     */
    fun bolehTransisi(dari: StatusOrder, ke: StatusOrder): Boolean = when (dari) {
        StatusOrder.AWAITING_PAYMENT -> ke in setOf(
            StatusOrder.AWAITING_CASHIER_CONFIRM, StatusOrder.PAID, StatusOrder.EXPIRED, StatusOrder.CANCELLED,
        )
        StatusOrder.AWAITING_CASHIER_CONFIRM -> ke in setOf(StatusOrder.PAID, StatusOrder.EXPIRED, StatusOrder.CANCELLED)
        StatusOrder.EXPIRED -> ke == StatusOrder.PAID
        else -> false
    }

    /** Sudah lewat batas waktu bayar? Pesanan tanpa batas tidak pernah kedaluwarsa. */
    fun kedaluwarsa(order: Order, sekarang: Long): Boolean =
        order.status in MENUNGGU && order.kedaluwarsaPada != null && sekarang >= order.kedaluwarsaPada

    /** Sisa waktu bayar (ms, ≥ 0). */
    fun sisaMs(order: Order, sekarang: Long): Long = ((order.kedaluwarsaPada ?: sekarang) - sekarang).coerceAtLeast(0)

    /**
     * Pesanan yang masih memegang QR aktif di [perangkatId] (menunggu dan belum kedaluwarsa), atau
     * null bila tablet boleh menampilkan QR baru.
     */
    fun qrAktif(pesanan: List<Order>, perangkatId: String, sekarang: Long): Order? =
        pesanan.firstOrNull { it.perangkatSelfOrder == perangkatId && it.status in MENUNGGU && !kedaluwarsa(it, sekarang) }

    /** Id pesanan menunggu yang nominalnya sama dengan pesanan menunggu lain (peringatan di kasir). */
    fun nominalKembar(pesanan: List<Order>): Set<String> =
        pesanan.filter { it.status in MENUNGGU && it.deletedAt == null }
            .groupBy { it.total }
            .filterValues { it.size > 1 }
            .values.flatten().map { it.id }.toSet()

    /**
     * Sync pull: status lokal yang sudah final tidak boleh ditimpa status self-order yang lebih
     * "mundur" dari perangkat lain (mis. tablet menandai EXPIRED sesaat setelah kasir menandai PAID).
     * PAID/VOID lokal menang atas status menunggu/EXPIRED/CANCELLED; EXPIRED/CANCELLED lokal tidak
     * dihidupkan lagi menjadi menunggu. Selain itu ikut aturan last-write-wins biasa.
     */
    fun bolehTimpaStatus(lokal: StatusOrder?, masuk: StatusOrder): Boolean {
        if (lokal == null || lokal == masuk) return true
        val mundur = MENUNGGU + setOf(StatusOrder.EXPIRED, StatusOrder.CANCELLED)
        if ((lokal == StatusOrder.PAID || lokal == StatusOrder.VOID) && masuk in mundur) return false
        // OPEN lokal = uang self-order sudah dicatat kasir tetapi menunggu tinjauan (perluTinjauBayar).
        if (lokal == StatusOrder.OPEN && masuk in mundur) return false
        if ((lokal == StatusOrder.EXPIRED || lokal == StatusOrder.CANCELLED) && masuk in MENUNGGU) return false
        return true
    }
}

/**
 * Keputusan pull untuk satu Order (bagian 4). Aturan status didahulukan dari last-write-wins:
 * PAID dari kasir menang atas pesanan menunggu/EXPIRED/CANCELLED lokal walau `updatedAt`-nya lebih
 * lama (mis. tablet menandai EXPIRED beberapa detik setelah kasir menandai PAID tetapi sebelum
 * menerima sync). Selain itu ikut [AturanSelfOrder.bolehTimpaStatus] lalu LWW biasa.
 */
fun bolehTerapkanOrderPull(lokal: StatusOrder?, lokalUpdatedAt: Long?, masuk: StatusOrder, masukUpdatedAt: Long): Boolean {
    if (!AturanSelfOrder.bolehTimpaStatus(lokal, masuk)) return false
    val lunasMenang = masuk == StatusOrder.PAID &&
        lokal in AturanSelfOrder.MENUNGGU + setOf(StatusOrder.EXPIRED, StatusOrder.CANCELLED)
    return lunasMenang || lokalUpdatedAt == null || masukUpdatedAt > lokalUpdatedAt
}

/** Nomor antrean yang mudah dibaca: prefiks 1 huruf per tablet + urutan harian 3 digit ("A-012"). */
object NomorAntrean {
    private val PREFIKS = Regex("^[A-Z]$")

    fun prefiksValid(p: String): Boolean = PREFIKS.matches(p)

    /** Nomor berikutnya setelah [terakhir] (nomor hari ini dengan prefiks sama), mulai 001. */
    fun berikutnya(prefiks: String, terakhir: String?): String {
        val p = prefiks.takeIf { prefiksValid(it) } ?: "A"
        val n = terakhir?.substringAfter("$p-", "")?.toIntOrNull() ?: 0
        return "$p-" + (n + 1).toString().padStart(3, '0')
    }
}
