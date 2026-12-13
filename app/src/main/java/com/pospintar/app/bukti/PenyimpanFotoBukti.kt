package com.pospintar.app.bukti

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.pospintar.app.payment.NamaFotoBukti
import java.io.ByteArrayOutputStream
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Foto bukti bayar di penyimpanan PRIVAT aplikasi (`filesDir/bukti_bayar/`), TERENKRIPSI: tidak masuk galeri,
 * tidak bisa dibaca aplikasi lain, tidak ikut backup cloud (data_extraction_rules) maupun paket
 * backup/sync. Gambar diperkecil (sisi terpanjang maks. [SISI_MAKS] px) dan dikompres JPEG sampai
 * ≤ [UKURAN_MAKS_BYTE].
 */
class PenyimpanFotoBukti(context: Context) : BerkasFotoBukti {
    private val ctx = context.applicationContext
    private val folder = File(ctx.filesDir, FOLDER)

    // Berkas dienkripsi (AES-256-GCM, kunci di Android Keystore) karena foto bukti bisa memuat
    // nama/nomor rekening pelanggan; database sudah terenkripsi SQLCipher, foto juga.
    private val kunciUtama by lazy {
        androidx.security.crypto.MasterKey.Builder(ctx).setKeyScheme(androidx.security.crypto.MasterKey.KeyScheme.AES256_GCM).build()
    }

    private fun terenkripsi(f: File) = androidx.security.crypto.EncryptedFile.Builder(
        ctx, f, kunciUtama, androidx.security.crypto.EncryptedFile.FileEncryptionScheme.AES256_GCM_HKDF_4KB,
    ).build()

    private fun bacaByte(nama: String): ByteArray? {
        if (!NamaFotoBukti.valid(nama)) return null
        val f = File(dir(), nama)
        if (!f.exists()) return null
        return runCatching { terenkripsi(f).openFileInput().use { it.readBytes() } }.getOrNull()
    }

    private fun dir(): File = folder.apply { mkdirs() }

    /** Simpan [asli] (sudah diputar sesuai [rotasi] derajat) untuk [orderId]; null bila gagal. */
    suspend fun simpan(orderId: String, asli: Bitmap, rotasi: Int): String? = withContext(Dispatchers.IO) {
        runCatching {
            val diputar = if (rotasi % 360 != 0) {
                Bitmap.createBitmap(asli, 0, 0, asli.width, asli.height, Matrix().apply { postRotate(rotasi.toFloat()) }, true)
            } else {
                asli
            }
            val skala = minOf(1f, SISI_MAKS.toFloat() / maxOf(diputar.width, diputar.height))
            var kecil = if (skala < 1f) {
                Bitmap.createScaledBitmap(
                    diputar, (diputar.width * skala).toInt().coerceAtLeast(1), (diputar.height * skala).toInt().coerceAtLeast(1), true,
                )
            } else {
                diputar
            }
            val data = kompres(kecil)
            val nama = NamaFotoBukti.buat(orderId, System.currentTimeMillis())
            terenkripsi(File(dir(), nama)).openFileOutput().use { it.write(data) }
            if (kecil !== diputar) kecil.recycle()
            if (diputar !== asli) diputar.recycle()
            nama
        }.getOrNull()
    }

    /** JPEG kualitas menurun bertahap sampai ≤ [UKURAN_MAKS_BYTE]; bila masih besar, diperkecil lagi. */
    private fun kompres(awal: Bitmap): ByteArray {
        var gambar = awal
        while (true) {
            for (kualitas in intArrayOf(75, 65, 55, 45)) {
                val out = ByteArrayOutputStream()
                gambar.compress(Bitmap.CompressFormat.JPEG, kualitas, out)
                if (out.size() <= UKURAN_MAKS_BYTE) return out.toByteArray()
            }
            if (maxOf(gambar.width, gambar.height) <= 480) {
                val out = ByteArrayOutputStream()
                gambar.compress(Bitmap.CompressFormat.JPEG, 40, out)
                return out.toByteArray()
            }
            val lebih = Bitmap.createScaledBitmap(gambar, (gambar.width * 0.75f).toInt(), (gambar.height * 0.75f).toInt(), true)
            if (gambar !== awal) gambar.recycle()
            gambar = lebih
        }
    }

    override fun hapus(nama: String): Boolean {
        if (!NamaFotoBukti.valid(nama)) return false
        val f = File(dir(), nama)
        return runCatching { !f.exists() || f.delete() }.getOrDefault(false)
    }

    override fun daftar(): Map<String, Long> =
        dir().listFiles().orEmpty().filter { it.isFile }.associate { it.name to it.lastModified() }

    /** Gambar kecil untuk thumbnail; null bila tidak ada. */
    suspend fun muat(nama: String, sisi: Int = 320): ImageBitmap? = withContext(Dispatchers.IO) {
        val data = bacaByte(nama) ?: return@withContext null
        runCatching {
            val batas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(data, 0, data.size, batas)
            var sampel = 1
            while (maxOf(batas.outWidth, batas.outHeight) / (sampel * 2) >= sisi) sampel *= 2
            BitmapFactory.decodeByteArray(data, 0, data.size, BitmapFactory.Options().apply { inSampleSize = sampel })?.asImageBitmap()
        }.getOrNull()
    }

    /** Bitmap ukuran simpan (untuk OCR). */
    suspend fun bitmap(nama: String): Bitmap? = withContext(Dispatchers.IO) {
        val data = bacaByte(nama) ?: return@withContext null
        runCatching { BitmapFactory.decodeByteArray(data, 0, data.size) }.getOrNull()
    }

    companion object {
        const val FOLDER = "bukti_bayar"
        const val SISI_MAKS = 1280
        const val UKURAN_MAKS_BYTE = 300 * 1024
    }
}
