package com.pospintar.app.backup

import android.content.Context
import android.net.Uri
import com.pospintar.app.AppContainer
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Bagian Android dari paket `.posbackup` (R49-AC3): file, foto, pengaturan printer. */
object PaketBackupAndroid {
    private const val FOLDER_SEMENTARA = "pulih_paket"
    private const val FOLDER_FOTO = "foto_produk"

    /** Ekspor paket ke [uri] (SAF). Mengembalikan manifest database bila berhasil. */
    suspend fun ekspor(context: Context, c: AppContainer, uri: Uri, password: CharArray): ManifestBackup = withContext(Dispatchers.IO) {
        val foto = File(context.filesDir, FOLDER_FOTO).listFiles().orEmpty()
            .filter { it.isFile && it.length() in 1..(8L * 1024 * 1024) }
            .associate { it.name to it.readBytes() }
        val printer = c.printerStore.ambil()
        var manifest: ManifestBackup? = null
        val out = context.contentResolver.openOutputStream(uri, "wt") ?: context.contentResolver.openOutputStream(uri, "w")
            ?: error("stream")
        PaketBackup.tulis(
            tujuan = out,
            password = password,
            versiApp = BackupExporter.versiAplikasi(context),
            dibuatPada = System.currentTimeMillis(),
            foto = foto,
            printer = printer,
        ) { tujuanData -> manifest = c.backupExporter.ekspor(tujuanData, password) }
        manifest!!.also { c.backupExporter.catatBerhasil(it) }
    }

    /** Salin paket pilihan ke cache (tetap terenkripsi) agar bisa dibaca dua kali. */
    suspend fun salinKeSementara(context: Context, uri: Uri): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, FOLDER_SEMENTARA).apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val tujuan = File(dir, "paket.tmp")
        context.contentResolver.openInputStream(uri)?.use { masuk ->
            tujuan.outputStream().use { keluar ->
                val buf = ByteArray(64 * 1024)
                var total = 0L
                while (true) {
                    val n = masuk.read(buf)
                    if (n < 0) break
                    total += n
                    if (total > PaketBackup.UKURAN_MAKS) throw PaketBackup.PaketRusakException("terlalu besar")
                    keluar.write(buf, 0, n)
                }
            }
        } ?: error("stream")
        tujuan
    }

    fun hapusSementara(context: Context) {
        File(context.cacheDir, FOLDER_SEMENTARA).listFiles()?.forEach { it.delete() }
    }

    /** Pasang foto + pengaturan printer setelah database berhasil dipulihkan. */
    suspend fun pasangTambahan(context: Context, c: AppContainer, t: PaketBackup.Tambahan) = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, FOLDER_FOTO).apply { mkdirs() }
        t.foto.forEach { (nama, data) -> runCatching { File(dir, File(nama).name).writeBytes(data) } }
        t.printer?.let { p ->
            val s = c.printerStore
            p.alamat?.let { s.pilihPrinter(p.nama, it) } ?: s.lupakanPrinter()
            s.setKolom(p.kolom)
            s.setPotong(p.potong)
            s.setCetakOtomatis(p.cetakOtomatis)
            s.setQrRaster(p.qrRaster)
            s.setQrNomorStruk(p.qrNomorStruk)
        }
    }
}
