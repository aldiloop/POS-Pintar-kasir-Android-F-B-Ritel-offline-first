package com.pospintar.app.sync

import com.pospintar.app.data.SyncQueue

/**
 * Server sync palsu untuk test (T10.2, dipakai ulang T22.9). Bukan untuk rilis.
 *
 * Mode default [HasilKirim.Berhasil]; ubah [jawab] untuk mensimulasikan gagal sementara,
 * gagal permanen, atau NoOp. Semua batch yang diterima tercatat di [terkirim] agar test dapat
 * memastikan isi + urutan pengiriman.
 */
class FakeSyncApi(
    var jawab: (List<SyncQueue>) -> HasilKirim = { HasilKirim.Berhasil },
) : SyncApi {
    val terkirim = mutableListOf<List<SyncQueue>>()

    override suspend fun kirimBatch(batch: List<SyncQueue>): HasilKirim {
        terkirim += listOf(batch.toList())
        return jawab(batch)
    }

    fun aturGagalSementara(pesan: String = "timeout") {
        jawab = { HasilKirim.Sementara(pesan) }
    }

    fun aturGagalPermanen(pesan: String = "401 token ditolak") {
        jawab = { HasilKirim.Permanen(pesan) }
    }

    fun aturDilewati() {
        jawab = { HasilKirim.Dilewati }
    }
}
