package com.pospintar.app.ui.screens.kasir

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.pospintar.app.backup.BackupExporter
import com.pospintar.app.util.NomorWhatsApp
import com.pospintar.app.ui.viewmodel.BackupViewModel
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Berbagi struk sebagai teks atau gambar PNG lewat share sheet (T9.4, R9-AC4, R32-AC4).
 * Gambar ditulis ke `cache/berbagi/` dan dibuka lewat FileProvider; tanpa izin penyimpanan.
 */
object BagikanStruk {

    /** Huruf patokan lebar font monospace untuk kanvas struk (bukan teks UI). */
    private const val HURUF_UKUR = "M"

    fun teks(context: Context, teks: String, judul: String) {
        val kirim = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, teks)
        }
        context.startActivity(Intent.createChooser(kirim, judul).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** Paket WhatsApp biasa lalu WhatsApp Business (R46-AC4). */
    private val PAKET_WA = listOf("com.whatsapp", "com.whatsapp.w4b")

    /**
     * Buka chat WhatsApp berisi [teks] (R46-AC4). [nomor] format 62… atau null (pilih chat
     * sendiri). Nomor tidak disimpan ke kontak maupun database. Dicoba langsung ke aplikasi
     * WhatsApp (bekerja offline; pesan terkirim saat sinyal ada), lalu ke penangan link apa pun.
     * Mengembalikan false bila tidak ada aplikasi yang bisa membukanya.
     */
    fun whatsappTeks(context: Context, nomor: String?, teks: String): Boolean {
        val uri = Uri.parse(NomorWhatsApp.linkChat(nomor, teks))
        for (paket in PAKET_WA + listOf<String?>(null)) {
            val i = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (paket != null) i.setPackage(paket)
            try {
                context.startActivity(i)
                return true
            } catch (e: ActivityNotFoundException) {
                // coba paket berikutnya
            }
        }
        return false
    }

    /**
     * Kirim gambar struk ke WhatsApp (R46-AC4). Bila [nomor] ada, chat tujuan diisi lewat extra
     * `jid` (didukung WhatsApp; versi yang tidak mendukung menampilkan pemilih kontak).
     */
    suspend fun whatsappGambar(context: Context, nomor: String?, baris: List<String>, nomorStruk: String): Boolean {
        val berkas = withContext(Dispatchers.IO) {
            runCatching { tulisPng(context, baris, nomorStruk) }.getOrNull()
        } ?: return false
        val uri = FileProvider.getUriForFile(context, context.packageName + BackupViewModel.OTORITAS_BERKAS, berkas)
        for (paket in PAKET_WA) {
            val kirim = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                setPackage(paket)
                putExtra(Intent.EXTRA_STREAM, uri)
                nomor?.let { putExtra("jid", "$it@s.whatsapp.net") }
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(kirim)
                return true
            } catch (e: ActivityNotFoundException) {
                // coba paket berikutnya
            }
        }
        return false
    }

    /** Render baris monospace ke PNG lalu buka share sheet. Mengembalikan false bila gagal. */
    suspend fun gambar(context: Context, baris: List<String>, nomorStruk: String, judul: String): Boolean {
        val berkas = withContext(Dispatchers.IO) {
            runCatching { tulisPng(context, baris, nomorStruk) }.getOrNull()
        } ?: return false
        val uri = FileProvider.getUriForFile(context, context.packageName + BackupViewModel.OTORITAS_BERKAS, berkas)
        val kirim = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(kirim, judul).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        )
        return true
    }

    private fun tulisPng(context: Context, baris: List<String>, nomorStruk: String): File {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.MONOSPACE
            textSize = 28f
            color = Color.BLACK
        }
        val pad = 24
        val kolom = baris.maxOfOrNull { it.length }?.coerceAtLeast(1) ?: 1
        // Huruf "M" hanya patokan lebar font monospace untuk kanvas struk (bukan teks UI).
        val lebar = (paint.measureText(HURUF_UKUR) * kolom).toInt() + pad * 2
        val tinggiBaris = paint.fontSpacing
        val tinggi = (tinggiBaris * baris.size).toInt() + pad * 2
        val bmp = Bitmap.createBitmap(lebar, tinggi.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)
        var y = pad - paint.ascent()
        for (b in baris) {
            canvas.drawText(b, pad.toFloat(), y, paint)
            y += tinggiBaris
        }
        val folder = BackupExporter.folderBagikan(context).apply { mkdirs() }
        // Nama file hanya dari karakter aman nomor struk.
        val nama = "struk-" + nomorStruk.filter { it.isLetterOrDigit() || it == '-' }.take(40) + ".png"
        val f = File(folder, nama)
        FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
        return f
    }
}

/**
 * Peluncur izin Bluetooth "saat Cetak pertama" (R32-AC5). Android 8–11 tidak butuh izin runtime.
 * [lanjut] dipanggil dengan true bila boleh mencetak.
 */
@Composable
fun rememberIzinCetak(lanjut: (Boolean) -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> lanjut(ok) }
    return {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        ) {
            lanjut(true)
        } else {
            launcher.launch(Manifest.permission.BLUETOOTH_CONNECT)
        }
    }
}
