package com.pospintar.app.data.repository

import com.pospintar.app.data.AksiAudit
import com.pospintar.app.data.AuditLog
import com.pospintar.app.data.Order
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
 */
class MergeSplitUseCase(
    private val port: PortKasir,
    private val meja: PortMeja,
    private val jam: Jam = Jam.SISTEM,
    private val kalkulator: PriceCalculator = PriceCalculator.DASAR,
) {
    /** T12.1 — gabung [asalIds] ke [tujuanId]. */
    suspend fun gabung(tujuanId: String, asalIds: List<String>, pelakuId: String): HasilGabung {
        if (asalIds.contains(tujuanId)) return HasilGabung.BillSama
        return port.transaksi {
            val tujuan = port.ambilOrder(tujuanId) ?: return@transaksi HasilGabung.BillTidakDitemukan
            if (tujuan.status != StatusOrder.OPEN) return@transaksi HasilGabung.BukanBillTerbuka
            val asalList = asalIds.map { port.ambilOrder(it) ?: return@transaksi HasilGabung.BillTidakDitemukan }
            if (asalList.any { it.status != StatusOrder.OPEN }) return@transaksi HasilGabung.BukanBillTerbuka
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
        if (pemindahan.isEmpty()) return HasilSplit.ItemTidakValid
        return port.transaksi {
            val asal = port.ambilOrder(orderId) ?: return@transaksi HasilSplit.BillTidakDitemukan
            if (asal.status != StatusOrder.OPEN) return@transaksi HasilSplit.BukanBillTerbuka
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
        val r = kalkulator.hitung(port.ambilItem(order.id).map { it.keBarisHarga() })
        return order.copy(
            subtotal = r.subtotal,
            diskonPromo = r.potonganPromo,
            diskonMember = r.diskonMember,
            diskonVoucher = r.diskonVoucher,
            potonganPoin = r.potonganPoin,
            diskon = r.totalDiskon,
            total = r.total,
            updatedAt = jam.sekarang(),
            syncStatus = SyncStatus.PENDING,
        )
    }
}
