package com.pospintar.app.sync

import com.pospintar.app.data.Peran
import com.pospintar.app.data.SyncStatus
import com.pospintar.app.data.User
import com.pospintar.app.data.repository.PayloadSync
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Unit test aturan pull sync [AturanPull] (R43-AC5–AC7, F11). */
class AturanPullTest {

    // -- LWW + tombstone (D1) ------------------------------------------------

    @Test fun timpaBilaLokalBelumAda() {
        assertTrue(AturanPull.bolehTimpa(null, 100))
    }

    @Test fun timpaHanyaBilaPendatangLebihBaru() {
        assertTrue(AturanPull.bolehTimpa(100, 200))
        assertFalse(AturanPull.bolehTimpa(200, 100))
        assertFalse(AturanPull.bolehTimpa(100, 100))
    }

    @Test fun tombstoneLamaTidakMenghapusLokalYangLebihBaru() {
        assertFalse(AturanPull.bolehHapus(PayloadSync.PRODUCT, lokalUpdatedAt = 2000, pendatangUpdatedAt = 1000))
    }

    @Test fun tombstoneSamaWaktuMempertahankanLokal() {
        assertFalse(AturanPull.bolehHapus(PayloadSync.PRODUCT, lokalUpdatedAt = 2000, pendatangUpdatedAt = 2000))
    }

    @Test fun tombstoneBaruMenghapusProduk() {
        assertTrue(AturanPull.bolehHapus(PayloadSync.PRODUCT, lokalUpdatedAt = 1000, pendatangUpdatedAt = 2000))
        assertTrue(AturanPull.bolehHapus(PayloadSync.CUSTOMER, lokalUpdatedAt = 1000, pendatangUpdatedAt = 2000))
    }

    @Test fun tombstoneTidakPernahMenghapusTransaksiDanPembayaran() {
        for (tipe in listOf(PayloadSync.ORDER, PayloadSync.ORDER_ITEM, PayloadSync.PAYMENT)) {
            assertFalse(tipe, AturanPull.bolehHapus(tipe, lokalUpdatedAt = 1000, pendatangUpdatedAt = 9_999))
        }
    }

    // -- Isolasi outlet (D3) -------------------------------------------------

    private fun cocok(
        tipe: String = PayloadSync.PRODUCT,
        id: String = "p1",
        ditarik: String = "o1",
        perubahan: String = "o1",
        adaLokal: Boolean = false,
        lokal: String? = null,
    ) = AturanPull.outletCocok(tipe, id, ditarik, perubahan, adaLokal, lokal)

    @Test fun outletSamaDiterima() {
        assertTrue(cocok())
        assertTrue(cocok(adaLokal = true, lokal = "o1"))
    }

    @Test fun outletPerubahanBedaDenganOutletDitarikDitolak() {
        assertFalse(cocok(perubahan = "o2"))
        assertFalse(cocok(tipe = PayloadSync.STOCK_MOVEMENT, perubahan = "o2"))
    }

    @Test fun recordLokalOutletLainTidakDitimpa() {
        assertFalse(cocok(adaLokal = true, lokal = "o2"))
    }

    @Test fun penggunaOwnerOutletKosongGlobal() {
        assertTrue(cocok(tipe = PayloadSync.USER, id = "u1", perubahan = ""))
        // Owner lokal (outletId null) setara dengan sentinel "".
        assertTrue(cocok(tipe = PayloadSync.USER, id = "u1", perubahan = "", adaLokal = true, lokal = null))
        // Pengguna lokal outlet o1 tidak boleh dijadikan "semua outlet".
        assertFalse(cocok(tipe = PayloadSync.USER, id = "u1", perubahan = "", adaLokal = true, lokal = "o1"))
    }

    @Test fun outletKosongUntukTipeLainDitolak() {
        assertFalse(cocok(perubahan = ""))
        assertTrue(cocok(tipe = PayloadSync.AUDIT_LOG, id = "a1", perubahan = ""))
    }

    @Test fun entitasOutletHanyaOutletYangDitarik() {
        assertTrue(cocok(tipe = PayloadSync.OUTLET, id = "o1", perubahan = "o1", adaLokal = true, lokal = "o1"))
        assertFalse(cocok(tipe = PayloadSync.OUTLET, id = "o2", perubahan = "o1"))
    }

    // -- Pengguna (D3) -------------------------------------------------------

    private fun user(
        peran: Peran,
        outletId: String? = "o1",
        aktif: Boolean = true,
        nama: String = "Budi",
        pinDemo: Boolean = false,
        updatedAt: Long = 1000,
        deletedAt: Long? = null,
    ) = User(
        id = "u1", outletId = outletId, nama = nama, peran = peran, aktif = aktif, pinDemo = pinDemo,
        createdAt = 1, updatedAt = updatedAt, syncStatus = SyncStatus.SYNCED, deletedAt = deletedAt,
    )

    @Test fun kasirTidakBisaDinaikkanJadiOwnerAtauManager() {
        val lokal = user(Peran.CASHIER)
        assertEquals(Peran.CASHIER, AturanPull.gabungPengguna(lokal, user(Peran.OWNER, updatedAt = 2000))!!.peran)
        assertEquals(Peran.CASHIER, AturanPull.gabungPengguna(lokal, user(Peran.MANAGER, updatedAt = 2000))!!.peran)
    }

    @Test fun managerBolehDiturunkanJadiKasir() {
        val hasil = AturanPull.gabungPengguna(user(Peran.MANAGER), user(Peran.CASHIER, updatedAt = 2000))!!
        assertEquals(Peran.CASHIER, hasil.peran)
        assertEquals(2000L, hasil.updatedAt)
    }

    @Test fun penonaktifanDiterapkanAktifKembaliDiabaikan() {
        assertFalse(AturanPull.gabungPengguna(user(Peran.CASHIER), user(Peran.CASHIER, aktif = false))!!.aktif)
        assertFalse(AturanPull.gabungPengguna(user(Peran.CASHIER, aktif = false), user(Peran.CASHIER, aktif = true))!!.aktif)
    }

    @Test fun ownerBaruDariPullDitolak() {
        assertNull(AturanPull.gabungPengguna(null, user(Peran.OWNER, outletId = null)))
        assertNull(AturanPull.gabungPengguna(null, user(Peran.OWNER, outletId = "o1")))
    }

    @Test fun penggunaBaruNonOwnerWajibPunyaOutlet() {
        assertNull(AturanPull.gabungPengguna(null, user(Peran.MANAGER, outletId = null)))
        assertNull(AturanPull.gabungPengguna(null, user(Peran.CASHIER, outletId = "")))
        val baru = AturanPull.gabungPengguna(null, user(Peran.CASHIER, pinDemo = true))!!
        assertEquals("o1", baru.outletId)
        assertFalse(baru.pinDemo)
    }

    @Test fun ownerLokalTidakBisaDinonaktifkanAtauDiturunkan() {
        val owner = user(Peran.OWNER, outletId = null)
        val hasil = AturanPull.gabungPengguna(owner, user(Peran.CASHIER, outletId = null, aktif = false, nama = "Bu Ani", updatedAt = 2000))!!
        assertEquals(Peran.OWNER, hasil.peran)
        assertTrue(hasil.aktif)
        assertEquals("Bu Ani", hasil.nama)
        assertFalse(AturanPull.bolehHapusPengguna(owner))
        assertTrue(AturanPull.bolehHapusPengguna(user(Peran.CASHIER)))
    }

    @Test fun outletPinDemoDanHapusLunakTetapLokal() {
        val lokal = user(Peran.CASHIER, outletId = "o1", pinDemo = true, deletedAt = 500)
        val hasil = AturanPull.gabungPengguna(lokal, user(Peran.CASHIER, outletId = null, pinDemo = false))!!
        assertEquals("o1", hasil.outletId)
        assertTrue(hasil.pinDemo)
        assertEquals(500L, hasil.deletedAt)
    }

    // -- Angka produk (D3) ---------------------------------------------------

    private fun produkValid(
        hargaJual: Long = 10_000,
        hpp: Long = 4_000,
        biayaLain: Long = 0,
        biayaTenagaKerja: Long = 0,
        biayaOverhead: Long = 0,
        hargaSatuanBesar: Long = 0,
        stokAwal: Long = 10,
        stokMinimum: Long = 2,
        hasilBatchPorsi: Long = 0,
    ) = AturanPull.produkAngkaValid(
        hargaJual, hpp, biayaLain, biayaTenagaKerja, biayaOverhead, hargaSatuanBesar,
        stokAwal, stokMinimum, hasilBatchPorsi,
    )

    @Test fun produkNormalValid() {
        assertTrue(produkValid())
        assertTrue(produkValid(hargaJual = AturanPull.HARGA_MAKS, stokAwal = AturanPull.STOK_MAKS))
        assertTrue(produkValid(hargaJual = 0, hpp = 0, stokAwal = 0, stokMinimum = 0))
    }

    @Test fun hargaJualNegatifTidakValid() {
        assertFalse(produkValid(hargaJual = -1))
    }

    @Test fun hppTerlaluBesarTidakValid() {
        assertFalse(produkValid(hpp = AturanPull.HARGA_MAKS + 1))
    }

    @Test fun biayaDanHargaSatuanBesarNegatifTidakValid() {
        assertFalse(produkValid(biayaLain = -1))
        assertFalse(produkValid(biayaTenagaKerja = -1))
        assertFalse(produkValid(biayaOverhead = -1))
        assertFalse(produkValid(hargaSatuanBesar = -1))
    }

    @Test fun stokDiLuarRentangTidakValid() {
        assertFalse(produkValid(stokMinimum = -1))
        assertFalse(produkValid(stokAwal = -5))
        assertFalse(produkValid(hasilBatchPorsi = -1))
        // Angka raksasa yang bila di-toInt() terpotong jadi angka lain tetap ditolak.
        assertFalse(produkValid(stokAwal = 4_294_967_306L))
    }
}
