package com.pospintar.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.pospintar.app.ui.adaptif.LocalUkuranLayar
import com.pospintar.app.ui.adaptif.UkuranLayar
import com.pospintar.app.ui.navigation.PosNavHost
import com.pospintar.app.ui.screens.LayarMemuat
import com.pospintar.app.ui.screens.LayarPesan
import com.pospintar.app.ui.screens.auth.KunciSesiOverlay
import com.pospintar.app.ui.screens.backup.PulihkanScreen
import com.pospintar.app.ui.screens.database.DatabaseTerkunciScreen
import com.pospintar.app.ui.theme.PosPintarTheme
import com.pospintar.app.ui.viewmodel.StartupViewModel
import com.pospintar.app.ui.viewmodel.StatusAwal
import kotlinx.coroutines.launch

/**
 * Satu-satunya Activity (T2.3). Seluruh UI Compose (R1-AC2).
 * Urutan: buka database terenkripsi (di luar main thread) → layar sesuai status → NavHost.
 *
 * Ukuran layar (R50): [LocalUkuranLayar] dari WindowSizeClass dipakai seluruh UI untuk memilih
 * tata letak HP/tablet tanpa menduplikasi ViewModel.
 *
 * Sesi (T5.5): setiap sentuhan dicatat sebagai aktivitas; saat sesi terkunci, layar PIN tampil
 * DI ATAS NavHost (NavHost tetap dalam komposisi) sehingga keranjang dan isian tidak hilang.
 */
class MainActivity : ComponentActivity() {

    private val startupViewModel: StartupViewModel by viewModels { StartupViewModel.Factory }

    private val container: AppContainer get() = (application as PosPintarApp).container

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sessionManager = container.sessionManager
        setContent {
            // Perbaikan force close rilis 2026-12-06: JANGAN pakai
            // collectAsStateWithLifecycle() di sini. Fungsi itu membaca
            // LocalLifecycleOwner, yang belum ada saat komposisi pertama
            // setContent jalan — di build rilis (R8) komposisi pertama itu
            // jalan lebih awal sehingga aplikasi langsung mental dengan
            // "CompositionLocal LocalLifecycleOwner not present" (logcat
            // 12:44 WIB, dibuktikan lewat ADB). collectAsState() biasa
            // tidak butuh LifecycleOwner, jadi aman di debug maupun rilis.
            val temaGelap by container.settingsStore.temaGelap.collectAsState(initial = false)
            // Adaptive layout (R50): kelas ukuran jendela dihitung ulang saat rotasi/split-screen
            // (configChanges mencegah Activity dibuat ulang; Compose cukup recompose).
            val ukuranLayar = UkuranLayar.dari(calculateWindowSizeClass(this))
            CompositionLocalProvider(LocalUkuranLayar provides ukuranLayar) {
            PosPintarTheme(gelap = temaGelap) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val status by startupViewModel.status.collectAsState()
                    when (val s = status) {
                        StatusAwal.Memuat -> LayarMemuat()
                        StatusAwal.KunciTidakTerbaca -> {
                            var pulihkan by rememberSaveable { mutableStateOf(false) }
                            if (pulihkan) {
                                // T4A.10: restore dari layar database terkunci (R40-AC5).
                                PulihkanScreen(
                                    onSelesai = startupViewModel::buka,
                                    onKembali = { pulihkan = false },
                                    onBuatBackupDulu = null,
                                )
                            } else {
                                DatabaseTerkunciScreen(
                                    onPulihkan = { pulihkan = true },
                                    onMulaiDariKosong = startupViewModel::mulaiDariKosong,
                                )
                            }
                        }
                        StatusAwal.MigrasiGagal -> LayarPesan(
                            judul = stringResource(R.string.migrasi_gagal_judul),
                            pesan = stringResource(R.string.migrasi_gagal_pesan),
                            teksTombol = stringResource(R.string.coba_lagi),
                            onTombol = startupViewModel::buka,
                        )
                        is StatusAwal.Gagal -> {
                            // status berasal dari delegated property, jadi smart cast tidak
                            // berlaku: pakai cast eksplisit untuk mengambil detail galat.
                            val gagal = status as StatusAwal.Gagal
                            LayarPesan(
                                judul = stringResource(R.string.galat_buka_judul),
                                pesan = stringResource(R.string.galat_buka_pesan),
                                // vc6: detail galat (class + pesan + Caused by) tampil agar bisa
                                // di-screenshot dan dilaporkan, tidak hanya pesan generik.
                                detail = gagal.detail,
                                teksTombol = stringResource(R.string.coba_lagi),
                                onTombol = startupViewModel::buka,
                            )
                        }
                        is StatusAwal.Siap -> {
                            val sesi by sessionManager.sesi.collectAsState()
                            val terkunci by sessionManager.terkunci.collectAsState()
                            val aktif = sesi
                            val tertutup = terkunci && aktif != null
                            Box(Modifier.fillMaxSize()) {
                                // Saat terkunci, isi di bawah tidak terbaca pembaca layar.
                                Box(if (tertutup) Modifier.fillMaxSize().clearAndSetSemantics {} else Modifier.fillMaxSize()) {
                                    PosNavHost(ruteAwal = s.ruteAwal, sesi = sessionManager)
                                }
                                if (terkunci && aktif != null) KunciSesiOverlay(namaPengguna = aktif.nama)
                            }
                        }
                    }
                }
            }
            }
        }
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        container.sessionManager.catatAktivitas()
    }

    override fun onResume() {
        super.onResume()
        container.sessionManager.periksaTimeout()
        // Masa aktivasi (prod): catat jam tertinggi; galat diabaikan di dalamnya.
        container.appScope.launch { container.penjagaAktivasi.catatWaktuTertinggi() }
    }
}
