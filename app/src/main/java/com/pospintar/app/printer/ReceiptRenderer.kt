package com.pospintar.app.printer

import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.pospintar.app.util.RupiahFormatter

/*
 * Model dan tata letak struk (T9A.2, R42-AC4, AC8, R39-AC10). Murni tanpa Android; hasil yang
 * sama dipakai untuk tampilan layar, teks yang dibagikan (T9.4), dan cetakan ESC/POS (T9A).
 */

/** Label verifikasi pembayaran pada struk (R39-AC10). */
enum class LabelVerifikasi { TIDAK_ADA, BELUM_TERVERIFIKASI, DEMO }

data class ItemStruk(
    val nama: String,
    val qty: Int,
    val harga: Long,
    val subtotal: Long,
    val catatan: String? = null,
    val qtyRetur: Int = 0,
)

data class BarisNominal(val label: String, val jumlah: Long)

data class PembayaranStruk(
    val label: String,
    val jumlah: Long,
    val verifikasi: LabelVerifikasi = LabelVerifikasi.TIDAK_ADA,
)

data class DataStruk(
    val namaOutlet: String,
    val alamatOutlet: String? = null,
    val nomorStruk: String,
    /** Sudah diformat sesuai R3 (contoh "4 Des 2024, 14.05"). */
    val waktu: String,
    val kasir: String? = null,
    val meja: String? = null,
    val item: List<ItemStruk>,
    val subtotal: Long,
    /** Baris potongan berurutan (B1G1, member, voucher, poin); jumlah positif. */
    val potongan: List<BarisNominal> = emptyList(),
    /** Baris tambahan setelah potongan: service charge lalu pajak (R45); jumlah positif. */
    val biaya: List<BarisNominal> = emptyList(),
    val total: Long,
    val pembayaran: List<PembayaranStruk> = emptyList(),
    val kembalian: Long = 0,
    /** true untuk cetak ulang (R42-AC8). */
    val salinan: Boolean = false,
    val dibatalkan: Boolean = false,
    val footer: String? = null,
    /** Cetak QR nomor struk (R42-AC6b). */
    val qrNomorStruk: Boolean = false,
)

/** Teks tetap pada struk. Format data struk (seperti format tanggal), bukan teks layar. */
data class TeksStruk(
    val noStruk: String = "No. Struk",
    val tanggal: String = "Tanggal",
    val kasir: String = "Kasir",
    val meja: String = "Meja",
    val subtotal: String = "Subtotal",
    val total: String = "TOTAL",
    val kembalian: String = "Kembalian",
    val retur: String = "Diretur",
    val salinan: String = "SALINAN",
    val dibatalkan: String = "DIBATALKAN (VOID)",
    val belumTerverifikasi: String = LABEL_BELUM_TERVERIFIKASI,
    val demo: String = LABEL_DEMO,
) {
    companion object {
        /** Label wajib R39-AC10 untuk pembayaran konfirmasi manual. */
        const val LABEL_BELUM_TERVERIFIKASI = "BELUM TERVERIFIKASI GATEWAY \u2014 CEK MUTASI"
        const val LABEL_DEMO = "DEMO"
    }
}

/** Elemen tata letak; lebar kolom baru diterapkan saat dirender. */
sealed interface ElemenStruk {
    data class Teks(val teks: String, val rata: Rata = Rata.KIRI, val tebal: Boolean = false, val ganda: Boolean = false) : ElemenStruk
    data class KiriKanan(val kiri: String, val kanan: String, val tebal: Boolean = false, val ganda: Boolean = false) : ElemenStruk
    data object Garis : ElemenStruk
    data class Qr(val data: String) : ElemenStruk
}

/** Opsi cetak dari Pengaturan → Printer (R42-AC2, AC6). */
data class OpsiCetak(
    /** 32 kolom (58 mm) atau 48 kolom (80 mm). */
    val kolom: Int = KOLOM_58MM,
    val potong: Boolean = true,
    /** Cetak QR sebagai gambar raster `GS v 0` untuk printer tanpa perintah QR native. */
    val qrRaster: Boolean = false,
    val feedAkhir: Int = 3,
) {
    companion object {
        const val KOLOM_58MM = 32
        const val KOLOM_80MM = 48
    }
}

object ReceiptRenderer {

    fun tataLetak(d: DataStruk, t: TeksStruk = TeksStruk()): List<ElemenStruk> = buildList {
        add(ElemenStruk.Teks(d.namaOutlet, Rata.TENGAH, tebal = true))
        d.alamatOutlet?.takeIf { it.isNotBlank() }?.let { add(ElemenStruk.Teks(it, Rata.TENGAH)) }
        if (d.salinan) add(ElemenStruk.Teks(t.salinan, Rata.TENGAH, tebal = true))
        if (d.dibatalkan) add(ElemenStruk.Teks(t.dibatalkan, Rata.TENGAH, tebal = true))
        add(ElemenStruk.Garis)
        add(ElemenStruk.KiriKanan(t.noStruk, d.nomorStruk))
        add(ElemenStruk.KiriKanan(t.tanggal, d.waktu))
        d.kasir?.let { add(ElemenStruk.KiriKanan(t.kasir, it)) }
        d.meja?.let { add(ElemenStruk.KiriKanan(t.meja, it)) }
        add(ElemenStruk.Garis)
        for (i in d.item) {
            add(ElemenStruk.Teks(i.nama))
            add(ElemenStruk.KiriKanan("  ${i.qty} x ${rp(i.harga)}", rp(i.subtotal)))
            i.catatan?.takeIf { it.isNotBlank() }?.let { add(ElemenStruk.Teks("  * $it")) }
            if (i.qtyRetur > 0) add(ElemenStruk.Teks("  ${t.retur} ${i.qtyRetur}"))
        }
        add(ElemenStruk.Garis)
        add(ElemenStruk.KiriKanan(t.subtotal, rp(d.subtotal)))
        for (p in d.potongan) if (p.jumlah != 0L) add(ElemenStruk.KiriKanan(p.label, "-" + rp(p.jumlah)))
        for (b in d.biaya) if (b.jumlah != 0L) add(ElemenStruk.KiriKanan(b.label, rp(b.jumlah)))
        add(ElemenStruk.KiriKanan(t.total, rp(d.total), tebal = true, ganda = true))
        if (d.pembayaran.isNotEmpty()) {
            add(ElemenStruk.Garis)
            for (p in d.pembayaran) add(ElemenStruk.KiriKanan(p.label, rp(p.jumlah)))
            add(ElemenStruk.KiriKanan(t.kembalian, rp(d.kembalian)))
        }
        if (d.pembayaran.any { it.verifikasi == LabelVerifikasi.BELUM_TERVERIFIKASI }) {
            add(ElemenStruk.Teks(t.belumTerverifikasi, Rata.TENGAH, tebal = true))
        }
        if (d.pembayaran.any { it.verifikasi == LabelVerifikasi.DEMO }) {
            add(ElemenStruk.Teks(t.demo, Rata.TENGAH, tebal = true))
        }
        d.footer?.takeIf { it.isNotBlank() }?.let {
            add(ElemenStruk.Garis)
            add(ElemenStruk.Teks(it, Rata.TENGAH))
        }
        if (d.qrNomorStruk) add(ElemenStruk.Qr(d.nomorStruk))
    }

    /**
     * Halaman uji untuk tombol "Tes Cetak" (R42-AC2, R46-AC5): penggaris kolom dan beberapa jenis
     * garis selebar kertas. Bila garis terpotong/terlipat ke baris berikutnya, profil kertas salah.
     */
    fun halamanUji(namaPrinter: String?, kolom: Int): List<ElemenStruk> = listOf(
        ElemenStruk.Teks("POS Pintar", Rata.TENGAH, tebal = true, ganda = true),
        ElemenStruk.Teks("Tes Cetak", Rata.TENGAH, tebal = true),
        ElemenStruk.Garis,
        ElemenStruk.KiriKanan("Printer", namaPrinter ?: "-"),
        ElemenStruk.KiriKanan("Kertas", if (kolom >= OpsiCetak.KOLOM_80MM) "80 mm" else "58 mm"),
        ElemenStruk.KiriKanan("Lebar", "$kolom kolom"),
        ElemenStruk.KiriKanan("Kiri", "Kanan"),
        ElemenStruk.Teks("1234567890".repeat(kolom / 10 + 1).take(kolom)),
        ElemenStruk.Teks("-".repeat(kolom)),
        ElemenStruk.Teks("=".repeat(kolom)),
        ElemenStruk.Teks("*".repeat(kolom)),
        ElemenStruk.Teks("#".repeat(kolom)),
        ElemenStruk.Teks("Tebal", tebal = true),
        ElemenStruk.Teks("Besar", ganda = true),
        ElemenStruk.Teks("ABCDEFGHIJKLMNOPQRSTUVWXYZ abcdefghijklmnopqrstuvwxyz".take(kolom)),
        ElemenStruk.Garis,
        ElemenStruk.Teks("Printer siap dipakai.", Rata.TENGAH),
    )

    /** Struk contoh untuk "Tes Cetak Struk" (R46-AC5): tata letak sama dengan struk asli. */
    fun strukContoh(waktu: String): DataStruk = DataStruk(
        namaOutlet = "POS Pintar",
        alamatOutlet = "Struk contoh",
        nomorStruk = "TES-0001",
        waktu = waktu,
        kasir = "Kasir",
        item = listOf(
            ItemStruk("Kopi Susu Gula Aren", 2, 18_000, 36_000),
            ItemStruk("Roti Bakar Coklat Keju", 1, 25_000, 25_000, catatan = "tanpa gula"),
            ItemStruk("Air Mineral 600 ml", 3, 4_000, 12_000),
        ),
        subtotal = 73_000,
        potongan = listOf(BarisNominal("Diskon member", 3_000)),
        total = 70_000,
        pembayaran = listOf(PembayaranStruk("Tunai", 100_000)),
        kembalian = 30_000,
        footer = "Ini struk contoh, bukan transaksi.",
    )

    /** QRIS tagihan untuk dipindai pelanggan (R42-AC6a); dipakai T13/T13A. */
    fun qrisTagihan(namaOutlet: String, nomorStruk: String?, total: Long, payloadQris: String): List<ElemenStruk> =
        buildList {
            add(ElemenStruk.Teks(namaOutlet, Rata.TENGAH, tebal = true))
            add(ElemenStruk.Teks("QRIS", Rata.TENGAH, tebal = true, ganda = true))
            nomorStruk?.let { add(ElemenStruk.Teks(it, Rata.TENGAH)) }
            add(ElemenStruk.Teks(rp(total), Rata.TENGAH, tebal = true, ganda = true))
            add(ElemenStruk.Qr(payloadQris))
            add(ElemenStruk.Teks("Pindai dengan aplikasi pembayaran", Rata.TENGAH))
        }

    /** Baris teks polos untuk layar dan berbagi (T9.4). Unicode dipertahankan, QR dilewati. */
    fun keBaris(elemen: List<ElemenStruk>, kolom: Int): List<String> = buildList {
        for (e in elemen) when (e) {
            is ElemenStruk.Teks -> bungkus(e.teks, kolom).forEach { add(rataBaris(it, e.rata, kolom)) }
            is ElemenStruk.KiriKanan -> addAll(kiriKanan(e.kiri, e.kanan, kolom))
            ElemenStruk.Garis -> add("-".repeat(kolom))
            is ElemenStruk.Qr -> Unit
        }
    }

    fun keTeks(elemen: List<ElemenStruk>, kolom: Int = OpsiCetak.KOLOM_58MM): String = keBaris(elemen, kolom).joinToString("\n")

    /**
     * Byte ESC/POS. Teks ditransliterasi dulu sebelum dibungkus agar perataan kolom tetap tepat.
     * Baris berukuran ganda memakai setengah lebar kolom.
     */
    fun keEscPos(elemen: List<ElemenStruk>, opsi: OpsiCetak = OpsiCetak()): ByteArray {
        val b = EscPosBuilder().init()
        val k = opsi.kolom
        for (e0 in elemen) {
            when (val e = ascii(e0)) {
                is ElemenStruk.Teks -> {
                    val lebar = if (e.ganda) k / 2 else k
                    if (e.rata != Rata.KIRI) b.rata(e.rata)
                    if (e.tebal) b.tebal(true)
                    if (e.ganda) b.ukuranGanda(true)
                    bungkus(e.teks, lebar).forEach { b.baris(it) }
                    if (e.ganda) b.ukuranGanda(false)
                    if (e.tebal) b.tebal(false)
                    if (e.rata != Rata.KIRI) b.rata(Rata.KIRI)
                }
                is ElemenStruk.KiriKanan -> {
                    val lebar = if (e.ganda) k / 2 else k
                    if (e.tebal) b.tebal(true)
                    if (e.ganda) b.ukuranGanda(true)
                    kiriKanan(e.kiri, e.kanan, lebar).forEach { b.baris(it) }
                    if (e.ganda) b.ukuranGanda(false)
                    if (e.tebal) b.tebal(false)
                }
                ElemenStruk.Garis -> b.baris("-".repeat(k))
                is ElemenStruk.Qr -> {
                    b.rata(Rata.TENGAH)
                    if (opsi.qrRaster) {
                        val r = QrRaster.buat(e.data, maksTitik = if (k >= OpsiCetak.KOLOM_80MM) 384 else 256)
                        b.raster(r.lebar, r.tinggi, r.piksel)
                    } else {
                        b.qr(e.data)
                    }
                    b.baris()
                    b.rata(Rata.KIRI)
                }
            }
        }
        b.feed(opsi.feedAkhir)
        if (opsi.potong) b.potong()
        return b.bytes()
    }

    private fun ascii(e: ElemenStruk): ElemenStruk = when (e) {
        is ElemenStruk.Teks -> e.copy(teks = Transliterasi.keAscii(e.teks))
        is ElemenStruk.KiriKanan -> e.copy(kiri = Transliterasi.keAscii(e.kiri), kanan = Transliterasi.keAscii(e.kanan))
        else -> e
    }

    private fun rp(n: Long) = RupiahFormatter.format(n)

    /** Bungkus per kata ke [lebar]; kata yang lebih panjang dari [lebar] dipotong paksa. */
    fun bungkus(teks: String, lebar: Int): List<String> {
        require(lebar > 0)
        val hasil = ArrayList<String>()
        for (paragraf in teks.split('\n')) {
            var baris = StringBuilder()
            for (kata0 in paragraf.split(' ').filter { it.isNotEmpty() }) {
                var kata = kata0
                while (kata.length > lebar) {
                    if (baris.isNotEmpty()) {
                        hasil.add(baris.toString())
                        baris = StringBuilder()
                    }
                    hasil.add(kata.substring(0, lebar))
                    kata = kata.substring(lebar)
                }
                if (kata.isEmpty()) continue
                if (baris.isEmpty()) {
                    baris.append(kata)
                } else if (baris.length + 1 + kata.length <= lebar) {
                    baris.append(' ').append(kata)
                } else {
                    hasil.add(baris.toString())
                    baris = StringBuilder(kata)
                }
            }
            if (baris.isNotEmpty() || hasil.isEmpty()) hasil.add(baris.toString())
        }
        return hasil
    }

    /**
     * Teks kiri dan nilai rata kanan dalam [lebar] kolom. Bila tidak muat satu baris, teks kiri
     * dibungkus dan nilai diletakkan rata kanan di baris terakhir (atau baris baru).
     */
    fun kiriKanan(kiri: String, kanan: String, lebar: Int): List<String> {
        if (kiri.length + 1 + kanan.length <= lebar) {
            return listOf(kiri + " ".repeat(lebar - kiri.length - kanan.length) + kanan)
        }
        val awalSpasi = kiri.takeWhile { it == ' ' }
        val baris = bungkus(kiri, lebar).toMutableList()
        if (awalSpasi.isNotEmpty() && baris.isNotEmpty()) baris[0] = awalSpasi + baris[0]
        val akhir = baris.last()
        return if (akhir.length + 1 + kanan.length <= lebar) {
            baris.dropLast(1) + (akhir + " ".repeat(lebar - akhir.length - kanan.length) + kanan)
        } else {
            baris + bungkus(kanan, lebar).map { it.padStart(lebar) }
        }
    }

    private fun rataBaris(s: String, rata: Rata, lebar: Int): String = when (rata) {
        Rata.KIRI -> s
        Rata.TENGAH -> " ".repeat(((lebar - s.length) / 2).coerceAtLeast(0)) + s
        Rata.KANAN -> s.padStart(lebar)
    }
}

/** Matriks QR untuk cetak raster `GS v 0` (R42-AC6). Memakai ZXing core (JVM murni). */
class QrRaster(val lebar: Int, val tinggi: Int, val piksel: BooleanArray) {
    companion object {
        fun buat(data: String, maksTitik: Int = 256): QrRaster {
            val hints = mapOf(EncodeHintType.MARGIN to 1, EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M)
            val m = QRCodeWriter().encode(data, BarcodeFormat.QR_CODE, 0, 0, hints)
            val skala = (maksTitik / m.width).coerceIn(1, 8)
            val w = m.width * skala
            val h = m.height * skala
            val px = BooleanArray(w * h)
            for (y in 0 until h) for (x in 0 until w) px[y * w + x] = m.get(x / skala, y / skala)
            return QrRaster(w, h, px)
        }
    }
}
