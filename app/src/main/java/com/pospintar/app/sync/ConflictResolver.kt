package com.pospintar.app.sync

/**
 * Resolusi konflik sinkronisasi last-write-wins (T10A.6, R43-AC5).
 *
 * Murni Kotlin tanpa Android agar dapat diuji unit test (T22.1, R43-AC12):
 * - Pemenang = `updatedAt` terbaru.
 * - Bila `updatedAt` sama, pemenang ditentukan urutan leksikografis `outletId` lalu `deviceId`,
 *   sehingga hasilnya sama di semua perangkat (deterministik).
 * - Record outlet A tidak pernah menimpa record outlet B: pemanggil wajib memeriksa
 *   `outletId` sama dulu; fungsi ini mengembalikan false bila outlet berbeda.
 */
object ConflictResolver {

    /** Versi satu record untuk dibandingkan. `deviceId` = perangkat penulis versi itu. */
    data class Versi(
        val outletId: String,
        val deviceId: String,
        val updatedAt: Long,
    )

    /**
     * true bila versi [pendatang] harus menggantikan versi [lokal].
     * - Outlet berbeda → false (isolasi outlet, R43-AC5).
     * - `updatedAt` pendatang lebih baru → true; lebih lama → false.
     * - Sama → bandingkan `outletId` lalu `deviceId` secara leksikografis; pendatang menang
     *   bila urutannya lebih besar. Bila ketiganya sama persis → false (identik).
     */
    fun pendatangMenang(lokal: Versi, pendatang: Versi): Boolean {
        if (lokal.outletId != pendatang.outletId) return false
        if (pendatang.updatedAt != lokal.updatedAt) return pendatang.updatedAt > lokal.updatedAt
        val bandingOutlet = pendatang.outletId.compareTo(lokal.outletId)
        if (bandingOutlet != 0) return bandingOutlet > 0
        return pendatang.deviceId.compareTo(lokal.deviceId) > 0
    }

    /**
     * Pilih versi pemenang di antara dua versi (mengembalikan yang menang).
     * Bila sama persis, mengembalikan [a].
     */
    fun pemenang(a: Versi, b: Versi): Versi = if (pendatangMenang(a, b)) b else a
}
