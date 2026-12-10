package com.pospintar.app.printer

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Context.dataStorePrinter: DataStore<Preferences> by preferencesDataStore(name = "printer")

/** Pengaturan printer per perangkat (R42-AC2). Nonaktif secara default (belum ada printer). */
data class PengaturanPrinter(
    val nama: String? = null,
    val alamat: String? = null,
    val kolom: Int = OpsiCetak.KOLOM_58MM,
    val potong: Boolean = true,
    val cetakOtomatis: Boolean = false,
    val qrRaster: Boolean = false,
    val qrNomorStruk: Boolean = false,
) {
    val dipilih: Boolean get() = alamat != null
    fun opsi() = OpsiCetak(kolom = kolom, potong = potong, qrRaster = qrRaster)
}

/** DataStore khusus printer (tidak sensitif; alamat MAC printer bukan rahasia). */
class PengaturanPrinterStore(private val ds: DataStore<Preferences>) {
    constructor(context: Context) : this(context.applicationContext.dataStorePrinter)

    val pengaturan: Flow<PengaturanPrinter> = ds.data.map { p ->
        PengaturanPrinter(
            nama = p[NAMA], alamat = p[ALAMAT],
            kolom = p[KOLOM]?.takeIf { it == OpsiCetak.KOLOM_58MM || it == OpsiCetak.KOLOM_80MM } ?: OpsiCetak.KOLOM_58MM,
            potong = p[POTONG] ?: true, cetakOtomatis = p[OTOMATIS] ?: false,
            qrRaster = p[QR_RASTER] ?: false, qrNomorStruk = p[QR_STRUK] ?: false,
        )
    }

    suspend fun ambil(): PengaturanPrinter = pengaturan.first()

    suspend fun pilihPrinter(nama: String?, alamat: String) = ds.edit {
        if (nama != null) it[NAMA] = nama else it.remove(NAMA)
        it[ALAMAT] = alamat
    }

    suspend fun lupakanPrinter() = ds.edit {
        it.remove(NAMA)
        it.remove(ALAMAT)
    }

    suspend fun setKolom(kolom: Int) {
        require(kolom == OpsiCetak.KOLOM_58MM || kolom == OpsiCetak.KOLOM_80MM)
        ds.edit { it[KOLOM] = kolom }
    }

    suspend fun setPotong(v: Boolean) = ds.edit { it[POTONG] = v }
    suspend fun setCetakOtomatis(v: Boolean) = ds.edit { it[OTOMATIS] = v }
    suspend fun setQrRaster(v: Boolean) = ds.edit { it[QR_RASTER] = v }
    suspend fun setQrNomorStruk(v: Boolean) = ds.edit { it[QR_STRUK] = v }

    private companion object {
        val NAMA = stringPreferencesKey("printer_nama")
        val ALAMAT = stringPreferencesKey("printer_alamat")
        val KOLOM = intPreferencesKey("printer_kolom")
        val POTONG = booleanPreferencesKey("printer_potong")
        val OTOMATIS = booleanPreferencesKey("printer_cetak_otomatis")
        val QR_RASTER = booleanPreferencesKey("printer_qr_raster")
        val QR_STRUK = booleanPreferencesKey("printer_qr_nomor_struk")
    }
}

data class PerangkatBluetooth(val nama: String?, val alamat: String)

sealed interface HasilCetak {
    data object Berhasil : HasilCetak
    data class Gagal(val alasan: AlasanGagalCetak) : HasilCetak
}

enum class AlasanGagalCetak { BELUM_DIPILIH, TANPA_BLUETOOTH, BLUETOOTH_MATI, IZIN_DITOLAK, KONEKSI_GAGAL }

/**
 * Koneksi printer thermal Bluetooth Classic (T9A.5, R42-AC3): RFCOMM SPP, di luar main thread,
 * timeout koneksi 8 detik, socket ditutup setelah setiap pencetakan. Tidak ada koneksi permanen.
 * Pairing tidak dilakukan di aplikasi (R42-AC1).
 */
class PrinterManager(context: Context) {
    private val ctx = context.applicationContext

    private fun adapter(): BluetoothAdapter? = ctx.getSystemService(BluetoothManager::class.java)?.adapter

    fun adaBluetooth(): Boolean = adapter() != null

    @SuppressLint("MissingPermission")
    fun bluetoothAktif(): Boolean = runCatching { adapter()?.isEnabled == true }.getOrDefault(false)

    /** Android 12+ butuh BLUETOOTH_CONNECT runtime; Android 8–11 memakai izin normal BLUETOOTH. */
    fun izinConnect(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

    /** Pencarian perangkat hanya di Android 12+ dengan BLUETOOTH_SCAN `neverForLocation` (R32-AC6). */
    fun bolehCari(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED

    /** Perangkat yang sudah dipasangkan di Pengaturan Bluetooth HP. */
    @SuppressLint("MissingPermission")
    fun perangkatTerpasang(): List<PerangkatBluetooth> {
        if (!izinConnect()) return emptyList()
        return runCatching {
            adapter()?.bondedDevices.orEmpty().map { PerangkatBluetooth(it.name, it.address) }.sortedBy { it.nama ?: it.alamat }
        }.getOrDefault(emptyList())
    }

    @SuppressLint("MissingPermission")
    fun mulaiCari(): Boolean {
        if (!bolehCari()) return false
        return runCatching { adapter()?.startDiscovery() == true }.getOrDefault(false)
    }

    @SuppressLint("MissingPermission")
    fun hentikanCari() {
        if (!bolehCari()) return
        runCatching { adapter()?.cancelDiscovery() }
    }

    /** Kirim [data] ke printer [alamat]. Tidak pernah melempar exception ke pemanggil. */
    @SuppressLint("MissingPermission")
    suspend fun kirim(alamat: String?, data: ByteArray): HasilCetak = withContext(Dispatchers.IO) {
        if (alamat == null) return@withContext HasilCetak.Gagal(AlasanGagalCetak.BELUM_DIPILIH)
        val a = adapter() ?: return@withContext HasilCetak.Gagal(AlasanGagalCetak.TANPA_BLUETOOTH)
        if (!izinConnect()) return@withContext HasilCetak.Gagal(AlasanGagalCetak.IZIN_DITOLAK)
        if (!bluetoothAktif()) return@withContext HasilCetak.Gagal(AlasanGagalCetak.BLUETOOTH_MATI)
        var socket: BluetoothSocket? = null
        try {
            hentikanCari() // pencarian aktif memperlambat/menggagalkan koneksi RFCOMM
            val perangkat = a.getRemoteDevice(alamat)
            val s = perangkat.createRfcommSocketToServiceRecord(SPP_UUID)
            socket = s
            coroutineScope {
                // connect() memblokir dan tidak dapat dibatalkan; menutup socket membuatnya gagal.
                val pengawas = launch {
                    delay(TIMEOUT_KONEKSI_MS)
                    runCatching { s.close() }
                }
                try {
                    s.connect()
                } finally {
                    pengawas.cancel()
                }
            }
            s.outputStream.write(data)
            s.outputStream.flush()
            // Beri waktu printer menerima buffer sebelum socket ditutup.
            delay(JEDA_SEBELUM_TUTUP_MS)
            HasilCetak.Berhasil
        } catch (e: IOException) {
            HasilCetak.Gagal(AlasanGagalCetak.KONEKSI_GAGAL)
        } catch (e: SecurityException) {
            HasilCetak.Gagal(AlasanGagalCetak.IZIN_DITOLAK)
        } catch (e: IllegalArgumentException) {
            HasilCetak.Gagal(AlasanGagalCetak.BELUM_DIPILIH)
        } finally {
            runCatching { socket?.close() }
        }
    }

    companion object {
        /** UUID standar Serial Port Profile (R42-AC3). */
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
        const val TIMEOUT_KONEKSI_MS = 8_000L
        private const val JEDA_SEBELUM_TUTUP_MS = 400L
    }
}

/**
 * Orkestrasi cetak (T9A.6, T9A.7): membaca pengaturan, merender ESC/POS, mengirim. Pemanggil
 * (layar struk) menjalankannya SETELAH transaksi PAID tersimpan; kegagalan tidak mengubah data.
 */
class LayananCetak(private val manager: PrinterManager, private val store: PengaturanPrinterStore) {
    suspend fun cetakStruk(data: DataStruk): HasilCetak {
        val p = store.ambil()
        if (!p.dipilih) return HasilCetak.Gagal(AlasanGagalCetak.BELUM_DIPILIH)
        val elemen = ReceiptRenderer.tataLetak(data.copy(qrNomorStruk = data.qrNomorStruk || p.qrNomorStruk))
        return manager.kirim(p.alamat, ReceiptRenderer.keEscPos(elemen, p.opsi()))
    }

    suspend fun tesCetak(): HasilCetak {
        val p = store.ambil()
        if (!p.dipilih) return HasilCetak.Gagal(AlasanGagalCetak.BELUM_DIPILIH)
        return manager.kirim(p.alamat, ReceiptRenderer.keEscPos(ReceiptRenderer.halamanUji(p.nama, p.kolom), p.opsi()))
    }

    /** Cetak daftar elemen bebas, contoh ringkasan tutup kasir (R47-AC4). */
    suspend fun cetakElemen(elemen: List<ElemenStruk>): HasilCetak {
        val p = store.ambil()
        if (!p.dipilih) return HasilCetak.Gagal(AlasanGagalCetak.BELUM_DIPILIH)
        return manager.kirim(p.alamat, ReceiptRenderer.keEscPos(elemen, p.opsi()))
    }

    /** "Tes Cetak Struk" (R46-AC5): struk contoh lengkap dengan pengaturan kertas aktif. */
    suspend fun tesCetakStruk(waktu: String): HasilCetak {
        val p = store.ambil()
        if (!p.dipilih) return HasilCetak.Gagal(AlasanGagalCetak.BELUM_DIPILIH)
        val elemen = ReceiptRenderer.tataLetak(ReceiptRenderer.strukContoh(waktu).copy(qrNomorStruk = p.qrNomorStruk))
        return manager.kirim(p.alamat, ReceiptRenderer.keEscPos(elemen, p.opsi()))
    }

    /** Cetak QRIS tagihan agar dipindai pelanggan (R42-AC6a). Dipanggil layar QRIS di T13.4/T13A. */
    suspend fun cetakQrisTagihan(namaOutlet: String, nomorStruk: String?, total: Long, payloadQris: String): HasilCetak {
        val p = store.ambil()
        if (!p.dipilih) return HasilCetak.Gagal(AlasanGagalCetak.BELUM_DIPILIH)
        val elemen = ReceiptRenderer.qrisTagihan(namaOutlet, nomorStruk, total, payloadQris)
        return manager.kirim(p.alamat, ReceiptRenderer.keEscPos(elemen, p.opsi()))
    }
}
