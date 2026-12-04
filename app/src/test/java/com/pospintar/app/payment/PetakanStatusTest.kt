package com.pospintar.app.payment

import com.pospintar.app.data.PenyediaGateway
import org.junit.Assert.assertEquals
import org.junit.Test

/** Uji pemetaan status penyedia (T13A.3, R17-AC6): status tak dikenal tetap PENDING. */
class PetakanStatusTest {

    @Test
    fun midtrans() {
        assertEquals(StatusGateway.SUCCESS, petakanStatusPenyedia(PenyediaGateway.MIDTRANS, "settlement"))
        assertEquals(StatusGateway.SUCCESS, petakanStatusPenyedia(PenyediaGateway.MIDTRANS, "capture"))
        assertEquals(StatusGateway.PENDING, petakanStatusPenyedia(PenyediaGateway.MIDTRANS, "pending"))
        assertEquals(StatusGateway.FAILED, petakanStatusPenyedia(PenyediaGateway.MIDTRANS, "deny"))
        assertEquals(StatusGateway.FAILED, petakanStatusPenyedia(PenyediaGateway.MIDTRANS, "cancel"))
        assertEquals(StatusGateway.EXPIRED, petakanStatusPenyedia(PenyediaGateway.MIDTRANS, "expire"))
        assertEquals(StatusGateway.PENDING, petakanStatusPenyedia(PenyediaGateway.MIDTRANS, "aneh"))
        assertEquals(StatusGateway.PENDING, petakanStatusPenyedia(PenyediaGateway.MIDTRANS, null))
    }

    @Test
    fun xendit() {
        assertEquals(StatusGateway.SUCCESS, petakanStatusPenyedia(PenyediaGateway.XENDIT, "COMPLETED"))
        assertEquals(StatusGateway.PENDING, petakanStatusPenyedia(PenyediaGateway.XENDIT, "ACTIVE"))
        assertEquals(StatusGateway.PENDING, petakanStatusPenyedia(PenyediaGateway.XENDIT, "PENDING"))
        assertEquals(StatusGateway.EXPIRED, petakanStatusPenyedia(PenyediaGateway.XENDIT, "EXPIRED"))
        assertEquals(StatusGateway.FAILED, petakanStatusPenyedia(PenyediaGateway.XENDIT, "FAILED"))
        assertEquals(StatusGateway.PENDING, petakanStatusPenyedia(PenyediaGateway.XENDIT, "unknown"))
    }
}
