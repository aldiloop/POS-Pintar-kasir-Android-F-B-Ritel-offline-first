package com.pospintar.app.util

/**
 * Penyusun objek JSON datar yang sangat kecil untuk payload SyncQueue (T9.2).
 *
 * Sengaja tidak memakai `org.json` (di unit test JVM berupa stub) maupun library tambahan.
 * Hanya mendukung nilai String, Long/Int, Boolean, dan null — cukup untuk payload record.
 * Format payload lengkap ditetapkan di T10.1/T10A.
 */
class JsonRingkas {
    private val sb = StringBuilder("{")
    private var pertama = true

    private fun kunci(k: String) {
        if (!pertama) sb.append(',')
        pertama = false
        tulisString(k)
        sb.append(':')
    }

    fun str(k: String, v: String?): JsonRingkas = apply {
        kunci(k)
        if (v == null) sb.append("null") else tulisString(v)
    }

    fun num(k: String, v: Long?): JsonRingkas = apply {
        kunci(k)
        sb.append(v?.toString() ?: "null")
    }

    fun num(k: String, v: Int?): JsonRingkas = num(k, v?.toLong())

    fun bool(k: String, v: Boolean): JsonRingkas = apply {
        kunci(k)
        sb.append(if (v) "true" else "false")
    }

    fun selesai(): String = sb.toString() + "}"

    private fun tulisString(s: String) {
        sb.append('"')
        for (c in s) {
            when (c) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (c < ' ') sb.append("\\u").append(c.code.toString(16).padStart(4, '0')) else sb.append(c)
            }
        }
        sb.append('"')
    }
}
