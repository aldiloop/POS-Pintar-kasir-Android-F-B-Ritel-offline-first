package com.pospintar.app.bukti

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * OCR foto bukti bayar di perangkat (tahap lanjutan, opt-in): ML Kit Text Recognition lewat
 * Google Play services. Hanya bantuan untuk membandingkan nominal; bukan penentu lunas. Gagal
 * (tanpa Play services / model belum terunduh / offline pertama kali) → null, tanpa galat.
 */
object OcrBukti {
    suspend fun baca(gambar: Bitmap): String? = runCatching {
        suspendCancellableCoroutine { lanjut ->
            val pengenal = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            pengenal.process(InputImage.fromBitmap(gambar, 0))
                .addOnSuccessListener { if (lanjut.isActive) lanjut.resume(it.text) }
                .addOnFailureListener { if (lanjut.isActive) lanjut.resume(null) }
                .addOnCompleteListener { pengenal.close() }
            lanjut.invokeOnCancellation { runCatching { pengenal.close() } }
        }
    }.getOrNull()
}
