package com.pospintar.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospintar.app.AppContainer
import com.pospintar.app.data.Shift
import com.pospintar.app.shift.EvaluasiTutupShift
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Pop-up "Tutup shift sekarang?" (R26-AC8) di atas semua layar. Tampil bila pengguna yang login
 * punya shift terbuka dan jam pengingat sudah lewat. Shift tidak pernah ditutup otomatis: tombol
 * "Tutup shift" membuka dialog tutup shift (kasir tetap mengisi kas akhir), "Nanti" menunda 30 menit.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PengingatTutupShiftViewModel(private val container: AppContainer) : ViewModel() {
    private val settings = container.settingsStore
    private val sesi = container.sessionManager

    /** Detak tiap 30 detik agar pop-up muncul tepat setelah jamnya lewat. */
    private val detak: Flow<Long> = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(30_000)
        }
    }

    private val shiftSaya: Flow<Shift?> = combine(settings.outletAktifId, sesi.sesi) { o, s -> o to s?.userId }
        .distinctUntilChanged()
        .flatMapLatest { (o, u) ->
            val db = container.databaseManager.database
            if (o == null || u == null || db == null) flowOf(null) else db.shiftDao().observeShiftTerbuka(o, u)
        }

    /** Jam pengingat (teks "21.00") bila pop-up perlu tampil; null = sembunyikan. */
    val tampil: StateFlow<String?> = combine(
        shiftSaya, settings.jamTutupShift, settings.tutupShiftDitundaSampai, detak,
    ) { shift, jamMenit, tunda, sekarang ->
        if (shift != null && jamMenit != null && EvaluasiTutupShift.perluIngatkan(shift.mulai, jamMenit, tunda, sekarang)) {
            EvaluasiTutupShift.teksJam(jamMenit)
        } else {
            null
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private fun tunda() {
        viewModelScope.launch {
            settings.setTutupShiftDitundaSampai(System.currentTimeMillis() + EvaluasiTutupShift.TUNDA_MENIT * 60_000)
        }
    }

    /** "Tutup shift": tunda dulu (agar pop-up tidak muncul lagi bila dialog dibatalkan). */
    fun tutupSekarang() {
        tunda()
        container.mintaTutupShift.value = true
    }

    fun nanti() = tunda()

    companion object {
        val Factory = pabrikVm { PengingatTutupShiftViewModel(it) }
    }
}
