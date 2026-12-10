package com.pospintar.app.sync

import com.pospintar.app.data.SyncCursor

/** Sumber data pull (GET /v1/sync/pull). Implementasi nyata: [RestSyncApi]. */
interface SumberPull {
    suspend fun pull(outletId: String, cursor: String?, limit: Int = RestSyncApi.BATAS_PULL): HasilPull
}

/** Penyimpanan hasil pull + cursor per outlet. Implementasi nyata: [PenerapPull]. */
interface PenyimpanPull {
    suspend fun daftarOutletIds(): List<String>
    suspend fun ambilCursor(outletId: String): SyncCursor?
    suspend fun terapkan(outletId: String, batch: List<PerubahanSync>, jamSekarang: Long): HasilTerap
    suspend fun simpanCursor(outletId: String, cursor: String?, waktu: Long)
}

/** Ringkasan satu siklus pull semua outlet. */
data class RingkasanPull(
    val diterapkan: Int,
    val tokenDitolak: Boolean,
    val gagalSementara: Boolean,
    /** Server menjawab hasMore=true tetapi cursor tidak maju, atau batas halaman tercapai. */
    val pullMacet: Boolean,
    val jamTidakTepat: Boolean,
)

/**
 * Siklus pull per outlet sampai hasMore=false (T10A.4, R43-AC2, R43-AC4). Murni Kotlin agar
 * dapat diuji di JVM.
 *
 * - Cursor disimpan hanya setelah batch tersimpan (R43-AC4).
 * - Token ditolak (401/403): seluruh siklus berhenti (token sama untuk semua outlet).
 * - Gagal sementara: outlet itu berhenti, outlet lain tetap dicoba.
 * - Pengaman: bila server menjawab hasMore=true tetapi nextCursor kosong atau sama dengan
 *   cursor sebelumnya, atau sudah [BATAS_HALAMAN] halaman, pull outlet itu dihentikan dan
 *   [RingkasanPull.pullMacet] = true (tidak berputar tanpa akhir). Cursor kosong tidak
 *   disimpan dalam kasus ini agar posisi pull tidak kembali ke awal.
 */
class SiklusPull(
    private val sumber: SumberPull,
    private val penyimpan: PenyimpanPull,
    private val jam: () -> Long = System::currentTimeMillis,
) {
    suspend fun jalankan(): RingkasanPull {
        var diterapkan = 0
        var gagalSementara = false
        var pullMacet = false
        var jamTidakTepat = false
        for (outletId in penyimpan.daftarOutletIds()) {
            var cursor = penyimpan.ambilCursor(outletId)?.cursorPull
            var halaman = 0
            while (true) {
                when (val pull = sumber.pull(outletId, cursor)) {
                    is HasilPull.Sukses -> {
                        halaman++
                        val hasil = penyimpan.terapkan(outletId, pull.perubahan, jam())
                        diterapkan += hasil.diterapkan
                        val serverTime = pull.serverTime
                        if (serverTime != null && kotlin.math.abs(jam() - serverTime) > RestSyncApi.BATAS_SELISIH_JAM_MS) {
                            jamTidakTepat = true
                        }
                        val berikutnya = pull.cursorBerikutnya
                        val macet = pull.masihAda && (berikutnya == null || berikutnya == cursor)
                        if (!(macet && berikutnya == null)) {
                            // Cursor disimpan hanya setelah batch tersimpan (R43-AC4).
                            penyimpan.simpanCursor(outletId, berikutnya, jam())
                        }
                        if (macet || (pull.masihAda && halaman >= BATAS_HALAMAN)) {
                            pullMacet = true
                            break
                        }
                        if (!pull.masihAda) break
                        cursor = berikutnya
                    }
                    HasilPull.TokenDitolak -> return RingkasanPull(diterapkan, true, gagalSementara, pullMacet, jamTidakTepat)
                    is HasilPull.Sementara -> {
                        gagalSementara = true
                        break
                    }
                }
            }
        }
        return RingkasanPull(diterapkan, false, gagalSementara, pullMacet, jamTidakTepat)
    }

    companion object {
        /** Batas halaman pull per outlet per siklus (500 perubahan per halaman). */
        const val BATAS_HALAMAN = 1000
    }
}
