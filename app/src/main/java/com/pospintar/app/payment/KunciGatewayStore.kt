package com.pospintar.app.payment

import com.pospintar.app.data.PenyediaGateway
import com.pospintar.app.util.SecureStore

/**
 * Penyimpanan kunci gateway di SecureStore (T13.6, R33-AC1, R34).
 *
 * Server Key Midtrans / Secret Key Xendit hanya tersimpan terenkripsi di perangkat pemilik.
 * UI hanya menampilkan 4 karakter terakhir. Kunci TIDAK PERNAH dicatat di log, tidak pernah
 * masuk SyncQueue/backup, dan tidak pernah dikirim ke mana pun kecuali ke API gateway
 * pemiliknya sendiri. Peringatan saat menyimpan ada di layar Pengaturan → Pembayaran
 * (R17-AC7): "Key ini memberi akses ke akun pembayaran Anda…".
 */
class KunciGatewayStore(private val secure: SecureStore) {

    fun ambil(penyedia: PenyediaGateway): String? =
        secure.ambilString(kunci(penyedia))?.ifEmpty { null }

    fun simpan(penyedia: PenyediaGateway, kunci: String) {
        secure.simpanString(kunci(penyedia), kunci.trim())
    }

    fun hapus(penyedia: PenyediaGateway) {
        secure.hapus(kunci(penyedia))
    }

    /** 4 karakter terakhir untuk tampilan; null bila belum ada kunci. */
    fun empatTerakhir(penyedia: PenyediaGateway): String? =
        ambil(penyedia)?.takeLast(4)

    fun ada(penyedia: PenyediaGateway): Boolean = ambil(penyedia) != null

    private fun kunci(penyedia: PenyediaGateway) = when (penyedia) {
        PenyediaGateway.MIDTRANS -> "gateway_midtrans_server_key"
        PenyediaGateway.XENDIT -> "gateway_xendit_secret_key"
    }
}
