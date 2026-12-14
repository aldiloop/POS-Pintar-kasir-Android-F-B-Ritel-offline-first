package com.pospintar.app.ui.screens.auth

/**
 * Hitungan tata letak layar PIN (Login, Layar terkunci, Ganti PIN, PIN Manager) agar selalu
 * muat SATU layar tanpa gulir di 360×800 dan 360×640, termasuk huruf 1,3× (syarat desain
 * Stitch terbaru). Keypad mengisi sisa tinggi: tombol 48–64 dp per baris. Bila sisa tinggi
 * kurang, bagian opsional (teks petunjuk) disembunyikan dulu, lalu jarak antarbagian
 * dirapatkan. Semua nilai dalam dp; murni tanpa Compose supaya bisa diuji unit.
 */
object TataLetakPin {
    const val BARIS_KEYPAD = 4
    const val TOMBOL_MIN_DP = 48f
    const val TOMBOL_MAKS_DP = 64f
    const val JARAK_KEYPAD_DP = 8f
    const val JARAK_RAPAT_DP = 4f

    val tinggiKeypadMin: Float get() = tinggiKeypad(TOMBOL_MIN_DP)
    val tinggiKeypadMaks: Float get() = tinggiKeypad(TOMBOL_MAKS_DP)

    fun tinggiKeypad(tinggiTombol: Float): Float =
        tinggiTombol * BARIS_KEYPAD + JARAK_KEYPAD_DP * (BARIS_KEYPAD - 1)

    data class Hasil(
        /** Bagian opsional (petunjuk) tetap tampil. */
        val tampilOpsional: Boolean,
        /** Jarak antarbagian yang dipakai. */
        val jarak: Float,
        /** Tinggi total keypad (4 baris + 3 jarak). */
        val tinggiKeypad: Float,
        /** Tinggi satu tombol keypad. */
        val tinggiTombol: Float,
        /** Semua bagian muat tanpa terpotong dengan tombol ≥ 48 dp. */
        val muat: Boolean,
        /** Sisa ruang setelah semua bagian ditempatkan (dibagi rata sebagai jarak tambahan). */
        val sisa: Float,
    )

    /**
     * @param tinggiTersedia tinggi area konten (sudah dikurangi bilah status/navigasi/top bar).
     * @param tetap tinggi tiap bagian wajib di luar keypad (header, judul, titik PIN, tombol utama, Lupa PIN).
     * @param opsional tinggi tiap bagian yang boleh disembunyikan bila sempit.
     * @param jarak jarak normal antarbagian.
     */
    fun hitung(
        tinggiTersedia: Float,
        tetap: List<Float>,
        opsional: List<Float> = emptyList(),
        jarak: Float = 12f,
    ): Hasil {
        fun coba(pakaiOpsional: Boolean, j: Float): Hasil {
            val bagian = tetap + (if (pakaiOpsional) opsional else emptyList())
            // Keypad juga satu bagian, jadi jumlah celah = jumlah bagian.
            val celah = j * bagian.size
            val ruangKeypad = tinggiTersedia - bagian.sum() - celah
            val keypad = ruangKeypad.coerceIn(tinggiKeypadMin, tinggiKeypadMaks)
            val tombol = (keypad - JARAK_KEYPAD_DP * (BARIS_KEYPAD - 1)) / BARIS_KEYPAD
            return Hasil(
                tampilOpsional = pakaiOpsional && opsional.isNotEmpty(),
                jarak = j,
                tinggiKeypad = keypad,
                tinggiTombol = tombol,
                muat = ruangKeypad >= tinggiKeypadMin,
                sisa = (ruangKeypad - keypad).coerceAtLeast(0f),
            )
        }
        val urutan = listOf(true to jarak, false to jarak, false to minOf(jarak, JARAK_RAPAT_DP))
        for ((pakai, j) in urutan) {
            val h = coba(pakai, j)
            if (h.muat) return h
        }
        return coba(false, minOf(jarak, JARAK_RAPAT_DP))
    }
}
