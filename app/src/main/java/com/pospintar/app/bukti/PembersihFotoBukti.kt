package com.pospintar.app.bukti

import com.pospintar.app.data.RetensiFotoBukti
import com.pospintar.app.payment.AturanRetensiFoto
import com.pospintar.app.payment.FotoBuktiTercatat
import com.pospintar.app.payment.NamaFotoBukti
import com.pospintar.app.util.Jam

/** Data foto bukti di database (Room di aplikasi, memori di test). */
interface SumberFotoBukti {
    suspend fun daftar(): List<FotoBuktiTercatat>

    /** Lepas referensi berkas dari Order setelah berkasnya terhapus. */
    suspend fun lepas(orderId: String, nama: String)

    /** Jejak audit penghapusan (catatan transaksi tetap utuh). */
    suspend fun catatDihapus(foto: FotoBuktiTercatat, waktu: Long)
}

/** Berkas foto bukti di penyimpanan privat aplikasi. */
interface BerkasFotoBukti {
    /** Hapus berkas; true bila berkas sudah tidak ada setelahnya (termasuk memang tidak ada). */
    fun hapus(nama: String): Boolean

    /** Semua berkas di folder foto bukti: nama → waktu ubah terakhir (epoch ms). */
    fun daftar(): Map<String, Long>
}

/**
 * Penghapusan foto bukti sesuai pengaturan retensi (privasi). Dijalankan worker terjadwal
 * ([HapusFotoBuktiWorker]) sehingga tetap berjalan saat offline dan setelah HP restart.
 *
 * - Hanya BERKAS yang dihapus. Order (nominal, waktu konfirmasi, kasir, status) tidak diubah selain
 *   melepas nama berkas; penghapusan dicatat di AuditLog.
 * - Berkas yang gagal dihapus tetap tercatat di Order dan dicoba lagi pada siklus berikutnya.
 * - Berkas yatim (foto diambil tetapi transaksi tidak jadi dikonfirmasi) dihapus setelah
 *   [UMUR_YATIM_MS], apa pun pengaturannya, karena tidak terkait transaksi mana pun.
 */
class PembersihFotoBukti(
    private val sumber: SumberFotoBukti,
    private val berkas: BerkasFotoBukti,
    private val jam: Jam,
) {
    data class Hasil(val dihapus: Int, val gagal: Int, val yatimDihapus: Int)

    suspend fun jalankan(mode: RetensiFotoBukti): Hasil {
        val t = jam.sekarang()
        val tercatat = sumber.daftar()
        var dihapus = 0
        var gagal = 0
        for (foto in tercatat) {
            if (!AturanRetensiFoto.bolehHapus(mode, foto, t)) continue
            // Nama tidak valid (bukan buatan aplikasi): jangan sentuh berkas apa pun, cukup lepas.
            val ok = !NamaFotoBukti.valid(foto.nama) || berkas.hapus(foto.nama)
            if (ok) {
                sumber.lepas(foto.orderId, foto.nama)
                sumber.catatDihapus(foto, t)
                dihapus++
            } else {
                gagal++
            }
        }
        val terpakai = tercatat.map { it.nama }.toSet()
        var yatim = 0
        for ((nama, diubah) in berkas.daftar()) {
            if (nama in terpakai || t - diubah < UMUR_YATIM_MS) continue
            if (berkas.hapus(nama)) yatim++ else gagal++
        }
        return Hasil(dihapus, gagal, yatim)
    }

    companion object {
        const val UMUR_YATIM_MS = 24L * 60 * 60 * 1000
    }
}
