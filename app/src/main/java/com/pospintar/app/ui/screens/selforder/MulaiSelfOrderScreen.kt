package com.pospintar.app.ui.screens.selforder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.AppContainer
import com.pospintar.app.R
import com.pospintar.app.data.Permission
import com.pospintar.app.data.RoleGuard
import com.pospintar.app.selforder.AturanSelfOrder
import com.pospintar.app.selforder.NomorAntrean
import com.pospintar.app.ui.adaptif.batasLebarKonten
import com.pospintar.app.ui.screens.kasir.KartuInfo
import com.pospintar.app.ui.viewmodel.pabrikVm
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Pengaturan + mulai mode self-order di tablet ini (Owner/Manager). */
class MulaiSelfOrderViewModel(private val container: AppContainer) : ViewModel() {
    private val settings = container.settingsStore
    val prefiks: StateFlow<String> = settings.prefiksAntrean.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "A")
    val menit: StateFlow<Int> = settings.batasBayarSelfOrderMenit
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AturanSelfOrder.BATAS_MENIT_DEFAULT)
    val adaQrisStatis: StateFlow<Boolean> = settings.qrisStatis.map { !it.isNullOrBlank() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    val syncAktif: StateFlow<Boolean> = settings.syncAktif.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** Simpan pengaturan lalu kunci tablet ke mode self-order; sesi login ditutup. */
    fun mulai(prefiksBaru: String, menitBaru: Int) {
        if (!RoleGuard.boleh(container.sessionManager.peranAktif.value, Permission.MODE_SELF_ORDER)) return
        viewModelScope.launch {
            settings.setPrefiksAntrean(prefiksBaru)
            settings.setBatasBayarSelfOrderMenit(menitBaru)
            settings.setModeSelfOrder(true)
            // Tablet pelanggan tidak boleh membawa sesi Owner/Manager yang masih terbuka.
            container.sessionManager.keluar()
        }
    }

    companion object {
        val Factory = pabrikVm { MulaiSelfOrderViewModel(it) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MulaiSelfOrderScreen(
    onKembali: () -> Unit,
    vm: MulaiSelfOrderViewModel = viewModel(factory = MulaiSelfOrderViewModel.Factory),
) {
    val prefiks by vm.prefiks.collectAsStateWithLifecycle()
    val menit by vm.menit.collectAsStateWithLifecycle()
    val adaQris by vm.adaQrisStatis.collectAsStateWithLifecycle()
    val syncAktif by vm.syncAktif.collectAsStateWithLifecycle()
    var prefiksTeks by remember { mutableStateOf(prefiks) }
    var menitTeks by remember { mutableStateOf(menit.toString()) }
    var konfirmasi by remember { mutableStateOf(false) }
    LaunchedEffect(prefiks) { prefiksTeks = prefiks }
    LaunchedEffect(menit) { menitTeks = menit.toString() }
    val prefiksSah = NomorAntrean.prefiksValid(prefiksTeks)
    val menitSah = menitTeks.toIntOrNull()?.takeIf { it in AturanSelfOrder.RENTANG_MENIT }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.so_mulai_judul)) },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().batasLebarKonten().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.so_mulai_jelasan), style = MaterialTheme.typography.bodyMedium)
            if (!adaQris) KartuInfo(stringResource(R.string.so_qris_belum_diatur), galat = true)
            KartuInfo(stringResource(if (syncAktif) R.string.so_mulai_sync_aktif else R.string.so_mulai_sync_mati), galat = !syncAktif)
            OutlinedTextField(
                value = prefiksTeks,
                onValueChange = { prefiksTeks = it.trim().uppercase().take(1) },
                label = { Text(stringResource(R.string.so_prefiks)) },
                supportingText = { Text(stringResource(R.string.so_prefiks_jelasan)) },
                isError = !prefiksSah,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = menitTeks,
                onValueChange = { menitTeks = it.filter { c -> c.isDigit() }.take(2) },
                label = { Text(stringResource(R.string.so_batas_menit)) },
                supportingText = { Text(stringResource(R.string.so_batas_menit_jelasan)) },
                isError = menitSah == null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            Text(stringResource(R.string.so_mulai_keamanan), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(
                onClick = { konfirmasi = true },
                enabled = adaQris && prefiksSah && menitSah != null,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) { Text(stringResource(R.string.so_mulai_tombol)) }
        }
    }
    if (konfirmasi) {
        AlertDialog(
            onDismissRequest = { konfirmasi = false },
            title = { Text(stringResource(R.string.so_mulai_tombol)) },
            text = { Text(stringResource(R.string.so_mulai_konfirmasi)) },
            confirmButton = {
                Button(onClick = {
                    konfirmasi = false
                    vm.mulai(prefiksTeks, menitSah ?: AturanSelfOrder.BATAS_MENIT_DEFAULT)
                }) { Text(stringResource(R.string.so_mulai_ya)) }
            },
            dismissButton = { OutlinedButton(onClick = { konfirmasi = false }) { Text(stringResource(R.string.batal)) } },
        )
    }
}
