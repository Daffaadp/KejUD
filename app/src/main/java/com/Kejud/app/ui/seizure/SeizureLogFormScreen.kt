package com.kejud.app.ui.seizure

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.kejud.app.data.repository.SeizureRepository
import com.kejud.app.data.storage.AttachmentStore
import com.kejud.app.domain.model.SeizureRecord
import com.kejud.app.ui.AppViewModelProvider
import com.kejud.app.ui.components.KejudCard
import com.kejud.app.ui.components.LabeledRow
import com.kejud.app.ui.components.PrimaryButton
import com.kejud.app.ui.components.ScreenHeader
import com.kejud.app.ui.components.SecondaryButton
import com.kejud.app.ui.theme.KejudAlertBg
import com.kejud.app.ui.theme.KejudAlertBorder
import com.kejud.app.ui.theme.KejudBackground
import com.kejud.app.ui.theme.KejudBorder
import com.kejud.app.ui.theme.KejudPink
import com.kejud.app.ui.theme.KejudSurface
import com.kejud.app.ui.theme.KejudTextSecondary
import com.kejud.app.ui.theme.KejudWarnBg
import com.kejud.app.ui.theme.KejudWarnBorder
import com.kejud.app.ui.theme.KejudWarnText
import com.kejud.app.ui.components.ChipGroup
import com.kejud.app.ui.util.toDurationWords
import com.kejud.app.ui.util.toLongDateTimeText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

data class SeizureDetailUiState(
    val loaded: Boolean = false,
    val record: SeizureRecord? = null,
    val deleted: Boolean = false
)

class SeizureDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: SeizureRepository
) : ViewModel() {

    private val recordId: Long = requireNotNull(savedStateHandle.get<Long>(ARG_ID)) { "recordId wajib ada" }
    private val _uiState = MutableStateFlow(SeizureDetailUiState())
    val uiState: StateFlow<SeizureDetailUiState> = _uiState.asStateFlow()

    init { reload() }

    fun reload() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(loaded = true, record = repository.getById(recordId))
        }
    }

    fun toggleFlag() {
        val r = _uiState.value.record ?: return
        viewModelScope.launch {
            repository.save(r.copyWith(flagged = !r.flaggedForDoctor))
            reload()
        }
    }

    fun delete() {
        viewModelScope.launch {
            repository.delete(recordId)
            _uiState.value = _uiState.value.copy(deleted = true)
        }
    }

    companion object { const val ARG_ID = "recordId" }
}

private fun SeizureRecord.copyWith(flagged: Boolean) = SeizureRecord(
    id = id, timestamp = timestamp, notes = notes, attachmentUri = attachmentUri,
    durationSeconds = durationSeconds, recoveryMinutes = recoveryMinutes, type = type, activity = activity,
    triggers = triggers, hasInjury = hasInjury, lostConsciousness = lostConsciousness,
    missedMedication = missedMedication, consciousness = consciousness, recordedBy = recordedBy,
    signs = signs, postIctalStates = postIctalStates, videoUri = videoUri, flaggedForDoctor = flagged
)

@Composable
fun SeizureDetailRoute(
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    attachmentStore: AttachmentStore,
    viewModel: SeizureDetailViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.deleted) { if (state.deleted) onBack() }
    var confirmDelete by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val r = state.record

    Column(Modifier.fillMaxSize().background(KejudBackground).statusBarsPadding()) {
        Column(Modifier.background(KejudSurface).padding(horizontal = 8.dp, vertical = 4.dp)) {
            ScreenHeader(
                title = r?.timestamp?.toLongDateTimeText() ?: "Detail kejadian",
                onBack = onBack,
                trailing = {
                    if (r != null) TextButton(onClick = { onEdit(r.id) }) { Text("Sunting", color = KejudPink) }
                }
            )
        }
        if (r == null) {
            Text(
                if (state.loaded) "Catatan tidak ditemukan." else "Memuat...",
                modifier = Modifier.padding(20.dp), color = KejudTextSecondary
            )
            return@Column
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (r.isProlonged) {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(KejudAlertBg)
                        .border(1.dp, KejudAlertBorder, RoundedCornerShape(14.dp)).padding(14.dp)
                ) {
                    Text("Bangkitan memanjang", style = MaterialTheme.typography.titleMedium, color = Color(0xFFC62828))
                    Text(
                        "Durasi ${r.durationSeconds.toDurationWords()}, melewati ambang 5 menit",
                        style = MaterialTheme.typography.bodySmall, color = Color(0xFF9C2B2B)
                    )
                }
            }
            KejudCard {
                Column {
                    LabeledRow("Jenis kejang", r.type.label)
                    LabeledRow("Durasi", r.durationSeconds.toDurationWords())
                    LabeledRow("Kesadaran", r.consciousness?.label ?: "-")
                    LabeledRow("Aktivitas", r.activity?.label ?: "-")
                    LabeledRow("Pasca-bangkitan", r.postIctalStates.joinToString(", ").ifEmpty { "-" })
                    LabeledRow("Dicatat oleh", r.recordedBy.label)
                    if (r.recoveryMinutes > 0) LabeledRow("Lama pulih", "${r.recoveryMinutes} menit")
                }
            }
            if (r.triggers.isNotEmpty()) {
                Text("Pemicu", style = MaterialTheme.typography.titleMedium)
                ChipGroup(r.triggers, { true }, {}, { it })
            }
            if (r.signs.isNotEmpty()) {
                Text("Tanda penyerta", style = MaterialTheme.typography.titleMedium)
                ChipGroup(r.signs, { false }, {}, { it })
            }
            if (r.hasInjury || r.attachmentUri != null || r.videoUri != null) {
                Text("Cedera dan lampiran", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    r.attachmentUri?.takeIf { attachmentStore.exists(it) }?.let { path ->
                        AsyncImage(
                            model = File(path), contentDescription = "Foto kejadian",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(120.dp).clip(RoundedCornerShape(14.dp))
                        )
                    }
                    r.videoUri?.takeIf { attachmentStore.exists(it) }?.let { path ->
                        Box(
                            Modifier.size(120.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFFEFE3E8))
                                .border(1.dp, KejudBorder, RoundedCornerShape(14.dp))
                                .clickable {
                                    val intent = Intent(Intent.ACTION_VIEW)
                                        .setDataAndType(attachmentStore.uriForPath(path), "video/*")
                                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    runCatching { context.startActivity(intent) }
                                },
                            contentAlignment = Alignment.Center
                        ) { Text("Putar video", style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary) }
                    }
                }
            }
            if (r.flaggedForDoctor) {
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(KejudWarnBg)
                        .border(1.dp, KejudWarnBorder, RoundedCornerShape(12.dp)).padding(12.dp)
                ) { Text("Kejadian ini masuk ringkasan dokter.", style = MaterialTheme.typography.bodySmall, color = KejudWarnText) }
            }
            TextButton(onClick = { confirmDelete = true }) { Text("Hapus catatan", color = MaterialTheme.colorScheme.error) }
        }
        Box(Modifier.background(KejudSurface).padding(horizontal = 20.dp, vertical = 12.dp)) {
            if (r.flaggedForDoctor) SecondaryButton("Keluarkan dari ringkasan dokter", viewModel::toggleFlag)
            else PrimaryButton("Masukkan ke ringkasan dokter", viewModel::toggleFlag)
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Hapus catatan?") },
            text = { Text("Catatan kejang ini akan dihapus dan skor urgensi dihitung ulang.") },
            confirmButton = { TextButton(onClick = { confirmDelete = false; viewModel.delete() }) { Text("Hapus") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Batal") } }
        )
    }
}
