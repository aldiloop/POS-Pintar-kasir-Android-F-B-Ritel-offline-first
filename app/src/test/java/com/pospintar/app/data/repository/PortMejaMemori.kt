package com.pospintar.app.data.repository

import com.pospintar.app.data.DiningTable
import com.pospintar.app.data.StatusMeja

/**
 * [PortMeja] in-memory untuk unit test JVM use case meja (tanpa Room/emulator).
 *
 * Semantik mengikuti [RoomPortMeja]: [ubahStatusMeja] hanya mengubah status, billAktifId, dan
 * updatedAt meja yang ada (meja tidak dikenal diabaikan, seperti UPDATE tanpa baris).
 * [transaksi] berjalan di dalam transaksi [kasir] (bila diberikan) sehingga data kasir dan meja
 * dipulihkan bersama bila blok melempar exception; transaksi bersarang ikut transaksi terluar.
 */
class PortMejaMemori(private val kasir: PortKasir? = null) : PortMeja {
    val meja = linkedMapOf<String, DiningTable>()

    private var kedalaman = 0

    override suspend fun <T> transaksi(blok: suspend () -> T): T {
        if (kedalaman > 0) return blok()
        val cadangan = LinkedHashMap(meja)
        kedalaman++
        try {
            return kasir?.transaksi { blok() } ?: blok()
        } catch (e: Throwable) {
            meja.clear()
            meja.putAll(cadangan)
            throw e
        } finally {
            kedalaman--
        }
    }

    override suspend fun ambilMeja(id: String) = meja[id]

    override suspend fun simpanMeja(meja: DiningTable) {
        this.meja[meja.id] = meja
    }

    override suspend fun ubahStatusMeja(mejaId: String, status: StatusMeja, billId: String?, waktu: Long) {
        meja[mejaId]?.let { meja[mejaId] = it.copy(status = status, billAktifId = billId, updatedAt = waktu) }
    }
}
