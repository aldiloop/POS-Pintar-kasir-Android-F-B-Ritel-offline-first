package com.pospintar.app.util

/*
 * Kalkulator harga murni tanpa Android (T8.4, R7-AC5, R31-AC5).
 *
 * Urutan perhitungan global (R31-AC5):
 *   (1) subtotal harga item → (2) potongan Buy 1 Get 1 → (3) diskon member → (4) voucher →
 *   (5) penukaran poin. Total tidak pernah negatif.
 *   Setelah semua potongan: (6) service charge dari sisa tagihan → (7) pajak (PB1/PPN) dari
 *   sisa + service (R45). Keduanya dibulatkan ke bawah ke Rupiah penuh.
 *
 * Pada tahap ini (T8) hanya langkah (1) yang punya isi. Langkah (2)–(5) adalah titik ekstensi
 * [LangkahPotongan] yang diisi di T20 (B1G1, member, voucher) dan T19 (poin). Setiap langkah
 * menerima sisa tagihan setelah langkah sebelumnya, dan hasilnya selalu dipotong ke rentang
 * 0..sisa sehingga total tidak bisa negatif walau implementasi langkah keliru.
 */

/** Satu baris keranjang untuk perhitungan harga. Uang dalam Rupiah penuh (Long). */
data class BarisHarga(
    val productId: String,
    val harga: Long,
    val qty: Int,
    /** Potongan khusus baris (Rupiah, untuk seluruh qty baris). */
    val diskonItem: Long = 0,
) {
    /** Nilai baris setelah diskon item, minimal 0. */
    val nilai: Long get() = (harga * qty - diskonItem).coerceAtLeast(0)
}

/** Rincian hasil hitung; disalin ke kolom Order (subtotal, diskonPromo, …, total). */
data class RincianHarga(
    val subtotal: Long,
    val potonganPromo: Long = 0,
    val diskonMember: Long = 0,
    val diskonVoucher: Long = 0,
    val potonganPoin: Long = 0,
    /** Service charge (R45), dihitung dari tagihan setelah semua potongan. */
    val service: Long = 0,
    /** Pajak PB1/PPN (R45), dihitung dari tagihan setelah potongan + service. */
    val pajak: Long = 0,
    /** Selisih pembulatan total (R48-AC3), bisa negatif. */
    val pembulatan: Long = 0,
    val total: Long,
) {
    val totalDiskon: Long get() = potonganPromo + diskonMember + diskonVoucher + potonganPoin

    /** Tagihan sebelum service dan pajak (dasar poin yang diperoleh). */
    val totalSebelumBiaya: Long get() = total - service - pajak - pembulatan
}

/** Persentase service charge dan pajak outlet (R45). 0 = tidak dikenakan. */
data class BiayaTambahan(val servicePersen: Int = 0, val pajakPersen: Int = 0, val pembulatan: Int = 0) {
    init {
        require(servicePersen in 0..PERSEN_MAKS && pajakPersen in 0..PERSEN_MAKS && pembulatan in 0..1_000)
    }

    companion object {
        const val PERSEN_MAKS = 50
        val TIDAK_ADA = BiayaTambahan()

        /** Nilai dari data (outlet/sync) yang mungkin di luar rentang dipotong, bukan dilempar. */
        fun aman(servicePersen: Int, pajakPersen: Int, pembulatan: Int = 0) =
            BiayaTambahan(servicePersen.coerceIn(0, PERSEN_MAKS), pajakPersen.coerceIn(0, PERSEN_MAKS), pembulatan.coerceIn(0, 1_000))
    }
}

/**
 * Satu langkah potongan. [sisa] = tagihan setelah langkah sebelumnya (≥ 0). Mengembalikan besar
 * potongan dalam Rupiah; nilai di luar 0..sisa dipotong oleh [PriceCalculator].
 */
fun interface LangkahPotongan {
    fun potongan(baris: List<BarisHarga>, sisa: Long): Long

    companion object {
        /** Langkah kosong (belum ada promo/member/voucher/poin). */
        val TIDAK_ADA = LangkahPotongan { _, _ -> 0L }
    }
}

class PriceCalculator(
    private val promoB1g1: LangkahPotongan = LangkahPotongan.TIDAK_ADA,
    private val diskonMember: LangkahPotongan = LangkahPotongan.TIDAK_ADA,
    private val voucher: LangkahPotongan = LangkahPotongan.TIDAK_ADA,
    private val poin: LangkahPotongan = LangkahPotongan.TIDAK_ADA,
    private val biaya: BiayaTambahan = BiayaTambahan.TIDAK_ADA,
) {
    /** Kalkulator yang sama dengan service/pajak [b] (R45). */
    fun denganBiaya(b: BiayaTambahan) = PriceCalculator(promoB1g1, diskonMember, voucher, poin, b)

    fun hitung(baris: List<BarisHarga>): RincianHarga {
        val aktif = baris.filter { it.qty > 0 }
        val subtotal = aktif.sumOf { it.nilai }
        var sisa = subtotal
        fun terapkan(langkah: LangkahPotongan): Long {
            val p = langkah.potongan(aktif, sisa).coerceIn(0L, sisa)
            sisa -= p
            return p
        }
        // Urutan pemanggilan di bawah ini adalah urutan R31-AC5; jangan diubah.
        val p1 = terapkan(promoB1g1)
        val p2 = terapkan(diskonMember)
        val p3 = terapkan(voucher)
        val p4 = terapkan(poin)
        // R45: service lalu pajak, setelah semua potongan.
        val service = sisa * biaya.servicePersen / 100
        val pajak = (sisa + service) * biaya.pajakPersen / 100
        // R48-AC3: pembulatan total terakhir (contoh ke Rp100/Rp500 terdekat).
        val bulat = Pembulatan.selisih(sisa + service + pajak, biaya.pembulatan)
        return RincianHarga(
            subtotal = subtotal,
            potonganPromo = p1,
            diskonMember = p2,
            diskonVoucher = p3,
            potonganPoin = p4,
            service = service,
            pajak = pajak,
            pembulatan = bulat,
            total = sisa + service + pajak + bulat,
        )
    }

    companion object {
        /** Kalkulator tahap T8: subtotal saja. */
        val DASAR = PriceCalculator()

        /**
         * Bagian [total] yang sebanding dengan [nilai] dari [subtotal] (dibulatkan ke bawah).
         * Dipakai retur sebagian (T9.6) agar uang kembali ikut menanggung diskon transaksi.
         */
        fun proporsi(nilai: Long, total: Long, subtotal: Long): Long {
            if (subtotal <= 0 || nilai <= 0 || total <= 0) return 0
            return (java.math.BigInteger.valueOf(nilai) * java.math.BigInteger.valueOf(total) /
                java.math.BigInteger.valueOf(subtotal)).toLong().coerceAtMost(total)
        }
    }
}
