package com.pospintar.app.ui.screens.settings

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import com.pospintar.app.util.DekoderBarcode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Baca payload QR dari gambar galeri/screenshot QRIS statis (R48-AC2), tanpa internet. */
object BacaGambarQr {
    private const val SISI_MAKS = 1600

    suspend fun baca(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val cr = context.contentResolver
            val batas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, batas) }
            var sampel = 1
            while (maxOf(batas.outWidth, batas.outHeight) / sampel > SISI_MAKS) sampel *= 2
            val bmp = cr.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sampel })
            } ?: return@runCatching null
            val px = IntArray(bmp.width * bmp.height)
            bmp.getPixels(px, 0, bmp.width, 0, 0, bmp.width, bmp.height)
            val hasil = DekoderBarcode.dekodeGambarQr(px, bmp.width, bmp.height)
            bmp.recycle()
            hasil
        }.getOrNull()
    }
}
