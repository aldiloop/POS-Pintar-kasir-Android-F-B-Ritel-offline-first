package com.pospintar.app.util

import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Kode aktivasi (kunci gratis pengganti Play Store).
 *
 * Cara kerja (offline, tanpa server): kode adalah turunan HMAC-SHA256 dari Device ID HP
 * (Settings.Secure.ANDROID_ID) memakai satu SECRET bersama. Kode yang sama tidak berlaku
 * di HP lain, jadi APK yang dikirim ke orang lain tidak bisa dibuka tanpa kode dari Aldi
 * untuk HP itu.
 *
 * SECRET dibaca dari `BuildConfig.AKTIVASI_SECRET` (diisi CI dari environment variable
 * `AKTIVASI_SECRET`); TIDAK PERNAH ditulis di dalam kode/repo ini (repo publik).
 * Generator kode untuk Aldi ada di luar repo (`pos-pintar-aktivasi/`).
 *
 * Format kode: 8 karakter dari alfabet tanpa huruf/angka yang membingungkan (tanpa O/0,
 * tanpa I/1), ditampilkan sebagai `XXXX-XXXX`. Perbandingan memakai waktu-konstan.
 */
object Aktivasi {

    /** Alfabet kode: 32 karakter, tanpa O/0/I/1. */
    const val ALFABET_KODE = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    const val PANJANG_KODE = 8

    private const val ALGORITMA_HMAC = "HmacSHA256"

    /**
     * Buat kode aktivasi untuk [deviceId] memakai [secret].
     * Deterministik: deviceId + secret yang sama selalu menghasilkan kode yang sama.
     */
    fun buatKode(deviceId: String, secret: String): String {
        require(deviceId.isNotBlank()) { "Device ID kosong" }
        require(secret.isNotBlank()) { "Secret aktivasi kosong" }
        val mac = Mac.getInstance(ALGORITMA_HMAC)
        mac.init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8), ALGORITMA_HMAC))
        val hash = mac.doFinal(deviceId.trim().toByteArray(Charsets.UTF_8))
        // 256 % 32 == 0, jadi `byte % 32` tidak bias: tiap huruf sama peluangnya.
        val kode = CharArray(PANJANG_KODE) { i ->
            ALFABET_KODE[(hash[i].toInt() and 0xFF) % ALFABET_KODE.length]
        }
        return String(kode)
    }

    /** Kode untuk ditampilkan/diketik: `XXXX-XXXX`. */
    fun formatTampil(kode: String): String {
        val bersih = normalisasiKode(kode)
        if (bersih.length != PANJANG_KODE) return kode
        return bersih.substring(0, 4) + "-" + bersih.substring(4)
    }

    /** Normalisasi input pengguna: huruf besar, tanpa spasi/tanda hubung/karakter lain. */
    fun normalisasiKode(kode: String): String {
        return kode.uppercase().filter { it in ALFABET_KODE }
    }

    /** true bila [kode] cocok untuk [deviceId] memakai [secret]. */
    fun kodeBenar(deviceId: String, secret: String, kode: String): Boolean {
        if (deviceId.isBlank() || secret.isBlank()) return false
        val bersih = normalisasiKode(kode)
        if (bersih.length != PANJANG_KODE) return false
        val harapan = try {
            buatKode(deviceId, secret)
        } catch (e: IllegalArgumentException) {
            return false
        }
        return MessageDigest.isEqual(
            bersih.toByteArray(Charsets.UTF_8),
            harapan.toByteArray(Charsets.UTF_8),
        )
    }
}
