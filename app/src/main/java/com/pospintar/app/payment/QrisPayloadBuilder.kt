package com.pospintar.app.payment

/**
 * Pembangun payload QRIS dinamis dari QRIS statis (T13.3, R16-AC2).
 *
 * Format EMVCo TLV: setiap elemen = tag 2 digit + panjang 2 digit + nilai.
 * - Tag "01" (point of initiation): statis "11" → dinamis "12".
 * - Tag "54" (transaction amount): disisipkan/diubah dengan nominal rupiah (bilangan bulat).
 * - Tag "63" (CRC): CRC16-CCITT (poly 0x1021, init 0xFFFF) atas seluruh payload dengan
 *   tag 63 berisi "0000", ditulis sebagai 4 hex huruf besar.
 *
 * Catatan jujur: payload dinamis ini hanya sah bila QRIS statisnya adalah QRIS merchant
 * asli yang terdaftar (punya NMID). Mengubah QRIS statis orang lain tetap menghasilkan
 * string yang strukturnya valid, tetapi pembayarannya masuk ke merchant pemilik QRIS itu.
 */
object QrisPayloadBuilder {

    data class Tag(val kode: String, val nilai: String)

    /** Parse payload TLV; berhenti di tag yang rusak (panjang melebihi sisa string). */
    fun parse(payload: String): List<Tag> {
        val hasil = mutableListOf<Tag>()
        var i = 0
        while (i + 4 <= payload.length) {
            val kode = payload.substring(i, i + 2)
            val panjang = payload.substring(i + 2, i + 4).toIntOrNull() ?: break
            if (i + 4 + panjang > payload.length) break
            hasil += Tag(kode, payload.substring(i + 4, i + 4 + panjang))
            i += 4 + panjang
        }
        return hasil
    }

    /** Nama merchant (tag 59) dari payload QRIS; null bila tidak ada. */
    fun namaMerchant(payload: String): String? =
        runCatching { parse(payload).firstOrNull { it.kode == "59" }?.nilai?.trim()?.ifEmpty { null } }.getOrNull()

    /** CRC16-CCITT atas [teks] (UTF-8/ASCII), hasil 4 hex huruf besar. */
    fun crc16(teks: String): String {
        var crc = 0xFFFF
        for (b in teks.toByteArray(Charsets.UTF_8)) {
            crc = crc xor ((b.toInt() and 0xFF) shl 8)
            repeat(8) {
                crc = if (crc and 0x8000 != 0) ((crc shl 1) xor 0x1021) and 0xFFFF else (crc shl 1) and 0xFFFF
            }
        }
        return crc.toString(16).uppercase().padStart(4, '0')
    }

    private fun tulis(daftar: List<Tag>): String =
        daftar.joinToString("") { it.kode + it.nilai.length.toString().padStart(2, '0') + it.nilai }

    /**
     * Buat payload dinamis dari QRIS statis + [jumlah] rupiah.
     * Tag 63 lama dibuang dan dihitung ulang; urutan tag dipertahankan, tag 54 disisipkan
     * tepat sebelum tag 63 (posisi konvensional EMVCo).
     */
    fun buatDinamis(statis: String, jumlah: Long): String {
        require(jumlah > 0) { "jumlah harus > 0" }
        val daftar = parse(statis).filter { it.kode != "63" }.toMutableList()
        val i01 = daftar.indexOfFirst { it.kode == "01" }
        if (i01 >= 0) daftar[i01] = Tag("01", "12")
        else if (daftar.isEmpty()) daftar.add(Tag("01", "12"))
        else daftar.add(1, Tag("01", "12"))
        val i54 = daftar.indexOfFirst { it.kode == "54" }
        if (i54 >= 0) {
            daftar[i54] = Tag("54", jumlah.toString())
        } else {
            // Urutan konvensional EMVCo: 54 tepat setelah 53 (mata uang), sebelum 58 (negara).
            val i53 = daftar.indexOfFirst { it.kode == "53" }
            val i58 = daftar.indexOfFirst { it.kode == "58" }
            val pos = when {
                i53 >= 0 -> i53 + 1
                i58 >= 0 -> i58
                else -> daftar.size
            }
            daftar.add(pos, Tag("54", jumlah.toString()))
        }
        val tanpaCrc = tulis(daftar) + "6304"
        return tanpaCrc + crc16(tanpaCrc)
    }

    /** Nominal dari tag 54 bila ada, null bila payload statis (tanpa nominal). */
    fun jumlahDari(payload: String): Long? = parse(payload).firstOrNull { it.kode == "54" }?.nilai?.toLongOrNull()

    /** true bila CRC tag 63 (selalu 8 karakter terakhir: "6304" + 4 hex) cocok dengan isi payload. */
    fun crcValid(payload: String): Boolean {
        if (payload.length < 12) return false
        val idx = payload.length - 8
        if (payload.substring(idx, idx + 4) != "6304") return false
        return crc16(payload.substring(0, idx + 4)).equals(payload.substring(idx + 4), ignoreCase = true)
    }
}
