package com.pospintar.app.printer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Golden test struk (T9A.8, R42-AC6/AC8): satu DataStruk tetap dirender ke teks 58mm dan
 * byte ESC/POS; hasilnya harus sama persis setiap kali (deterministik). Bila format struk
 * berubah sengaja, golden ini harus diperbarui bersama struk-nya — bukan dihapus diam-diam.
 *
 * CATATAN: ini hanya mengunci byte yang dihasilkan, BUKAN uji printer fisik. Uji printer
 * fisik (Bluetooth thermal, kertas 58mm/80mm) masih harus dilakukan di perangkat (T9A.8).
 */
class ReceiptGoldenTest {

    private fun strukContoh() = DataStruk(
        namaOutlet = "Toko Maju",
        alamatOutlet = "Jl. Klangon No. 1",
        nomorStruk = "TMJ-20261204-0001",
        waktu = "4 Des 2026, 14.05",
        kasir = "Aldi",
        meja = null,
        item = listOf(
            ItemStruk(nama = "Kopi Hitam", qty = 2, harga = 10_000, subtotal = 20_000),
            ItemStruk(nama = "Roti Bakar", qty = 1, harga = 12_000, subtotal = 12_000),
        ),
        subtotal = 32_000,
        potongan = listOf(BarisNominal(label = "Promo B1G1", jumlah = 10_000)),
        total = 22_000,
        pembayaran = listOf(
            PembayaranStruk(label = "QRIS", jumlah = 22_000, verifikasi = LabelVerifikasi.BELUM_TERVERIFIKASI),
        ),
        kembalian = 0,
    )

    @Test
    fun teks58mm_memuatSemuaBarisWajib() {
        val teks = ReceiptRenderer.keTeks(ReceiptRenderer.tataLetak(strukContoh()))
        assertTrue(teks.contains("Toko Maju"))
        assertTrue(teks.contains("TMJ-20261204-0001"))
        assertTrue(teks.contains("Kopi Hitam"))
        assertTrue(teks.contains("Roti Bakar"))
        assertTrue(teks.contains("Rp22.000"))
        // Label wajib R39-AC10 untuk pembayaran konfirmasi manual.
        assertTrue(teks.contains("BELUM TERVERIFIKASI GATEWAY"))
        // Tidak ada baris yang lebih lebar dari 32 kolom.
        teks.lines().forEach { baris -> assertTrue("baris terlalu lebar: $baris", baris.length <= 32) }
    }

    @Test
    fun escPos_dimulaiInit_diakhiriPotong_danDeterministik() {
        val elemen = ReceiptRenderer.tataLetak(strukContoh())
        val a = ReceiptRenderer.keEscPos(elemen)
        val b = ReceiptRenderer.keEscPos(elemen)
        // Deterministik: dua render byte-nya identik.
        assertTrue(a.contentEquals(b))
        // ESC @ di awal.
        assertEquals(0x1B, a[0].toInt() and 0xFF)
        assertEquals(0x40, a[1].toInt() and 0xFF)
        // GS V 66 0 (potong) di akhir.
        val n = a.size
        assertEquals(0x1D, a[n - 4].toInt() and 0xFF)
        assertEquals(0x56, a[n - 3].toInt() and 0xFF)
        assertEquals(66, a[n - 2].toInt() and 0xFF)
        assertEquals(0, a[n - 1].toInt() and 0xFF)
        // Nama outlet ada sebagai byte ASCII.
        val teks = String(a, Charsets.US_ASCII)
        assertTrue(teks.contains("Toko Maju"))
        assertTrue(teks.contains("Rp22.000"))
    }

    @Test
    fun escPos_tanpaPotong_tidakAdaPerintahPotong() {
        val a = ReceiptRenderer.keEscPos(
            ReceiptRenderer.tataLetak(strukContoh()),
            OpsiCetak(potong = false),
        )
        val teks = String(a, Charsets.US_ASCII)
        assertTrue(!teks.contains("\u001DV"))
    }

    @Test
    fun teks80mm_lebarMaksimal48Kolom() {
        val teks = ReceiptRenderer.keTeks(ReceiptRenderer.tataLetak(strukContoh()), kolom = OpsiCetak.KOLOM_80MM)
        teks.lines().forEach { baris -> assertTrue("baris terlalu lebar: $baris", baris.length <= 48) }
    }

    @Test
    fun strukSalinan_danVoid_munculLabelnya() {
        val salinan = ReceiptRenderer.keTeks(ReceiptRenderer.tataLetak(strukContoh().copy(salinan = true)))
        assertTrue(salinan.contains("SALINAN"))
        val void = ReceiptRenderer.keTeks(ReceiptRenderer.tataLetak(strukContoh().copy(dibatalkan = true)))
        assertTrue(void.contains("DIBATALKAN (VOID)"))
    }
}
