package com.pospintar.app.ui.screenshot

import com.pospintar.app.data.BahanBaku
import com.pospintar.app.data.Category
import com.pospintar.app.data.Product

/**
 * Data contoh KHUSUS screenshot test (bukan data produksi). Meniru isi design fresh Stitch
 * "Kedai Kopi": Ayam Geprek, Es Teh Manis, Air Mineral 600ml, Nasi Goreng, Keripik, dll.
 * Dipakai hanya oleh screenshot test headless di paket ini.
 */
object DataContohScreenshot {

    const val OUTLET_ID = "outlet-demo"

    private fun produk(
        id: String,
        nama: String,
        harga: Long,
        kategori: String = "makanan",
        favorit: Boolean = false,
        stok: Int = 20,
        stokMinimum: Int = 5,
        lacakStok: Boolean = true,
    ) = Product(
        id = id,
        outletId = OUTLET_ID,
        categoryId = kategori,
        nama = nama,
        hargaJual = harga,
        isFavorit = favorit,
        stok = stok,
        stokMinimum = stokMinimum,
        lacakStok = lacakStok,
        createdAt = 1L,
        updatedAt = 1L,
    )

    val kategori = listOf(
        Category(id = "makanan", outletId = OUTLET_ID, nama = "Makanan", urutan = 1, createdAt = 1L, updatedAt = 1L),
        Category(id = "minuman", outletId = OUTLET_ID, nama = "Minuman", urutan = 2, createdAt = 1L, updatedAt = 1L),
        Category(id = "snack", outletId = OUTLET_ID, nama = "Snack", urutan = 3, createdAt = 1L, updatedAt = 1L),
    )

    /** Tiga favorit: nama 1 baris, 2 baris, dan panjang — menguji kartu sama tinggi. */
    val favorit = listOf(
        produk("f1", "Ayam Geprek", 15_000, favorit = true),
        produk("f2", "Air Mineral 600ml Dingin", 4_000, "minuman", favorit = true),
        produk("f3", "Es Teh Manis", 5_000, "minuman", favorit = true),
    )

    val daftar = favorit + listOf(
        produk("p4", "Nasi Goreng Kampung Spesial", 22_000),
        produk("p5", "Keripik Singkong", 8_000, "snack", stok = 3, stokMinimum = 5),
        produk("p6", "Kopi Susu Gula Aren", 18_000, "minuman"),
        produk("p7", "Mie Ayam Bakso", 16_000, stok = 0),
        produk("p8", "Tahu Crispy", 10_000, "snack"),
    )

    /** Bahan resep Ayam Geprek untuk layar HPP. */
    val bahan = listOf(
        BahanBaku(id = "b1", outletId = OUTLET_ID, nama = "Ayam", satuan = "g", hargaPerSatuan = 47_500, stok = 2_000.0, stokMinimum = 500.0, createdAt = 1L, updatedAt = 1L),
        BahanBaku(id = "b2", outletId = OUTLET_ID, nama = "Beras", satuan = "g", hargaPerSatuan = 13_333, stok = 5_000.0, stokMinimum = 1_000.0, createdAt = 1L, updatedAt = 1L),
        BahanBaku(id = "b3", outletId = OUTLET_ID, nama = "Sambal", satuan = "g", hargaPerSatuan = 37_500, stok = 500.0, stokMinimum = 100.0, createdAt = 1L, updatedAt = 1L),
        BahanBaku(id = "b4", outletId = OUTLET_ID, nama = "Minyak", satuan = "ml", hargaPerSatuan = 20_000, stok = 1_000.0, stokMinimum = 200.0, createdAt = 1L, updatedAt = 1L),
    )
}
