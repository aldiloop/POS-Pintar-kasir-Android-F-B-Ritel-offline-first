package com.pospintar.app.sync

import com.pospintar.app.data.Peran
import com.pospintar.app.data.User
import com.pospintar.app.data.repository.PayloadSync
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit test: payload sync tidak pernah membawa data sensitif (T10A.8, R43-AC7).
 * Hash PIN dan kode pemulihan hanya hidup di SecureStore dan tidak pernah masuk payload.
 */
class SyncPayloadTest {

    @Test fun payloadPenggunaTanpaHashPin() {
        val user = User(
            id = "u1", outletId = null, nama = "Owner", peran = Peran.OWNER,
            createdAt = 1L, updatedAt = 2L,
        )
        val payload = PayloadSync.pengguna(user, 2L).payload
        assertFalse(payload.contains("hash", ignoreCase = true))
        assertFalse(payload.contains("pin_hash", ignoreCase = true))
        assertFalse(payload.contains("kode_pemulihan", ignoreCase = true))
        assertFalse(payload.contains("token", ignoreCase = true))
        assertTrue(payload.contains("\"nama\":\"Owner\""))
    }

    @Test fun payloadMejaTanpaStatusLokal() {
        val meja = com.pospintar.app.data.DiningTable(
            id = "m1", outletId = "o1", nomor = 3, nama = "Meja 3",
            status = com.pospintar.app.data.StatusMeja.OCCUPIED, billAktifId = "bill-1",
            createdAt = 1L, updatedAt = 2L,
        )
        val payload = PayloadSync.meja(meja, 2L).payload
        assertFalse(payload.contains("OCCUPIED"))
        assertFalse(payload.contains("billAktifId"))
        assertTrue(payload.contains("\"nomor\":3"))
    }
}
