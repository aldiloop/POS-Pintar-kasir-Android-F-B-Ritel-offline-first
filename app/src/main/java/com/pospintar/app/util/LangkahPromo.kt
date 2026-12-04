package com.pospintar.app.util

import com.pospintar.app.data.JenisVoucher
import com.pospintar.app.data.Voucher

/*
 * Langkah potongan PriceCalculator untuk promo (T19–T20, R28–R31).
 *
 * Urutan global (R31-AC5) sudah dijaga [PriceCalculator]: (1) subtotal → (2) B1G1 →
 * (3) diskon member → (4) voucher → (5) poin. File ini hanya mengisi langkah (2)–(5)
 * sebagai [LangkahPotongan] murni (tanpa Android, tanpa DB) agar dapat diuji di JVM.
 * Semua langkah dipotong ke 0..sisa oleh PriceCalculator, sehingga total tidak pernah negatif.
 */

/** Langkah (2) Buy 1 Get 1 (R30-AC2): tiap 2 unit produk berpromo → 1 unit gratis. */
fun langkahB1g1(produkPromo: Set<String>): LangkahPotongan = LangkahPotongan { baris, _ ->
    baris.sumOf { b ->
        if (b.productId in produkPromo) (b.qty / 2) * b.harga else 0L
    }
}

/** Langkah (3) diskon member (R29-AC2/AC3): persen dari sisa setelah B1G1. Item gratis B1G1
 *  sudah dikeluarkan dari sisa oleh langkah (2), sehingga tidak ikut didiskon. */
fun langkahMember(persen: Int): LangkahPotongan = LangkahPotongan { _, sisa ->
    if (persen <= 0) 0L else sisa * persen.coerceIn(0, 100) / 100
}

/** Alasan penolakan voucher (R31-AC2) untuk pesan yang jelas ke pengguna. */
enum class AlasanVoucher { TIDAK_ADA, KEDALUWARSA, KUOTA_HABIS, DI_BAWAH_MINIMAL, NONAKTIF }

/** Validasi voucher terhadap sisa tagihan dan waktu sekarang; null = sah dipakai. */
fun validasiVoucher(voucher: Voucher?, sisa: Long, sekarang: Long): AlasanVoucher? {
    if (voucher == null) return AlasanVoucher.TIDAK_ADA
    if (!voucher.aktif) return AlasanVoucher.NONAKTIF
    if (voucher.berlakuSampai != null && sekarang > voucher.berlakuSampai) return AlasanVoucher.KEDALUWARSA
    if (voucher.terpakai >= voucher.kuota) return AlasanVoucher.KUOTA_HABIS
    if (sisa < voucher.minBelanja) return AlasanVoucher.DI_BAWAH_MINIMAL
    return null
}

/** Langkah (4) voucher (R31-AC1): nominal atau persen (dibatasi maks potongan). */
fun langkahVoucher(voucher: Voucher?, sekarang: Long): LangkahPotongan = LangkahPotongan { _, sisa ->
    if (validasiVoucher(voucher, sisa, sekarang) != null) return@LangkahPotongan 0L
    val v = voucher!!
    when (v.jenis) {
        JenisVoucher.NOMINAL -> v.nilai
        JenisVoucher.PERSEN -> {
            val hitung = sisa * v.nilai.coerceIn(0, 100) / 100
            if (v.maksPotongan != null) minOf(hitung, v.maksPotongan) else hitung
        }
    }
}

/**
 * Langkah (5) penukaran poin (R28-AC4): 1 poin = [nilaiPerPoin] Rupiah, maksimal
 * [maksPersen]% dari sisa tagihan. [poinDitukar] mengembalikan jumlah poin yang dipakai
 * untuk potongan yang dihasilkan (dibulatkan ke bawah).
 */
class LangkahPoin(
    private val poinTersedia: Long,
    private val nilaiPerPoin: Long,
    private val maksPersen: Int,
) : LangkahPotongan {
    /** Poin yang dipakai pada pemanggilan [potongan] terakhir (0 bila belum dipanggil). */
    var poinDitukar: Long = 0
        private set

    override fun potongan(baris: List<BarisHarga>, sisa: Long): Long {
        if (poinTersedia <= 0 || nilaiPerPoin <= 0 || sisa <= 0) {
            poinDitukar = 0
            return 0
        }
        val batas = sisa * maksPersen.coerceIn(0, 100) / 100
        val potongan = minOf(poinTersedia * nilaiPerPoin, batas, sisa)
        poinDitukar = potongan / nilaiPerPoin
        return poinDitukar * nilaiPerPoin
    }
}

/** Poin yang diperoleh dari transaksi PAID (R28-AC3): 1 poin per [perRupiah] total. */
fun poinDiperoleh(total: Long, perRupiah: Long): Long =
    if (total <= 0 || perRupiah <= 0) 0 else total / perRupiah

/** Rumus selisih tutup shift (R26-AC3), murni agar dapat diuji di JVM (T17). */
fun hitungKasSeharusnya(
    modalAwal: Long,
    penjualanTunaiBersih: Long,
    kasMasuk: Long,
    kasKeluar: Long,
    returTunai: Long,
): Long = modalAwal + penjualanTunaiBersih + kasMasuk - kasKeluar - returTunai

/** Bagi rata total ke N bagian (R14-AC2, dipakai ulang T12): sisa pembulatan di bagian pertama. */
fun bagiRata(total: Long, n: Int): List<Long> {
    require(n in 2..20) { "Bagi rata hanya untuk 2–20 orang" }
    require(total >= 0) { "Total tidak boleh negatif" }
    val dasar = total / n
    val sisa = total - dasar * n
    return List(n) { i -> if (i == 0) dasar + sisa else dasar }
}
