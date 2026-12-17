package com.kejud.app.ui.seizure

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kejud.app.data.repository.SeizureRepository
import com.kejud.app.domain.model.SeizureActivity
import com.kejud.app.domain.model.SeizureRecord
import com.kejud.app.domain.model.SeizureType
import com.kejud.app.ui.AppViewModelProvider
import com.kejud.app.ui.theme.KejudBackground
import com.kejud.app.ui.theme.KejudPink
import com.kejud.app.ui.theme.KejudTextSecondary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SeizureLogUiState(
    val step: Int = 1,
    val minutes: String = "0",
    val seconds: String = "0",
    val startMillis: Long = 0L,
    val type: SeizureType = SeizureType.TIDAK_DIKETAHUI,
    val activity: SeizureActivity? = null,
    val hasInjury: Boolean = false,
    /** Masukan kriteria C6 SAW. Opsional; kosong dianggap 0. */
    val recoveryMinutes: String = "",
    val errorMessage: String? = null,
    val isSaving: Boolean = false,
    val saved: Boolean = false
) {
    val durationSeconds: Int get() = (minutes.toIntOrNull() ?: 0) * 60 + (seconds.toIntOrNull() ?: 0)
}

class SeizureLogViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: SeizureRepository,
    private val wallClock: () -> Long = { System.currentTimeMillis() }
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        run {
            val duration = savedStateHandle.get<Int>(ARG_DURATION) ?: 0
            val start = savedStateHandle.get<Long>(ARG_START)?.takeIf { it > 0L } ?: wallClock()
            SeizureLogUiState(minutes = (duration / 60).toString(), seconds = (duration % 60).toString(), startMillis = start)
        }
    )
    val uiState: StateFlow<SeizureLogUiState> = _uiState.asStateFlow()

    fun onMinutes(v: String) = _uiState.update { it.copy(minutes = v.filter(Char::isDigit).take(3), errorMessage = null) }
    fun onSeconds(v: String) = _uiState.update { it.copy(seconds = v.filter(Char::isDigit).take(2), errorMessage = null) }
    fun onType(v: SeizureType) = _uiState.update { it.copy(type = v) }
    fun onActivity(v: SeizureActivity) = _uiState.update { it.copy(activity = v) }
    fun onInjury(v: Boolean) = _uiState.update { it.copy(hasInjury = v) }
    fun onRecovery(v: String) = _uiState.update { it.copy(recoveryMinutes = v.filter(Char::isDigit).take(3)) }
    fun back() = _uiState.update { it.copy(step = 1) }

    fun next() {
        if (_uiState.value.durationSeconds <= 0) {
            _uiState.update { it.copy(errorMessage = "Durasi harus lebih dari 0 detik.") }
            return
        }
        _uiState.update { it.copy(step = 2, errorMessage = null) }
    }

    fun save() {
        val s = _uiState.value
        if (s.isSaving) return
        val record = SeizureRecord(
            timestamp = s.startMillis,
            durationSeconds = s.durationSeconds,
            recoveryMinutes = s.recoveryMinutes.toIntOrNull() ?: 0,
            type = s.type,
            activity = s.activity,
            hasInjury = s.hasInjury
        )
        _uiState.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            repository.save(record)
                .onSuccess { _uiState.update { it.copy(isSaving = false, saved = true) } }
                .onFailure { e -> _uiState.update { it.copy(isSaving = false, errorMessage = e.message) } }
        }
    }

    companion object {
        const val ARG_DURATION = "durationSeconds"
        const val ARG_START = "startMillis"
    }
}

@Composable
fun SeizureLogFormRoute(
    onSaved: () -> Unit,
    onClose: () -> Unit,
    viewModel: SeizureLogViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.saved) { if (state.saved) onSaved() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KejudBackground)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Langkah ${state.step} dari 2", style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary, modifier = Modifier.weight(1f))
            TextButton(onClick = onClose) { Text("Tutup") }
        }
        LinearProgressIndicator(progress = { state.step / 2f }, modifier = Modifier.fillMaxWidth(), color = KejudPink)

        if (state.step == 1) {
            Text("Catat kejadian kejang", style = MaterialTheme.typography.headlineMedium)
            Text("Durasi terukur otomatis; dapat diedit manual.", style = MaterialTheme.typography.bodyMedium, color = KejudTextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = state.minutes, onValueChange = viewModel::onMinutes, singleLine = true,
                    label = { Text("Menit") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = state.seconds, onValueChange = viewModel::onSeconds, singleLine = true,
                    label = { Text("Detik") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
            Text("Jenis kejang", style = MaterialTheme.typography.titleMedium)
            TypeDropdown(state.type, viewModel::onType)
            Text("Mengikuti klasifikasi ILAE 2017", style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary)
            state.errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(
                onClick = viewModel::next,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = KejudPink)
            ) { Text("Lanjut ke langkah 2") }
            TextButton(onClick = viewModel::save, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Simpan dan lengkapi nanti")
            }
        } else {
            Text("Rincian tambahan", style = MaterialTheme.typography.headlineMedium)
            Text("Boleh diisi menyusul.", style = MaterialTheme.typography.bodyMedium, color = KejudTextSecondary)
            Text("Aktivitas saat bangkitan", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SeizureActivity.entries.forEach { a ->
                    FilterChip(selected = state.activity == a, onClick = { viewModel.onActivity(a) }, label = { Text(a.label) })
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Ada cedera saat kejang", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Switch(checked = state.hasInjury, onCheckedChange = viewModel::onInjury)
            }
            // Tidak ada di Figma; dibutuhkan kriteria C6 SAW (pemulihan > 30 menit).
            OutlinedTextField(
                value = state.recoveryMinutes, onValueChange = viewModel::onRecovery, singleLine = true,
                label = { Text("Lama pulih (menit, opsional)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            state.errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(
                onClick = viewModel::save,
                enabled = !state.isSaving,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = KejudPink)
            ) { Text("Simpan kejadian") }
            OutlinedButton(onClick = viewModel::back, modifier = Modifier.fillMaxWidth()) { Text("Kembali") }
            // TODO: pemicu, tanda penyerta, kesadaran, dicatat oleh, kondisi pasca-bangkitan, foto/video.
        }
    }
}

@Composable
private fun TypeDropdown(selected: SeizureType, onSelected: (SeizureType) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(selected.label, modifier = Modifier.weight(1f))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            SeizureType.entries.forEach { t ->
                DropdownMenuItem(text = { Text(t.label) }, onClick = { onSelected(t); expanded = false })
            }
        }
    }
}
