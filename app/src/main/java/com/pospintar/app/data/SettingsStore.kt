package com.pospintar.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.pospintar.app.backup.AlasanGagalOtomatis
import com.pospintar.app.backup.AturanPengingat
import com.pospintar.app.backup.StatusBackupOtomatis
import com.pospintar.app.util.Aktivasi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStorePengaturan: DataStore<Preferences> by preferencesDataStore(name = "pengaturan")

/**
 * Pengaturan non-sensitif di DataStore Preferences (R33-AC3, T2.6).
 * Data sensitif (PIN, token, key, kunci DB) TIDAK boleh disimpan di sini; pakai SecureStore.
 *
 * [mode] adalah salinan mode outlet aktif agar layar utama dapat dipilih tanpa query DB saat start.
 * Sumber kebenaran mode tetap kolom `Outlet.mode` (R4-AC1); keduanya diubah bersama oleh
 * `OutletRepository.gantiMode`.
 */
class SettingsStore(private val dataStore: DataStore<Preferences>) {

    constructor(context: Context) : this(context.applicationContext.dataStorePengaturan)

    val onboardingSelesai: Flow<Boolean> = dataStore.data.map { it[ONBOARDING_SELESAI] ?: false }
    val outletAktifId: Flow<String?> = dataStore.data.map { it[OUTLET_AKTIF] }
    val mode: Flow<ModeUsaha> = dataStore.data.map { p ->
        p[MODE]?.let { nama -> ModeUsaha.entries.firstOrNull { it.name == nama } } ?: ModeUsaha.RETAIL
    }
    val timeoutSesiMenit: Flow<Int> = dataStore.data.map { it[TIMEOUT_SESI] ?: TIMEOUT_SESI_DEFAULT }

    /**
     * "Izinkan stok minus" (R7-AC4, T8.3). Default mati: penambahan qty melebihi stok ditolak.
     */
    val izinkanStokMinus: Flow<Boolean> = dataStore.data.map { it[IZINKAN_STOK_MINUS] ?: false }

    suspend fun setIzinkanStokMinus(izinkan: Boolean) {
        dataStore.edit { it[IZINKAN_STOK_MINUS] = izinkan }
    }

    /**
     * Tema gelap (default MATI = putih/terang). Tidak mengikuti sistem HP: walau
     * sistem HP gelap, aplikasi tetap terang sampai pengguna mengaktifkan saklar ini.
     */
    val temaGelap: Flow<Boolean> = dataStore.data.map { it[TEMA_GELAP] ?: false }

    suspend fun setTemaGelap(aktif: Boolean) {
        dataStore.edit { it[TEMA_GELAP] = aktif }
    }

    /**
     * Kode aktivasi (hanya flavor prod). Status aktif + Device ID yang dipakai saat
     * aktivasi; bila data aplikasi dihapus, aktivasi diulang dengan kode yang sama
     * karena Device ID tidak berubah. `resetSemua()` (mulai dari kosong) ikut
     * menghapus status ini, jadi HP itu harus aktivasi ulang.
     */
    val aktivasiSelesai: Flow<Boolean> = dataStore.data.map { it[AKTIVASI_SELESAI] ?: false }
    val aktivasiDeviceId: Flow<String?> = dataStore.data.map { it[AKTIVASI_DEVICE_ID] }

    /**
     * Data masa berlaku aktivasi, dibaca sekaligus supaya konsisten.
     * HP yang aktif sebelum ada masa berlaku tidak punya kunci `aktivasi_berlaku_sampai`,
     * jadi [berlakuSampaiHari] null = SELAMANYA. Kode v2 selamanya disimpan sebagai 0 dan
     * juga dibaca sebagai null.
     */
    data class DataMasaAktivasi(
        val selesai: Boolean,
        val deviceId: String?,
        val terbitHari: Long?,
        val berlakuSampaiHari: Long?,
        val waktuTertinggiMs: Long?,
    )

    val dataMasaAktivasi: Flow<DataMasaAktivasi> = dataStore.data.map { p ->
        DataMasaAktivasi(
            selesai = p[AKTIVASI_SELESAI] ?: false,
            deviceId = p[AKTIVASI_DEVICE_ID],
            terbitHari = p[AKTIVASI_TERBIT],
            berlakuSampaiHari = p[AKTIVASI_BERLAKU_SAMPAI]?.takeIf { it != BERLAKU_SELAMANYA },
            waktuTertinggiMs = p[AKTIVASI_WAKTU_TERTINGGI],
        )
    }

    /**
     * Simpan aktivasi yang baru diterima dalam SATU edit (semua atau tidak sama sekali).
     * [berlakuSampaiHari] null = selamanya (disimpan 0). [kode] = kode yang diterima
     * (sudah dinormalisasi), hanya untuk jejak; kode ini bukan rahasia karena terikat HP ini.
     * [waktuTertinggiMs] disetel ulang (lihat Aktivasi.waktuTertinggiSetelahKodeBaru).
     */
    suspend fun setAktivasi(
        deviceId: String,
        terbitHari: Long,
        berlakuSampaiHari: Long?,
        kode: String,
        waktuTertinggiMs: Long,
    ) {
        dataStore.edit {
            it[AKTIVASI_SELESAI] = true
            it[AKTIVASI_DEVICE_ID] = deviceId
            it[AKTIVASI_TERBIT] = terbitHari
            it[AKTIVASI_BERLAKU_SAMPAI] = berlakuSampaiHari ?: BERLAKU_SELAMANYA
            it[AKTIVASI_KODE] = kode
            it[AKTIVASI_WAKTU_TERTINGGI] = waktuTertinggiMs
        }
    }

    /**
     * Catat jam HP tertinggi yang pernah terlihat. Hanya naik (Aktivasi.waktuTertinggiBaru),
     * dibaca dan ditulis di dalam satu edit supaya tidak saling timpa.
     */
    suspend fun catatWaktuTertinggi(sekarangMs: Long) {
        dataStore.edit {
            val lama = it[AKTIVASI_WAKTU_TERTINGGI]
            val baru = Aktivasi.waktuTertinggiBaru(lama, sekarangMs)
            if (baru != lama) it[AKTIVASI_WAKTU_TERTINGGI] = baru
        }
    }

    /** Waktu sinkronisasi sukses terakhir (T10.3). null = belum pernah terkirim. */
    val syncTerakhir: Flow<Long?> = dataStore.data.map { it[SYNC_TERAKHIR] }

    suspend fun setSyncTerakhir(waktu: Long) {
        dataStore.edit { it[SYNC_TERAKHIR] = waktu }
    }

    /** Waktu backup `.posbak` sukses terakhir (T4A.8). null = belum pernah. */
    val backupTerakhir: Flow<Long?> = dataStore.data.map { it[BACKUP_TERAKHIR] }

    /** URL dasar server sync (T10A, R44-AC1). null = belum dikonfigurasi. Bukan rahasia, tapi
     *  tidak pernah dicatat di log (R44-AC6). */
    val syncUrl: Flow<String?> = dataStore.data.map { it[SYNC_URL]?.trim()?.ifEmpty { null } }

    /** Kode perangkat 2 karakter untuk nomor struk saat sync aktif (R43-AC10, R9-AC3). */
    val syncKodePerangkat: Flow<String?> = dataStore.data.map { it[SYNC_KODE]?.trim()?.ifEmpty { null } }

    /** deviceId UUID perangkat ini (R43-AC10). Dibuat sekali, lalu dipakai selamanya. */
    val syncDeviceId: Flow<String?> = dataStore.data.map { it[SYNC_DEVICE_ID] }

    /** true hanya setelah "Tes Koneksi" berhasil (R44-AC2). */
    val syncAktif: Flow<Boolean> = dataStore.data.map { it[SYNC_AKTIF] ?: false }

    /** Status sync terakhir yang ditampilkan di Pengaturan (R44-AC5), tanpa data sensitif. */
    val syncStatusTerakhir: Flow<String?> = dataStore.data.map { it[SYNC_STATUS] }

    /** Jumlah record yang ditolak server pada sync terakhir (R44-AC5). */
    val syncDitolakTerakhir: Flow<Int> = dataStore.data.map { it[SYNC_DITOLAK] ?: 0 }

    suspend fun setSyncUrl(url: String?) {
        dataStore.edit { if (url.isNullOrBlank()) it.remove(SYNC_URL) else it[SYNC_URL] = url.trim() }
    }

    suspend fun setSyncKodePerangkat(kode: String?) {
        dataStore.edit { if (kode.isNullOrBlank()) it.remove(SYNC_KODE) else it[SYNC_KODE] = kode.trim().uppercase() }
    }

    suspend fun setSyncDeviceId(id: String) {
        dataStore.edit { it[SYNC_DEVICE_ID] = id }
    }

    suspend fun setSyncAktif(aktif: Boolean) {
        dataStore.edit { it[SYNC_AKTIF] = aktif }
    }

    suspend fun setSyncStatus(status: String?) {
        dataStore.edit { if (status == null) it.remove(SYNC_STATUS) else it[SYNC_STATUS] = status }
    }

    suspend fun setSyncDitolak(jumlah: Int) {
        dataStore.edit { it[SYNC_DITOLAK] = jumlah.coerceAtLeast(0) }
    }

    /** Aturan pengingat backup (T4A.9, R38-AC10). */
    val aturanPengingat: Flow<AturanPengingat> = dataStore.data.map { p ->
        AturanPengingat(
            aktif = p[PENGINGAT_AKTIF] ?: true,
            hari = p[PENGINGAT_HARI]?.takeIf { it in AturanPengingat.PILIHAN_HARI } ?: AturanPengingat.HARI_DEFAULT,
            transaksi = p[PENGINGAT_TRANSAKSI]
                ?.coerceIn(AturanPengingat.TRANSAKSI_MIN, AturanPengingat.TRANSAKSI_MAKS)
                ?: AturanPengingat.TRANSAKSI_DEFAULT,
            tundaSampai = p[PENGINGAT_TUNDA] ?: 0L,
        )
    }

    suspend fun setBackupTerakhir(waktu: Long) {
        dataStore.edit {
            it[BACKUP_TERAKHIR] = waktu
            it.remove(PENGINGAT_TUNDA)
        }
    }

    suspend fun setPengingatAktif(aktif: Boolean) {
        dataStore.edit { it[PENGINGAT_AKTIF] = aktif }
    }

    suspend fun setPengingatHari(hari: Int) {
        require(hari in AturanPengingat.PILIHAN_HARI)
        dataStore.edit { it[PENGINGAT_HARI] = hari }
    }

    suspend fun setPengingatTransaksi(jumlah: Int) {
        require(jumlah in AturanPengingat.TRANSAKSI_MIN..AturanPengingat.TRANSAKSI_MAKS)
        dataStore.edit { it[PENGINGAT_TRANSAKSI] = jumlah }
    }

    suspend fun setPengingatTundaSampai(waktu: Long) {
        dataStore.edit { it[PENGINGAT_TUNDA] = waktu }
    }

    /** Jenis wajib pajak untuk simulasi PPh Final (R49-AC1). Default Orang Pribadi. */
    val jenisWp: Flow<com.pospintar.app.util.SimulasiPph.JenisWp> = dataStore.data.map { p ->
        p[JENIS_WP]?.let { n -> com.pospintar.app.util.SimulasiPph.JenisWp.entries.firstOrNull { it.name == n } }
            ?: com.pospintar.app.util.SimulasiPph.JenisWp.ORANG_PRIBADI
    }

    suspend fun setJenisWp(j: com.pospintar.app.util.SimulasiPph.JenisWp) {
        dataStore.edit { it[JENIS_WP] = j.name }
    }

    /** Omzet usaha lain di luar aplikasi untuk [tahun] (R49-AC1); 0 bila belum diisi. */
    fun omzetLain(tahun: Int): Flow<Long> = dataStore.data.map { it[longPreferencesKey("pph_omzet_lain_$tahun")] ?: 0L }

    suspend fun setOmzetLain(tahun: Int, jumlah: Long) {
        dataStore.edit { it[longPreferencesKey("pph_omzet_lain_$tahun")] = jumlah.coerceIn(0, 1_000_000_000_000L) }
    }

    /** URI folder SAF backup otomatis saat tutup shift (R38-AC15). null = nonaktif. */
    val backupOtomatisFolder: Flow<String?> = dataStore.data.map { it[BACKUP_OTOMATIS_FOLDER] }

    /** Hasil backup otomatis terakhir; null = belum pernah berjalan. */
    val statusBackupOtomatis: Flow<StatusBackupOtomatis?> = dataStore.data.map { p ->
        p[BACKUP_OTOMATIS_WAKTU]?.let { waktu ->
            val alasan = p[BACKUP_OTOMATIS_GAGAL]?.let { n -> AlasanGagalOtomatis.entries.firstOrNull { it.name == n } }
            StatusBackupOtomatis(waktu, alasan)
        }
    }

    /** null mematikan backup otomatis dan menghapus status terakhirnya. */
    suspend fun setBackupOtomatisFolder(uri: String?) {
        dataStore.edit {
            if (uri == null) {
                it.remove(BACKUP_OTOMATIS_FOLDER)
                it.remove(BACKUP_OTOMATIS_WAKTU)
                it.remove(BACKUP_OTOMATIS_GAGAL)
            } else {
                it[BACKUP_OTOMATIS_FOLDER] = uri
            }
        }
    }

    suspend fun setStatusBackupOtomatis(waktu: Long, alasan: AlasanGagalOtomatis?) {
        dataStore.edit {
            it[BACKUP_OTOMATIS_WAKTU] = waktu
            if (alasan == null) it.remove(BACKUP_OTOMATIS_GAGAL) else it[BACKUP_OTOMATIS_GAGAL] = alasan.name
        }
    }

    /** Buka shift otomatis saat transaksi pertama bila kasir lupa (R26-AC7). Default aktif. */
    val bukaShiftOtomatis: Flow<Boolean> = dataStore.data.map { it[BUKA_SHIFT_OTOMATIS] ?: true }

    suspend fun setBukaShiftOtomatis(aktif: Boolean) {
        dataStore.edit { it[BUKA_SHIFT_OTOMATIS] = aktif }
    }

    /** Jam pengingat tutup shift dalam menit sejak 00:00 (R26-AC8). null = tanpa pengingat. */
    val jamTutupShift: Flow<Int?> = dataStore.data.map { p -> p[JAM_TUTUP_SHIFT]?.takeIf { it in 0 until 24 * 60 } }

    suspend fun setJamTutupShift(menit: Int?) {
        dataStore.edit {
            if (menit == null) it.remove(JAM_TUTUP_SHIFT) else it[JAM_TUTUP_SHIFT] = menit.coerceIn(0, 24 * 60 - 1)
            it.remove(TUTUP_SHIFT_TUNDA)
        }
    }

    /** Pengingat tutup shift ditunda sampai waktu ini (epoch ms). */
    val tutupShiftDitundaSampai: Flow<Long> = dataStore.data.map { it[TUTUP_SHIFT_TUNDA] ?: 0L }

    suspend fun setTutupShiftDitundaSampai(waktu: Long) {
        dataStore.edit { it[TUTUP_SHIFT_TUNDA] = waktu }
    }

    suspend fun setOnboardingSelesai(selesai: Boolean) {
        dataStore.edit { it[ONBOARDING_SELESAI] = selesai }
    }

    /**
     * true bila HPP semua menu ber-resep sudah dihitung ulang ke HPP lengkap
     * (bahan + tenaga kerja + overhead, Keputusan Owner 1). Lihat AppContainer.hitungUlangHppSekali.
     */
    val hppLengkapSelesai: Flow<Boolean> = dataStore.data.map { it[HPP_LENGKAP_SELESAI] ?: false }

    suspend fun setHppLengkapSelesai(selesai: Boolean) {
        dataStore.edit { it[HPP_LENGKAP_SELESAI] = selesai }
    }

    suspend fun setOutletAktif(outletId: String, mode: ModeUsaha) {
        dataStore.edit {
            it[OUTLET_AKTIF] = outletId
            it[MODE] = mode.name
        }
    }

    suspend fun setMode(mode: ModeUsaha) {
        dataStore.edit { it[MODE] = mode.name }
    }

    suspend fun setTimeoutSesiMenit(menit: Int) {
        require(menit in 1..120) { "Timeout sesi 1–120 menit" }
        dataStore.edit { it[TIMEOUT_SESI] = menit }
    }

    suspend fun ambilOutletAktifId(): String? = outletAktifId.first()

    /** Hapus semua pengaturan (alur "Mulai dari kosong"). */
    suspend fun resetSemua() {
        dataStore.edit { it.clear() }
    }

    // --- Pembayaran / gateway (T13.2, T13.6, T13A.7) ---
    /** Penyedia gateway aktif (null = belum dipilih). */
    val gatewayPenyedia: Flow<PenyediaGateway?> = dataStore.data.map { p ->
        p[GATEWAY_PENYEDIA]?.let { runCatching { PenyediaGateway.valueOf(it) }.getOrNull() }
    }
    /** true = sandbox, false = production. Default sandbox agar tidak salah kirim uang. */
    val gatewaySandbox: Flow<Boolean> = dataStore.data.map { it[GATEWAY_SANDBOX] ?: true }
    /** QRIS statis merchant (fallback bila gateway tidak tersedia, R16-AC2). */
    val qrisStatis: Flow<String?> = dataStore.data.map { it[QRIS_STATIS]?.trim()?.ifEmpty { null } }
    /** Batas nominal konfirmasi manual di atas batas ini butuh PIN Manager (default Rp500.000). */
    val batasManual: Flow<Long> = dataStore.data.map { it[BATAS_MANUAL] ?: BATAS_MANUAL_DEFAULT }
    /**
     * Batas total kasbon aktif per pelanggan (Keputusan Owner 3). Kasbon yang membuat total
     * melewati batas ini butuh PIN Manager/Owner. Default [BATAS_KASBON_DEFAULT].
     */
    val batasKasbon: Flow<Long> = dataStore.data.map { it[BATAS_KASBON] ?: BATAS_KASBON_DEFAULT }

    // --- CRM / promo (T19–T20, R28–R29) ---
    /** Diskon member persen per outlet aktif (R29-AC1, default 0%). */
    val diskonMemberPersen: Flow<Int> = dataStore.data.map { (it[DISKON_MEMBER] ?: 0).coerceIn(0, 100) }
    /** Poin diperoleh 1 poin per sekian Rupiah total (R28-AC3, default Rp10.000). */
    val poinPerRupiah: Flow<Long> = dataStore.data.map { (it[POIN_PER_RUPIAH] ?: 10_000L).coerceAtLeast(1L) }
    /** Nilai tukar 1 poin dalam Rupiah (R28-AC4, default Rp100). */
    val nilaiPoinRupiah: Flow<Long> = dataStore.data.map { (it[NILAI_POIN] ?: 100L).coerceAtLeast(1L) }
    /** Batas penukaran poin sebagai persen total transaksi (R28-AC4, default 50%). */
    val maksTukarPoinPersen: Flow<Int> = dataStore.data.map { (it[MAKS_TUKAR_POIN] ?: 50).coerceIn(0, 100) }

    /** Notifikasi stok menipis aktif (T14.6, R20-AC3): izin POST_NOTIFICATIONS baru diminta
     *  saat Owner mengaktifkan ini di Pengaturan; peringatan dalam aplikasi tetap jalan. */
    val notifikasiStokAktif: Flow<Boolean> = dataStore.data.map { it[NOTIFIKASI_STOK] ?: false }

    /**
     * Id produk stok menipis yang sudah diberitahu (T14.6): notifikasi tidak berulang untuk
     * produk yang sama sampai stoknya pulih (id keluar dari daftar menipis → dihapus dari sini).
     */
    val stokMenipisDiberitahu: Flow<Set<String>> = dataStore.data.map {
        it[STOK_DIBERITAHU]?.split(",")?.filter { id -> id.isNotBlank() }?.toSet() ?: emptySet()
    }

    suspend fun setStokMenipisDiberitahu(ids: Set<String>) {
        dataStore.edit { it[STOK_DIBERITAHU] = ids.joinToString(",") }
    }

    suspend fun setDiskonMemberPersen(persen: Int) {
        dataStore.edit { it[DISKON_MEMBER] = persen.coerceIn(0, 100) }
    }

    suspend fun setPoinPerRupiah(perRupiah: Long) {
        dataStore.edit { it[POIN_PER_RUPIAH] = perRupiah.coerceAtLeast(1L) }
    }

    suspend fun setNilaiPoinRupiah(nilai: Long) {
        dataStore.edit { it[NILAI_POIN] = nilai.coerceAtLeast(1L) }
    }

    suspend fun setMaksTukarPoinPersen(persen: Int) {
        dataStore.edit { it[MAKS_TUKAR_POIN] = persen.coerceIn(0, 100) }
    }

    suspend fun setNotifikasiStokAktif(aktif: Boolean) {
        dataStore.edit { it[NOTIFIKASI_STOK] = aktif }
    }

    suspend fun setGatewayPenyedia(penyedia: PenyediaGateway?) {
        dataStore.edit { if (penyedia == null) it.remove(GATEWAY_PENYEDIA) else it[GATEWAY_PENYEDIA] = penyedia.name }
    }

    suspend fun setGatewaySandbox(sandbox: Boolean) {
        dataStore.edit { it[GATEWAY_SANDBOX] = sandbox }
    }

    suspend fun setQrisStatis(qris: String?) {
        dataStore.edit { if (qris.isNullOrBlank()) it.remove(QRIS_STATIS) else it[QRIS_STATIS] = qris.trim() }
    }

    suspend fun setBatasManual(batas: Long) {
        dataStore.edit { it[BATAS_MANUAL] = batas.coerceIn(0L, 100_000_000L) }
    }

    suspend fun setBatasKasbon(batas: Long) {
        dataStore.edit { it[BATAS_KASBON] = batas.coerceIn(0L, 100_000_000L) }
    }

    // --- Konfirmasi QRIS statis + foto bukti (bagian 1) ---
    /**
     * Nominal QRIS statis di atas ambang ini wajib checklist 3 poin; sama atau di bawahnya cukup
     * satu tap. Default [AMBANG_CHECKLIST_QRIS_DEFAULT].
     */
    val ambangChecklistQris: Flow<Long> = dataStore.data.map { it[AMBANG_CHECKLIST_QRIS] ?: AMBANG_CHECKLIST_QRIS_DEFAULT }

    suspend fun setAmbangChecklistQris(nilai: Long) {
        dataStore.edit { it[AMBANG_CHECKLIST_QRIS] = nilai.coerceIn(0L, 100_000_000L) }
    }

    /** Kapan berkas foto bukti bayar dihapus otomatis. Default setelah direkonsiliasi. */
    val retensiFotoBukti: Flow<RetensiFotoBukti> = dataStore.data.map { p ->
        p[RETENSI_FOTO_BUKTI]?.let { runCatching { RetensiFotoBukti.valueOf(it) }.getOrNull() }
            ?: RetensiFotoBukti.SETELAH_REKONSILIASI
    }

    suspend fun setRetensiFotoBukti(r: RetensiFotoBukti) {
        dataStore.edit { it[RETENSI_FOTO_BUKTI] = r.name }
    }

    /** Tahap lanjutan (opt-in, default mati): baca nominal di foto bukti dengan OCR di perangkat. */
    val ocrFotoBuktiAktif: Flow<Boolean> = dataStore.data.map { it[OCR_FOTO_BUKTI] ?: false }

    suspend fun setOcrFotoBuktiAktif(aktif: Boolean) {
        dataStore.edit { it[OCR_FOTO_BUKTI] = aktif }
    }

    /**
     * Tahap lanjutan (opt-in, default mati): cocokkan notifikasi pembayaran masuk dengan transaksi
     * yang menunggu. Izin akses notifikasi tetap harus diberikan pengguna di pengaturan Android.
     */
    val deteksiNotifikasiAktif: Flow<Boolean> = dataStore.data.map { it[DETEKSI_NOTIFIKASI] ?: false }

    suspend fun setDeteksiNotifikasiAktif(aktif: Boolean) {
        dataStore.edit { it[DETEKSI_NOTIFIKASI] = aktif }
    }

    /**
     * Paket aplikasi yang notifikasinya DIPERCAYA sebagai bukti uang masuk (dipilih Owner). Hanya
     * nama paket yang disimpan, tidak pernah isi notifikasi.
     */
    val sumberNotifikasiTepercaya: Flow<Set<String>> = dataStore.data.map { daftarPaket(it[SUMBER_NOTIF_TEPERCAYA]) }

    /** Paket aplikasi yang pernah mengirim notifikasi mirip uang masuk (calon sumber, maks. 20). */
    val sumberNotifikasiTerlihat: Flow<Set<String>> = dataStore.data.map { daftarPaket(it[SUMBER_NOTIF_TERLIHAT]) }

    suspend fun setSumberNotifikasiTepercaya(paket: String, percaya: Boolean) {
        dataStore.edit {
            val s = daftarPaket(it[SUMBER_NOTIF_TEPERCAYA]).toMutableSet()
            if (percaya) s += paket else s -= paket
            it[SUMBER_NOTIF_TEPERCAYA] = s.joinToString(",")
        }
    }

    suspend fun catatSumberNotifikasiTerlihat(paket: String) {
        if (!POLA_PAKET.matches(paket)) return
        dataStore.edit {
            val s = daftarPaket(it[SUMBER_NOTIF_TERLIHAT])
            if (paket !in s) it[SUMBER_NOTIF_TERLIHAT] = (s.toList().takeLast(19) + paket).joinToString(",")
        }
    }

    private fun daftarPaket(mentah: String?): Set<String> =
        mentah?.split(",")?.map { it.trim() }?.filter { POLA_PAKET.matches(it) }?.toSet() ?: emptySet()

    // --- Mode self-order tablet (bagian 4) ---
    /** true = perangkat ini terkunci di mode self-order (layar pelanggan). */
    val modeSelfOrder: Flow<Boolean> = dataStore.data.map { it[MODE_SELF_ORDER] ?: false }

    suspend fun setModeSelfOrder(aktif: Boolean) {
        dataStore.edit { it[MODE_SELF_ORDER] = aktif }
    }

    /** Huruf prefiks nomor antrean tablet ini ("A" → A-012). Beda tiap tablet agar tidak bentrok. */
    val prefiksAntrean: Flow<String> = dataStore.data.map { p ->
        p[PREFIKS_ANTREAN]?.takeIf { com.pospintar.app.selforder.NomorAntrean.prefiksValid(it) } ?: "A"
    }

    suspend fun setPrefiksAntrean(prefiks: String) {
        val p = prefiks.trim().uppercase()
        if (com.pospintar.app.selforder.NomorAntrean.prefiksValid(p)) dataStore.edit { it[PREFIKS_ANTREAN] = p }
    }

    /** Batas waktu bayar QR self-order (menit), default 5. */
    val batasBayarSelfOrderMenit: Flow<Int> = dataStore.data.map { p ->
        (p[BATAS_BAYAR_SELF_ORDER] ?: com.pospintar.app.selforder.AturanSelfOrder.BATAS_MENIT_DEFAULT)
            .coerceIn(com.pospintar.app.selforder.AturanSelfOrder.RENTANG_MENIT)
    }

    suspend fun setBatasBayarSelfOrderMenit(menit: Int) {
        dataStore.edit { it[BATAS_BAYAR_SELF_ORDER] = menit.coerceIn(com.pospintar.app.selforder.AturanSelfOrder.RENTANG_MENIT) }
    }

    /** Id acak tablet self-order (dibuat sekali, tetap setelah restart). */
    suspend fun idPerangkatSelfOrder(): String {
        dataStore.data.first()[ID_PERANGKAT_SELF_ORDER]?.let { return it }
        val baru = java.util.UUID.randomUUID().toString().replace("-", "").take(12)
        dataStore.edit { if (it[ID_PERANGKAT_SELF_ORDER] == null) it[ID_PERANGKAT_SELF_ORDER] = baru }
        return dataStore.data.first()[ID_PERANGKAT_SELF_ORDER] ?: baru
    }

    /** Metode bayar yang diaktifkan untuk satu outlet (T13.2); default semua aktif. */
    fun metodeAktif(outletId: String): Flow<Set<MetodeBayar>> = dataStore.data.map { p ->
        val mentah = p[stringPreferencesKey("metode_aktif_$outletId")]
        if (mentah.isNullOrBlank()) MetodeBayar.entries.toSet()
        else mentah.split(",").mapNotNull { runCatching { MetodeBayar.valueOf(it) }.getOrNull() }.toSet()
            .ifEmpty { MetodeBayar.entries.toSet() }
    }

    suspend fun setMetodeAktif(outletId: String, metode: Set<MetodeBayar>) {
        dataStore.edit { it[stringPreferencesKey("metode_aktif_$outletId")] = metode.joinToString(",") { m -> m.name } }
    }

    companion object {
        const val TIMEOUT_SESI_DEFAULT = 5
        /** Batas default konfirmasi manual (R39-AC8). */
        const val BATAS_MANUAL_DEFAULT = 500_000L
        /** Keputusan Owner 3: total kasbon aktif per pelanggan tanpa persetujuan Manager. */
        const val BATAS_KASBON_DEFAULT = 100_000L
        /** Ambang default checklist konfirmasi QRIS statis (bagian 1). */
        const val AMBANG_CHECKLIST_QRIS_DEFAULT = 50_000L
        private val AMBANG_CHECKLIST_QRIS = longPreferencesKey("ambang_checklist_qris")
        private val RETENSI_FOTO_BUKTI = stringPreferencesKey("retensi_foto_bukti")
        private val OCR_FOTO_BUKTI = booleanPreferencesKey("ocr_foto_bukti_aktif")
        private val DETEKSI_NOTIFIKASI = booleanPreferencesKey("deteksi_notifikasi_aktif")
        private val MODE_SELF_ORDER = booleanPreferencesKey("mode_self_order")
        private val SUMBER_NOTIF_TEPERCAYA = stringPreferencesKey("sumber_notifikasi_tepercaya")
        private val SUMBER_NOTIF_TERLIHAT = stringPreferencesKey("sumber_notifikasi_terlihat")
        private val POLA_PAKET = Regex("^[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+$")
        private val PREFIKS_ANTREAN = stringPreferencesKey("prefiks_antrean")
        private val BATAS_BAYAR_SELF_ORDER = intPreferencesKey("batas_bayar_self_order_menit")
        private val ID_PERANGKAT_SELF_ORDER = stringPreferencesKey("id_perangkat_self_order")
        private val ONBOARDING_SELESAI = booleanPreferencesKey("onboarding_selesai")
        private val OUTLET_AKTIF = stringPreferencesKey("outlet_aktif_id")
        private val MODE = stringPreferencesKey("mode_usaha")
        private val TIMEOUT_SESI = intPreferencesKey("timeout_sesi_menit")
        private val BACKUP_TERAKHIR = longPreferencesKey("backup_terakhir")
        private val SYNC_TERAKHIR = longPreferencesKey("sync_terakhir")
        private val IZINKAN_STOK_MINUS = booleanPreferencesKey("izinkan_stok_minus")
        private val TEMA_GELAP = booleanPreferencesKey("tema_gelap")
        private val AKTIVASI_SELESAI = booleanPreferencesKey("aktivasi_selesai")
        private val AKTIVASI_DEVICE_ID = stringPreferencesKey("aktivasi_device_id")
        private val AKTIVASI_TERBIT = longPreferencesKey("aktivasi_terbit")
        private val AKTIVASI_BERLAKU_SAMPAI = longPreferencesKey("aktivasi_berlaku_sampai")
        private val AKTIVASI_KODE = stringPreferencesKey("aktivasi_kode")
        private val AKTIVASI_WAKTU_TERTINGGI = longPreferencesKey("aktivasi_waktu_tertinggi")
        private const val BERLAKU_SELAMANYA = 0L
        private val PENGINGAT_AKTIF = booleanPreferencesKey("pengingat_backup_aktif")
        private val PENGINGAT_HARI = intPreferencesKey("pengingat_backup_hari")
        private val PENGINGAT_TRANSAKSI = intPreferencesKey("pengingat_backup_transaksi")
        private val PENGINGAT_TUNDA = longPreferencesKey("pengingat_backup_tunda_sampai")
        private val JENIS_WP = stringPreferencesKey("pph_jenis_wp")
        private val BACKUP_OTOMATIS_FOLDER = stringPreferencesKey("backup_otomatis_folder")
        private val BACKUP_OTOMATIS_WAKTU = longPreferencesKey("backup_otomatis_waktu")
        private val BACKUP_OTOMATIS_GAGAL = stringPreferencesKey("backup_otomatis_gagal")
        private val BUKA_SHIFT_OTOMATIS = booleanPreferencesKey("buka_shift_otomatis")
        private val JAM_TUTUP_SHIFT = intPreferencesKey("jam_tutup_shift_menit")
        private val TUTUP_SHIFT_TUNDA = longPreferencesKey("tutup_shift_tunda_sampai")
        private val SYNC_URL = stringPreferencesKey("sync_url")
        private val SYNC_KODE = stringPreferencesKey("sync_kode_perangkat")
        private val SYNC_DEVICE_ID = stringPreferencesKey("sync_device_id")
        private val SYNC_AKTIF = booleanPreferencesKey("sync_aktif")
        private val SYNC_STATUS = stringPreferencesKey("sync_status_terakhir")
        private val SYNC_DITOLAK = intPreferencesKey("sync_ditolak_terakhir")
        private val GATEWAY_PENYEDIA = stringPreferencesKey("gateway_penyedia")
        private val GATEWAY_SANDBOX = booleanPreferencesKey("gateway_sandbox")
        private val QRIS_STATIS = stringPreferencesKey("qris_statis")
        private val BATAS_MANUAL = longPreferencesKey("batas_manual")
        private val BATAS_KASBON = longPreferencesKey("batas_kasbon")
        private val DISKON_MEMBER = intPreferencesKey("diskon_member_persen")
        private val POIN_PER_RUPIAH = longPreferencesKey("poin_per_rupiah")
        private val NILAI_POIN = longPreferencesKey("nilai_poin_rupiah")
        private val MAKS_TUKAR_POIN = intPreferencesKey("maks_tukar_poin_persen")
        private val NOTIFIKASI_STOK = booleanPreferencesKey("notifikasi_stok_aktif")
        private val STOK_DIBERITAHU = stringPreferencesKey("stok_menipis_diberitahu")
        private val HPP_LENGKAP_SELESAI = booleanPreferencesKey("hpp_lengkap_v1_selesai")
    }
}
