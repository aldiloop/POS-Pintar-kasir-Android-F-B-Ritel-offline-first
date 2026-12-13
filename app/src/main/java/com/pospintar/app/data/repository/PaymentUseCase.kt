package com.pospintar.app.data.repository

import com.pospintar.app.data.AksiAudit
import com.pospintar.app.data.AuditLog
import com.pospintar.app.data.HasilCekMutasi
import com.pospintar.app.data.MetodeBayar
import com.pospintar.app.data.Payment
import com.pospintar.app.data.Peran
import com.pospintar.app.data.RoleGuard
import com.pospintar.app.data.StatusBayar
import com.pospintar.app.data.StatusOrder
import com.pospintar.app.data.SyncStatus
import com.pospintar.app.data.StatusVerifikasi
import com.pospintar.app.data.Verifikasi
import com.pospintar.app.payment.AturanKonfirmasiQris
import com.pospintar.app.payment.NamaFotoBukti
import com.pospintar.app.util.Jam
import com.pospintar.app.util.idBaru

/** Cara konfirmasi QRIS statis di kasir (bagian 1). */
enum class CaraKonfirmasiQris {
    /** Kasir sudah cek layar bukti bayar pelanggan ("Sudah cek, uang masuk"). */
    SUDAH_CEK,
    /** Simpan transaksi sekarang, cocokkan dengan mutasi nanti. */
    VERIFIKASI_NANTI,
    /** Notifikasi pembayaran cocok dengan tepat satu QR (tahap lanjutan). */
    OTOMATIS,
}

/**
 * Input konfirmasi QRIS statis (pengganti nomor referensi/4 digit/alasan). [fotoBukti] = nama
 * berkas di penyimpanan privat (opsional). [sumberOtomatis] = paket aplikasi notifikasi (OTOMATIS).
 */
data class KonfirmasiQris(
    val cara: CaraKonfirmasiQris,
    val checklistLengkap: Boolean = false,
    val fotoBukti: String? = null,
    val sumberOtomatis: String? = null,
)

/** Input form konfirmasi manual (T13A.6, R39-AC7). */
data class ManualInput(
    val referensi: String,
    val empatDigit: String,
    val alasan: String,
    val alasanLain: String?,
)

sealed interface HasilBayarSebagian {
    /** Payment tercatat; [lunas] true bila Order kini PAID. */
    data class Berhasil(val lunas: Boolean, val kembalian: Long, val nomorStruk: String?) : HasilBayarSebagian
    data object TidakDitemukan : HasilBayarSebagian
    data object KeranjangKosong : HasilBayarSebagian
    data object JumlahTidakValid : HasilBayarSebagian
    data class StokKurang(val namaProduk: String, val sisa: Int) : HasilBayarSebagian
    /** Stok bahan baku resep tidak cukup untuk menu [namaMenu] (sisa dalam [satuan]). */
    data class BahanKurang(val namaBahan: String, val namaMenu: String, val sisa: Double, val satuan: String) : HasilBayarSebagian
    data object TanpaShift : HasilBayarSebagian
    /** Masa aktivasi prod habis / jam HP mundur: tidak ada yang ditulis. */
    data object MasaAktivasiHabis : HasilBayarSebagian
    /**
     * Payment tercatat, tetapi total dihitung ulang naik (A1): Order tetap OPEN, [sisa] harus ditagih.
     * [kembalianDipakai] = kelebihan uang tunai yang semula akan jadi kembalian, tetapi dipakai untuk
     * menutup kenaikan total (kembalian Payment sudah dikurangi sebesar ini).
     */
    data class TotalBerubah(val totalBaru: Long, val sisa: Long, val kembalianDipakai: Long = 0) : HasilBayarSebagian
}

sealed interface HasilManual {
    /** Konfirmasi tercatat; [lunas] true bila Order kini PAID. */
    data class Berhasil(val lunas: Boolean) : HasilManual
    data object TidakDitemukan : HasilManual
    data object KeranjangKosong : HasilManual
    /** Referensi < 4 karakter, 4 digit tidak lengkap, alasan kosong / Lainnya tanpa teks. */
    data object InputTidakLengkap : HasilManual
    /** QRIS gateway tersedia — pakai jalur utama, manual ditolak (R39-AC6, V11). */
    data object ManualDitolakGatewayTersedia : HasilManual
    /** Di atas batas nominal dan tanpa PIN Manager/Owner yang sah (V13–V15). */
    data object ButuhPersetujuanManager : HasilManual
    data class StokKurang(val namaProduk: String, val sisa: Int) : HasilManual
    /** Stok bahan baku resep tidak cukup untuk menu [namaMenu] (sisa dalam [satuan]). */
    data class BahanKurang(val namaBahan: String, val namaMenu: String, val sisa: Double, val satuan: String) : HasilManual
    data object TanpaShift : HasilManual
    /** Masa aktivasi prod habis / jam HP mundur: tidak ada yang ditulis (hanya kartu/e-wallet). */
    data object MasaAktivasiHabis : HasilManual
    /** Konfirmasi tercatat, tetapi total dihitung ulang naik (A1): Order tetap OPEN, [sisa] harus ditagih. */
    data class TotalBerubah(val totalBaru: Long, val sisa: Long) : HasilManual
}

sealed interface HasilKasbon {
    /** Order PAID; [piutang] = sisa yang dicatat sebagai kasbon (0 bila ternyata sudah lunas). */
    data class Berhasil(val piutang: Long) : HasilKasbon
    data object TanpaPelanggan : HasilKasbon
    data object TidakDitemukan : HasilKasbon
    data object KeranjangKosong : HasilKasbon
    data class StokKurang(val namaProduk: String, val sisa: Int) : HasilKasbon
    data class BahanKurang(val namaBahan: String, val namaMenu: String, val sisa: Double, val satuan: String) : HasilKasbon
    data object TanpaShift : HasilKasbon
    /** Masa aktivasi prod habis / jam HP mundur: tidak ada yang ditulis. */
    data object MasaAktivasiHabis : HasilKasbon
    /**
     * Keputusan Owner 3: [totalAktif] (kasbon aktif pelanggan) + [kasbonBaru] melewati [batas] dan
     * tidak ada persetujuan Manager/Owner yang sah. Tidak ada data yang berubah (Order tetap OPEN).
     */
    data class ButuhPersetujuan(val totalAktif: Long, val kasbonBaru: Long, val batas: Long) : HasilKasbon
}

/** Dilempar di dalam transaksi kasbon agar pelunasan Order dan potong stok ikut dibatalkan. */
private class KasbonMelebihiBatas(val hasil: HasilKasbon.ButuhPersetujuan) : Exception()

/** Kode [com.pospintar.app.data.Order.alasanTinjauBayar] (H-03, M-08). */
object AlasanTinjauBayar {
    const val STOK_KURANG = "STOK_KURANG"
    const val BAHAN_KURANG = "BAHAN_KURANG"
    const val TANPA_SHIFT = "TANPA_SHIFT"
    const val PEMBAYARAN_GANDA = "PEMBAYARAN_GANDA"
    const val LAINNYA = "LAINNYA"
}

/** Hasil tinjauan pembayaran gateway oleh Owner/Manager (H-03 opsi B, M-08). */
sealed interface HasilTinjauBayar {
    data class Lunas(val nomorStruk: String) : HasilTinjauBayar
    data object Dikembalikan : HasilTinjauBayar
    data object TidakDitemukan : HasilTinjauBayar
    /** Bukan Owner/Manager aktif di outlet ini. */
    data object TanpaWewenang : HasilTinjauBayar
    /** Peninjau belum punya shift terbuka (dan buka shift otomatis mati). */
    data object TanpaShift : HasilTinjauBayar
    /** Order sudah tidak terbuka / tagihan belum tertutup — pilih "uang dikembalikan". */
    data object TidakBisaDilanjutkan : HasilTinjauBayar
}

/**
 * Pembayaran non-tunai-penuh (T13.2, T13A.5–T13A.7; R15, R39).
 *
 * Aturan keras:
 * - Order PAID hanya dari tunai, gateway SUCCESS, atau manual yang sah (R39-AC4).
 * - Konfirmasi manual untuk QRIS gateway DITOLAK selama jalur utama tersedia (V11).
 * - Total manual per Order di atas [batasManual] butuh PIN Manager/Owner; PIN kasir ditolak
 *   (V12–V15). Batas dihitung dari JUMLAH manual pada Order itu, bukan per pembayaran. B4: untuk
 *   bill hasil split, jumlah dihitung atas seluruh keluarga split (induk + semua sub-bill),
 *   sehingga memecah bill tidak bisa dipakai untuk melewati batas.
 * - Nomor kartu lengkap tidak pernah diminta/disimpan — hanya 4 digit terakhir (R39-AC7).
 * - Setiap konfirmasi manual masuk AuditLog; Order.perluCekMutasi = true (T13A.8).
 * - Kasbon (Keputusan Owner 3): total kasbon aktif pelanggan + kasbon baru di atas batas butuh
 *   PIN Manager/Owner aktif di outlet Order; Owner/Manager yang mencatat sendiri tidak perlu PIN.
 *   Penolakan membatalkan seluruh transaksi (Order tetap OPEN, stok tidak terpotong).
 */
class PaymentUseCase(
    private val port: PortKasir,
    private val checkout: CheckoutUseCase,
    private val jam: Jam = Jam.SISTEM,
    /**
     * A2: true bila gateway nyata terkonfigurasi (penyedia + kunci terisi), terlepas dari status
     * online. Mode Demo hanya sah bila ini false (R16-AC2c: "jika belum ada konfigurasi"), jadi
     * flag `demo` dari UI tidak dipercaya begitu saja.
     */
    private val gatewayTerkonfigurasi: suspend () -> Boolean = { false },
) {
    companion object {
        /** Alasan konfirmasi manual dari daftar (R39-AC7). */
        val ALASAN_MANUAL = listOf("Kartu EDC", "Transfer bank", "E-Wallet lain", "QRIS statis", "Lainnya")
        /** Alasan tercatat untuk konfirmasi QRIS statis yang disederhanakan. */
        const val ALASAN_QRIS_STATIS = "QRIS statis"
    }

    /** Buat Payment PENDING untuk QRIS gateway (T13A.4): QR ditampilkan, status dicek polling. */
    suspend fun buatPaymentQris(
        orderId: String,
        kasirId: String,
        jumlah: Long,
        gatewayOrderId: String,
        qrPayload: String,
        kedaluwarsaPada: Long,
        penyedia: com.pospintar.app.data.PenyediaGateway,
    ): Payment? {
        // Membuat tagihan QRIS baru = penjualan baru; konfirmasi hasilnya (tandaiLunas) tidak dijaga.
        if (!checkout.penjualanBaruDiizinkan()) return null
        return buatPaymentQrisTerjaga(orderId, kasirId, jumlah, gatewayOrderId, qrPayload, kedaluwarsaPada, penyedia)
    }

    private suspend fun buatPaymentQrisTerjaga(
        orderId: String,
        kasirId: String,
        jumlah: Long,
        gatewayOrderId: String,
        qrPayload: String,
        kedaluwarsaPada: Long,
        penyedia: com.pospintar.app.data.PenyediaGateway,
    ): Payment? = port.transaksi {
        val order = port.ambilOrder(orderId) ?: return@transaksi null
        if (order.status != StatusOrder.OPEN || order.perluTinjauBayar) return@transaksi null
        val t = jam.sekarang()
        val payment = Payment(
            id = idBaru(), outletId = order.outletId, orderId = order.id, metode = MetodeBayar.QRIS,
            jumlah = jumlah, kembalian = 0, status = StatusBayar.PENDING,
            verifikasi = Verifikasi.GATEWAY, penyedia = penyedia,
            gatewayOrderId = gatewayOrderId, qrPayload = qrPayload, kedaluwarsaPada = kedaluwarsaPada,
            dibuatOleh = kasirId, createdAt = t, updatedAt = t,
        )
        port.tambahPayment(payment)
        port.antrekanSync(PayloadSync.payment(payment, t))
        payment
    }

    /**
     * Kasbon / piutang (R47-AC1): sisa tagihan dicatat sebagai piutang [customerId] lalu Order
     * PAID (stok terpotong, struk terbit). Pengecualian R39-AC4: tidak ada Payment untuk sisa
     * ini; uang masuk saat cicilan dicatat. Pembayaran sebagian sebelumnya tetap dihitung.
     * A1: total dihitung ulang di [CheckoutUseCase.tandaiLunas] (izinkanSisaPiutang = true); piutang
     * = sisa terhadap total baru yang sudah disimpan di Order.
     *
     * Keputusan Owner 3: bila Σ sisa piutang aktif pelanggan (tidak dibatalkan, sisa > 0) + sisa
     * baru > [batasKasbon], kasbon hanya sah bila pelaku Owner/Manager, atau [penyetujuId] adalah
     * Owner/Manager aktif di outlet Order (dibaca ulang dari DB). Bila tidak sah hasilnya
     * [HasilKasbon.ButuhPersetujuan] dan seluruh perubahan (termasuk pelunasan Order) dibatalkan.
     * Total tepat sama dengan batas masih boleh tanpa persetujuan.
     */
    suspend fun kasbon(
        orderId: String,
        kasirId: String,
        customerId: String?,
        jatuhTempo: Long?,
        izinkanStokMinus: Boolean,
        batasKasbon: Long,
        penyetujuId: String? = null,
    ): HasilKasbon {
        // Diperiksa sebelum transaksi DB: kasbon = penjualan baru.
        if (!checkout.penjualanBaruDiizinkan()) return HasilKasbon.MasaAktivasiHabis
        return try {
            kasbonDalamTransaksi(orderId, kasirId, customerId, jatuhTempo, izinkanStokMinus, batasKasbon, penyetujuId)
        } catch (e: KasbonMelebihiBatas) {
            e.hasil
        }
    }

    private suspend fun kasbonDalamTransaksi(
        orderId: String,
        kasirId: String,
        customerId: String?,
        jatuhTempo: Long?,
        izinkanStokMinus: Boolean,
        batasKasbon: Long,
        penyetujuId: String?,
    ): HasilKasbon = port.transaksi {
        val awal = port.ambilOrder(orderId)
        if (awal == null || awal.status != StatusOrder.OPEN || awal.deletedAt != null || awal.perluTinjauBayar) {
            return@transaksi HasilKasbon.TidakDitemukan
        }
        val pelanggan = customerId?.let { port.ambilCustomer(it) }
            ?.takeIf { it.deletedAt == null && it.outletId == awal.outletId }
            ?: return@transaksi HasilKasbon.TanpaPelanggan
        val t = jam.sekarang()
        if (awal.customerId != pelanggan.id) {
            // Pelanggan ikut menentukan diskon member; tandaiLunas menghitung ulang total.
            port.simpanOrder(awal.copy(customerId = pelanggan.id, updatedAt = t, syncStatus = SyncStatus.PENDING))
        }
        when (val h = checkout.tandaiLunas(orderId, kasirId, izinkanStokMinus, izinkanSisaPiutang = true)) {
            is HasilCheckout.Berhasil -> Unit
            is HasilCheckout.StokKurang -> return@transaksi HasilKasbon.StokKurang(h.namaProduk, h.sisa)
            is HasilCheckout.BahanKurang -> return@transaksi HasilKasbon.BahanKurang(h.namaBahan, h.namaMenu, h.sisa, h.satuan)
            HasilCheckout.TanpaShift -> return@transaksi HasilKasbon.TanpaShift
            HasilCheckout.KeranjangKosong -> return@transaksi HasilKasbon.KeranjangKosong
            else -> return@transaksi HasilKasbon.TidakDitemukan
        }
        val order = port.ambilOrder(orderId) ?: return@transaksi HasilKasbon.TidakDitemukan
        val sisa = sisaBayar(orderId)
        var catatanBatas = ""
        if (sisa > 0) {
            val totalAktif = port.piutangAktifPelanggan(pelanggan.id)
                .filter { it.sisaHutang > 0 && it.dibatalkanPada == null }
                .sumOf { it.sisaHutang }
            val totalBaru = totalAktif + sisa
            if (totalBaru > batasKasbon) {
                val pelaku = port.ambilUser(kasirId)
                catatanBatas = if (wewenangKasbon(pelaku, order.outletId) &&
                    RoleGuard.boleh(pelaku?.peran, com.pospintar.app.data.Permission.KASBON_MELEBIHI_BATAS)
                ) {
                    "; olehPeran=${pelaku?.peran?.name}"
                } else {
                    val penyetuju = penyetujuId?.let { port.ambilUser(it) }
                    if (!wewenangKasbon(penyetuju, order.outletId)) {
                        // Lempar agar pelunasan Order + potong stok dari tandaiLunas ikut batal.
                        throw KasbonMelebihiBatas(HasilKasbon.ButuhPersetujuan(totalAktif, sisa, batasKasbon))
                    }
                    "; disetujuiOleh=${penyetuju?.id}"
                }
                catatanBatas += "; totalKasbon=$totalBaru; batas=$batasKasbon"
            }
            port.simpanPiutang(
                com.pospintar.app.data.Piutang(
                    id = idBaru(), outletId = order.outletId, customerId = pelanggan.id, orderId = order.id,
                    nomorStruk = order.nomorStruk, totalTagihan = sisa, sisaHutang = sisa, jatuhTempo = jatuhTempo,
                    dibuatOleh = kasirId, createdAt = t, updatedAt = t,
                )
            )
            val log = AuditLog(
                id = idBaru(), outletId = order.outletId, userId = kasirId, aksi = AksiAudit.KASBON, refId = order.id,
                detail = "struk=${order.nomorStruk}; pelanggan=${pelanggan.id}; jumlah=$sisa$catatanBatas",
                waktu = t, createdAt = t, updatedAt = t,
            )
            port.catatAudit(log)
            port.antrekanSync(PayloadSync.audit(log, t))
        }
        HasilKasbon.Berhasil(sisa)
    }

    /**
     * Split bayar (R48-AC3): catat bagian tunai [porsi] dengan uang diterima [diterima]
     * (kembalian = diterima − porsi), menyisakan bagian non-tunai untuk QRIS/kartu/transfer.
     * Ditolak bila porsi tidak menyisakan tagihan (pakai bayar tunai biasa) atau uang kurang.
     */
    suspend fun bayarTunaiPorsi(orderId: String, kasirId: String, porsi: Long, diterima: Long): HasilBayarSebagian {
        if (!checkout.penjualanBaruDiizinkan()) return HasilBayarSebagian.MasaAktivasiHabis
        return bayarTunaiPorsiTerjaga(orderId, kasirId, porsi, diterima)
    }

    private suspend fun bayarTunaiPorsiTerjaga(orderId: String, kasirId: String, porsi: Long, diterima: Long): HasilBayarSebagian = port.transaksi {
        val order = port.ambilOrder(orderId)
        if (order == null || order.status != StatusOrder.OPEN || order.perluTinjauBayar) return@transaksi HasilBayarSebagian.TidakDitemukan
        if (port.ambilItem(orderId).isEmpty()) return@transaksi HasilBayarSebagian.KeranjangKosong
        val sisa = sisaBayar(orderId)
        if (porsi <= 0 || porsi >= sisa || diterima < porsi) return@transaksi HasilBayarSebagian.JumlahTidakValid
        val t = jam.sekarang()
        val bayar = Payment(
            id = idBaru(), outletId = order.outletId, orderId = order.id, metode = MetodeBayar.CASH,
            jumlah = diterima, kembalian = diterima - porsi, status = StatusBayar.SUCCESS,
            verifikasi = Verifikasi.TUNAI, dibuatOleh = kasirId, createdAt = t, updatedAt = t,
        )
        port.tambahPayment(bayar)
        port.antrekanSync(PayloadSync.payment(bayar, t))
        HasilBayarSebagian.Berhasil(lunas = false, kembalian = diterima - porsi, nomorStruk = null)
    }

    /** Sisa yang belum dibayar: total − Σ Payment SUCCESS yang belum dikembalikan (jumlah − kembalian). */
    suspend fun sisaBayar(orderId: String): Long {
        val order = port.ambilOrder(orderId) ?: return 0
        val dibayar = port.ambilPayment(orderId)
            .filter { it.status == StatusBayar.SUCCESS && it.dikembalikanPada == null }
            .sumOf { it.jumlah - it.kembalian }
        return (order.total - dibayar).coerceAtLeast(0)
    }

    /**
     * Total konfirmasi manual (MANUAL/DEMO) — dasar batas nominal (R39-AC8). B4: dijumlah atas
     * keluarga split [orderId] (induk paling atas lewat splitDariId + semua turunannya), karena
     * split bill membuat sub-bill sebelum dibayar. Order tanpa split = hanya Order itu sendiri.
     */
    suspend fun totalManual(orderId: String): Long =
        keluargaSplit(orderId).sumOf { id ->
            port.ambilPayment(id)
                .filter { it.status == StatusBayar.SUCCESS && (it.verifikasi == Verifikasi.MANUAL || it.verifikasi == Verifikasi.DEMO) }
                .sumOf { it.jumlah - it.kembalian }
        }

    /** [orderId] + induk split paling atas + semua sub-bill turunannya (aman dari siklus). */
    private suspend fun keluargaSplit(orderId: String): Set<String> {
        var akar = orderId
        val naik = mutableSetOf(orderId)
        while (true) {
            val induk = port.ambilOrder(akar)?.splitDariId ?: break
            if (!naik.add(induk)) break
            akar = induk
        }
        val keluarga = linkedSetOf(akar)
        val antre = ArrayDeque(listOf(akar))
        while (antre.isNotEmpty()) {
            for (anak in port.ambilOrderPecahan(antre.removeFirst())) {
                if (keluarga.add(anak.id)) antre.addLast(anak.id)
            }
        }
        return keluarga + orderId
    }

    /** T13.2 — bayar tunai sebagian (split tender). Lunas bila Σ pembayaran ≥ total. */
    suspend fun bayarTunaiSebagian(
        orderId: String,
        kasirId: String,
        jumlah: Long,
        izinkanStokMinus: Boolean,
    ): HasilBayarSebagian {
        if (!checkout.penjualanBaruDiizinkan()) return HasilBayarSebagian.MasaAktivasiHabis
        return bayarTunaiSebagianTerjaga(orderId, kasirId, jumlah, izinkanStokMinus)
    }

    private suspend fun bayarTunaiSebagianTerjaga(
        orderId: String,
        kasirId: String,
        jumlah: Long,
        izinkanStokMinus: Boolean,
    ): HasilBayarSebagian = port.transaksi {
        val order = port.ambilOrder(orderId)
        if (order == null || order.status != StatusOrder.OPEN || order.deletedAt != null || order.perluTinjauBayar) {
            return@transaksi HasilBayarSebagian.TidakDitemukan
        }
        if (port.ambilItem(orderId).isEmpty()) return@transaksi HasilBayarSebagian.KeranjangKosong
        if (jumlah <= 0) return@transaksi HasilBayarSebagian.JumlahTidakValid
        val sisa = sisaBayar(orderId)
        val efektif = minOf(jumlah, sisa)
        val kembalian = jumlah - efektif
        val t = jam.sekarang()
        val bayar = Payment(
            id = idBaru(), outletId = order.outletId, orderId = order.id, metode = MetodeBayar.CASH,
            jumlah = jumlah, kembalian = kembalian, status = StatusBayar.SUCCESS,
            verifikasi = Verifikasi.TUNAI, dibuatOleh = kasirId, createdAt = t, updatedAt = t,
        )
        port.tambahPayment(bayar)
        port.antrekanSync(PayloadSync.payment(bayar, t))
        if (efektif < sisa) return@transaksi HasilBayarSebagian.Berhasil(lunas = false, kembalian, null)
        // A1 (review): kembalian di atas dihitung dari sisa lama. Bila total naik, tandaiLunas
        // memakai kembalian Payment ini dulu untuk menutup kenaikan (transaksi yang sama), supaya
        // kasir tidak menyerahkan kembalian yang ternyata dibutuhkan untuk sisa tagihan.
        val lunas = checkout.tandaiLunas(orderId, kasirId, izinkanStokMinus, tunaiPenutupId = bayar.id)
        val kembalianAkhir = port.ambilPayment(orderId).firstOrNull { it.id == bayar.id }?.kembalian ?: kembalian
        petakanLunasTunai(lunas, kembalianAkhir)
    }

    private fun petakanLunasTunai(lunas: HasilCheckout, kembalian: Long): HasilBayarSebagian = when (lunas) {
        is HasilCheckout.Berhasil -> HasilBayarSebagian.Berhasil(true, kembalian, lunas.nomorStruk)
        // A1: Payment ini tetap tercatat; Order OPEN dengan total baru.
        is HasilCheckout.TotalBerubah -> HasilBayarSebagian.TotalBerubah(lunas.totalBaru, lunas.sisa, lunas.kembalianDipakai)
        is HasilCheckout.StokKurang -> HasilBayarSebagian.StokKurang(lunas.namaProduk, lunas.sisa)
        is HasilCheckout.BahanKurang -> HasilBayarSebagian.BahanKurang(lunas.namaBahan, lunas.namaMenu, lunas.sisa, lunas.satuan)
        HasilCheckout.TanpaShift -> HasilBayarSebagian.TanpaShift
        else -> HasilBayarSebagian.TidakDitemukan
    }

    /**
     * T13A.6–T13A.7 — konfirmasi manual (kartu EDC / transfer / e-wallet / QRIS statis / demo).
     * [gatewayTersedia]: true bila jalur gateway utama bisa dipakai (untuk aturan V11).
     * [demo]: true bila pembayaran berasal dari Mode Demo (verifikasi=DEMO).
     * A2: [demo] hanya sah bila [gatewayTerkonfigurasi] false. Bila gateway terkonfigurasi,
     * permintaan demo untuk QRIS ditolak ([HasilManual.ManualDitolakGatewayTersedia]); untuk
     * metode lain dicatat sebagai MANUAL biasa. Verifikasi.DEMO tidak pernah tercatat saat
     * gateway terkonfigurasi.
     */
    suspend fun konfirmasiManual(
        orderId: String,
        kasirId: String,
        metode: MetodeBayar,
        labelMetode: String?,
        jumlah: Long,
        input: ManualInput,
        penyetujuId: String?,
        gatewayTersedia: Boolean,
        batasManual: Long,
        demo: Boolean = false,
        gatewayOrderId: String? = null,
        izinkanStokMinus: Boolean = false,
    ): HasilManual {
        // Kartu/e-wallet dari Checkout = penjualan baru. QRIS manual hanya untuk QR statis/demo
        // yang SUDAH tampil (uang pelanggan mungkin sudah masuk), jadi tidak dijaga di sini;
        // QR baru tidak dibuat saat masa habis (QrisViewModel + buatPaymentQris).
        if (metode != MetodeBayar.QRIS && !checkout.penjualanBaruDiizinkan()) return HasilManual.MasaAktivasiHabis
        // Dibaca sebelum transaksi database (pengaturan/kunci gateway, bukan tabel Room).
        val demoSah = demo && !gatewayTerkonfigurasi()
        return port.transaksi {
            val order = port.ambilOrder(orderId)
            if (order == null || order.status != StatusOrder.OPEN || order.deletedAt != null || order.perluTinjauBayar) {
                return@transaksi HasilManual.TidakDitemukan
            }
            if (port.ambilItem(orderId).isEmpty()) return@transaksi HasilManual.KeranjangKosong
            if (jumlah <= 0) return@transaksi HasilManual.InputTidakLengkap
            // Validasi form (V10): referensi ≥ 4 karakter, 4 digit angka, alasan dari daftar,
            // "Lainnya" wajib teks.
            val referensi = input.referensi.trim()
            val alasan = input.alasan.trim()
            val alasanLain = input.alasanLain?.trim().orEmpty()
            val lengkap = referensi.length >= 4 &&
                input.empatDigit.length == 4 && input.empatDigit.all { it.isDigit() } &&
                alasan in ALASAN_MANUAL &&
                (alasan != "Lainnya" || alasanLain.isNotEmpty())
            if (!lengkap) return@transaksi HasilManual.InputTidakLengkap
            // A2: QRIS "demo" padahal gateway terkonfigurasi (mis. gagal buat QR gateway) → tolak.
            if (metode == MetodeBayar.QRIS && demo && !demoSah) {
                return@transaksi HasilManual.ManualDitolakGatewayTersedia
            }
            // V11: QRIS gateway tersedia → manual ditolak.
            if (metode == MetodeBayar.QRIS && gatewayTersedia && !demoSah) {
                return@transaksi HasilManual.ManualDitolakGatewayTersedia
            }
            // V12–V15: batas dihitung dari total manual per Order (keluarga split, B4).
            val totalManualBaru = totalManual(orderId) + jumlah
            var disetujuiOleh: String? = null
            if (totalManualBaru > batasManual) {
                val penyetuju = penyetujuId?.let { port.ambilUser(it) }
                val sah = penyetuju != null && penyetuju.aktif && penyetuju.deletedAt == null &&
                    RoleGuard.boleh(penyetuju.peran, com.pospintar.app.data.Permission.KONFIRMASI_MANUAL_BESAR) &&
                    (penyetuju.peran == Peran.MANAGER || penyetuju.peran == Peran.OWNER)
                if (!sah) return@transaksi HasilManual.ButuhPersetujuanManager
                disetujuiOleh = penyetujuId
            }
            val t = jam.sekarang()
            val bayar = Payment(
                id = idBaru(), outletId = order.outletId, orderId = order.id, metode = metode,
                labelMetode = labelMetode, jumlah = jumlah, kembalian = 0,
                referensi = referensi, status = StatusBayar.SUCCESS,
                verifikasi = if (demoSah) Verifikasi.DEMO else Verifikasi.MANUAL,
                gatewayOrderId = gatewayOrderId,
                empatDigitTerakhir = input.empatDigit,
                alasanManual = if (alasan == "Lainnya") alasanLain else alasan,
                disetujuiOleh = disetujuiOleh,
                dibuatOleh = kasirId, createdAt = t, updatedAt = t,
            )
            port.tambahPayment(bayar)
            port.antrekanSync(PayloadSync.payment(bayar, t))
            val orderBaru = order.copy(
                perluCekMutasi = true,
                statusVerifikasi = AturanKonfirmasiQris.gabung(order.statusVerifikasi, StatusVerifikasi.PENDING_VERIFICATION),
                dikonfirmasiPada = t, dikonfirmasiOleh = kasirId,
                updatedAt = t, syncStatus = SyncStatus.PENDING,
            )
            port.simpanOrder(orderBaru)
            port.antrekanSync(PayloadSync.order(orderBaru, t))
            port.catatAudit(
                AuditLog(
                    id = idBaru(), outletId = order.outletId, userId = kasirId,
                    aksi = AksiAudit.KONFIRMASI_MANUAL, refId = order.id,
                    alasan = "$metode ${referensi.take(8)}",
                    waktu = t,
                    createdAt = t,
                    updatedAt = t,
                ),
            )
            if (sisaBayar(orderId) > 0) return@transaksi HasilManual.Berhasil(lunas = false)
            when (val lunas = checkout.tandaiLunas(orderId, kasirId, izinkanStokMinus)) {
                is HasilCheckout.Berhasil -> HasilManual.Berhasil(lunas = true)
                // A1: konfirmasi ini tetap tercatat; Order OPEN dengan total baru.
                is HasilCheckout.TotalBerubah -> HasilManual.TotalBerubah(lunas.totalBaru, lunas.sisa)
                is HasilCheckout.StokKurang -> HasilManual.StokKurang(lunas.namaProduk, lunas.sisa)
                is HasilCheckout.BahanKurang -> HasilManual.BahanKurang(lunas.namaBahan, lunas.namaMenu, lunas.sisa, lunas.satuan)
                HasilCheckout.TanpaShift -> HasilManual.TanpaShift
                else -> HasilManual.Berhasil(lunas = false)
            }
        }
    }

    /**
     * Konfirmasi QRIS statis / Mode Demo yang disederhanakan (bagian 1). QRIS statis tidak punya
     * callback, jadi ini jejak audit + pengecekan visual, bukan penghalang antrean:
     * - [CaraKonfirmasiQris.SUDAH_CEK]: kasir melihat layar bukti bayar pelanggan. Di atas
     *   [ambangChecklist] wajib [KonfirmasiQris.checklistLengkap] (3 poin); sama/di bawahnya satu
     *   tap. Status VERIFIED_MANUAL.
     * - [CaraKonfirmasiQris.VERIFIKASI_NANTI]: transaksi langsung tersimpan (antrean tidak
     *   tertahan), status PENDING_VERIFICATION + perluCekMutasi; dicocokkan di Cek Mutasi.
     * - [CaraKonfirmasiQris.OTOMATIS]: dari notifikasi pembayaran yang cocok dengan tepat satu QR
     *   (tahap lanjutan, opt-in). Status VERIFIED_AUTO.
     * Waktu, kasir (dan shift lewat tandaiLunas) tercatat otomatis; foto bukti opsional.
     * Aturan lain sama dengan [konfirmasiManual]: V11 (gateway tersedia → ditolak), demo hanya sah
     * tanpa gateway, dan total manual di atas [batasManual] tetap butuh PIN Manager/Owner.
     */
    suspend fun konfirmasiQrisStatis(
        orderId: String,
        kasirId: String,
        jumlah: Long,
        input: KonfirmasiQris,
        penyetujuId: String?,
        gatewayTersedia: Boolean,
        batasManual: Long,
        ambangChecklist: Long,
        demo: Boolean = false,
        izinkanStokMinus: Boolean = false,
    ): HasilManual {
        val demoSah = demo && !gatewayTerkonfigurasi()
        return port.transaksi {
            val order = port.ambilOrder(orderId)
            if (order == null || order.status != StatusOrder.OPEN || order.deletedAt != null || order.perluTinjauBayar) {
                return@transaksi HasilManual.TidakDitemukan
            }
            if (port.ambilItem(orderId).isEmpty()) return@transaksi HasilManual.KeranjangKosong
            if (jumlah <= 0) return@transaksi HasilManual.InputTidakLengkap
            // Checklist 3 poin wajib di atas ambang (validasi di domain, bukan hanya tombol UI).
            if (input.cara == CaraKonfirmasiQris.SUDAH_CEK &&
                AturanKonfirmasiQris.perluChecklist(jumlah, ambangChecklist) && !input.checklistLengkap
            ) {
                return@transaksi HasilManual.InputTidakLengkap
            }
            if (demo && !demoSah) return@transaksi HasilManual.ManualDitolakGatewayTersedia
            if (gatewayTersedia && !demoSah) return@transaksi HasilManual.ManualDitolakGatewayTersedia
            val totalManualBaru = totalManual(orderId) + jumlah
            var disetujuiOleh: String? = null
            if (totalManualBaru > batasManual) {
                val penyetuju = penyetujuId?.let { port.ambilUser(it) }
                val sah = penyetuju != null && penyetuju.aktif && penyetuju.deletedAt == null &&
                    RoleGuard.boleh(penyetuju.peran, com.pospintar.app.data.Permission.KONFIRMASI_MANUAL_BESAR) &&
                    (penyetuju.peran == Peran.MANAGER || penyetuju.peran == Peran.OWNER)
                if (!sah) return@transaksi HasilManual.ButuhPersetujuanManager
                disetujuiOleh = penyetujuId
            }
            val t = jam.sekarang()
            val bayar = Payment(
                id = idBaru(), outletId = order.outletId, orderId = order.id, metode = MetodeBayar.QRIS,
                jumlah = jumlah, kembalian = 0, status = StatusBayar.SUCCESS,
                verifikasi = if (demoSah) Verifikasi.DEMO else Verifikasi.MANUAL,
                alasanManual = ALASAN_QRIS_STATIS, disetujuiOleh = disetujuiOleh,
                dibuatOleh = kasirId, createdAt = t, updatedAt = t,
            )
            port.tambahPayment(bayar)
            port.antrekanSync(PayloadSync.payment(bayar, t))
            val statusBaru = when (input.cara) {
                CaraKonfirmasiQris.SUDAH_CEK -> StatusVerifikasi.VERIFIED_MANUAL
                CaraKonfirmasiQris.VERIFIKASI_NANTI -> StatusVerifikasi.PENDING_VERIFICATION
                CaraKonfirmasiQris.OTOMATIS -> StatusVerifikasi.VERIFIED_AUTO
            }
            val status = AturanKonfirmasiQris.gabung(order.statusVerifikasi, statusBaru)
            val foto = input.fotoBukti?.takeIf { NamaFotoBukti.valid(it) } ?: order.fotoBuktiPath
            val orderBaru = order.copy(
                // Pembayaran manual lain (mis. kartu) yang belum dicek tetap ditandai.
                perluCekMutasi = order.perluCekMutasi || status == StatusVerifikasi.PENDING_VERIFICATION,
                statusVerifikasi = status, dikonfirmasiPada = t, dikonfirmasiOleh = kasirId, fotoBuktiPath = foto,
                updatedAt = t, syncStatus = SyncStatus.PENDING,
            )
            port.simpanOrder(orderBaru)
            port.antrekanSync(PayloadSync.order(orderBaru, t))
            val log = AuditLog(
                id = idBaru(), outletId = order.outletId, userId = kasirId,
                aksi = if (input.cara == CaraKonfirmasiQris.OTOMATIS) AksiAudit.VERIFIKASI_OTOMATIS else AksiAudit.KONFIRMASI_MANUAL,
                refId = order.id,
                alasan = "QRIS ${input.cara.name}",
                detail = listOfNotNull(
                    "jumlah=$jumlah",
                    "checklist=${input.checklistLengkap}",
                    if (foto != null) "foto=ada" else null,
                    input.sumberOtomatis?.let { "sumber=$it" },
                ).joinToString("; "),
                waktu = t, createdAt = t, updatedAt = t,
            )
            port.catatAudit(log)
            port.antrekanSync(PayloadSync.audit(log, t))
            if (sisaBayar(orderId) > 0) return@transaksi HasilManual.Berhasil(lunas = false)
            when (val lunas = checkout.tandaiLunas(orderId, kasirId, izinkanStokMinus)) {
                is HasilCheckout.Berhasil -> HasilManual.Berhasil(lunas = true)
                is HasilCheckout.TotalBerubah -> HasilManual.TotalBerubah(lunas.totalBaru, lunas.sisa)
                is HasilCheckout.StokKurang -> HasilManual.StokKurang(lunas.namaProduk, lunas.sisa)
                is HasilCheckout.BahanKurang -> HasilManual.BahanKurang(lunas.namaBahan, lunas.namaMenu, lunas.sisa, lunas.satuan)
                HasilCheckout.TanpaShift -> HasilManual.TanpaShift
                else -> HasilManual.Berhasil(lunas = false)
            }
        }
    }

    /**
     * Boleh [userId] mencocokkan Order ini dengan mutasi? Owner/Manager ([Permission.TANDAI_CEK_MUTASI]):
     * semua konfirmasi manual. Kasir ([Permission.REKONSILIASI_QRIS]): hanya bila semua pembayaran
     * manual Order itu QRIS, dan hanya hasil "cocok" (SUDAH_DICEK): "tidak ditemukan" butuh
     * Owner/Manager agar kasir tidak bisa menghapus sendiri transaksinya dari daftar periksa.
     * Pengguna harus aktif dan berada di outlet Order (Owner boleh semua).
     */
    private suspend fun bolehRekonsiliasi(userId: String, order: com.pospintar.app.data.Order, hasil: HasilCekMutasi): Boolean {
        val u = port.ambilUser(userId) ?: return false
        if (!u.aktif || u.deletedAt != null) return false
        if (u.peran != Peran.OWNER && u.outletId != null && u.outletId != order.outletId) return false
        if (RoleGuard.boleh(u.peran, com.pospintar.app.data.Permission.TANDAI_CEK_MUTASI)) return true
        if (!RoleGuard.boleh(u.peran, com.pospintar.app.data.Permission.REKONSILIASI_QRIS)) return false
        if (hasil != HasilCekMutasi.SUDAH_DICEK) return false
        val manual = port.ambilPayment(order.id)
            .filter { it.status == StatusBayar.SUCCESS && (it.verifikasi == Verifikasi.MANUAL || it.verifikasi == Verifikasi.DEMO) }
        return manual.isNotEmpty() && manual.all { it.metode == MetodeBayar.QRIS }
    }

    /**
     * Konfirmasi banyak sekaligus di Cek Mutasi (bulk confirm). Setiap Order diperiksa sendiri
     * (wewenang + status) dan dicatat di AuditLog; hasil = jumlah Order yang berhasil ditandai.
     */
    suspend fun tandaiCekMutasiBanyak(orderIds: Collection<String>, userId: String, hasil: HasilCekMutasi): Int {
        var berhasil = 0
        for (id in orderIds.distinct()) if (tandaiCekMutasi(id, userId, hasil)) berhasil++
        return berhasil
    }

    /**
     * Deteksi otomatis (tahap lanjutan): transaksi "Verifikasi nanti" yang cocok dengan tepat satu
     * notifikasi pembayaran → VERIFIED_AUTO. Hanya bila semua pembayaran manual Order itu QRIS;
     * selain itu dibiarkan untuk dicek manual. [sumber] = nama paket aplikasi pengirim notifikasi
     * (untuk jejak audit; isi notifikasi tidak disimpan).
     */
    suspend fun verifikasiOtomatis(orderId: String, nominal: Long, sumber: String): Boolean = port.transaksi {
        val order = port.ambilOrder(orderId) ?: return@transaksi false
        if (!order.perluCekMutasi || order.deletedAt != null) return@transaksi false
        if (!AturanKonfirmasiQris.bolehTransisi(order.statusVerifikasi, StatusVerifikasi.VERIFIED_AUTO)) return@transaksi false
        val manual = port.ambilPayment(orderId)
            .filter { it.status == StatusBayar.SUCCESS && (it.verifikasi == Verifikasi.MANUAL || it.verifikasi == Verifikasi.DEMO) }
        if (manual.isEmpty() || manual.any { it.metode != MetodeBayar.QRIS }) return@transaksi false
        if (manual.sumOf { it.jumlah - it.kembalian } != nominal) return@transaksi false
        val t = jam.sekarang()
        val baru = order.copy(
            perluCekMutasi = false, statusVerifikasi = StatusVerifikasi.VERIFIED_AUTO, direkonsiliasiPada = t,
            updatedAt = t, syncStatus = SyncStatus.PENDING,
        )
        port.simpanOrder(baru)
        port.antrekanSync(PayloadSync.order(baru, t))
        val log = AuditLog(
            id = idBaru(), outletId = order.outletId, userId = order.dikonfirmasiOleh ?: "sistem",
            aksi = AksiAudit.VERIFIKASI_OTOMATIS, refId = orderId, alasan = "notifikasi", detail = "jumlah=$nominal; sumber=${sumber.take(80)}",
            waktu = t, createdAt = t, updatedAt = t,
        )
        port.catatAudit(log)
        port.antrekanSync(PayloadSync.audit(log, t))
        true
    }

    /**
     * Tandai hasil cek mutasi (T13A.9, R39-AC11): Owner/Manager menandai pembayaran manual
     * sudah dicek di mutasi / tidak ditemukan; kasir boleh untuk Order yang hanya berisi QRIS
     * ([bolehRekonsiliasi]). Payment dicatat pemeriksa + waktu + hasil, flag perluCekMutasi pada
     * Order dihapus, [com.pospintar.app.data.Order.direkonsiliasiPada] diisi (dasar retensi foto).
     * SUDAH_DICEK → VERIFIED_MANUAL; TIDAK_DITEMUKAN → status tetap PENDING_VERIFICATION (sudah
     * ditinjau, uang tidak ditemukan; jejaknya di Payment.hasilCekMutasi + AuditLog).
     */
    suspend fun tandaiCekMutasi(orderId: String, userId: String, hasil: HasilCekMutasi): Boolean =
        port.transaksi {
            val order = port.ambilOrder(orderId) ?: return@transaksi false
            if (!order.perluCekMutasi) return@transaksi false
            if (!bolehRekonsiliasi(userId, order, hasil)) return@transaksi false
            val t = jam.sekarang()
            for (payment in port.ambilPayment(orderId)) {
                if (payment.status != StatusBayar.SUCCESS) continue
                if (payment.verifikasi != Verifikasi.MANUAL && payment.verifikasi != Verifikasi.DEMO) continue
                val baru = payment.copy(
                    dicekMutasiOleh = userId, dicekMutasiPada = t, hasilCekMutasi = hasil,
                    updatedAt = t, syncStatus = SyncStatus.PENDING,
                )
                port.simpanPayment(baru)
                port.antrekanSync(PayloadSync.payment(baru, t))
            }
            val statusBaru = if (hasil == HasilCekMutasi.SUDAH_DICEK &&
                AturanKonfirmasiQris.bolehTransisi(order.statusVerifikasi, StatusVerifikasi.VERIFIED_MANUAL)
            ) {
                StatusVerifikasi.VERIFIED_MANUAL
            } else {
                order.statusVerifikasi ?: StatusVerifikasi.PENDING_VERIFICATION
            }
            val orderBaru = order.copy(
                perluCekMutasi = false, statusVerifikasi = statusBaru, direkonsiliasiPada = t,
                updatedAt = t, syncStatus = SyncStatus.PENDING,
            )
            port.simpanOrder(orderBaru)
            port.antrekanSync(PayloadSync.order(orderBaru, t))
            port.catatAudit(
                AuditLog(
                    id = idBaru(), outletId = order.outletId, userId = userId,
                    aksi = AksiAudit.CEK_MUTASI, refId = orderId,
                    alasan = hasil.name,
                    waktu = t,
                    createdAt = t,
                    updatedAt = t,
                ),
            )
            true
        }

    /**
     * Rekonsiliasi otomatis (T13A.10, R39-AC12): pembayaran manual yang punya gatewayOrderId
     * dicek ke gateway saat kembali online. Bila gateway SUCCESS (nominal cocok), verifikasi
     * berubah MANUAL → GATEWAY dan flag perluCekMutasi pada Order dihapus.
     *
     * L-11: panggilan jaringan ke gateway dilakukan DI LUAR transaksi database, supaya transaksi
     * tulis lain (checkout kasir) tidak tertahan selama gateway lambat. Data dibaca ulang dan
     * diperiksa lagi di dalam transaksi sebelum diubah.
     */
    suspend fun rekonsiliasiManual(paymentId: String, gateway: com.pospintar.app.payment.PaymentGateway): Boolean {
        val awal = port.ambilPaymentById(paymentId) ?: return false
        if (awal.status != StatusBayar.SUCCESS || awal.verifikasi != Verifikasi.MANUAL) return false
        val gatewayOrderId = awal.gatewayOrderId ?: return false
        val hasil = gateway.cekStatus(gatewayOrderId)
        if (hasil !is com.pospintar.app.payment.HasilCekStatus.Status) return false
        if (hasil.status != com.pospintar.app.payment.StatusGateway.SUCCESS) return false
        return port.transaksi {
            val payment = port.ambilPaymentById(paymentId) ?: return@transaksi false
            if (payment.status != StatusBayar.SUCCESS || payment.verifikasi != Verifikasi.MANUAL) return@transaksi false
            if (payment.gatewayOrderId != gatewayOrderId) return@transaksi false
            // A3: nominal gateway wajib ada dan sama persis.
            if (hasil.jumlah == null || hasil.jumlah != payment.jumlah) return@transaksi false
            val t = jam.sekarang()
            val baru = payment.copy(verifikasi = Verifikasi.GATEWAY, updatedAt = t, syncStatus = SyncStatus.PENDING)
            port.simpanPayment(baru)
            port.antrekanSync(PayloadSync.payment(baru, t))
            val order = port.ambilOrder(payment.orderId)
            if (order != null && order.perluCekMutasi) {
                val orderBaru = order.copy(
                    perluCekMutasi = false, statusVerifikasi = StatusVerifikasi.VERIFIED_AUTO, direkonsiliasiPada = t,
                    updatedAt = t, syncStatus = SyncStatus.PENDING,
                )
                port.simpanOrder(orderBaru)
                port.antrekanSync(PayloadSync.order(orderBaru, t))
            }
            port.catatAudit(
                AuditLog(
                    id = idBaru(), outletId = payment.outletId, userId = payment.dibuatOleh ?: "sistem",
                    aksi = AksiAudit.CEK_MUTASI, refId = payment.orderId,
                    alasan = "rekonsiliasi otomatis: MANUAL → GATEWAY",
                    waktu = t,
                    createdAt = t,
                    updatedAt = t,
                ),
            )
            true
        }
    }

    /**
     * Terapkan hasil gateway ke satu Payment PENDING (dipakai PaymentVerifier, T13A.4).
     * SUCCESS hanya bila jumlah gateway cocok persis dengan Payment (V5); bila tidak cocok,
     * Payment tetap PENDING + AuditLog NOMINAL_TIDAK_COCOK, dan Order tidak lunas.
     *
     * Uang yang sudah dikonfirmasi gateway selalu dicatat SUCCESS (uangnya nyata). Bila penjualan
     * tidak bisa diselesaikan (stok/bahan kurang, tanpa shift) — H-03 — atau pembayaran ini
     * ternyata ganda (order sudah lunas/batal atau sudah tertutup penuh) — M-08 — Order ditandai
     * [Order.perluTinjauBayar] + AuditLog, agar Owner/Manager memutuskan: lanjutkan penjualan atau
     * kembalikan uang. Mengembalikan true hanya bila Order kini lunas atau pembayaran sebagian sah.
     *
     * A1: bila total dihitung ulang saat lunas ternyata naik ([HasilCheckout.TotalBerubah]), uang
     * gateway tetap SUCCESS (nyata) dan Order tetap OPEN dengan total baru, TANPA perluTinjauBayar
     * (tanda itu memblokir semua pembayaran lanjutan), agar kasir bisa menagih sisanya. Hasilnya
     * true (pembayaran sebagian sah), sama seperti cabang `sisaBayar > 0` di bawah. Pemanggil
     * wajib mengecek status Order sebelum menganggap transaksi lunas.
     */
    suspend fun terapkanHasilGateway(
        paymentId: String,
        status: com.pospintar.app.payment.StatusGateway,
        jumlahGateway: Long?,
        kasirId: String,
        izinkanStokMinus: Boolean,
    ): Boolean = port.transaksi {
        val payment = port.ambilPaymentById(paymentId) ?: return@transaksi false
        if (payment.status != StatusBayar.PENDING) return@transaksi false
        val t = jam.sekarang()
        when (status) {
            com.pospintar.app.payment.StatusGateway.SUCCESS -> {
                // A3: nominal kosong/tidak terbaca dari gateway = belum terverifikasi, bukan cocok.
                if (jumlahGateway == null || jumlahGateway != payment.jumlah) {
                    port.catatAudit(
                        AuditLog(
                            id = idBaru(), outletId = payment.outletId, userId = kasirId,
                            aksi = AksiAudit.NOMINAL_TIDAK_COCOK, refId = payment.orderId,
                            alasan = if (jumlahGateway == null) {
                                "gateway tanpa nominal, tagihan ${payment.jumlah}"
                            } else {
                                "gateway ${jumlahGateway}, tagihan ${payment.jumlah}"
                            },
                            waktu = t,
                            createdAt = t,
                            updatedAt = t,
                        ),
                    )
                    return@transaksi false
                }
                val order = port.ambilOrder(payment.orderId)
                // M-08: order sudah tidak terbuka, atau tagihannya sudah tertutup pembayaran lain.
                val ganda = order == null || order.deletedAt != null || order.status != StatusOrder.OPEN ||
                    sisaBayar(payment.orderId) <= 0
                val sukses = payment.copy(
                    status = StatusBayar.SUCCESS, verifikasi = Verifikasi.GATEWAY,
                    updatedAt = t, syncStatus = SyncStatus.PENDING,
                )
                port.simpanPayment(sukses)
                port.antrekanSync(PayloadSync.payment(sukses, t))
                if (ganda) {
                    tandaiPerluTinjau(
                        payment, kasirId, AksiAudit.PEMBAYARAN_GANDA, AlasanTinjauBayar.PEMBAYARAN_GANDA,
                        "payment=${payment.id}; jumlah=${payment.jumlah}; statusOrder=${order?.status}", t,
                    )
                    return@transaksi false
                }
                // Gateway = dipastikan otomatis. Pembayaran manual lain yang belum dicek tetap menang.
                port.ambilOrder(payment.orderId)?.let { o ->
                    val st = AturanKonfirmasiQris.gabung(o.statusVerifikasi, StatusVerifikasi.VERIFIED_AUTO)
                    if (st != o.statusVerifikasi) {
                        val ob = o.copy(statusVerifikasi = st, updatedAt = t, syncStatus = SyncStatus.PENDING)
                        port.simpanOrder(ob)
                        port.antrekanSync(PayloadSync.order(ob, t))
                    }
                }
                if (sisaBayar(payment.orderId) > 0) return@transaksi true
                val alasan = when (val h = checkout.tandaiLunas(payment.orderId, kasirId, izinkanStokMinus)) {
                    is HasilCheckout.Berhasil -> return@transaksi true
                    is HasilCheckout.TotalBerubah -> return@transaksi true
                    is HasilCheckout.StokKurang -> AlasanTinjauBayar.STOK_KURANG to "produk=${h.namaProduk}; sisa=${h.sisa}"
                    is HasilCheckout.BahanKurang -> AlasanTinjauBayar.BAHAN_KURANG to "bahan=${h.namaBahan}; menu=${h.namaMenu}"
                    HasilCheckout.TanpaShift -> AlasanTinjauBayar.TANPA_SHIFT to "kasir=$kasirId"
                    else -> AlasanTinjauBayar.LAINNYA to h.toString().take(80)
                }
                // H-03: uang sudah masuk tetapi penjualan belum selesai → tinjauan, bukan diam.
                tandaiPerluTinjau(
                    payment, kasirId, AksiAudit.BAYAR_PERLU_TINJAU, alasan.first,
                    "payment=${payment.id}; jumlah=${payment.jumlah}; ${alasan.second}", t,
                )
                false
            }
            com.pospintar.app.payment.StatusGateway.FAILED -> {
                val gagal = payment.copy(status = StatusBayar.FAILED, updatedAt = t, syncStatus = SyncStatus.PENDING)
                port.simpanPayment(gagal)
                port.antrekanSync(PayloadSync.payment(gagal, t))
                true
            }
            com.pospintar.app.payment.StatusGateway.EXPIRED -> {
                val kedaluwarsa = payment.copy(status = StatusBayar.EXPIRED, updatedAt = t, syncStatus = SyncStatus.PENDING)
                port.simpanPayment(kedaluwarsa)
                port.antrekanSync(PayloadSync.payment(kedaluwarsa, t))
                true
            }
            com.pospintar.app.payment.StatusGateway.PENDING -> false
        }
    }
    /** Tandai Order perlu ditinjau + AuditLog (ikut sync). Order tidak ada → audit saja. */
    private suspend fun tandaiPerluTinjau(
        payment: Payment,
        userId: String,
        aksi: String,
        alasan: String,
        detail: String,
        t: Long,
    ) {
        port.ambilOrder(payment.orderId)?.let { o ->
            val baru = o.copy(perluTinjauBayar = true, alasanTinjauBayar = alasan, updatedAt = t, syncStatus = SyncStatus.PENDING)
            port.simpanOrder(baru)
            port.antrekanSync(PayloadSync.order(baru, t))
        }
        val log = AuditLog(
            id = idBaru(), outletId = payment.outletId, userId = userId, aksi = aksi, refId = payment.orderId,
            alasan = alasan, detail = detail, waktu = t, createdAt = t, updatedAt = t,
        )
        port.catatAudit(log)
        port.antrekanSync(PayloadSync.audit(log, t))
    }

    /**
     * Owner/Manager aktif yang boleh mengizinkan kasbon di atas batas untuk [outletId]
     * (Manager wajib outlet yang sama; Owner tanpa outlet atau outlet yang sama). PIN kasir ditolak.
     */
    private fun wewenangKasbon(u: com.pospintar.app.data.User?, outletId: String): Boolean {
        if (u == null || !u.aktif || u.deletedAt != null || !RoleGuard.bolehMenyetujui(u.peran)) return false
        return when (u.peran) {
            Peran.OWNER -> u.outletId == null || u.outletId == outletId
            Peran.MANAGER -> u.outletId == outletId
            else -> false
        }
    }

    /** Owner/Manager aktif di outlet Order (Owner boleh semua outlet). Identitas dibaca ulang dari DB. */
    private suspend fun peninjauSah(pelakuId: String, outletId: String): Boolean {
        val u = port.ambilUser(pelakuId) ?: return false
        if (!u.aktif || u.deletedAt != null) return false
        if (!RoleGuard.boleh(u.peran, com.pospintar.app.data.Permission.TANDAI_CEK_MUTASI)) return false
        return when (u.peran) {
            Peran.OWNER -> u.outletId == null || u.outletId == outletId
            Peran.MANAGER -> u.outletId == outletId
            else -> false
        }
    }

    /**
     * Tinjauan "Lanjutkan penjualan" (H-03, opsi B): uang sudah diterima, Owner/Manager
     * menyetujui barang diserahkan. Order dilunasi atas nama peninjau dengan stok boleh minus
     * (disetujui peninjau, tercatat di AuditLog). Bila barang diganti, pakai Tukar Barang di struk.
     * A1: bila total dihitung ulang naik sehingga uang yang diterima kurang, hasilnya
     * [HasilTinjauBayar.TidakBisaDilanjutkan] (menjual dalam keadaan kurang bayar butuh keputusan
     * pemilik; tidak ada perubahan kebijakan di sini). Order tetap OPEN + bertanda tinjauan.
     */
    suspend fun lanjutkanPenjualanTinjauan(orderId: String, pelakuId: String): HasilTinjauBayar = port.transaksi {
        val order = port.ambilOrder(orderId)
        if (order == null || order.deletedAt != null || !order.perluTinjauBayar) return@transaksi HasilTinjauBayar.TidakDitemukan
        if (!peninjauSah(pelakuId, order.outletId)) return@transaksi HasilTinjauBayar.TanpaWewenang
        if (order.status != StatusOrder.OPEN) return@transaksi HasilTinjauBayar.TidakBisaDilanjutkan
        if (sisaBayar(orderId) > 0) return@transaksi HasilTinjauBayar.TidakBisaDilanjutkan
        val t = jam.sekarang()
        when (val h = checkout.tandaiLunas(orderId, pelakuId, izinkanStokMinus = true)) {
            is HasilCheckout.Berhasil -> {
                val lunas = port.ambilOrder(orderId)!!.copy(
                    perluTinjauBayar = false, alasanTinjauBayar = null, updatedAt = t, syncStatus = SyncStatus.PENDING,
                )
                port.simpanOrder(lunas)
                port.antrekanSync(PayloadSync.order(lunas, t))
                val log = AuditLog(
                    id = idBaru(), outletId = order.outletId, userId = pelakuId, aksi = AksiAudit.TINJAU_BAYAR_LANJUT,
                    refId = orderId, alasan = order.alasanTinjauBayar, detail = "struk=${h.nomorStruk}",
                    waktu = t, createdAt = t, updatedAt = t,
                )
                port.catatAudit(log)
                port.antrekanSync(PayloadSync.audit(log, t))
                HasilTinjauBayar.Lunas(h.nomorStruk)
            }
            // Order tetap OPEN + bertanda tinjauan (tidak masuk keranjang aktif).
            HasilCheckout.TanpaShift -> HasilTinjauBayar.TanpaShift
            // A1: total naik, uang diterima kurang → tidak dilanjutkan (keputusan pemilik).
            is HasilCheckout.TotalBerubah -> HasilTinjauBayar.TidakBisaDilanjutkan
            else -> HasilTinjauBayar.TidakBisaDilanjutkan
        }
    }

    /**
     * Tinjauan "Uang sudah dikembalikan" (H-03 opsi B, M-08). Pengembalian uang dilakukan di
     * luar aplikasi (dashboard gateway / transfer); aplikasi hanya mencatatnya:
     * - Order masih OPEN (penjualan batal): semua Payment SUCCESS ditandai dikembalikan, Order VOID.
     *   Stok tidak berubah karena belum pernah dipotong.
     * - Order sudah lunas/batal (pembayaran ganda): Payment gateway terbaru yang berlebih ditandai
     *   dikembalikan; Order tetap seperti semula.
     * Payment dikembalikan tidak dihitung lagi di sisa bayar, ringkasan shift, dan arus kas.
     */
    suspend fun catatUangDikembalikanTinjauan(orderId: String, pelakuId: String): HasilTinjauBayar = port.transaksi {
        val order = port.ambilOrder(orderId)
        if (order == null || order.deletedAt != null || !order.perluTinjauBayar) return@transaksi HasilTinjauBayar.TidakDitemukan
        if (!peninjauSah(pelakuId, order.outletId)) return@transaksi HasilTinjauBayar.TanpaWewenang
        val t = jam.sekarang()
        val aktif = port.ambilPayment(orderId).filter { it.status == StatusBayar.SUCCESS && it.dikembalikanPada == null }
        val dikembalikan = if (order.status == StatusOrder.OPEN) {
            aktif
        } else {
            var lebih = aktif.sumOf { it.jumlah - it.kembalian } - (if (order.status == StatusOrder.PAID) order.total else 0L)
            val pilih = mutableListOf<Payment>()
            for (p in aktif.filter { it.verifikasi == Verifikasi.GATEWAY }.sortedByDescending { it.updatedAt }) {
                if (lebih <= 0) break
                pilih += p
                lebih -= p.jumlah - p.kembalian
            }
            pilih
        }
        for (p in dikembalikan) {
            val baru = p.copy(dikembalikanPada = t, dikembalikanOleh = pelakuId, updatedAt = t, syncStatus = SyncStatus.PENDING)
            port.simpanPayment(baru)
            port.antrekanSync(PayloadSync.payment(baru, t))
        }
        val orderBaru = if (order.status == StatusOrder.OPEN) {
            order.copy(
                status = StatusOrder.VOID, alasanVoid = "Uang dikembalikan (tinjauan pembayaran)",
                perluTinjauBayar = false, updatedAt = t, syncStatus = SyncStatus.PENDING,
            )
        } else {
            order.copy(perluTinjauBayar = false, updatedAt = t, syncStatus = SyncStatus.PENDING)
        }
        port.simpanOrder(orderBaru)
        port.antrekanSync(PayloadSync.order(orderBaru, t))
        val log = AuditLog(
            id = idBaru(), outletId = order.outletId, userId = pelakuId, aksi = AksiAudit.TINJAU_BAYAR_KEMBALI,
            refId = orderId, alasan = order.alasanTinjauBayar,
            detail = "payment=${dikembalikan.joinToString(",") { it.id }}; jumlah=${dikembalikan.sumOf { it.jumlah - it.kembalian }}",
            waktu = t, createdAt = t, updatedAt = t,
        )
        port.catatAudit(log)
        port.antrekanSync(PayloadSync.audit(log, t))
        HasilTinjauBayar.Dikembalikan
    }
}
