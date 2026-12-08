package com.pospintar.app.ui.screens.kasir

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Foto produk lokal (R48-AC1): disalin dari galeri, diperkecil maks 480 px, JPEG 80% di
 * `filesDir/foto_produk/` (± 30–60 KB). Tanpa pustaka gambar tambahan; cache memori kecil.
 * Foto tidak ikut sync maupun backup `.posbak`.
 */
object PenyimpanFoto {
    private const val FOLDER = "foto_produk"
    private const val SISI_MAKS = 480
    private val cache = LruCache<String, ImageBitmap>(48)

    private fun folder(context: Context) = File(context.filesDir, FOLDER).apply { mkdirs() }

    /** Simpan foto dari [uri]; mengembalikan nama file baru atau null bila gagal. */
    suspend fun simpan(context: Context, productId: String, uri: Uri, lama: String?): String? = withContext(Dispatchers.IO) {
        runCatching {
            val cr = context.contentResolver
            val batas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, batas) }
            var sampel = 1
            while (batas.outWidth / (sampel * 2) >= SISI_MAKS && batas.outHeight / (sampel * 2) >= SISI_MAKS) sampel *= 2
            val asli = cr.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sampel })
            } ?: return@runCatching null
            val skala = minOf(1f, SISI_MAKS.toFloat() / maxOf(asli.width, asli.height))
            val kecil = if (skala < 1f) {
                Bitmap.createScaledBitmap(asli, (asli.width * skala).toInt().coerceAtLeast(1), (asli.height * skala).toInt().coerceAtLeast(1), true)
            } else {
                asli
            }
            val aman = productId.filter { it.isLetterOrDigit() || it == '-' }.take(40)
            val nama = "$aman-${System.currentTimeMillis()}.jpg"
            File(folder(context), nama).outputStream().use { kecil.compress(Bitmap.CompressFormat.JPEG, 80, it) }
            if (kecil !== asli) kecil.recycle()
            asli.recycle()
            lama?.let { hapus(context, it) }
            nama
        }.getOrNull()
    }

    fun hapus(context: Context, nama: String) {
        cache.remove(nama)
        runCatching { File(folder(context), File(nama).name).delete() }
    }

    suspend fun muat(context: Context, nama: String): ImageBitmap? {
        cache.get(nama)?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching { BitmapFactory.decodeFile(File(folder(context), File(nama).name).path)?.asImageBitmap() }.getOrNull()
        }?.also { cache.put(nama, it) }
    }
}

/** Gambar foto produk; tidak menggambar apa pun bila tidak ada/gagal dibaca. */
@Composable
fun FotoProduk(nama: String?, modifier: Modifier = Modifier) {
    if (nama == null) return
    val context = LocalContext.current
    val gambar by produceState<ImageBitmap?>(initialValue = null, nama) { value = PenyimpanFoto.muat(context, nama) }
    gambar?.let { Image(bitmap = it, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier) }
}
