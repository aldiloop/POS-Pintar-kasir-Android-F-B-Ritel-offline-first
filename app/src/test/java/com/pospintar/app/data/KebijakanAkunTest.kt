package com.pospintar.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Regression C-01 (bug-hunt-report.md): aturan kelola akun karyawan. Data sintetis; tidak ada
 * akun/PIN nyata. Penegak di repository diuji terpisah di androidTest KaryawanOtorisasiTest.
 */
class KebijakanAkunTest {
    private val O = Peran.OWNER
    private val M = Peran.MANAGER
    private val K = Peran.CASHIER
    private val semuaAksi = AksiAkun.entries
    private val semuaPeran = Peran.entries

    private fun putus(
        pelaku: Peran?,
        aksi: AksiAkun,
        target: Peran,
        sendiri: Boolean = false,
        outletCocok: Boolean = true,
        peranBaru: Peran? = null,
        targetOwnerAktif: Boolean = target == Peran.OWNER,
        jumlahOwner: Int = 2,
    ) = KebijakanAkun.putuskan(pelaku, aksi, target, sendiri, outletCocok, peranBaru, targetOwnerAktif, jumlahOwner)

    @Test fun kasirTidakBerwenangAtasSiapaPun() {
        for (aksi in semuaAksi) for (target in semuaPeran) {
            assertEquals("$aksi → $target", PutusanAkun.TIDAK_BERWENANG, putus(K, aksi, target, peranBaru = O))
        }
    }

    @Test fun tanpaSesiSahDitolak() {
        for (aksi in semuaAksi) for (target in semuaPeran) {
            assertEquals("$aksi → $target", PutusanAkun.TIDAK_BERWENANG, putus(null, aksi, target, peranBaru = K))
        }
    }

    @Test fun managerTidakPernahMenyentuhOwnerAtauManager() {
        for (aksi in semuaAksi) for (target in listOf(O, M)) {
            assertEquals("$aksi → $target", PutusanAkun.TIDAK_BERWENANG, putus(M, aksi, target, peranBaru = K))
        }
    }

    @Test fun managerHanyaKelolaKasirOutletnyaTanpaUbahPeran() {
        assertEquals(PutusanAkun.BOLEH, putus(M, AksiAkun.TAMBAH, K))
        assertEquals(PutusanAkun.BOLEH, putus(M, AksiAkun.RESET_PIN, K))
        assertEquals(PutusanAkun.BOLEH, putus(M, AksiAkun.NONAKTIFKAN, K))
        // Ubah peran (termasuk menaikkan Kasir jadi Owner/Manager) khusus Owner.
        for (baru in semuaPeran) {
            assertEquals("ubah ke $baru", PutusanAkun.TIDAK_BERWENANG, putus(M, AksiAkun.UBAH_PERAN, K, peranBaru = baru))
        }
        // Kasir outlet lain.
        for (aksi in listOf(AksiAkun.TAMBAH, AksiAkun.RESET_PIN, AksiAkun.NONAKTIFKAN)) {
            assertEquals("$aksi outlet lain", PutusanAkun.TIDAK_BERWENANG, putus(M, aksi, K, outletCocok = false))
        }
    }

    @Test fun ownerBolehKelolaAkunLain() {
        for (target in semuaPeran) {
            assertEquals(PutusanAkun.BOLEH, putus(O, AksiAkun.TAMBAH, target))
            assertEquals(PutusanAkun.BOLEH, putus(O, AksiAkun.RESET_PIN, target))
            assertEquals(PutusanAkun.BOLEH, putus(O, AksiAkun.NONAKTIFKAN, target))
            for (baru in semuaPeran) assertEquals(PutusanAkun.BOLEH, putus(O, AksiAkun.UBAH_PERAN, target, peranBaru = baru))
        }
    }

    @Test fun akunSendiriTidakBisaDikelolaDiSini() {
        for (pelaku in listOf(O, M)) for (aksi in listOf(AksiAkun.RESET_PIN, AksiAkun.NONAKTIFKAN, AksiAkun.UBAH_PERAN)) {
            assertEquals("$pelaku $aksi", PutusanAkun.AKUN_SENDIRI, putus(pelaku, aksi, pelaku, sendiri = true, peranBaru = O))
        }
        // Kasir yang mencoba menaikkan peran sendiri ditolak lebih awal (tidak berwenang).
        assertEquals(PutusanAkun.TIDAK_BERWENANG, putus(K, AksiAkun.UBAH_PERAN, K, sendiri = true, peranBaru = O))
    }

    @Test fun ownerAktifTerakhirTerlindungi() {
        assertEquals(PutusanAkun.OWNER_TERAKHIR, putus(O, AksiAkun.NONAKTIFKAN, O, jumlahOwner = 1))
        for (baru in listOf(M, K)) {
            assertEquals(PutusanAkun.OWNER_TERAKHIR, putus(O, AksiAkun.UBAH_PERAN, O, peranBaru = baru, jumlahOwner = 1))
        }
        // Peran tetap Owner bukan melepas kepemilikan; reset PIN Owner tidak mengurangi jumlah Owner.
        assertEquals(PutusanAkun.BOLEH, putus(O, AksiAkun.UBAH_PERAN, O, peranBaru = O, jumlahOwner = 1))
        assertEquals(PutusanAkun.BOLEH, putus(O, AksiAkun.RESET_PIN, O, jumlahOwner = 1))
        // Dua Owner aktif: salah satu boleh dilepas.
        assertEquals(PutusanAkun.BOLEH, putus(O, AksiAkun.NONAKTIFKAN, O, jumlahOwner = 2))
        // Owner yang sudah nonaktif tidak dihitung sebagai "melepas Owner".
        assertEquals(PutusanAkun.BOLEH, putus(O, AksiAkun.NONAKTIFKAN, O, targetOwnerAktif = false, jumlahOwner = 0))
    }
}
