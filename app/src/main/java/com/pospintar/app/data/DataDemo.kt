package com.pospintar.app.data

/**
 * Isi data demo persis sesuai R36 (T4.2–T4.4). Dipisah dari [DemoSeeder] agar dapat diuji unit
 * tanpa database (jumlah item, checksum barcode).
 */
object DataDemo {
    const val NAMA_OUTLET = "Toko Pintar Demo"
    const val KODE_OUTLET = "TPD"

    const val NAMA_OWNER = "Pemilik Demo"
    const val NAMA_KASIR = "Kasir Demo"

    /** PIN demo yang dipublikasikan di spec (R36-AC2); wajib diganti (banner R33-AC6). */
    const val PIN_DEMO_OWNER = "123456"
    const val PIN_DEMO_KASIR = "654321"

    const val KAT_MINUMAN = "Minuman"
    const val KAT_MAKANAN_RINGAN = "Makanan Ringan"
    const val KAT_SEMBAKO = "Sembako"
    const val KAT_KEBUTUHAN_RUMAH = "Kebutuhan Rumah"
    const val KAT_MAKANAN = "Makanan"
    const val KAT_CAMILAN = "Camilan"

    /** Urutan tampil kategori. "Minuman" dipakai bersama produk ritel dan menu F&B. */
    val KATEGORI = listOf(
        KAT_MINUMAN, KAT_MAKANAN_RINGAN, KAT_SEMBAKO, KAT_KEBUTUHAN_RUMAH, KAT_MAKANAN, KAT_CAMILAN,
    )

    data class ProdukRitel(
        val nama: String,
        val kategori: String,
        val harga: Long,
        val hpp: Long,
        val stok: Int,
        val stokMinimum: Int,
        val barcode: String,
    )

    data class MenuFnb(val nama: String, val kategori: String, val harga: Long, val hpp: Long)

    /** Tabel R36-AC3. Produk #8 (Keripik Singkong) sengaja di bawah stok minimum. */
    val PRODUK_RITEL = listOf(
        ProdukRitel("Air Mineral 600 ml", KAT_MINUMAN, 4_000, 2_500, 48, 12, "2000000000015"),
        ProdukRitel("Teh Botol 350 ml", KAT_MINUMAN, 5_000, 3_500, 36, 12, "2000000000022"),
        ProdukRitel("Kopi Sachet", KAT_MINUMAN, 2_000, 1_300, 60, 20, "2000000000039"),
        ProdukRitel("Susu UHT 250 ml", KAT_MINUMAN, 6_500, 4_800, 24, 6, "2000000000046"),
        ProdukRitel("Mie Instan Goreng", KAT_MAKANAN_RINGAN, 3_500, 2_800, 80, 20, "2000000000053"),
        ProdukRitel("Mie Instan Kuah", KAT_MAKANAN_RINGAN, 3_000, 2_500, 80, 20, "2000000000060"),
        ProdukRitel("Roti Tawar", KAT_MAKANAN_RINGAN, 16_000, 12_000, 10, 3, "2000000000077"),
        ProdukRitel("Keripik Singkong", KAT_MAKANAN_RINGAN, 10_000, 7_000, 5, 6, "2000000000084"),
        ProdukRitel("Gula Pasir 1 kg", KAT_SEMBAKO, 18_000, 15_500, 20, 5, "2000000000091"),
        ProdukRitel("Minyak Goreng 1 L", KAT_SEMBAKO, 19_000, 16_500, 18, 5, "2000000000107"),
        ProdukRitel("Sabun Mandi", KAT_KEBUTUHAN_RUMAH, 4_500, 3_200, 30, 10, "2000000000114"),
        ProdukRitel("Tisu Wajah", KAT_KEBUTUHAN_RUMAH, 12_000, 8_500, 15, 5, "2000000000121"),
    )

    /** Tabel R36-AC4 (tipe Menu, lacakStok = false). */
    val MENU_FNB = listOf(
        MenuFnb("Nasi Goreng Spesial", KAT_MAKANAN, 25_000, 12_000),
        MenuFnb("Mie Goreng Jawa", KAT_MAKANAN, 22_000, 10_000),
        MenuFnb("Ayam Geprek", KAT_MAKANAN, 20_000, 9_500),
        MenuFnb("Soto Ayam", KAT_MAKANAN, 18_000, 8_000),
        MenuFnb("Es Teh Manis", KAT_MINUMAN, 5_000, 1_500),
        MenuFnb("Es Jeruk", KAT_MINUMAN, 8_000, 3_000),
        MenuFnb("Kopi Susu Gula Aren", KAT_MINUMAN, 15_000, 6_000),
        MenuFnb("Pisang Goreng", KAT_CAMILAN, 10_000, 4_000),
    )

    /** R36-AC5: Meja 1–4, semua Kosong. */
    val NOMOR_MEJA = listOf(1, 2, 3, 4)

    /** Bahan baku demo untuk resep Ayam Geprek. Satuan pemakaian gram/ml; dibeli per kg/liter. */
    data class BahanDemo(
        val nama: String,
        val satuan: String,
        val hargaPerSatuan: Long,
        val stok: Double,
        val stokMinimum: Double,
        val satuanBeli: String,
        val faktorKonversi: Double,
    )

    val BAHAN_BAKU = listOf(
        BahanDemo("Ayam", "gram", 60, 5000.0, 500.0, "kg", 1000.0),
        BahanDemo("Minyak Goreng", "ml", 20, 2000.0, 200.0, "liter", 1000.0),
        BahanDemo("Beras", "gram", 12, 10000.0, 1000.0, "kg", 1000.0),
        BahanDemo("Sambal", "gram", 20, 1000.0, 100.0, "kg", 1000.0),
    )

    /** Resep Ayam Geprek demo: HPP terhitung = 120×60 + 15×20 + 150×12 + 10×20 = Rp9.500. */
    data class ResepDemo(val menu: String, val bahan: String, val qtyPerPorsi: Double)

    val RESEP_AYAM_GEPREK = listOf(
        ResepDemo("Ayam Geprek", "Ayam", 120.0),
        ResepDemo("Ayam Geprek", "Minyak Goreng", 15.0),
        ResepDemo("Ayam Geprek", "Beras", 150.0),
        ResepDemo("Ayam Geprek", "Sambal", 10.0),
    )

    /** R36-AC6: satu promo B1G1 nonaktif untuk menu ini. */
    const val MENU_PROMO_B1G1 = "Es Teh Manis"
}
