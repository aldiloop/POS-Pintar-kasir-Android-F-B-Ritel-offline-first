package com.pospintar.app.util

/** Validasi dan pembuatan digit cek EAN-13 (R36-AC3, R6). */
object Ean13 {

    /** Digit cek untuk 12 digit pertama. */
    fun digitCek(dua12: String): Int {
        require(dua12.length == 12 && dua12.all { it in '0'..'9' }) { "Butuh 12 digit" }
        var jumlah = 0
        for (i in 0 until 12) {
            val d = dua12[i] - '0'
            jumlah += if (i % 2 == 0) d else d * 3
        }
        return (10 - jumlah % 10) % 10
    }

    /** true bila [kode] adalah EAN-13 dengan digit cek benar. */
    fun valid(kode: String): Boolean {
        if (kode.length != 13 || !kode.all { it in '0'..'9' }) return false
        return digitCek(kode.substring(0, 12)) == kode[12] - '0'
    }

    /** Lengkapi 12 digit dengan digit cek. */
    fun lengkapi(dua12: String): String = dua12 + digitCek(dua12)
}
