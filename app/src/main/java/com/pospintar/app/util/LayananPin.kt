package com.pospintar.app.util

/** Hasil verifikasi PIN atau kode dengan penguncian. */
sealed interface HasilVerifikasi {
    data object Cocok : HasilVerifikasi
    /** [sisaPercobaan] = 0 berarti kegagalan berikutnya langsung mengunci lagi. */
    data class Salah(val sisaPercobaan: Int) : HasilVerifikasi
    data class Terkunci(val sisaMs: Long) : HasilVerifikasi
    /** Pengguna belum punya PIN / Owner belum punya kode. */
    data object BelumAda : HasilVerifikasi
    /** Isian kode tidak berbentuk kode pemulihan (tidak dihitung sebagai percobaan). */
    data object FormatSalah : HasilVerifikasi
}

/**
 * Verifikasi PIN per pengguna dengan penguncian (T5.1, T5.4). Murni JVM agar dapat diuji unit.
 *
 * Penghitung kegagalan disimpan per pengguna di [KredensialStore] sehingga menutup aplikasi
 * tidak mereset kunci. Fungsi berjalan lambat (PBKDF2): panggil dari luar main thread.
 */
class LayananPin(
    private val kredensial: KredensialStore,
    private val hasher: PinHasher,
    private val jam: Jam = Jam.SISTEM,
    private val kebijakan: KebijakanKunci = KebijakanKunci.PIN,
) {
    fun sisaKunciMs(userId: String): Long = kebijakan.sisaMs(kredensial.ambilKunciPin(userId), jam.sekarang())

    @Synchronized
    fun verifikasi(userId: String, pin: CharArray): HasilVerifikasi {
        val sekarang = jam.sekarang()
        val status = kredensial.ambilKunciPin(userId)
        val sisa = kebijakan.sisaMs(status, sekarang)
        if (sisa > 0) return HasilVerifikasi.Terkunci(sisa)
        val hash = kredensial.ambilHashPin(userId) ?: return HasilVerifikasi.BelumAda
        if (hasher.cocok(pin, hash)) {
            kredensial.simpanKunciPin(userId, StatusKunci.AWAL)
            return HasilVerifikasi.Cocok
        }
        val baru = kebijakan.catatGagal(status, sekarang)
        kredensial.simpanKunciPin(userId, baru)
        val sisaBaru = kebijakan.sisaMs(baru, sekarang)
        return if (sisaBaru > 0) HasilVerifikasi.Terkunci(sisaBaru) else HasilVerifikasi.Salah(kebijakan.sisaPercobaan(baru))
    }

    /** Simpan PIN baru (sudah divalidasi pemanggil) dan reset penguncian. */
    fun simpanPin(userId: String, pin: CharArray) {
        require(Pbkdf2PinHasher.formatValid(pin)) { "PIN harus 6 digit" }
        kredensial.simpanHashPin(userId, hasher.hash(pin))
        kredensial.simpanKunciPin(userId, StatusKunci.AWAL)
    }

    fun resetPenguncian(userId: String) = kredensial.simpanKunciPin(userId, StatusKunci.AWAL)

    companion object {
        /** PIN demo/urutan sederhana yang dipublikasikan; tidak boleh dipakai sebagai PIN baru (R41-AC4). */
        private val PIN_DILARANG = listOf("123456", "654321", "000000", "111111")

        /** PIN baru: tepat 6 digit dan bukan urutan sederhana seperti 123456. */
        fun pinBaruValid(pin: CharArray): Boolean =
            Pbkdf2PinHasher.formatValid(pin) && PIN_DILARANG.none { it.toCharArray().contentEquals(pin) }
    }
}

/**
 * Kode pemulihan PIN Owner (T5A.2, T5A.5, T5A.6). Murni JVM.
 *
 * - Hanya hash PBKDF2 (salt 16 byte, ≥ 100.000 iterasi lewat [Pbkdf2PinHasher]) yang disimpan.
 * - Membuat kode baru langsung menimpa hash lama sehingga kode lama tidak berlaku.
 * - 5 kali salah mengunci fitur 5 menit, lalu berlipat ganda sampai 24 jam; penghitung persisten.
 */
class LayananKodePemulihan(
    private val kredensial: KredensialStore,
    private val hasher: PinHasher,
    private val generator: RecoveryCodeGenerator = RecoveryCodeGenerator(),
    private val jam: Jam = Jam.SISTEM,
    private val kebijakan: KebijakanKunci = KebijakanKunci.KODE_PEMULIHAN,
) {
    fun ada(ownerId: String): Boolean = kredensial.adaKode(ownerId)

    fun sisaKunciMs(): Long = kebijakan.sisaMs(kredensial.ambilKunciKode(), jam.sekarang())

    /** Kode baru untuk [ownerId]; kode lama langsung tidak berlaku. Pemanggil wajib menghapus array. */
    @Synchronized
    fun buatBaru(ownerId: String): CharArray {
        val kode = generator.buat()
        kredensial.simpanHashKode(ownerId, hasher.hash(kode))
        return kode
    }

    @Synchronized
    fun verifikasi(ownerId: String, isian: CharSequence): HasilVerifikasi {
        val sekarang = jam.sekarang()
        val status = kredensial.ambilKunciKode()
        val sisa = kebijakan.sisaMs(status, sekarang)
        if (sisa > 0) return HasilVerifikasi.Terkunci(sisa)
        val kode = RecoveryCodeGenerator.normalisasi(isian) ?: return HasilVerifikasi.FormatSalah
        try {
            val hash = kredensial.ambilHashKode(ownerId)
            // Owner tanpa kode dihitung sebagai percobaan salah agar tidak ada jalan pintas menebak.
            if (hash != null && hasher.cocok(kode, hash)) {
                kredensial.simpanKunciKode(StatusKunci.AWAL)
                return HasilVerifikasi.Cocok
            }
        } finally {
            kode.fill('\u0000')
        }
        val baru = kebijakan.catatGagal(status, sekarang)
        kredensial.simpanKunciKode(baru)
        val sisaBaru = kebijakan.sisaMs(baru, sekarang)
        return if (sisaBaru > 0) HasilVerifikasi.Terkunci(sisaBaru) else HasilVerifikasi.Salah(kebijakan.sisaPercobaan(baru))
    }

    /**
     * Pakai kode (sekali pakai, R41-AC6): bila cocok, kode lama diganti kode baru yang dikembalikan
     * untuk ditampilkan. null bila tidak cocok. [aksi] dijalankan setelah kode cocok dan sebelum
     * kode baru dibuat (contoh menyimpan PIN baru); bila [aksi] gagal, kode lama tetap berlaku.
     */
    @Synchronized
    fun pakai(ownerId: String, isian: CharSequence, aksi: () -> Unit): Pair<HasilVerifikasi, CharArray?> {
        val hasil = verifikasi(ownerId, isian)
        if (hasil != HasilVerifikasi.Cocok) return hasil to null
        aksi()
        return hasil to buatBaru(ownerId)
    }
}
