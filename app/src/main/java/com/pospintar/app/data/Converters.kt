package com.pospintar.app.data

import androidx.room.TypeConverter

/**
 * TypeConverter enum ↔ String (T3.6). Disimpan sebagai nama enum agar mudah dibaca di query SQL
 * (contoh `status = 'PAID'`) dan stabil walau urutan enum berubah.
 */
class Converters {
    @TypeConverter fun dariModeUsaha(v: ModeUsaha?): String? = v?.name
    @TypeConverter fun keModeUsaha(v: String?): ModeUsaha? = v?.let { ModeUsaha.valueOf(it) }

    @TypeConverter fun dariPeran(v: Peran?): String? = v?.name
    @TypeConverter fun kePeran(v: String?): Peran? = v?.let { Peran.valueOf(it) }

    @TypeConverter fun dariTipeProduk(v: TipeProduk?): String? = v?.name
    @TypeConverter fun keTipeProduk(v: String?): TipeProduk? = v?.let { TipeProduk.valueOf(it) }

    @TypeConverter fun dariJenisPajak(v: JenisPajak?): String? = v?.name
    @TypeConverter fun keJenisPajak(v: String?): JenisPajak? =
        v?.let { runCatching { JenisPajak.valueOf(it) }.getOrNull() }

    @TypeConverter fun dariCaraHitungHpp(v: CaraHitungHpp?): String? = v?.name
    /** Nilai tak dikenal (mis. dari sync aplikasi yang lebih baru) → PER_PORSI, jangan crash. */
    @TypeConverter fun keCaraHitungHpp(v: String?): CaraHitungHpp? =
        v?.let { runCatching { CaraHitungHpp.valueOf(it) }.getOrNull() }

    @TypeConverter fun dariJenisMutasiStok(v: JenisMutasiStok?): String? = v?.name
    @TypeConverter fun keJenisMutasiStok(v: String?): JenisMutasiStok? = v?.let { JenisMutasiStok.valueOf(it) }

    @TypeConverter fun dariStatusMeja(v: StatusMeja?): String? = v?.name
    @TypeConverter fun keStatusMeja(v: String?): StatusMeja? = v?.let { StatusMeja.valueOf(it) }

    @TypeConverter fun dariStatusOrder(v: StatusOrder?): String? = v?.name
    @TypeConverter fun keStatusOrder(v: String?): StatusOrder? = v?.let { StatusOrder.valueOf(it) }

    @TypeConverter fun dariSumberPesanan(v: SumberPesanan?): String? = v?.name
    /** Nilai tak dikenal → KASIR, jangan crash. */
    @TypeConverter fun keSumberPesanan(v: String?): SumberPesanan? =
        v?.let { runCatching { SumberPesanan.valueOf(it) }.getOrDefault(SumberPesanan.KASIR) }

    @TypeConverter fun dariMetodeBayar(v: MetodeBayar?): String? = v?.name
    @TypeConverter fun keMetodeBayar(v: String?): MetodeBayar? = v?.let { MetodeBayar.valueOf(it) }

    @TypeConverter fun dariStatusBayar(v: StatusBayar?): String? = v?.name
    @TypeConverter fun keStatusBayar(v: String?): StatusBayar? = v?.let { StatusBayar.valueOf(it) }

    @TypeConverter fun dariVerifikasi(v: Verifikasi?): String? = v?.name
    @TypeConverter fun keVerifikasi(v: String?): Verifikasi? = v?.let { Verifikasi.valueOf(it) }

    @TypeConverter fun dariPenyedia(v: PenyediaGateway?): String? = v?.name
    @TypeConverter fun kePenyedia(v: String?): PenyediaGateway? = v?.let { PenyediaGateway.valueOf(it) }

    @TypeConverter fun dariStatusVerifikasi(v: StatusVerifikasi?): String? = v?.name
    /** Nilai tak dikenal (sync dari versi lebih baru) → null, jangan crash. */
    @TypeConverter fun keStatusVerifikasi(v: String?): StatusVerifikasi? =
        v?.let { runCatching { StatusVerifikasi.valueOf(it) }.getOrNull() }

    @TypeConverter fun dariHasilCekMutasi(v: HasilCekMutasi?): String? = v?.name
    @TypeConverter fun keHasilCekMutasi(v: String?): HasilCekMutasi? = v?.let { HasilCekMutasi.valueOf(it) }

    @TypeConverter fun dariJenisKas(v: JenisKas?): String? = v?.name
    @TypeConverter fun keJenisKas(v: String?): JenisKas? = v?.let { JenisKas.valueOf(it) }

    @TypeConverter fun dariStatusPo(v: StatusPo?): String? = v?.name
    @TypeConverter fun keStatusPo(v: String?): StatusPo? = v?.let { StatusPo.valueOf(it) }

    @TypeConverter fun dariJenisPromo(v: JenisPromo?): String? = v?.name
    @TypeConverter fun keJenisPromo(v: String?): JenisPromo? = v?.let { JenisPromo.valueOf(it) }

    @TypeConverter fun dariJenisVoucher(v: JenisVoucher?): String? = v?.name
    @TypeConverter fun keJenisVoucher(v: String?): JenisVoucher? = v?.let { JenisVoucher.valueOf(it) }

    @TypeConverter fun dariOperasiSync(v: OperasiSync?): String? = v?.name
    @TypeConverter fun keOperasiSync(v: String?): OperasiSync? = v?.let { OperasiSync.valueOf(it) }

    @TypeConverter fun dariJenisPoin(v: JenisPoin?): String? = v?.name
    @TypeConverter fun keJenisPoin(v: String?): JenisPoin? = v?.let { JenisPoin.valueOf(it) }

    @TypeConverter fun dariSyncStatus(v: SyncStatus?): String? = v?.name
    @TypeConverter fun keSyncStatus(v: String?): SyncStatus? = v?.let { SyncStatus.valueOf(it) }
}
