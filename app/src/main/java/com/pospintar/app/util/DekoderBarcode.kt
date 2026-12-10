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
        return coba(luma, lebar, tinggi) ?: coba(putar90(luma, lebar, tinggi), tinggi, lebar)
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
    }
}

/**
 * Debounce mode scan beruntun (T7.3, R6-AC3): kode yang sama tidak dihitung dua kali dalam
 * [jedaMs] (default 1,5 detik). Kode berbeda selalu diterima.
 */
class PenyaringScan(private val jam: Jam, private val jedaMs: Long = JEDA_DEFAULT_MS) {
    private var kodeTerakhir: String? = null
    private var waktuTerakhir: Long = 0L

    @Synchronized
    fun terima(kode: String): Boolean {
        val t = jam.sekarang()
        if (kode == kodeTerakhir && t - waktuTerakhir < jedaMs) return false
        kodeTerakhir = kode
        waktuTerakhir = t
        return true
    }

    companion object {
        const val JEDA_DEFAULT_MS = 1_500L
    }
}
