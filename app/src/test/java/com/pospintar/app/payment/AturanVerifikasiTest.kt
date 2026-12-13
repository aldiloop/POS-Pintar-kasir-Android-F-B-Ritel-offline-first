package com.pospintar.app.payment

import com.pospintar.app.data.RetensiFotoBukti
import com.pospintar.app.data.StatusVerifikasi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Aturan murni bagian 1: ambang checklist, transisi status, retensi foto, pencocokan notifikasi/OCR. */
class AturanVerifikasiTest {
    private val hari = 24L * 60 * 60 * 1000
    private val t0 = 1_700_000_000_000L

    @Test
    fun a_ambang_checklist_hanya_di_atas_ambang() {
        assertFalse(AturanKonfirmasiQris.perluChecklist(49_999, 50_000))
        assertFalse(AturanKonfirmasiQris.perluChecklist(50_000, 50_000))
        assertTrue(AturanKonfirmasiQris.perluChecklist(50_001, 50_000))
        assertTrue(AturanKonfirmasiQris.perluChecklist(1, 0))
    }

    @Test
    fun b_transisi_status_pembayaran() {
        val P = StatusVerifikasi.PENDING_VERIFICATION
        val M = StatusVerifikasi.VERIFIED_MANUAL
        val A = StatusVerifikasi.VERIFIED_AUTO
        // Konfirmasi pertama: apa pun.
        for (s in StatusVerifikasi.entries) assertTrue(AturanKonfirmasiQris.bolehTransisi(null, s))
        // Rekonsiliasi: pending → terverifikasi.
        assertTrue(AturanKonfirmasiQris.bolehTransisi(P, M))
        assertTrue(AturanKonfirmasiQris.bolehTransisi(P, A))
        assertFalse(AturanKonfirmasiQris.bolehTransisi(P, P))
        // Terverifikasi tidak turun dan tidak berpindah jenis.
        for (dari in listOf(M, A)) for (ke in StatusVerifikasi.entries) assertFalse(AturanKonfirmasiQris.bolehTransisi(dari, ke))
    }

    @Test
    fun c_gabung_status_pending_selalu_menang() {
        val P = StatusVerifikasi.PENDING_VERIFICATION
        val M = StatusVerifikasi.VERIFIED_MANUAL
        val A = StatusVerifikasi.VERIFIED_AUTO
        assertEquals(M, AturanKonfirmasiQris.gabung(null, M))
        assertEquals(P, AturanKonfirmasiQris.gabung(P, M))
        assertEquals(P, AturanKonfirmasiQris.gabung(A, P))
        assertEquals(M, AturanKonfirmasiQris.gabung(A, M))
        assertEquals(A, AturanKonfirmasiQris.gabung(A, A))
    }

    private fun foto(status: StatusVerifikasi?, direkonsiliasi: Long? = null, shiftDitutup: Boolean = false, dikonfirmasi: Long = t0) =
        FotoBuktiTercatat("o", "out", "bukti-o-1.jpg", status, dikonfirmasi, direkonsiliasi, t0, shiftDitutup)

    @Test
    fun d_retensi_setelah_rekonsiliasi() {
        val mode = RetensiFotoBukti.SETELAH_REKONSILIASI
        // Pending: tunggu dicocokkan, walau shift sudah ditutup.
        assertFalse(AturanRetensiFoto.bolehHapus(mode, foto(StatusVerifikasi.PENDING_VERIFICATION, shiftDitutup = true), t0 + 90 * hari))
        // Pending → terverifikasi (direkonsiliasi): segera.
        assertTrue(AturanRetensiFoto.bolehHapus(mode, foto(StatusVerifikasi.VERIFIED_MANUAL, direkonsiliasi = t0 + 1), t0 + 2))
        assertTrue(AturanRetensiFoto.bolehHapus(mode, foto(StatusVerifikasi.VERIFIED_AUTO, direkonsiliasi = t0 + 1), t0 + 2))
        // "Tidak ditemukan": foto bukti disimpan 30 hari untuk ditindaklanjuti.
        assertFalse(AturanRetensiFoto.bolehHapus(mode, foto(StatusVerifikasi.PENDING_VERIFICATION, direkonsiliasi = t0 + 1), t0 + 2))
        assertTrue(AturanRetensiFoto.bolehHapus(mode, foto(StatusVerifikasi.PENDING_VERIFICATION, direkonsiliasi = t0 + 1), t0 + 30 * hari))
        // Langsung terverifikasi: setelah shift ditutup.
        assertFalse(AturanRetensiFoto.bolehHapus(mode, foto(StatusVerifikasi.VERIFIED_MANUAL, shiftDitutup = false), t0 + 30 * hari))
        assertTrue(AturanRetensiFoto.bolehHapus(mode, foto(StatusVerifikasi.VERIFIED_MANUAL, shiftDitutup = true), t0 + 1))
    }

    @Test
    fun e_retensi_7_30_hari_dan_jangan_hapus() {
        val f = foto(StatusVerifikasi.PENDING_VERIFICATION)
        assertFalse(AturanRetensiFoto.bolehHapus(RetensiFotoBukti.HARI_7, f, t0 + 7 * hari - 1))
        assertTrue(AturanRetensiFoto.bolehHapus(RetensiFotoBukti.HARI_7, f, t0 + 7 * hari))
        assertFalse(AturanRetensiFoto.bolehHapus(RetensiFotoBukti.HARI_30, f, t0 + 29 * hari))
        assertTrue(AturanRetensiFoto.bolehHapus(RetensiFotoBukti.HARI_30, f, t0 + 30 * hari))
        val terverifikasi = foto(StatusVerifikasi.VERIFIED_MANUAL, direkonsiliasi = t0, shiftDitutup = true)
        assertFalse(AturanRetensiFoto.bolehHapus(RetensiFotoBukti.JANGAN_HAPUS, terverifikasi, t0 + 3650 * hari))
    }

    @Test
    fun f_nama_foto_aman() {
        assertTrue(NamaFotoBukti.valid(NamaFotoBukti.buat("0b5c-uuid", t0)))
        assertFalse(NamaFotoBukti.valid("../pospintar.db"))
        assertFalse(NamaFotoBukti.valid("a/b.jpg"))
        assertFalse(NamaFotoBukti.valid(".tersembunyi"))
        assertFalse(NamaFotoBukti.valid(""))
        assertFalse(NamaFotoBukti.valid(null))
        assertEquals("bukti-abc1-$t0.jpg", NamaFotoBukti.buat("abc/../1", t0))
    }

    @Test
    fun g_baca_nominal_notifikasi() {
        assertEquals(25_000L, PencocokNotifikasi.bacaNominal("Pembayaran QRIS Rp25.000 diterima"))
        assertEquals(25_000L, PencocokNotifikasi.bacaNominal("Dana masuk Rp 25.000,00 dari BUDI"))
        assertEquals(1_250_000L, PencocokNotifikasi.bacaNominal("Anda menerima IDR 1,250,000.00"))
        assertEquals(8_000L, PencocokNotifikasi.bacaNominal("QRIS berhasil: Rp8000"))
        // Bukan uang masuk / ambigu → null.
        assertNull(PencocokNotifikasi.bacaNominal("Promo cashback Rp25.000 hari ini"))
        assertNull(PencocokNotifikasi.bacaNominal("Transfer terkirim Rp25.000"))
        assertNull(PencocokNotifikasi.bacaNominal("Pesan baru dari Ani"))
        assertNull(PencocokNotifikasi.bacaNominal("Dana masuk Rp25.000. Saldo Rp1.250.000"))
    }

    @Test
    fun h_tandai_otomatis_hanya_bila_tepat_satu_kandidat() {
        val a = KandidatBayar("a", JenisKandidat.QR_KASIR, 25_000, t0, t0 + 600_000)
        val b = KandidatBayar("b", JenisKandidat.SELF_ORDER, 25_000, t0, t0 + 600_000)
        val c = KandidatBayar("c", JenisKandidat.PENDING_KASIR, 30_000, t0, t0 + 600_000)
        assertEquals(a, PencocokNotifikasi.pilih(listOf(a, c), 25_000, t0 + 1_000))
        // Dua kandidat nominal sama → manual.
        assertNull(PencocokNotifikasi.pilih(listOf(a, b, c), 25_000, t0 + 1_000))
        // Nominal tidak ada yang cocok.
        assertNull(PencocokNotifikasi.pilih(listOf(a, c), 26_000, t0 + 1_000))
        // Di luar jendela waktu.
        assertNull(PencocokNotifikasi.pilih(listOf(a), 25_000, t0 + 600_001))
        assertNull(PencocokNotifikasi.pilih(listOf(a), 25_000, t0 - 1))
    }

    @Test
    fun j_hanya_sumber_tepercaya_dan_sekali_per_notifikasi() {
        val tepercaya = setOf("id.bank.mobile")
        assertTrue(PencocokNotifikasi.bolehDiproses("id.bank.mobile", tepercaya, "k1@1", emptySet()))
        // Aplikasi chat/SMS yang menulis "pembayaran berhasil Rp..." diabaikan.
        assertFalse(PencocokNotifikasi.bolehDiproses("com.whatsapp", tepercaya, "k2@1", emptySet()))
        // Notifikasi yang sama dikirim ulang Android → diabaikan.
        assertFalse(PencocokNotifikasi.bolehDiproses("id.bank.mobile", tepercaya, "k1@1", setOf("k1@1")))
    }

    @Test
    fun i_ocr_bantuan_nominal() {
        assertEquals(HasilOcrBukti.Cocok, PencocokNominalOcr.periksa("Transaksi Berhasil\nRp24.000\nTOKO UJI", 24_000))
        assertEquals(HasilOcrBukti.TidakCocok(42_000), PencocokNominalOcr.periksa("Berhasil Rp42.000", 24_000))
        assertEquals(HasilOcrBukti.Cocok, PencocokNominalOcr.periksa("Total 24.000 Berhasil", 24_000))
        assertEquals(HasilOcrBukti.TidakTerbaca, PencocokNominalOcr.periksa("Berhasil", 24_000))
    }
}
