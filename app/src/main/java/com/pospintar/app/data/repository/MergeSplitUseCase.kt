package com.pospintar.app.data.repository

import com.pospintar.app.data.AksiAudit
import com.pospintar.app.data.AuditLog
import com.pospintar.app.data.Order
import com.pospintar.app.data.StatusBayar
import com.pospintar.app.data.StatusMeja
import com.pospintar.app.data.StatusOrder
import com.pospintar.app.data.SyncStatus
import com.pospintar.app.util.Jam
import com.pospintar.app.util.PriceCalculator
import com.pospintar.app.util.idBaru

/** Hasil gabung bill (T12.1). */
sealed interface HasilGabung {
    /** order tujuan setelah item asal dipindah. */
    data class Berhasil(val orderTujuan: Order) : HasilGabung
    data object BillTidakDitemukan : HasilGabung
    data object BukanBillTerbuka : HasilGabung
    data object BillSama : HasilGabung
    /** Bill asal sudah punya pembayaran (masuk / QRIS menunggu) — H-04: tagihan bisa ganda. */
    data object SudahAdaPembayaran : HasilGabung
}

/** Satu item yang dipindah saat split per item (T12.2). */
data class PindahItem(val itemId: String, val qty: Int)

/** Hasil split per item (T12.2). */
sealed interface HasilSplit {
    /** sub-bill baru yang dibuat. */
    data class Berhasil(val subBill: Order) : HasilSplit
    data object BillTidakDitemukan : HasilSplit
    data object BukanBillTerbuka : HasilSplit
    data object ItemTidakValid : HasilSplit
    /** Bill sudah punya pembayaran (masuk / QRIS menunggu) — H-04: tagihan bisa ganda. */
    data object SudahAdaPembayaran : HasilSplit
}

/**
 * Gabung & split bill meja F&B (T12, R13–R14).
 *
 * - Gabung: atomik; item bill asal pindah ke bill tujuan (nomor ronde dipertahankan),
 *   bill asal jadi MERGED + digabungKeId, meja asal jadi Kosong. Total tujuan dihitung ulang.
 * - Split per item: item (atau sebagian qty) pindah ke sub-bill baru di meja yang sama;
 *   sub-bill bisa dibayar terpisah. Meja kosong hanya setelah semua bagian lunas (T12.4,
 *   ditegakkan BillMejaUseCase.kosongkanMejaUntukOrder).
 * - Bagi rata: matematika murni — total dibagi N orang (2–20), sisa pembulatan rupiah di
 *   bagian pertama; jumlah semua bagian persis sama dengan total. Bagian dibayar sebagai
 *   pembayaran terpisah pada bill yang sama (mixed tender, T13.2/T13A.5).
 * - H-04: gabung ditolak bila bill ASAL sudah punya pembayaran SUCCESS/PENDING; split ditolak
 *   bila bill sudah punya pembayaran. Pembayaran menempel pada bill asal, jadi memindah item
 *   akan membuat pelanggan ditagih dua kali dan uang di laci tidak masuk shift. Bill juga harus
 *   satu outlet, tidak terhapus, dan tidak sedang ditinjau (perluTinjauBayar).
 * - Total bill hasil gabung/split dihitung dengan [pembangunKalkulator] yang sama seperti
 *   keranjang dan checkout, sehingga total tersimpan sama dengan total saat dilunasi.
 */
class MergeSplitUseCase(
    private val port: PortKasir,
    private val meja: PortMeja,
    private val jam: Jam = Jam.SISTEM,
    private val kalkulator: PriceCalculator = PriceCalculator.DASAR,
    /**
     * Pembangun kalkulator dengan promo/member/voucher/poin aktif (T19–T20), sama dengan yang
     * dipakai keranjang dan [CheckoutUseCase]; null = subtotal saja.
     */
    private val pembangunKalkulator: (suspend (Order) -> KonteksPromo)? = null,
) {
    /** true bila order punya pembayaran yang sudah masuk atau QRIS yang masih menunggu. */
    private suspend fun adaPembayaran(orderId: String): Boolean =
        port.ambilPayment(orderId).any {
            (it.status == StatusBayar.SUCCESS && it.dikembalikanPada == null) || it.status == StatusBayar.PENDING
        }

    private fun billTerbuka(o: Order) = o.status == StatusOrder.OPEN && o.deletedAt == null && !o.perluTinjauBayar

    /** T12.1 — gabung [asalIds] ke [tujuanId]. */
    suspend fun gabung(tujuanId: String, asalIds: List<String>, pelakuId: String): HasilGabung {
        if (asalIds.contains(tujuanId)) return HasilGabung.BillSama
        return port.transaksi {
            val tujuan = port.ambilOrder(tujuanId) ?: return@transaksi HasilGabung.BillTidakDitemukan
            if (!billTerbuka(tujuan)) return@transaksi HasilGabung.BukanBillTerbuka
            val asalList = asalIds.distinct().map { port.ambilOrder(it) ?: return@transaksi HasilGabung.BillTidakDitemukan }
            if (asalList.any { !billTerbuka(it) || it.outletId != tujuan.outletId }) return@transaksi HasilGabung.BukanBillTerbuka
            if (asalList.any { adaPembayaran(it.id) }) return@transaksi HasilGabung.SudahAdaPembayaran
            val sekarang = jam.sekarang()
            for (asal in asalList) {
                for (item in port.ambilItem(asal.id)) {
                    val pindah = item.copy(orderId = tujuanId, updatedAt = sekarang, syncStatus = SyncStatus.PENDING)
                    port.simpanItem(pindah)
                    port.antrekanSync(PayloadSync.item(pindah, sekarang))
                }
                val asalMerged = asal.copy(
                    status = StatusOrder.MERGED,
                    digabungKeId = tujuanId,
                    updatedAt = sekarang,
                    syncStatus = SyncStatus.PENDING,
                )
                port.simpanOrder(asalMerged)
                port.antrekanSync(PayloadSync.order(asalMerged, sekarang))
                asal.tableId?.let { tableId ->
                    val m = meja.ambilMeja(tableId)
                    if (m != null && m.billAktifId == asal.id) {
                        meja.ubahStatusMeja(tableId, StatusMeja.EMPTY, null, sekarang)
                    }
                }
            }
            val tujuanBaru = hitungUlang(tujuan.copy(updatedAt = sekarang))
            port.simpanOrder(tujuanBaru)
            port.antrekanSync(PayloadSync.order(tujuanBaru, sekarang))
            port.catatAudit(
                AuditLog(
                    id = idBaru(),
                    outletId = tujuan.outletId,
                    userId = pelakuId,
                    aksi = AksiAudit.GABUNG_BILL,
                    refId = tujuanId,
                    alasan = asalList.joinToString(",") { it.id },
                    waktu = sekarang,
                    createdAt = sekarang,
                    updatedAt = sekarang,
                ),
            )
            HasilGabung.Berhasil(tujuanBaru)
        }
    }

    /** T12.2 — split per item: [pemindahan] pindah dari [orderId] ke sub-bill baru. */
    suspend fun splitPerItem(orderId: String, pemindahan: List<PindahItem>, pelakuId: String): HasilSplit {
        // Item yang sama dua kali bisa memindah qty melebihi isi item.
        if (pemindahan.isEmpty() || pemindahan.map { it.itemId }.distinct().size != pemindahan.size) return HasilSplit.ItemTidakValid
        return port.transaksi {
            val asal = port.ambilOrder(orderId) ?: return@transaksi HasilSplit.BillTidakDitemukan
            if (!billTerbuka(asal)) return@transaksi HasilSplit.BukanBillTerbuka
            if (adaPembayaran(orderId)) return@transaksi HasilSplit.SudahAdaPembayaran
            val items = port.ambilItem(orderId).associateBy { it.id }
            val pindahValid = pemindahan.mapNotNull { p ->
                val item = items[p.itemId] ?: return@mapNotNull null
                if (p.qty <= 0 || p.qty > item.qty) return@mapNotNull null
                item to p.qty
            }
            if (pindahValid.size != pemindahan.size) return@transaksi HasilSplit.ItemTidakValid
            val sekarang = jam.sekarang()
            val subBill = Order(
                id = idBaru(),
                outletId = asal.outletId,
                tableId = asal.tableId,
                kasirId = asal.kasirId,
                status = StatusOrder.OPEN,
                nomorStruk = asal.nomorStruk,
                shiftId = asal.shiftId,
                splitDariId = orderId,
                createdAt = sekarang,
                updatedAt = sekarang,
            )
            port.simpanOrder(subBill)
            for ((item, qty) in pindahValid) {
                if (qty == item.qty) {
                    val pindah = item.copy(orderId = subBill.id, updatedAt = sekarang, syncStatus = SyncStatus.PENDING)
                    port.simpanItem(pindah)
                    port.antrekanSync(PayloadSync.item(pindah, sekarang))
                } else {
                    val sisa = item.copy(qty = item.qty - qty, updatedAt = sekarang, syncStatus = SyncStatus.PENDING)
                    val baru = item.copy(
                        id = idBaru(),
                        orderId = subBill.id,
                        qty = qty,
                        updatedAt = sekarang,
                        syncStatus = SyncStatus.PENDING,
                    )
                    port.simpanItem(sisa)
                    port.simpanItem(baru)
                    port.antrekanSync(PayloadSync.item(sisa, sekarang))
                    port.antrekanSync(PayloadSync.item(baru, sekarang))
                }
            }
            val asalBaru = hitungUlang(asal.copy(updatedAt = sekarang))
            val subBaru = hitungUlang(subBill.copy(updatedAt = sekarang))
            port.simpanOrder(asalBaru)
            port.simpanOrder(subBaru)
            port.antrekanSync(PayloadSync.order(asalBaru, sekarang))
            port.antrekanSync(PayloadSync.order(subBaru, sekarang))
            port.catatAudit(
                AuditLog(
                    id = idBaru(),
                    outletId = asal.outletId,
                    userId = pelakuId,
                    aksi = AksiAudit.SPLIT_BILL,
                    refId = orderId,
                    alasan = "split ke ${subBill.id}",
                    waktu = sekarang,
                    createdAt = sekarang,
                    updatedAt = sekarang,
                ),
            )
            HasilSplit.Berhasil(subBaru)
        }
    }

    /**
     * T12.3 — bagi rata [total] ke [jumlahOrang] bagian (2–20). Sisa pembulatan rupiah
     * jatuh di bagian pertama; jumlah semua bagian persis sama dengan total.
     */
    companion object {
        fun bagiRata(total: Long, jumlahOrang: Int): List<Long> {
            require(jumlahOrang in 2..20) { "jumlahOrang harus 2..20" }
            require(total >= 0) { "total tidak boleh negatif" }
            val dasar = total / jumlahOrang
            val sisa = (total % jumlahOrang).toInt()
            return List(jumlahOrang) { i -> if (i == 0) dasar + sisa else dasar }
        }
    }

    private suspend fun hitungUlang(order: Order): Order {
        // Setiap bill hasil gabung/split dikenai service/pajak outlet sendiri (R45).
        // Promo/member/voucher/poin memakai pembangun yang sama dengan checkout (B1).
        val (kalk, biaya) = port.kalkulatorOutlet(pembangunKalkulator?.invoke(order)?.kalkulator ?: kalkulator, order.outletId)
        val r = kalk.hitung(port.ambilItem(order.id).map { it.keBarisHarga() })
        return order.denganRincian(r, biaya, jam.sekarang())
    }
}
