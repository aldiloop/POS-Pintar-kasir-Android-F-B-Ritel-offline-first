package com.pospintar.app.ui.screens.outlet

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.AppContainer
import com.pospintar.app.R
import com.pospintar.app.data.Outlet
import com.pospintar.app.data.PengaturanStruk
import com.pospintar.app.ui.screens.KartuPos
import com.pospintar.app.ui.screens.TombolUtama
import com.pospintar.app.ui.theme.RadiusPos
import com.pospintar.app.ui.viewmodel.pabrikVm
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * Pengaturan Struk (terapan 2026-12-16, acuan 06-pengaturan-struk.png): nama toko, alamat,
 * nama kasir, pesan bawah, dan pratinjau struk yang ikut berubah saat mengetik. Nama/alamat
 * tersimpan di entitas Outlet; nama kasir & pesan bawah di DataStore.
 */
class PengaturanStrukViewModel(private val container: AppContainer) : ViewModel() {
    private val repo = container.repositori
    private val settings = container.settingsStore

    val outlet: StateFlow<Outlet?> = combine(
        repo.outlet.observeSemua(),
        settings.outletAktifId,
    ) { daftar, id -> daftar.firstOrNull { it.id == id } ?: daftar.firstOrNull() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val struk: StateFlow<PengaturanStruk> = settings.struk
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PengaturanStruk())

    private val _tersimpan = MutableStateFlow(false)
    val tersimpan = _tersimpan.asStateFlow()

    fun tersimpanDitampilkan() { _tersimpan.value = false }

    fun simpan(namaToko: String, alamat: String, namaKasir: String, pesanBawah: String) {
        viewModelScope.launch {
            val userId = container.sessionManager.sesi.value?.userId ?: return@launch
            val o = outlet.value ?: return@launch
            if (namaToko.isBlank()) return@launch
            runCatching {
                repo.outlet.ubahOutlet(o.id, namaToko.trim(), alamat.trim().ifEmpty { null }, o.kodeStruk, o.mode, userId)
                settings.setStruk(namaKasir, pesanBawah)
            }.onSuccess { _tersimpan.value = true }
        }
    }

    companion object {
        val Factory = pabrikVm { PengaturanStrukViewModel(it) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PengaturanStrukScreen(
    onKembali: () -> Unit,
    vm: PengaturanStrukViewModel = viewModel(factory = PengaturanStrukViewModel.Factory),
) {
    val outlet by vm.outlet.collectAsStateWithLifecycle()
    val struk by vm.struk.collectAsStateWithLifecycle()
    val tersimpan by vm.tersimpan.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val teksTersimpan = stringResource(R.string.struk_pengaturan_tersimpan)

    var namaToko by rememberSaveable { mutableStateOf("") }
    var alamat by rememberSaveable { mutableStateOf("") }
    var namaKasir by rememberSaveable { mutableStateOf("") }
    var pesanBawah by rememberSaveable { mutableStateOf(PengaturanStruk.PESAN_DEFAULT) }

    // Isi sekali per outlet yang dimuat; pengguna tetap bisa mengedit setelahnya.
    LaunchedEffect(outlet?.id, struk.namaKasir) {
        val o = outlet ?: return@LaunchedEffect
        if (namaToko.isEmpty()) namaToko = o.nama
        if (alamat.isEmpty()) alamat = o.alamat.orEmpty()
        namaKasir = struk.namaKasir
        pesanBawah = struk.pesanBawah
    }
    LaunchedEffect(tersimpan) {
        if (tersimpan) {
            snackbar.showSnackbar(teksTersimpan)
            vm.tersimpanDitampilkan()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.struk_pengaturan_judul), fontWeight = FontWeight.SemiBold)
                        Text(
                            stringResource(R.string.struk_pengaturan_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            TombolUtama(
                teks = stringResource(R.string.simpan),
                onClick = { vm.simpan(namaToko, alamat, namaKasir, pesanBawah) },
                modifier = Modifier.padding(20.dp),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            KolomStruk(stringResource(R.string.struk_nama_toko)) {
                OutlinedTextField(
                    value = namaToko,
                    onValueChange = { namaToko = it },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    singleLine = true,
                    shape = RoundedCornerShape(RadiusPos.chip),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.tertiary,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ),
                )
            }
            KolomStruk(stringResource(R.string.struk_alamat_toko)) {
                OutlinedTextField(
                    value = alamat,
                    onValueChange = { alamat = it },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    placeholder = { Text(stringResource(R.string.struk_alamat_placeholder)) },
                    singleLine = true,
                    shape = RoundedCornerShape(RadiusPos.chip),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.tertiary,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ),
                )
            }
            KolomStruk(stringResource(R.string.struk_nama_kasir)) {
                OutlinedTextField(
                    value = namaKasir,
                    onValueChange = { namaKasir = it },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    singleLine = true,
                    shape = RoundedCornerShape(RadiusPos.chip),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.tertiary,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ),
                )
            }
            KolomStruk(stringResource(R.string.struk_pesan_bawah)) {
                OutlinedTextField(
                    value = pesanBawah,
                    onValueChange = { pesanBawah = it },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    singleLine = true,
                    shape = RoundedCornerShape(RadiusPos.chip),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.tertiary,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ),
                )
            }

            Text(
                stringResource(R.string.struk_pratinjau),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 6.dp),
            )
            PratinjauStruk(namaToko, alamat, namaKasir, pesanBawah)
            androidx.compose.foundation.layout.Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun KolomStruk(label: String, isi: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        isi()
    }
}

/** Pratinjau struk: isi contoh tetap (bukan data nyata) agar tata letak terlihat langsung. */
@Composable
private fun PratinjauStruk(namaToko: String, alamat: String, namaKasir: String, pesanBawah: String) {
    KartuPos(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                namaToko.ifEmpty { stringResource(R.string.struk_nama_toko_placeholder) },
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
            Text(
                alamat.ifEmpty { stringResource(R.string.struk_alamat_placeholder_preview) },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
            BarisPratinjau(stringResource(R.string.struk_no), "AS-20261216-0001")
            BarisPratinjau(stringResource(R.string.struk_tanggal), "16 Des 2026, 14.25")
            BarisPratinjau(stringResource(R.string.struk_kasir), namaKasir.ifEmpty { "-" })
            GarisPutus()
            BarisPratinjau(stringResource(R.string.struk_contoh_item), "Rp4.000")
            Text(
                stringResource(R.string.struk_contoh_qty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            GarisPutus()
            Row(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.struk_total), style = MaterialTheme.typography.titleMedium)
                Text(
                    "Rp4.000",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Right,
                )
            }
            BarisPratinjau(stringResource(R.string.struk_tunai), "Rp4.000")
            BarisPratinjau(stringResource(R.string.struk_kembalian), "Rp0")
            if (pesanBawah.isNotBlank()) {
                Text(
                    pesanBawah,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun BarisPratinjau(kiri: String, kanan: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(kiri, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(kanan, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Right)
    }
}

@Composable
private fun GarisPutus() {
    Canvas(Modifier.fillMaxWidth().padding(vertical = 4.dp).height(1.dp)) {
        val garis = 4.dp.toPx()
        val lebar = size.width
        var x = 0f
        while (x < lebar) {
            drawLine(
                color = androidx.compose.ui.graphics.Color.LightGray,
                start = androidx.compose.ui.geometry.Offset(x, 0f),
                end = androidx.compose.ui.geometry.Offset(x + garis, 0f),
                strokeWidth = size.height,
            )
            x += garis * 2
        }
    }
}
