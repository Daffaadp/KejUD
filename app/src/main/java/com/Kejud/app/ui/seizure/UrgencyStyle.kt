package com.kejud.app.ui.seizure

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.text.input.KeyboardType
import com.kejud.app.data.repository.SeizureRepository
import com.kejud.app.data.storage.AttachmentStore
import com.kejud.app.domain.model.ConsciousnessLevel
import com.kejud.app.domain.model.RecordedBy
import com.kejud.app.domain.model.SeizureActivity
import com.kejud.app.domain.model.SeizureOptions
import com.kejud.app.domain.model.SeizureRecord
import com.kejud.app.domain.model.SeizureType
import com.kejud.app.ui.AppViewModelProvider
import com.kejud.app.ui.components.ChipGroup
import com.kejud.app.ui.components.PrimaryButton
import com.kejud.app.ui.components.ScreenHeader
import com.kejud.app.ui.components.SelectChip
import com.kejud.app.ui.theme.KejudBackground
import com.kejud.app.ui.theme.KejudBorder
import com.kejud.app.ui.theme.KejudPink
import com.kejud.app.ui.theme.KejudPinkLight
import com.kejud.app.ui.theme.KejudSurface
import com.kejud.app.ui.theme.KejudTextSecondary
import com.kejud.app.ui.util.toDurationWords
import com.kejud.app.ui.util.toTimeText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SeizureLogUiState(
    val editId: Long = -1L,
    val step: Int = 1,
    val minutes: String = "0",
    val seconds: String = "0",
    val startMillis: Long = 0L,
    val type: SeizureType = SeizureType.TIDAK_DIKETAHUI,
    val consciousness: ConsciousnessLevel? = null,
    val recordedBy: RecordedBy = RecordedBy.PASIEN_SENDIRI,
    val activity: SeizureActivity? = null,
    val triggers: Set<String> = emptySet(),
    val signs: Set<String> = emptySet(),
    val postIctal: Set<String> = emptySet(),
    val hasInjury: Boolean = false,
    val photoPath: String? = null,
    val videoPath: String? = null,
    /** Masukan kriteria C6 SAW. Opsional; kosong dianggap 0. */
    val recoveryMinutes: String = "",
    val flaggedForDoctor: Boolean = false,
    val notes: String? = null,
    val errorMessage: String? = null,
    val isSaving: Boolean = false,
    val saved: Boolean = false
) {
    val durationSeconds: Int get() = (minutes.toIntOrNull() ?: 0) * 60 + (seconds.toIntOrNull() ?: 0)
    val isEdit: Boolean get() = editId > 0L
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
            SeizureLogUiState(
                editId = savedStateHandle.get<Long>(ARG_EDIT) ?: -1L,
                minutes = (duration / 60).toString(),
                seconds = (duration % 60).toString(),
                startMillis = start
            )
        }
    )
    val uiState: StateFlow<SeizureLogUiState> = _uiState.asStateFlow()

    init {
        val id = _uiState.value.editId
        if (id > 0L) viewModelScope.launch {
            repository.getById(id)?.let { r ->
                _uiState.update {
                    it.copy(
                        minutes = (r.durationSeconds / 60).toString(), seconds = (r.durationSeconds % 60).toString(),
                        startMillis = r.timestamp, type = r.type, consciousness = r.consciousness,
                        recordedBy = r.recordedBy, activity = r.activity, triggers = r.triggers.toSet(),
                        signs = r.signs.toSet(), postIctal = r.postIctalStates.toSet(), hasInjury = r.hasInjury,
                        photoPath = r.attachmentUri, videoPath = r.videoUri,
                        recoveryMinutes = if (r.recoveryMinutes > 0) r.recoveryMinutes.toString() else "",
                        flaggedForDoctor = r.flaggedForDoctor, notes = r.notes
                    )
                }
            }
        }
    }

    fun onMinutes(v: String) = _uiState.update { it.copy(minutes = v.filter(Char::isDigit).take(3), errorMessage = null) }
    fun onSeconds(v: String) = _uiState.update { it.copy(seconds = v.filter(Char::isDigit).take(2), errorMessage = null) }
    fun onType(v: SeizureType) = _uiState.update { it.copy(type = v, errorMessage = null) }
    fun onConsciousness(v: ConsciousnessLevel) = _uiState.update { it.copy(consciousness = v) }
    fun onRecordedBy(v: RecordedBy) = _uiState.update { it.copy(recordedBy = v) }
    fun onActivity(v: SeizureActivity) = _uiState.update { it.copy(activity = v) }
    fun toggleTrigger(v: String) = _uiState.update { it.copy(triggers = it.triggers.toggle(v)) }
    fun toggleSign(v: String) = _uiState.update { it.copy(signs = it.signs.toggle(v)) }
    fun togglePostIctal(v: String) = _uiState.update { it.copy(postIctal = it.postIctal.toggle(v)) }
    fun onInjury(v: Boolean) = _uiState.update { it.copy(hasInjury = v) }
    fun onRecovery(v: String) = _uiState.update { it.copy(recoveryMinutes = v.filter(Char::isDigit).take(3)) }
    fun onPhoto(path: String?) { if (path != null) _uiState.update { it.copy(photoPath = path) } }
    fun onVideo(path: String?) { if (path != null) _uiState.update { it.copy(videoPath = path) } }
    fun back() = _uiState.update { it.copy(step = 1) }

    private fun Set<String>.toggle(v: String) = if (v in this) this - v else this + v

    fun next() {
        val s = _uiState.value
        _uiState.update {
            when {
                s.durationSeconds <= 0 -> it.copy(errorMessage = "Durasi harus lebih dari 0 detik.")
                else -> it.copy(step = 2, errorMessage = null)
            }
        }
    }

    fun save() {
        val s = _uiState.value
        if (s.isSaving) return
        val record = SeizureRecord(
            id = if (s.isEdit) s.editId else 0L,
            timestamp = s.startMillis,
            notes = s.notes,
            attachmentUri = s.photoPath,
            durationSeconds = s.durationSeconds,
            recoveryMinutes = s.recoveryMinutes.toIntOrNull() ?: 0,
            type = s.type,
            activity = s.activity,
            triggers = s.triggers.toList(),
            hasInjury = s.hasInjury,
            lostConsciousness = s.consciousness == ConsciousnessLevel.HILANG,
            missedMedication = "Lupa obat" in s.triggers,
            consciousness = s.consciousness,
            recordedBy = s.recordedBy,
            signs = s.signs.toList(),
            postIctalStates = s.postIctal.toList(),
            videoUri = s.videoPath,
            flaggedForDoctor = s.flaggedForDoctor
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
        const val ARG_EDIT = "editRecordId"
    }
}

@Composable
fun SeizureLogFormRoute(
    onSaved: () -> Unit,
    onClose: () -> Unit,
    attachmentStore: AttachmentStore,
    viewModel: SeizureLogViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.saved) { if (state.saved) onSaved() }
    val scope = rememberCoroutineScope()

    // Kamera: berkas tujuan diingat saat rotasi layar.
    var pendingPhoto by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingVideo by rememberSaveable { mutableStateOf<String?>(null) }
    val takePhoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) viewModel.onPhoto(pendingPhoto)
    }
    val captureVideo = rememberLauncherForActivityResult(ActivityResultContracts.CaptureVideo()) { ok ->
        if (ok) viewModel.onVideo(pendingVideo)
    }
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) scope.launch { viewModel.onPhoto(attachmentStore.importFrom(uri, "jpg")) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KejudBackground)
            .statusBarsPadding()
    ) {
        Column(Modifier.background(KejudSurface).padding(horizontal = 8.dp, vertical = 4.dp)) {
            ScreenHeader(
                title = if (state.step == 1) "Catat kejadian kejang" else "Rincian tambahan",
                onBack = if (state.step == 2) viewModel::back else onClose
            )
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LinearProgressIndicator(progress = { 1f }, modifier = Modifier.weight(1f), color = KejudPink)
                LinearProgressIndicator(
                    progress = { if (state.step == 2) 1f else 0f },
                    modifier = Modifier.weight(1f), color = KejudPink, trackColor = KejudPinkLight
                )
            }
            Text(
                if (state.step == 1) "Langkah 1 dari 2 · isi segera setelah kejang berhenti"
                else "Langkah 2 dari 2 · boleh diisi menyusul",
                style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.step == 1) Step1(state, viewModel) else Step2(
                state, viewModel,
                onTakePhoto = {
                    val (file, uri) = attachmentStore.newCaptureTarget("jpg")
                    pendingPhoto = file.absolutePath; takePhoto.launch(uri)
                },
                onTakeVideo = {
                    val (file, uri) = attachmentStore.newCaptureTarget("mp4")
                    pendingVideo = file.absolutePath; captureVideo.launch(uri)
                },
                onPickPhoto = { pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
            )
            state.errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }

        Column(
            Modifier.background(KejudSurface).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (state.step == 1) {
                PrimaryButton("Lanjut ke langkah 2", viewModel::next)
                TextButton(onClick = viewModel::save, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("Simpan dan lengkapi nanti", color = KejudTextSecondary)
                }
            } else {
                PrimaryButton("Simpan kejadian", viewModel::save, enabled = !state.isSaving)
            }
        }
    }
}

@Composable
private fun Step1(state: SeizureLogUiState, vm: SeizureLogViewModel) {
    // Kartu durasi (otomatis dari pewaktu, bisa diedit)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(KejudPinkLight).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text("Durasi terukur otomatis", style = MaterialTheme.typography.bodySmall, color = KejudPink)
            Text(state.durationSeconds.toDurationWords(), style = MaterialTheme.typography.headlineMedium)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text("Mulai", style = MaterialTheme.typography.bodySmall, color = KejudPink)
            Text(state.startMillis.toTimeText(), style = MaterialTheme.typography.titleMedium)
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = state.minutes, onValueChange = vm::onMinutes, singleLine = true, label = { Text("Menit") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = state.seconds, onValueChange = vm::onSeconds, singleLine = true, label = { Text("Detik") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f)
        )
    }
    Text("Jenis kejang *", style = MaterialTheme.typography.titleMedium)
    TypeDropdown(state.type, vm::onType)
    Text("Mengikuti klasifikasi ILAE 2017", style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary)

    Text("Tingkat kesadaran", style = MaterialTheme.typography.titleMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ConsciousnessLevel.entries.forEach { c ->
            SelectChip(c.label, state.consciousness == c, { vm.onConsciousness(c) })
        }
    }
    Text("Dicatat oleh", style = MaterialTheme.typography.titleMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        RecordedBy.entries.forEach { r -> SelectChip(r.label, state.recordedBy == r, { vm.onRecordedBy(r) }) }
    }
    Text(
        "Penting dicatat karena pasien sering tidak menyadari kejangnya sendiri.",
        style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary
    )
}

@Composable
private fun Step2(
    state: SeizureLogUiState, vm: SeizureLogViewModel,
    onTakePhoto: () -> Unit, onTakeVideo: () -> Unit, onPickPhoto: () -> Unit
) {
    Text("Aktivitas saat bangkitan", style = MaterialTheme.typography.titleMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SeizureActivity.entries.forEach { a -> SelectChip(a.label, state.activity == a, { vm.onActivity(a) }) }
    }
    Text("Pemicu · boleh lebih dari satu", style = MaterialTheme.typography.titleMedium)
    ChipGroup(SeizureOptions.TRIGGERS, { it in state.triggers }, vm::toggleTrigger, { it })
    Text("Tanda penyerta", style = MaterialTheme.typography.titleMedium)
    ChipGroup(SeizureOptions.SIGNS, { it in state.signs }, vm::toggleSign, { it })

    Text("Cedera", style = MaterialTheme.typography.titleMedium)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(KejudSurface)
            .border(1.dp, KejudBorder, RoundedCornerShape(14.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Ada cedera saat kejang", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Switch(checked = state.hasInjury, onCheckedChange = vm::onInjury)
        }
        if (state.hasInjury) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AttachButton("Foto", state.photoPath != null, onTakePhoto, Modifier.weight(1f))
                AttachButton("Video", state.videoPath != null, onTakeVideo, Modifier.weight(1f))
            }
            TextButton(onClick = onPickPhoto) { Text("Pilih foto dari galeri", color = KejudPink) }
        }
    }
    Text("Kondisi pasca-bangkitan", style = MaterialTheme.typography.titleMedium)
    ChipGroup(SeizureOptions.POST_ICTAL, { it in state.postIctal }, vm::togglePostIctal, { it })
    // Tidak ada di Figma; dibutuhkan kriteria C6 SAW (pemulihan lebih dari 30 menit).
    OutlinedTextField(
        value = state.recoveryMinutes, onValueChange = vm::onRecovery, singleLine = true,
        label = { Text("Lama pulih (menit, opsional)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun AttachButton(label: String, done: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(onClick = onClick, modifier = modifier.height(64.dp), shape = RoundedCornerShape(12.dp)) {
        Text(if (done) "$label ✓" else label, color = KejudPink)
    }
}

@Composable
private fun TypeDropdown(selected: SeizureType, onSelected: (SeizureType) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(
            onClick = { expanded = true }, modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp)
        ) { Text(selected.label, modifier = Modifier.weight(1f)) }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            SeizureType.entries.forEach { t ->
                DropdownMenuItem(text = { Text(t.label) }, onClick = { onSelected(t); expanded = false })
            }
        }
    }
}
