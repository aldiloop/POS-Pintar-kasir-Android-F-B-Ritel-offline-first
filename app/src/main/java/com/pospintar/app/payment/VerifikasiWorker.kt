package com.pospintar.app.payment

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.pospintar.app.PosPintarApp
import com.pospintar.app.data.crypto.DatabaseManager
import com.pospintar.app.data.repository.CheckoutUseCase
import com.pospintar.app.data.repository.PaymentUseCase
import com.pospintar.app.data.repository.RoomPortKasir
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

/**
 * Worker verifikasi pembayaran (T13A.4, T13A.10; R39-AC5, AC12).
 *
 * Berjalan periodik saat ada koneksi:
 * - Payment PENDING dengan gatewayOrderId: satu kali cek status (tanpa loop polling;
 *   polling penuh hanya berjalan di layar QR saat kasir menunggu).
 * - Payment manual SUCCESS dengan gatewayOrderId: rekonsiliasi otomatis — bila gateway
 *   menyatakan SUCCESS, verifikasi jadi GATEWAY dan flag perluCekMutasi dihapus.
 * Berhenti sendiri bila tidak ada lagi yang perlu dicek (pekerjaan periodik berikutnya
 * mencoba lagi; hingga 24 jam lewat penjadwalan periodik).
 */
class VerifikasiWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as PosPintarApp).container
        val status = container.databaseManager.buka()
        val db = (status as? DatabaseManager.Status.Siap)?.db ?: return Result.success()
        val gateway = try {
            container.gatewayAktif()
        } catch (e: Exception) {
            null
        } ?: return Result.success()
        val port = RoomPortKasir(db)
        val paymentUseCase = PaymentUseCase(port, CheckoutUseCase(
            port, kodePerangkat = { container.kodePerangkatAktif },
            bukaShiftOtomatis = { container.settingsStore.bukaShiftOtomatis.first() },
        ))
        val verifier = PaymentVerifier(port, paymentUseCase)
        return try {
            for (payment in port.daftarPaymentPendingGateway()) {
                if (payment.kedaluwarsaPada != null && payment.kedaluwarsaPada < System.currentTimeMillis() - 24 * 60 * 60 * 1000L) {
                    continue // Lebih dari 24 jam: berhenti memeriksa (R39-AC5).
                }
                verifier.cekSekali(payment.id, gateway, payment.dibuatOleh ?: "sistem", false)
            }
            for (payment in port.daftarPaymentManualGateway()) {
                paymentUseCase.rekonsiliasiManual(payment.id, gateway)
            }
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    companion object {
        const val NAMA_PERIODIK = "verifikasi-pembayaran-periodik"

        private val batasan get() = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        fun jadwalkanPeriodik(context: Context) {
            val permintaan = PeriodicWorkRequestBuilder<VerifikasiWorker>(15, TimeUnit.MINUTES)
                .setConstraints(batasan)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniquePeriodicWork(NAMA_PERIODIK, ExistingPeriodicWorkPolicy.KEEP, permintaan)
        }
    }
}
