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
        /**
         * Cicilan tunai tanpa shift terbuka milik penerima: uangnya tidak akan masuk laci shift
         * mana pun (R47-AC1/AC4). Buka shift dulu atau catat sebagai non-tunai.
         */
        data object TanpaShift : HasilCicilan
    }

    /** Cicilan harus 1..sisa; melebihi sisa ditolak agar tidak ada kembalian tak tercatat. */
    fun cicil(sisa: Long, jumlah: Long): HasilCicilan = when {
        sisa <= 0 -> HasilCicilan.SudahLunas
        jumlah <= 0 || jumlah > sisa -> HasilCicilan.JumlahTidakValid
        else -> HasilCicilan.Berhasil(sisa - jumlah, sisa - jumlah == 0L)
    }

    /**
     * Seperti [cicil], ditambah syarat shift: cicilan [tunai] wajib ada shift terbuka agar
     * tercatat sebagai kas masuk laci (R47-AC1). Non-tunai tidak butuh shift.
     */
    fun cicil(sisa: Long, jumlah: Long, tunai: Boolean, adaShiftTerbuka: Boolean): HasilCicilan {
        val h = cicil(sisa, jumlah)
        return if (h is HasilCicilan.Berhasil && tunai && !adaShiftTerbuka) HasilCicilan.TanpaShift else h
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

/** Pilihan modifier/topping di kasir (R48-AC1). */
object PilihModifier {
    data class Opsi(val id: String, val nama: String, val harga: Long)
    data class Grup(val id: String, val nama: String, val wajib: Boolean, val maks: Int, val opsi: List<Opsi>)

    /** Hasil yang disimpan ke OrderItem: [kunci] untuk gabung baris, [teks] untuk struk/dapur. */
    data class Hasil(val kunci: String, val teks: String, val tambahan: Long)

    /** Wajib: minimal 1; jumlah terpilih ≤ maks; id opsi harus milik grupnya. */
    fun valid(grup: List<Grup>, pilihan: Map<String, Set<String>>): Boolean = grup.all { g ->
        val p = pilihan[g.id].orEmpty()
        val milik = g.opsi.map { it.id }.toSet()
        p.all { it in milik } && p.size <= g.maks.coerceAtLeast(1) && (!g.wajib || p.isNotEmpty())
    }

    /** Pilih satu grup maks 1 = ganti pilihan; maks > 1 = toggle bila belum penuh. */
    fun ketuk(g: Grup, pilihanGrup: Set<String>, opsiId: String): Set<String> = when {
        opsiId in pilihanGrup -> if (g.maks <= 1 && g.wajib) pilihanGrup else pilihanGrup - opsiId
        g.maks <= 1 -> setOf(opsiId)
        pilihanGrup.size < g.maks -> pilihanGrup + opsiId
        else -> pilihanGrup
    }

    fun ringkas(grup: List<Grup>, pilihan: Map<String, Set<String>>): Hasil? {
        val bagian = grup.mapNotNull { g ->
            val o = g.opsi.filter { it.id in pilihan[g.id].orEmpty() }
            if (o.isEmpty()) null else g to o
        }
        if (bagian.isEmpty()) return null
        return Hasil(
            kunci = bagian.flatMap { (_, o) -> o.map { it.id } }.sorted().joinToString(","),
            teks = bagian.joinToString(" • ") { (g, o) -> g.nama + ": " + o.joinToString(", ") { it.nama } }.take(200),
            tambahan = bagian.sumOf { (_, o) -> o.sumOf { it.harga } },
        )
    }
}

/** Pembulatan total ke kelipatan terdekat (R48-AC3); setengah dibulatkan ke atas. */
object Pembulatan {
    val PILIHAN = listOf(0, 100, 500)

    /** Selisih yang ditambahkan ke total (bisa negatif). [kelipatan] ≤ 1 = tanpa pembulatan. */
    fun selisih(total: Long, kelipatan: Int): Long {
        if (kelipatan <= 1 || total <= 0) return 0
        val sisa = total % kelipatan
        return if (sisa * 2 >= kelipatan) kelipatan - sisa else -sisa
    }
}

/**
 * Penyangga barcode gun HID (R48-AC4): pemindai mengetik karakter sangat cepat lalu Enter.
 * Ketikan manual (jeda panjang) diabaikan agar tidak salah tambah.
 */
class PenyanggaHid(private val jedaMaksMs: Long = 80, private val panjangMin: Int = 4) {
    private val buf = StringBuilder()
    private var terakhir = 0L

    fun karakter(c: Char, waktu: Long) {
        if (buf.isNotEmpty() && waktu - terakhir > jedaMaksMs) buf.clear()
        if (!c.isISOControl() && buf.length < 64) buf.append(c)
        terakhir = waktu
    }

    /** Enter: kode bila cukup panjang dan diketik cepat, selain itu null. Penyangga dikosongkan. */
    fun enter(waktu: Long): String? {
        val kode = buf.toString().trim()
        val cepat = waktu - terakhir <= jedaMaksMs
        buf.clear()
        return kode.takeIf { cepat && it.length >= panjangMin }
    }
}
