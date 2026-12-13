package com.pospintar.app.ui.screens.kasir

import android.graphics.Bitmap
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.pospintar.app.R

/**
 * Kamera foto bukti bayar (bagian 1): CameraX di dalam aplikasi, jadi foto TIDAK pernah masuk
 * galeri. Satu tap tombol rana → [onFoto] menerima bitmap + derajat rotasi; penyimpanan
 * (kompres, folder privat) dilakukan pemanggil. Pemanggil wajib memastikan izin CAMERA.
 */
@Composable
fun KameraBukti(onFoto: (Bitmap, Int) -> Unit, onBatal: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val hasil = rememberUpdatedState(onFoto)
    val previewView = remember { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }
    var tangkap by remember { mutableStateOf<ImageCapture?>(null) }
    var memotret by remember { mutableStateOf(false) }
    var gagal by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val future = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null
        var aktif = true
        future.addListener({
            if (!aktif) return@addListener
            val p = runCatching { future.get() }.getOrNull() ?: return@addListener
            provider = p
            val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
            val ic = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .setTargetResolution(Size(1280, 960))
                .build()
            runCatching {
                p.unbindAll()
                p.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, ic)
                tangkap = ic
            }.onFailure { gagal = true }
        }, ContextCompat.getMainExecutor(context))
        onDispose {
            aktif = false
            runCatching { provider?.unbindAll() }
        }
    }

    Dialog(onDismissRequest = onBatal, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color.Black.copy(alpha = 0.55f))
                    .navigationBarsPadding().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    stringResource(if (gagal) R.string.qris_kamera_gagal else R.string.qris_kamera_petunjuk),
                    color = Color.White,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = onBatal, modifier = Modifier.weight(1f).heightIn(min = 56.dp)) {
                        Text(stringResource(R.string.batal), color = Color.White)
                    }
                    Button(
                        onClick = {
                            val ic = tangkap ?: return@Button
                            memotret = true
                            ic.takePicture(
                                ContextCompat.getMainExecutor(context),
                                object : ImageCapture.OnImageCapturedCallback() {
                                    override fun onCaptureSuccess(image: ImageProxy) {
                                        val rotasi = image.imageInfo.rotationDegrees
                                        val bmp = runCatching { image.toBitmap() }.getOrNull()
                                        image.close()
                                        memotret = false
                                        if (bmp != null) hasil.value(bmp, rotasi) else gagal = true
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        memotret = false
                                        gagal = true
                                    }
                                },
                            )
                        },
                        enabled = tangkap != null && !memotret,
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                    ) {
                        if (memotret) {
                            CircularProgressIndicator(Modifier.padding(4.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.PhotoCamera, contentDescription = null)
                            Text(stringResource(R.string.qris_kamera_potret), modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            }
        }
    }
}
