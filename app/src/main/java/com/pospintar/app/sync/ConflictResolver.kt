package com.pospintar.app.sync

/**
 * Resolusi konflik sinkronisasi last-write-wins (T10A.6, R43-AC5).
 *
 * Murni Kotlin tanpa Android agar dapat diuji unit test (T22.1, R43-AC12):
 * - Pemenang = `updatedAt` terbaru.
 * - Bila `updatedAt` sama, versi lokal dipertahankan (tie-break leksikografis
 *   outletId/deviceId dari spec R43-AC5 tidak dapat diterapkan: kontrak pull tidak
 *   membawa `deviceId` per perubahan; lihat [PenerapPull]).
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
     * - `updatedAt` pendatang lebih baru → true; lebih lama atau sama → false.
     * - Sama persis → false (lokal dipertahankan). Penyimpangan dari spec R43-AC5
     *   yang menentukan tie-break leksikografis outletId/deviceId: kontrak pull
     *   (R43-AC1) tidak membawa `deviceId` per perubahan, sehingga tie-break itu
     *   tidak dapat dihitung dari field yang tersedia (lihat [PenerapPull]);
     *   edit berikutnya menaikkan `updatedAt` dan menyelesaikan konflik.
     */
    fun pendatangMenang(lokal: Versi, pendatang: Versi): Boolean {
        if (lokal.outletId != pendatang.outletId) return false
        return pendatang.updatedAt > lokal.updatedAt
    }

    /**
     * Pilih versi pemenang di antara dua versi (mengembalikan yang menang).
     * Bila sama persis, mengembalikan [a].
     */
    fun pemenang(a: Versi, b: Versi): Versi = if (pendatangMenang(a, b)) b else a
}
