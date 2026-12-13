package com.pospintar.app.bukti

import com.pospintar.app.data.RetensiFotoBukti
import com.pospintar.app.data.StatusVerifikasi
import com.pospintar.app.payment.FotoBuktiTercatat
import com.pospintar.app.util.Jam
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Retensi foto bukti: hanya berkas yang dihapus, gagal dicoba lagi, berkas yatim dibersihkan. */
class PembersihFotoBuktiTest {
    private val t0 = 1_700_000_000_000L
    private var waktu = t0

    private class SumberMemori(val foto: MutableList<FotoBuktiTercatat>) : SumberFotoBukti {
        val dilepas = mutableListOf<String>()
        val audit = mutableListOf<String>()
        override suspend fun daftar() = foto.toList()
        override suspend fun lepas(orderId: String, nama: String) {
            foto.removeAll { it.orderId == orderId && it.nama == nama }
            dilepas += orderId
        }
        override suspend fun catatDihapus(foto: FotoBuktiTercatat, waktu: Long) { audit += foto.orderId }
    }

    private class BerkasMemori(val berkas: MutableMap<String, Long>) : BerkasFotoBukti {
        var gagalUntuk = mutableSetOf<String>()
        override fun hapus(nama: String): Boolean {
            if (nama in gagalUntuk) return false
            berkas.remove(nama)
            return true
        }
        override fun daftar(): Map<String, Long> = berkas.toMap()
    }

    private fun f(id: String, status: StatusVerifikasi, direkonsiliasi: Long? = null, shiftDitutup: Boolean = false) =
        FotoBuktiTercatat(id, "out", "bukti-$id-1.jpg", status, t0, direkonsiliasi, t0, shiftDitutup)

    @Test
    fun a_setelah_rekonsiliasi_hapus_berkas_saja_dan_catat_audit() = runBlocking {
        val sumber = SumberMemori(
            mutableListOf(
                f("pending", StatusVerifikasi.PENDING_VERIFICATION),
                f("dicocokkan", StatusVerifikasi.VERIFIED_MANUAL, direkonsiliasi = t0),
                f("langsung-shift-buka", StatusVerifikasi.VERIFIED_MANUAL, shiftDitutup = false),
                f("langsung-shift-tutup", StatusVerifikasi.VERIFIED_MANUAL, shiftDitutup = true),
            ),
        )
        val berkas = BerkasMemori(sumber.foto.associate { it.nama to waktu }.toMutableMap())
        val h = PembersihFotoBukti(sumber, berkas, Jam { waktu }).jalankan(RetensiFotoBukti.SETELAH_REKONSILIASI)

        assertEquals(2, h.dihapus)
        assertEquals(listOf("dicocokkan", "langsung-shift-tutup"), sumber.dilepas)
        assertEquals(sumber.dilepas, sumber.audit)
        assertEquals(setOf("bukti-pending-1.jpg", "bukti-langsung-shift-buka-1.jpg"), berkas.berkas.keys)
    }

    @Test
    fun b_gagal_hapus_tetap_tercatat_dan_dicoba_lagi_siklus_berikutnya() = runBlocking {
        val sumber = SumberMemori(mutableListOf(f("x", StatusVerifikasi.VERIFIED_AUTO, direkonsiliasi = t0)))
        val berkas = BerkasMemori(mutableMapOf("bukti-x-1.jpg" to t0))
        berkas.gagalUntuk += "bukti-x-1.jpg"
        val pembersih = PembersihFotoBukti(sumber, berkas, Jam { waktu })

        val pertama = pembersih.jalankan(RetensiFotoBukti.SETELAH_REKONSILIASI)
        assertEquals(0, pertama.dihapus)
        assertEquals(1, pertama.gagal)
        assertTrue(sumber.foto.isNotEmpty())

        berkas.gagalUntuk.clear()
        val kedua = pembersih.jalankan(RetensiFotoBukti.SETELAH_REKONSILIASI)
        assertEquals(1, kedua.dihapus)
        assertTrue(sumber.foto.isEmpty())
        assertFalse("bukti-x-1.jpg" in berkas.berkas)
    }

    @Test
    fun c_jangan_hapus_tidak_menyentuh_foto_tercatat() = runBlocking {
        val sumber = SumberMemori(mutableListOf(f("x", StatusVerifikasi.VERIFIED_MANUAL, direkonsiliasi = t0, shiftDitutup = true)))
        val berkas = BerkasMemori(mutableMapOf("bukti-x-1.jpg" to t0))
        waktu = t0 + 400L * 24 * 60 * 60 * 1000
        val h = PembersihFotoBukti(sumber, berkas, Jam { waktu }).jalankan(RetensiFotoBukti.JANGAN_HAPUS)
        assertEquals(0, h.dihapus)
        assertTrue("bukti-x-1.jpg" in berkas.berkas)
    }

    @Test
    fun d_berkas_yatim_dihapus_setelah_24_jam() = runBlocking {
        val sumber = SumberMemori(mutableListOf())
        val berkas = BerkasMemori(mutableMapOf("bukti-lama-1.jpg" to t0, "bukti-baru-1.jpg" to t0 + 23L * 60 * 60 * 1000))
        waktu = t0 + PembersihFotoBukti.UMUR_YATIM_MS
        val h = PembersihFotoBukti(sumber, berkas, Jam { waktu }).jalankan(RetensiFotoBukti.JANGAN_HAPUS)
        assertEquals(1, h.yatimDihapus)
        assertEquals(setOf("bukti-baru-1.jpg"), berkas.berkas.keys)
    }
}
