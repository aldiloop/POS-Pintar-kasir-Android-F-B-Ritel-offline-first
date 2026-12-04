package com.pospintar.app.payment

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

/**
 * Renderer QR (T13.4, R16-AC3): payload EMVCo → [Bitmap] hitam-putih via ZXing.
 * Dibuat lokal di perangkat; payload tidak dikirim ke mana pun.
 */
object QrRenderer {
    /** Render [payload] menjadi bitmap persegi [ukuranPx]. */
    fun render(payload: String, ukuranPx: Int = 512): Bitmap {
        val petunjuk = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.MARGIN to 1,
        )
        val matriks = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, ukuranPx, ukuranPx, petunjuk)
        val bitmap = Bitmap.createBitmap(ukuranPx, ukuranPx, Bitmap.Config.ARGB_8888)
        for (x in 0 until ukuranPx) {
            for (y in 0 until ukuranPx) {
                bitmap.setPixel(x, y, if (matriks[x, y]) Color.BLACK else Color.WHITE)
            }
        }
        return bitmap
    }
}
