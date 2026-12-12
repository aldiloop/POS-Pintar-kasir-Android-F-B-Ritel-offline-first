package com.pospintar.app.util

import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.ReaderException
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer

/**
 * Decoder barcode ZXing murni tanpa Android (T7.1, R6-AC2). Masukan = bidang luminans (Y) frame
 * kamera berukuran lebar × tinggi tanpa padding baris. Dicoba apa adanya lalu diputar 90° karena
 * sensor kamera umumnya landscape sementara HP dipegang potret.
 *
 * Tidak thread-safe: satu instance per analyzer (CameraX memanggil analyzer di satu thread).
 */
class DekoderBarcode {
    private val reader = MultiFormatReader().apply {
        setHints(
            mapOf(
                DecodeHintType.POSSIBLE_FORMATS to FORMAT_DIDUKUNG,
                DecodeHintType.TRY_HARDER to true,
            )
        )
    }

    fun dekode(luma: ByteArray, lebar: Int, tinggi: Int): String? {
        require(luma.size >= lebar * tinggi) { "Ukuran data luminans tidak cocok" }
        val teks = coba(luma, lebar, tinggi) ?: coba(putar90(luma, lebar, tinggi), tinggi, lebar)
        return teks?.takeIf { barcodeValid(it) }
    }

    private fun coba(data: ByteArray, w: Int, h: Int): String? {
        val sumber = PlanarYUVLuminanceSource(data, w, h, 0, 0, w, h, false)
        return try {
            reader.decodeWithState(BinaryBitmap(HybridBinarizer(sumber))).text?.trim()?.takeIf { it.isNotEmpty() }
        } catch (e: ReaderException) {
            null
        } finally {
            reader.reset()
        }
    }

    companion object {
        /** EAN-13/8, UPC-A/E, Code 128, QR (R6-AC2). */
        val FORMAT_DIDUKUNG: List<BarcodeFormat> = listOf(
            BarcodeFormat.EAN_13, BarcodeFormat.EAN_8, BarcodeFormat.UPC_A, BarcodeFormat.UPC_E,
            BarcodeFormat.CODE_128, BarcodeFormat.QR_CODE,
        )

        /**
         * Baca QR dari gambar ARGB (contoh screenshot/foto QRIS statis, R48-AC2). Satu kali
         * pakai; null bila tidak ada QR terbaca.
         */
        fun dekodeGambarQr(argb: IntArray, lebar: Int, tinggi: Int): String? {
            val reader = MultiFormatReader().apply {
                setHints(mapOf(DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE), DecodeHintType.TRY_HARDER to true))
            }
            val sumber = RGBLuminanceSource(lebar, tinggi, argb)
            for (bin in listOf(HybridBinarizer(sumber), GlobalHistogramBinarizer(sumber))) {
                try {
                    return reader.decodeWithState(BinaryBitmap(bin)).text?.trim()?.takeIf { it.isNotEmpty() }
                } catch (e: ReaderException) {
                    reader.reset()
                }
            }
            return null
        }

        /** Putar 90° searah jarum jam. */
        fun putar90(src: ByteArray, w: Int, h: Int): ByteArray {
            val hasil = ByteArray(w * h)
            for (y in 0 until h) {
                for (x in 0 until w) hasil[x * h + (h - 1 - y)] = src[y * w + x]
            }
            return hasil
        }

        /**
         * Validasi barcode: minimal 3 karakter, tidak mengandung karakter kontrol atau spasi kosong.
         * Mengabaikan bacaan acak/derau frame kamera yang tidak valid.
         */
        fun barcodeValid(kode: String?): Boolean {
            if (kode.isNullOrBlank()) return false
            val k = kode.trim()
            if (k.length < 3) return false
            if (k.any { it < ' ' || it > '~' }) return false
            return true
        }
    }
}

/**
 * Debounce mode scan beruntun (T7.3, R6-AC3): kode yang sama tidak dihitung dua kali dalam
 * [jedaMs] (default 1,5 detik). Kode berbeda selalu diterima.
 */
class PenyaringScan(private val jam: Jam, private val jedaMs: Long = JEDA_DEFAULT_MS) {
    private var kodeSuksesTerakhir: String? = null
    private var waktuSuksesTerakhir: Long = 0L

    @Synchronized
    fun bolehCoba(kode: String): Boolean {
        val t = jam.sekarang()
        if (kode == kodeSuksesTerakhir && t - waktuSuksesTerakhir < jedaMs) return false
        return true
    }

    @Synchronized
    fun catatSukses(kode: String) {
        kodeSuksesTerakhir = kode
        waktuSuksesTerakhir = jam.sekarang()
    }

    @Synchronized
    fun terima(kode: String): Boolean {
        if (!bolehCoba(kode)) return false
        catatSukses(kode)
        return true
    }

    companion object {
        const val JEDA_DEFAULT_MS = 1_500L
    }
}

/**
 * Penstabil scan barcode untuk mencegah false positive dialog "Barcode tidak dikenal" dari
 * glitch sesaat kamera. Wajibkan bacaan stabil/berulang ([ambang] kali, default 2) dalam
 * rentang waktu [jendelaMs] sebelum dialog ditampilkan.
 */
class PenstabilScan(
    private val jam: Jam,
    private val ambang: Int = 2,
    private val jendelaMs: Long = 1_500L,
) {
    private var kodeTerakhir: String? = null
    private var hitungan: Int = 0
    private var waktuAwal: Long = 0L

    @Synchronized
    fun periksaStabil(kode: String): Boolean {
        val t = jam.sekarang()
        if (kode == kodeTerakhir && (t - waktuAwal) <= jendelaMs) {
            hitungan++
            if (hitungan >= ambang) {
                reset()
                return true
            }
        } else {
            kodeTerakhir = kode
            hitungan = 1
            waktuAwal = t
        }
        return false
    }

    @Synchronized
    fun reset() {
        kodeTerakhir = null
        hitungan = 0
        waktuAwal = 0L
    }
}
