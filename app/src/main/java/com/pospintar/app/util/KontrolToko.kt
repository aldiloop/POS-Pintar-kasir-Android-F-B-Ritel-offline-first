package com.pospintar.app.util

/*
 * Aturan murni kontrol toko Tahap 2 (R47) tanpa Android/Room agar bisa diuji di JVM.
 */

/** Harga grosir bertingkat + satuan besar (R47-AC2). */
object HargaGrosir {
    data class Tier(val minQty: Int, val harga: Long)

    const val TIER_MAKS = 5
    const val ISI_MAKS = 10_000

    /**
     * Harga per satuan dasar untuk [qtyDasar]: tier dengan minQty terbesar yang ≤ qty; tanpa tier
     * yang terpenuhi = [hargaJual]. Tier tidak pernah menaikkan harga di atas harga jual.
     */
    fun hargaSatuanDasar(hargaJual: Long, tier: List<Tier>, qtyDasar: Int): Long {
        val t = tier.filter { it.minQty >= 2 && it.harga > 0 && qtyDasar >= it.minQty }.maxByOrNull { it.minQty }
        return t?.harga?.coerceAtMost(hargaJual) ?: hargaJual
    }

    /** Harga satu satuan besar: harga khusus bila diisi, selain itu isi × harga jual. */
    fun hargaSatuanBesar(hargaJual: Long, isi: Int, hargaKhusus: Long): Long =
        if (hargaKhusus > 0) hargaKhusus else hargaJual * isi

    /** Validasi daftar tier dari form: minQty ≥ 2 unik, harga > 0 dan ≤ harga jual. */
    fun valid(hargaJual: Long, tier: List<Tier>): Boolean =
        tier.size <= TIER_MAKS &&
            tier.all { it.minQty in 2..ISI_MAKS && it.harga in 1..hargaJual } &&
            tier.map { it.minQty }.toSet().size == tier.size
}

/** Saldo piutang (R47-AC1). */
object HitungPiutang {
    sealed interface HasilCicilan {
        data class Berhasil(val sisaBaru: Long, val lunas: Boolean) : HasilCicilan
        data object JumlahTidakValid : HasilCicilan
        data object SudahLunas : HasilCicilan
    }

    /** Cicilan harus 1..sisa; melebihi sisa ditolak agar tidak ada kembalian tak tercatat. */
    fun cicil(sisa: Long, jumlah: Long): HasilCicilan = when {
        sisa <= 0 -> HasilCicilan.SudahLunas
        jumlah <= 0 || jumlah > sisa -> HasilCicilan.JumlahTidakValid
        else -> HasilCicilan.Berhasil(sisa - jumlah, sisa - jumlah == 0L)
    }

    /** Retur pada transaksi kasbon: potong piutang dulu, sisanya baru uang kembali tunai. */
    fun potongRetur(sisaHutang: Long, nilaiRetur: Long): Pair<Long, Long> {
        val potong = minOf(sisaHutang.coerceAtLeast(0), nilaiRetur.coerceAtLeast(0))
        return potong to (nilaiRetur - potong)
    }

    data class BarisTagihan(val nomorStruk: String?, val tanggal: String, val sisa: Long, val jatuhTempo: String?)

    /** Teks tagihan WhatsApp yang sopan dan rinci (R47-AC1). */
    fun teksTagihan(namaToko: String, namaPelanggan: String, baris: List<BarisTagihan>): String = buildString {
        appendLine("Halo ${namaPelanggan.ifBlank { "Bapak/Ibu" }},")
        appendLine("Ini pengingat dari $namaToko untuk kasbon yang belum lunas:")
        appendLine()
        for (b in baris) {
            append("• ").append(b.tanggal)
            b.nomorStruk?.let { append(" (").append(it).append(")") }
            append(": *").append(RupiahFormatter.format(b.sisa)).append("*")
            b.jatuhTempo?.let { append(", jatuh tempo ").append(it) }
            appendLine()
        }
        appendLine()
        appendLine("Total sisa: *${RupiahFormatter.format(baris.sumOf { it.sisa })}*")
        appendLine()
        append("Terima kasih.")
    }
}

/** Stock opname (R47-AC3). */
object StockOpname {
    /** Selisih ≥ unit ini atau bernilai ≥ Rp ini butuh PIN Pemilik bila pelaku bukan Pemilik. */
    const val BATAS_UNIT = 10
    const val BATAS_NILAI = 100_000L

    fun selisih(stokSistem: Int, stokFisik: Int): Int = stokFisik - stokSistem

    fun besar(selisih: Int, hpp: Long): Boolean =
        kotlin.math.abs(selisih) >= BATAS_UNIT || kotlin.math.abs(selisih.toLong()) * hpp >= BATAS_NILAI
}

/** Hitung pecahan uang laci saat tutup kasir (R47-AC4). */
object PecahanKas {
    val NOMINAL = listOf(100_000L, 50_000L, 20_000L, 10_000L, 5_000L, 2_000L, 1_000L, 500L, 200L, 100L)

    fun total(jumlah: Map<Long, Int>): Long = jumlah.entries.sumOf { (n, k) -> n * k.coerceAtLeast(0) }
}
