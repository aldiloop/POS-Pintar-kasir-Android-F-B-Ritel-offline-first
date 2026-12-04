package com.pospintar.app.ui.screens.scan

import android.content.Context
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.pospintar.app.util.DekoderBarcode
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Komponen scan barcode yang dapat dipakai ulang (T7.1, T7.5; R6): CameraX Preview +
 * ImageAnalysis + ZXing [DekoderBarcode]. Dipakai layar scan kasir dan nanti form produk (T14.2)
 * untuk mengisi kolom barcode (R6-AC7).
 *
 * - Pemanggil wajib memastikan izin CAMERA sudah diberikan sebelum menampilkan komponen ini.
 * - Kamera diikat ke lifecycle layar: otomatis berhenti saat aplikasi ke background, dan
 *   dilepas (unbind) saat komponen keluar dari komposisi (R6-AC6).
 * - [onKode] dipanggil di main thread untuk setiap kode terbaca; debounce dilakukan pemanggil
 *   (lihat PenyaringScan).
 */
@Composable
fun BarcodeScanner(onKode: (String) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val callback = rememberUpdatedState(onKode)
    val previewView = remember { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }

    DisposableEffect(lifecycleOwner) {
        val executor: ExecutorService = Executors.newSingleThreadExecutor()
        val future = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null
        var aktif = true
        val utama = ContextCompat.getMainExecutor(context)
        future.addListener({
            if (!aktif) return@addListener
            val p = runCatching { future.get() }.getOrNull() ?: return@addListener
            provider = p
            val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
            val analisis = ImageAnalysis.Builder()
                .setTargetResolution(Size(1280, 720))
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
            analisis.setAnalyzer(executor, AnalyzerBarcode { kode -> utama.execute { if (aktif) callback.value(kode) } })
            runCatching {
                p.unbindAll()
                p.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analisis)
            }
        }, utama)
        onDispose {
            aktif = false
            runCatching { provider?.unbindAll() }
            executor.shutdown()
        }
    }

    AndroidView(factory = { previewView }, modifier = modifier)
}

/** Analyzer CameraX: ambil bidang Y, rapatkan baris (tanpa padding), lalu dekode. */
private class AnalyzerBarcode(private val hasil: (String) -> Unit) : ImageAnalysis.Analyzer {
    private val dekoder = DekoderBarcode()
    private var buffer = ByteArray(0)

    override fun analyze(image: ImageProxy) {
        try {
            val plane = image.planes.firstOrNull() ?: return
            val w = image.width
            val h = image.height
            if (buffer.size != w * h) buffer = ByteArray(w * h)
            val src = plane.buffer
            src.rewind()
            val stride = plane.rowStride
            if (stride == w) {
                src.get(buffer, 0, minOf(w * h, src.remaining()))
            } else {
                for (y in 0 until h) {
                    src.position(y * stride)
                    src.get(buffer, y * w, minOf(w, src.remaining()))
                }
            }
            dekoder.dekode(buffer, w, h)?.let(hasil)
        } catch (e: RuntimeException) {
            // Frame rusak/terpotong: lewati, frame berikutnya dicoba lagi.
        } finally {
            image.close()
        }
    }
}

/** Ada kamera belakang di perangkat ini? (kamera dideklarasikan required=false, R32-AC2). */
fun adaKamera(context: Context): Boolean =
    context.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_CAMERA_ANY)
