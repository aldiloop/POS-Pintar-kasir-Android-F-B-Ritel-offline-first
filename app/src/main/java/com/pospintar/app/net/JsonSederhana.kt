package com.pospintar.app.net

/**
 * Parser JSON minimal murni Kotlin (T10A.1, T13A.1).
 *
 * Dipakai untuk membaca respons HTTP sync (R43) dan gateway (R17). Sengaja tidak memakai
 * `org.json`: di unit test JVM, `org.json` hanya stub yang melempar exception, sehingga
 * pemakaian itu akan membuat semua test HTTP gagal di JVM padahal kodenya benar di perangkat.
 * Parser ini hanya mendukung JSON yang valid: objek, array, string (dengan escape), angka,
 * true/false/null. Angka dibaca sebagai Long bila bulat, Double bila ada titik/eksponen.
 */
object JsonSederhana {

    /** Parse teks JSON menjadi nilai: Map, List, String, Long/Double, Boolean, atau null. */
    fun parse(teks: String): Any? {
        val p = Parser(teks)
        val hasil = p.nilai()
        p.lewatiSpasi()
        require(p.selesai()) { "JSON tidak valid: karakter tersisa" }
        return hasil
    }

    fun parseObjek(teks: String): Map<String, Any?>? = parse(teks) as? Map<String, Any?>

    /**
     * Seperti [parseObjek], tetapi JSON rusak atau terlalu dalam menghasilkan null, bukan
     * exception (D4). Dipakai pada jalur yang tidak punya penangkap exception (tes koneksi di
     * ViewModel) atau yang tidak boleh gagal satu batch penuh (payload pull per baris).
     */
    fun parseObjekAman(teks: String): Map<String, Any?>? = try {
        parseObjek(teks)
    } catch (e: IllegalArgumentException) {
        null
    } catch (e: IllegalStateException) {
        null
    }

    /** Batas kedalaman objek/array bersarang (D4): mencegah StackOverflowError pada parser rekursif. */
    const val KEDALAMAN_MAKS = 64

    @Suppress("UNCHECKED_CAST")
    fun parseArray(teks: String): List<Any?>? = parse(teks) as? List<Any?>

    /** Ambil string dari map, atau null bila tidak ada / bukan string. */
    fun str(m: Map<String, Any?>, kunci: String): String? = m[kunci] as? String

    /** Ambil angka (Long/Double) sebagai Long bila bulat, atau null. */
    fun num(m: Map<String, Any?>, kunci: String): Long? = when (val v = m[kunci]) {
        is Long -> v
        is Double -> if (v % 1.0 == 0.0) v.toLong() else null
        is Int -> v.toLong()
        else -> null
    }

    /**
     * Ambil nominal rupiah utuh (A3). Gateway bisa mengirim angka (10000, 10000.0) atau teks
     * desimal (Midtrans `gross_amount` "10000.00"). Hasil null bila tidak ada, kosong, bukan
     * angka, negatif, punya pecahan sen (contoh "10000.50"), atau melebihi batas Long, supaya
     * pemanggil tidak pernah menganggap nominal yang tidak terbaca sebagai cocok.
     */
    fun rupiah(m: Map<String, Any?>, kunci: String): Long? {
        val desimal = when (val v = m[kunci]) {
            is Long -> java.math.BigDecimal.valueOf(v)
            is Int -> java.math.BigDecimal.valueOf(v.toLong())
            is Double -> if (v.isFinite()) java.math.BigDecimal.valueOf(v) else null
            is String -> v.trim().takeIf { it.isNotEmpty() }?.let { runCatching { java.math.BigDecimal(it) }.getOrNull() }
            else -> null
        } ?: return null
        if (desimal.signum() < 0) return null
        return runCatching { desimal.stripTrailingZeros().longValueExact() }.getOrNull()
    }

    fun bool(m: Map<String, Any?>, kunci: String): Boolean? = m[kunci] as? Boolean

    @Suppress("UNCHECKED_CAST")
    fun daftarObjek(m: Map<String, Any?>, kunci: String): List<Map<String, Any?>> =
        (m[kunci] as? List<*>)?.filterIsInstance<Map<String, Any?>>() ?: emptyList()

    @Suppress("UNCHECKED_CAST")
    fun objek(m: Map<String, Any?>, kunci: String): Map<String, Any?>? = m[kunci] as? Map<String, Any?>

    /** Tulis nilai kembali ke teks JSON (untuk payload pull yang diterima sebagai objek). */
    fun tulis(nilai: Any?): String = when (nilai) {
        null -> "null"
        is String -> "\"" + nilai.replace("\\", "\\\\").replace("\"", "\\\"")
            .replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t") + "\""
        is Boolean -> nilai.toString()
        is Number -> nilai.toString()
        is Map<*, *> -> nilai.entries.joinToString(",", "{", "}") { (k, v) -> tulis(k.toString()) + ":" + tulis(v) }
        is List<*> -> nilai.joinToString(",", "[", "]") { tulis(it) }
        else -> tulis(nilai.toString())
    }

    private class Parser(private val teks: String) {
        private var pos = 0
        private var kedalaman = 0

        /** Masuk satu tingkat objek/array; JSON lebih dalam dari [KEDALAMAN_MAKS] dianggap tidak valid. */
        private fun masuk() {
            kedalaman++
            require(kedalaman <= KEDALAMAN_MAKS) { "JSON tidak valid: terlalu dalam" }
        }

        fun selesai(): Boolean = pos >= teks.length

        fun lewatiSpasi() {
            while (pos < teks.length && teks[pos].isWhitespace()) pos++
        }

        fun nilai(): Any? {
            lewatiSpasi()
            require(pos < teks.length) { "JSON tidak valid: berakhir tiba-tiba" }
            return when (val c = teks[pos]) {
                '{' -> {
                    masuk()
                    objek().also { kedalaman-- }
                }
                '[' -> {
                    masuk()
                    array().also { kedalaman-- }
                }
                '"' -> string()
                't', 'f' -> boolean()
                'n' -> nullLiteral()
                else -> angka()
            }
        }

        private fun objek(): Map<String, Any?> {
            pos++ // {
            val hasil = LinkedHashMap<String, Any?>()
            lewatiSpasi()
            if (pos < teks.length && teks[pos] == '}') {
                pos++
                return hasil
            }
            while (true) {
                lewatiSpasi()
                val kunci = string()
                lewatiSpasi()
                require(pos < teks.length && teks[pos] == ':') { "JSON tidak valid: ':' tidak ada" }
                pos++
                hasil[kunci] = nilai()
                lewatiSpasi()
                require(pos < teks.length) { "JSON tidak valid: objek tidak ditutup" }
                when (teks[pos]) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return hasil
                    }
                    else -> error("JSON tidak valid: pemisah objek salah")
                }
            }
        }

        private fun array(): List<Any?> {
            pos++ // [
            val hasil = ArrayList<Any?>()
            lewatiSpasi()
            if (pos < teks.length && teks[pos] == ']') {
                pos++
                return hasil
            }
            while (true) {
                hasil += nilai()
                lewatiSpasi()
                require(pos < teks.length) { "JSON tidak valid: array tidak ditutup" }
                when (teks[pos]) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return hasil
                    }
                    else -> error("JSON tidak valid: pemisah array salah")
                }
            }
        }

        private fun string(): String {
            require(teks[pos] == '"') { "JSON tidak valid: string harus diawali tanda petik" }
            pos++
            val sb = StringBuilder()
            while (pos < teks.length) {
                val c = teks[pos++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        require(pos < teks.length) { "JSON tidak valid: escape tidak lengkap" }
                        when (val e = teks[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                require(pos + 4 <= teks.length) { "JSON tidak valid: \\u tidak lengkap" }
                                sb.append(teks.substring(pos, pos + 4).toInt(16).toChar())
                                pos += 4
                            }
                            else -> error("JSON tidak valid: escape tidak dikenal")
                        }
                    }
                    else -> sb.append(c)
                }
            }
            error("JSON tidak valid: string tidak ditutup")
        }

        private fun boolean(): Boolean {
            return if (teks.startsWith("true", pos)) {
                pos += 4
                true
            } else if (teks.startsWith("false", pos)) {
                pos += 5
                false
            } else {
                error("JSON tidak valid: literal boolean salah")
            }
        }

        private fun nullLiteral(): Any? {
            require(teks.startsWith("null", pos)) { "JSON tidak valid: literal null salah" }
            pos += 4
            return null
        }

        private fun angka(): Any {
            val awal = pos
            while (pos < teks.length && "-+0123456789.eE".contains(teks[pos])) pos++
            val mentah = teks.substring(awal, pos)
            require(mentah.isNotEmpty()) { "JSON tidak valid: angka tidak ada" }
            return if (mentah.contains('.') || mentah.contains('e') || mentah.contains('E')) {
                mentah.toDouble()
            } else {
                mentah.toLong()
            }
        }
    }
}
