package com.pospintar.app.util

import java.util.UUID

/** Primary key entity tersinkron: UUID v4 berbentuk String (R43, temuan F10). */
fun idBaru(): String = UUID.randomUUID().toString()

/** Sumber waktu yang dapat diganti di test. */
fun interface Jam {
    fun sekarang(): Long

    companion object {
        val SISTEM = Jam { System.currentTimeMillis() }
    }
}
