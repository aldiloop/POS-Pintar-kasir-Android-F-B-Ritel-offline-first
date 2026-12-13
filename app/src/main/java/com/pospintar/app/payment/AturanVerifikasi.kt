package com.pospintar.app.payment

import com.pospintar.app.data.RetensiFotoBukti
import com.pospintar.app.data.StatusVerifikasi

/**
 * Aturan konfirmasi QRIS statis (bagian 1). Murni, diuji di JVM.
 *
 * QRIS statis tidak punya callback, jadi konfirmasi kasir adalah jejak audit + pengecekan visual
 * layar bukti bayar pelanggan, bukan penghalang antrean.
 */
object AturanKonfirmasiQris {
    /** Nominal di atas [ambang] wajib checklist 3 poin; sama/di bawah ambang cukup satu tap. */
    fun perluChecklist(jumlah: Long, ambang: Long): Boolean = jumlah > ambang

    /**
     * Gabungkan status verifikasi lama Order (mis. dari pembayaran manual sebelumnya pada split
     * bayar) dengan status pembayaran baru: yang belum terverifikasi selalu menang, supaya
     * pembayaran yang masih perlu dicek tidak tertutup oleh pembayaran berikutnya.
     */
    fun gabung(lama: StatusVerifikasi?, baru: StatusVerifikasi): StatusVerifikasi = when {
        lama == StatusVerifikasi.PENDING_VERIFICATION || baru == StatusVerifikasi.PENDING_VERIFICATION ->
            StatusVerifikasi.PENDING_VERIFICATION
        lama == StatusVerifikasi.VERIFIED_MANUAL || baru == StatusVerifikasi.VERIFIED_MANUAL -> StatusVerifikasi.VERIFIED_MANUAL
        else -> StatusVerifikasi.VERIFIED_AUTO
    }

    /**
     * Transisi status verifikasi yang sah: null → apa pun (konfirmasi pertama);
     * PENDING_VERIFICATION → VERIFIED_MANUAL/VERIFIED_AUTO (rekonsiliasi). Status terverifikasi
     * tidak pernah turun kembali ke pending, dan tidak berpindah MANUAL ↔ AUTO.
     */
    fun bolehTransisi(dari: StatusVerifikasi?, ke: StatusVerifikasi): Boolean = when (dari) {
        null -> true
        StatusVerifikasi.PENDING_VERIFICATION -> ke != StatusVerifikasi.PENDING_VERIFICATION
        StatusVerifikasi.VERIFIED_MANUAL, StatusVerifikasi.VERIFIED_AUTO -> false
    }
}

/** Foto bukti tercatat di Order, untuk keputusan retensi. */
data class FotoBuktiTercatat(
    val orderId: String,
    val outletId: String,
    val nama: String,
    val statusVerifikasi: StatusVerifikasi?,
    val dikonfirmasiPada: Long?,
    val direkonsiliasiPada: Long?,
    val createdAt: Long,
    /** true bila shift transaksi sudah ditutup (atau transaksi tanpa shift). */
    val shiftDitutup: Boolean,
)

/** Aturan "Hapus foto bukti otomatis" (privasi). Hanya berkas foto yang dihapus. */
object AturanRetensiFoto {
    private const val SEHARI_MS = 24L * 60 * 60 * 1000

    fun bolehHapus(mode: RetensiFotoBukti, foto: FotoBuktiTercatat, sekarang: Long): Boolean = when (mode) {
        RetensiFotoBukti.JANGAN_HAPUS -> false
        RetensiFotoBukti.HARI_7 -> umur(foto, sekarang) >= 7 * SEHARI_MS
        RetensiFotoBukti.HARI_30 -> umur(foto, sekarang) >= 30 * SEHARI_MS
        RetensiFotoBukti.SETELAH_REKONSILIASI -> when {
            // "Tidak ditemukan" di mutasi: foto adalah bukti untuk ditindaklanjuti, simpan 30 hari.
            foto.direkonsiliasiPada != null && foto.statusVerifikasi == StatusVerifikasi.PENDING_VERIFICATION ->
                umur(foto, sekarang) >= 30 * SEHARI_MS
            // Sudah dicocokkan dengan mutasi (pending → terverifikasi): hapus segera.
            foto.direkonsiliasiPada != null -> true
            // Masih menunggu dicocokkan: foto dibutuhkan untuk rekonsiliasi.
            foto.statusVerifikasi == StatusVerifikasi.PENDING_VERIFICATION -> false
            // Langsung terverifikasi saat bayar: hapus setelah shift ditutup.
            else -> foto.shiftDitutup
        }
    }

    private fun umur(foto: FotoBuktiTercatat, sekarang: Long): Long =
        sekarang - (foto.dikonfirmasiPada ?: foto.createdAt)
}

/** Nama berkas foto bukti: hanya huruf/angka/titik/garis, tanpa folder (cegah path traversal). */
object NamaFotoBukti {
    private val POLA = Regex("^[A-Za-z0-9._-]{1,100}$")

    fun valid(nama: String?): Boolean = nama != null && POLA.matches(nama) && !nama.startsWith(".")

    /** `bukti-<orderId bersih>-<waktu>.jpg`. */
    fun buat(orderId: String, waktu: Long): String =
        "bukti-" + orderId.filter { it.isLetterOrDigit() || it == '-' }.take(40) + "-" + waktu + ".jpg"
}

/** Kandidat pembayaran yang menunggu, untuk dicocokkan dengan notifikasi masuk. */
data class KandidatBayar(
    val id: String,
    val jenis: JenisKandidat,
    val nominal: Long,
    /** Jendela waktu notifikasi yang dianggap milik kandidat ini (epoch ms, inklusif). */
    val dari: Long,
    val sampai: Long,
)

enum class JenisKandidat {
    /** QR statis yang sedang tampil di layar kasir (belum dikonfirmasi). */
    QR_KASIR,
    /** Transaksi kasir "Verifikasi nanti" (PENDING_VERIFICATION). */
    PENDING_KASIR,
    /** Pesanan self-order yang menunggu pembayaran / konfirmasi kasir. */
    SELF_ORDER,
}

/**
 * Deteksi otomatis lewat notifikasi pembayaran (tahap lanjutan, opt-in). Hanya membaca nominal;
 * isi notifikasi tidak disimpan. Penandaan otomatis hanya bila TEPAT SATU kandidat cocok
 * (nominal sama persis dan waktu di dalam jendela); lebih dari satu atau tidak ada → manual.
 */
object PencocokNotifikasi {
    private val KATA_MASUK = listOf("masuk", "diterima", "menerima", "berhasil", "sukses", "received", "qris", "pembayaran")
    private val KATA_TOLAK = listOf("promo", "diskon", "cashback", "voucher", "keluar", "terkirim", "dikirim", "gagal", "ditolak", "tagihan")

    /**
     * Nominal pembayaran masuk dari teks notifikasi, atau null bila bukan notifikasi uang masuk,
     * tidak ada nominal, atau ada lebih dari satu nominal berbeda (mis. nominal + saldo).
     */
    fun bacaNominal(teks: String): Long? {
        val kecil = teks.lowercase()
        if (KATA_MASUK.none { it in kecil }) return null
        if (KATA_TOLAK.any { it in kecil }) return null
        val nominal = NominalRupiah.semua(teks, wajibAwalan = true).distinct()
        return nominal.singleOrNull()?.takeIf { it > 0 }
    }

    /**
     * Notifikasi boleh dipakai? Hanya dari aplikasi yang dipercaya Owner (mencegah aplikasi lain,
     * mis. chat/SMS, memalsukan "uang masuk") dan tiap notifikasi hanya sekali ([kunci] = key +
     * waktu posting; Android bisa mengirim ulang notifikasi yang sama).
     */
    fun bolehDiproses(paket: String, tepercaya: Set<String>, kunci: String, sudahDiproses: Set<String>): Boolean =
        paket in tepercaya && kunci !in sudahDiproses

    /** Kandidat tunggal yang cocok, atau null (tidak ada / lebih dari satu → biarkan manual). */
    fun pilih(kandidat: List<KandidatBayar>, nominal: Long, waktu: Long): KandidatBayar? =
        kandidat.filter { it.nominal == nominal && waktu in it.dari..it.sampai }.singleOrNull()
}

/** Hasil OCR foto bukti: hanya bantuan, bukan penentu. */
sealed interface HasilOcrBukti {
    data object Cocok : HasilOcrBukti
    data class TidakCocok(val terbaca: Long) : HasilOcrBukti
    data object TidakTerbaca : HasilOcrBukti
}

/** Bandingkan nominal yang terbaca OCR pada foto bukti dengan tagihan. */
object PencocokNominalOcr {
    fun periksa(teks: String, tagihan: Long): HasilOcrBukti {
        val semua = NominalRupiah.semua(teks, wajibAwalan = false).filter { it >= 100 }
        if (semua.isEmpty()) return HasilOcrBukti.TidakTerbaca
        if (tagihan in semua) return HasilOcrBukti.Cocok
        // Utamakan angka berawalan Rp (biasanya nominal transaksi).
        val berawalan = NominalRupiah.semua(teks, wajibAwalan = true)
        return HasilOcrBukti.TidakCocok((berawalan.firstOrNull() ?: semua.first()))
    }
}

/** Parser nominal Rupiah dari teks bebas: "Rp25.000", "Rp 25.000,00", "IDR 25,000.00", "25.000". */
object NominalRupiah {
    private val DENGAN_AWALAN = Regex("""(?i)(?:rp|idr)\.?\s?([0-9]{1,3}(?:[.,][0-9]{3})+|[0-9]+)(?:[.,]([0-9]{2}))?(?![0-9])""")
    private val TANPA_AWALAN = Regex("""(?<![0-9.,])([0-9]{1,3}(?:[.,][0-9]{3})+)(?:[.,]([0-9]{2}))?(?![0-9])""")

    fun semua(teks: String, wajibAwalan: Boolean): List<Long> {
        val pola = if (wajibAwalan) DENGAN_AWALAN else TANPA_AWALAN
        val hasil = pola.findAll(teks).mapNotNull { m -> m.groupValues[1].filter { it.isDigit() }.toLongOrNull() }.toMutableList()
        if (!wajibAwalan) hasil += DENGAN_AWALAN.findAll(teks).mapNotNull { m -> m.groupValues[1].filter { it.isDigit() }.toLongOrNull() }
        return hasil
    }
}
