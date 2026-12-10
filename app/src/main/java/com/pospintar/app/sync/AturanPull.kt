package com.pospintar.app.sync

import com.pospintar.app.data.repository.PayloadSync

/**
 * Aturan keputusan pull sync (R43-AC5, R43-AC6, R43-AC7, F11) yang dipakai [PenerapPull].
 *
 * Murni Kotlin tanpa Android/Room agar dapat diuji unit test JVM. [PenerapPull] hanya
 * mengambil record lokal lalu bertanya ke objek ini apakah perubahan dari server boleh
 * diterapkan.
 */
object AturanPull {

    /**
     * Tipe transaksi keuangan yang tidak pernah dihapus oleh pull:
     * - bill OPEN/HELD hanya lokal (R43-AC7), jadi tidak ada tombstone sah dari perangkat lain;
     * - transaksi final (PAID/VOID/MERGED) beserta item dan pembayarannya append-only
     *   (R43-AC6, F11): koreksi lewat VOID/retur, bukan hapus.
     */
    private val TIPE_TANPA_HAPUS = setOf(PayloadSync.ORDER, PayloadSync.ORDER_ITEM, PayloadSync.PAYMENT)

    /**
     * true bila pendatang boleh menimpa lokal: lokal belum ada, atau `updatedAt` pendatang
     * lebih baru. Bila sama persis, lokal dipertahankan (lihat penyimpangan di [ConflictResolver]).
     */
    fun bolehTimpa(lokalUpdatedAt: Long?, pendatangUpdatedAt: Long): Boolean =
        lokalUpdatedAt == null || pendatangUpdatedAt > lokalUpdatedAt

    /**
     * true bila tombstone (hapus lunak) dari server boleh diterapkan ke record lokal.
     * - Order, item order, dan pembayaran: selalu false (lihat [TIPE_TANPA_HAPUS]).
     * - Tipe lain: mengikuti LWW yang sama dengan upsert ([bolehTimpa]); tombstone lama tidak
     *   menghapus record lokal yang diubah lebih baru.
     */
    fun bolehHapus(entityType: String, lokalUpdatedAt: Long, pendatangUpdatedAt: Long): Boolean {
        if (entityType in TIPE_TANPA_HAPUS) return false
        return bolehTimpa(lokalUpdatedAt, pendatangUpdatedAt)
    }
}
