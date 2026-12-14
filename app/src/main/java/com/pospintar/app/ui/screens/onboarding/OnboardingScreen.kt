package com.pospintar.app.ui.screens.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.ui.screens.KartuPilihan
import com.pospintar.app.ui.viewmodel.OnboardingState
import com.pospintar.app.ui.viewmodel.OnboardingViewModel

/**
 * Onboarding 3 langkah (T2.7, R2-AC1/AC2): indikator "Langkah X dari 3" di setiap langkah,
 * tombol Kembali di langkah 2 dan 3, tautan pulihkan backup di langkah 1 (R2-AC5).
 */
@Composable
fun OnboardingScreen(
    onSelesai: () -> Unit,
    onPulihkanBackup: () -> Unit,
    vm: OnboardingViewModel = viewModel(factory = OnboardingViewModel.Factory),
) {
    val state by vm.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.selesai) {
        if (state.selesai) onSelesai()
    }
    BackHandler(enabled = state.langkah > 1 && !state.sedangProses) { vm.kembali() }

    Scaffold(
        bottomBar = {
            // Stitch terbaru: footer datar tanpa bayangan; Lanjut di atas, tautan Pulihkan di bawahnya (langkah 1).
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (state.langkah > 1) {
                        OutlinedButton(
                            onClick = vm::kembali,
                            enabled = !state.sedangProses,
                            modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                        ) { Text(stringResource(R.string.kembali)) }
                    }
                    Button(
                        onClick = vm::lanjut,
                        enabled = state.bolehLanjut,
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                    ) {
                        if (state.sedangProses) {
                            CircularProgressIndicator(modifier = Modifier.padding(4.dp))
                        } else {
                            Text(
                                stringResource(
                                    if (state.langkah == OnboardingState.JUMLAH_LANGKAH) R.string.onboarding_selesai
                                    else R.string.lanjut
                                )
                            )
                        }
                    }
                }
                if (state.langkah == 1) {
                    TextButton(
                        onClick = onPulihkanBackup,
                        enabled = !state.sedangProses,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text(stringResource(R.string.onboarding_punya_backup)) }
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            IndikatorLangkah(state.langkah)
            when (state.langkah) {
                1 -> LangkahJenisUsaha(state, vm::pilihMode)
                2 -> LangkahNamaOutlet(state, vm::ubahNama, vm::pakaiNamaDemo, vm::lanjut)
                else -> LangkahData(state, vm::pilihData)
            }
            state.galat?.let {
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.errorContainer) {
                    Text(stringResource(it), modifier = Modifier.fillMaxWidth().padding(14.dp), color = MaterialTheme.colorScheme.onErrorContainer)
                }
            }
        }
    }
}

/** Header Stitch terbaru: "Langkah X dari 3" kiri, nama aplikasi kanan, progres 3 segmen. */
@Composable
private fun IndikatorLangkah(langkah: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                stringResource(R.string.onboarding_langkah, langkah, OnboardingState.JUMLAH_LANGKAH),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                stringResource(R.string.app_name),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            segmenLangkah(langkah, OnboardingState.JUMLAH_LANGKAH).forEach { aktif ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (aktif) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                )
            }
        }
    }
}

/** Segmen progres onboarding: segmen ke-i aktif bila i < langkah (langkah dijepit 1..jumlah). */
internal fun segmenLangkah(langkah: Int, jumlah: Int): List<Boolean> {
    val aktif = langkah.coerceIn(1, jumlah.coerceAtLeast(1))
    return List(jumlah.coerceAtLeast(0)) { it < aktif }
}

@Composable
private fun Judul(teks: String) {
    Text(
        teks,
        style = MaterialTheme.typography.headlineSmall,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun LangkahJenisUsaha(
    state: OnboardingState,
    onPilih: (ModeUsaha) -> Unit,
) {
    Judul(stringResource(R.string.onboarding_jenis_judul))
    KartuPilihan(
        judul = stringResource(R.string.mode_ritel),
        keterangan = stringResource(R.string.mode_ritel_keterangan),
        terpilih = state.mode == ModeUsaha.RETAIL,
        onPilih = { onPilih(ModeUsaha.RETAIL) },
    )
    KartuPilihan(
        judul = stringResource(R.string.mode_fnb),
        keterangan = stringResource(R.string.mode_fnb_keterangan),
        terpilih = state.mode == ModeUsaha.FNB,
        onPilih = { onPilih(ModeUsaha.FNB) },
    )
    Text(
        stringResource(R.string.onboarding_mode_bisa_diganti),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun LangkahNamaOutlet(
    state: OnboardingState,
    onUbah: (String) -> Unit,
    onPakaiDemo: () -> Unit,
    onLanjut: () -> Unit,
) {
    Judul(stringResource(R.string.onboarding_nama_judul))
    OutlinedTextField(
        value = state.namaOutlet,
        onValueChange = onUbah,
        label = { Text(stringResource(R.string.onboarding_nama_label)) },
        supportingText = {
            Text(
                stringResource(
                    R.string.onboarding_nama_bantuan,
                    state.namaOutlet.length,
                    OnboardingState.PANJANG_NAMA_MAKS,
                )
            )
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            imeAction = ImeAction.Next,
        ),
        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onNext = { onLanjut() }),
        modifier = Modifier.fillMaxWidth(),
    )
    // Chip "Pakai nama demo" hanya di flavor demo; prod tidak menawarkan nama demo.
    if (state.demoTersedia) {
        AssistChip(
            onClick = onPakaiDemo,
            label = { Text(stringResource(R.string.onboarding_pakai_nama_demo)) },
        )
    }
}

@Composable
private fun LangkahData(state: OnboardingState, onPilih: (Boolean) -> Unit) {
    Judul(stringResource(R.string.onboarding_data_judul))
    // Kartu demo hanya di flavor demo; prod hanya menampilkan "Mulai kosong".
    if (state.demoTersedia) {
        KartuPilihan(
            judul = stringResource(R.string.onboarding_data_demo),
            keterangan = stringResource(R.string.onboarding_data_demo_keterangan),
            terpilih = state.pakaiDemo == true,
            onPilih = { onPilih(true) },
        )
    }
    KartuPilihan(
        judul = stringResource(R.string.onboarding_data_kosong),
        keterangan = stringResource(R.string.onboarding_data_kosong_keterangan),
        terpilih = state.pakaiDemo == false,
        onPilih = { onPilih(false) },
    )
}
