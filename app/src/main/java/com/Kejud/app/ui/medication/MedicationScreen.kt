package com.kejud.app.ui.medication

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kejud.app.data.prefs.UserPreferences
import com.kejud.app.data.repository.MedicationRepository
import com.kejud.app.data.repository.MedicationScheduleRepository
import com.kejud.app.data.worker.ReminderScheduler
import com.kejud.app.domain.medication.DayStatus
import com.kejud.app.domain.medication.DoseInstance
import com.kejud.app.domain.medication.DoseStatus
import com.kejud.app.domain.medication.MedicationOverview
import com.kejud.app.domain.medication.MedicationOverviewBuilder
import com.kejud.app.domain.model.MedicationSchedule
import com.kejud.app.ui.AppViewModelProvider
import com.kejud.app.ui.components.KejudCard
import com.kejud.app.ui.components.PrimaryButton
import com.kejud.app.ui.components.ScreenHeader
import com.kejud.app.ui.components.SecondaryButton
import com.kejud.app.ui.components.SectionLabel
import com.kejud.app.ui.theme.KejudAlertBg
import com.kejud.app.ui.theme.KejudAlertBorder
import com.kejud.app.ui.theme.KejudBackground
import com.kejud.app.ui.theme.KejudBorder
import com.kejud.app.ui.theme.KejudPink
import com.kejud.app.ui.theme.KejudSurface
import com.kejud.app.ui.theme.KejudTextSecondary
import com.kejud.app.ui.util.toDayLongText
import com.kejud.app.ui.util.toTimeText
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

data class MedicationUiState(
    val overview: MedicationOverview? = null,
    val hasSchedules: Boolean = false,
    val message: String? = null
)

class MedicationViewModel(
    medicationRepository: MedicationRepository,
    private val scheduleRepository: MedicationScheduleRepository,
    userPreferences: UserPreferences,
    private val scheduler: ReminderScheduler,
    private val clock: () -> Long = { System.currentTimeMillis() }
) : ViewModel() {

    private val ticker = flow { while (true) { emit(clock()); delay(60_000) } }

    val uiState: StateFlow<MedicationUiState> = combine(
        scheduleRepository.observeSchedules(),
        medicationRepository.observeAll(),
        userPreferences.reminderSettings,
        ticker
    ) { schedules, logs, settings, now ->
        MedicationUiState(
            overview = MedicationOverviewBuilder.build(schedules, logs, settings.ramadan, now),
            hasSchedules = schedules.isNotEmpty()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MedicationUiState())

    fun markTaken(dose: DoseInstance) {
        viewModelScope.launch {
            val now = clock()
            scheduleRepository.markTaken(dose.schedule, dose.date.toString(), now, MedicationOverviewBuilder.isOnTime(dose, now))
        }
    }

    /** Membuat satu jadwal per jam; mengembalikan pesan galat atau null bila sukses. */
    fun addMedication(name: String, dosage: String, instruction: String, timesCsv: String, onResult: (String?) -> Unit) {
        val times = timesCsv.split(',', ';', ' ').map { it.trim() }.filter { it.isNotEmpty() }
        if (times.isEmpty()) { onResult("Isi minimal satu jam minum (mis. 07:00)."); return }
        viewModelScope.launch {
            val now = clock()
            for (t in times) {
                val r = scheduleRepository.save(
                    MedicationSchedule(medicationName = name.trim(), dosage = dosage.trim(), instruction = instruction.trim(),
                        timeHhmm = t, createdAt = now)
                )
                if (r.isFailure) { onResult(r.exceptionOrNull()?.message); return@launch }
            }
            scheduler.scheduleNextMedication()
            onResult(null)
        }
    }
}

@Composable
fun MedicationScreen(
    onOpenSettings: () -> Unit,
    viewModel: MedicationViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }
    val o = state.overview

    Column(Modifier.fillMaxSize().background(KejudBackground).statusBarsPadding()) {
        Column(Modifier.background(KejudSurface).padding(horizontal = 20.dp, vertical = 8.dp)) {
            ScreenHeader("Obat", trailing = {
                IconButton(onClick = onOpenSettings) { Icon(Icons.Filled.Settings, contentDescription = "Pengaturan pengingat") }
            })
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (o != null) {
                AdherenceCard(o)
                SectionLabel("Hari ini · ${System.currentTimeMillis().toDayLongText()}")
                if (o.todayDoses.isEmpty()) {
                    Text(
                        if (state.hasSchedules) "Tidak ada dosis terjadwal hari ini." else "Belum ada jadwal obat. Ketuk Tambah obat.",
                        style = MaterialTheme.typography.bodyMedium, color = KejudTextSecondary
                    )
                }
                o.todayDoses.forEach { DoseRow(it, onTake = { viewModel.markTaken(it) }) }
                if (o.missed7Days > 0) {
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(KejudAlertBg)
                            .border(1.dp, KejudAlertBorder, RoundedCornerShape(14.dp)).padding(14.dp)
                    ) {
                        Text("${o.missed7Days} dosis terlewat minggu ini", style = MaterialTheme.typography.titleMedium, color = Color(0xFFC62828))
                        Text("Dosis terlewat ikut menaikkan skor urgensi konsultasi.", style = MaterialTheme.typography.bodySmall, color = Color(0xFF9C2B2B))
                    }
                }
            }
        }
        Box(Modifier.background(KejudBackground).padding(horizontal = 20.dp, vertical = 12.dp)) {
            SecondaryButton("+  Tambah obat", { showAdd = true })
        }
    }
    if (showAdd) AddMedicationDialog(onDismiss = { showAdd = false }, onSave = viewModel::addMedication)
}

@Composable
private fun AdherenceCard(o: MedicationOverview) {
    val pct = o.adherence30?.let { Math.round(it * 100).toInt() }
    KejudCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLabel("Kepatuhan 30 hari", Modifier.weight(1f))
                Text(pct?.let { "$it%" } ?: "-", style = MaterialTheme.typography.headlineMedium, color = Color(0xFFB4530F))
            }
            LinearProgressIndicator(
                progress = { ((o.adherence30 ?: 0.0).toFloat()).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(), color = Color(0xFFB4530F)
            )
            val labels = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                o.week.forEachIndexed { i, st ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.fillMaxWidth().height(36.dp).clip(RoundedCornerShape(8.dp)).background(
                                when (st) { DayStatus.GOOD -> Color(0xFF2E7D32); DayStatus.BAD -> Color(0xFFC62828); DayStatus.NONE -> Color(0xFFEDE3E8) }
                            )
                        )
                        Text(labels[i], style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary)
                    }
                }
            }
        }
    }
}

@Composable
fun DoseRow(dose: DoseInstance, onTake: () -> Unit, modifier: Modifier = Modifier) {
    val taken = dose.status == DoseStatus.TAKEN_ON_TIME || dose.status == DoseStatus.TAKEN_LATE
    val missed = dose.status == DoseStatus.MISSED
    val highlight = !taken
    Row(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(KejudSurface)
            .border(if (highlight && !missed) 1.5.dp else 1.dp, if (missed) KejudAlertBorder else if (highlight) KejudPink else KejudBorder, RoundedCornerShape(14.dp))
            .clickable(enabled = !taken, onClick = onTake).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(32.dp).clip(CircleShape).background(if (taken) Color(0xFF2E7D32) else Color.Transparent)
                .border(2.dp, if (taken) Color(0xFF2E7D32) else if (highlight) KejudPink else KejudBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) { if (taken) Icon(Icons.Filled.Check, contentDescription = "Sudah diminum", tint = Color.White, modifier = Modifier.size(18.dp)) }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(
                dose.schedule.displayName, style = MaterialTheme.typography.titleMedium,
                textDecoration = if (taken) TextDecoration.LineThrough else null,
                color = if (taken) KejudTextSecondary else Color.Unspecified
            )
            val sub = when {
                taken -> "${dose.schedule.instruction.ifBlank { "dosis" }} · diminum ${dose.takenAtMillis?.toTimeText().orEmpty()}"
                missed -> "terlewat"
                else -> "${dose.schedule.instruction.ifBlank { "dosis" }} · belum diminum"
            }
            Text(sub, style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary)
        }
        Text(
            dose.scheduledMillis.toTimeText(), style = MaterialTheme.typography.titleMedium,
            color = if (highlight) KejudPink else KejudTextSecondary
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddMedicationDialog(onDismiss: () -> Unit, onSave: (String, String, String, String, (String?) -> Unit) -> Unit) {
    var name by remember { mutableStateOf("") }
    var dosage by remember { mutableStateOf("") }
    var instruction by remember { mutableStateOf("") }
    var selectedTimes by remember { mutableStateOf<List<String>>(emptyList()) }
    var showTimePicker by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah obat") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama obat") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dosage,
                    onValueChange = { dosage = it },
                    label = { Text("Dosis (mis. 250 mg)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = instruction,
                    onValueChange = { instruction = it },
                    label = { Text("Catatan (mis. 1 tablet, sesudah makan)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Jam minum",
                        style = MaterialTheme.typography.labelLarge,
                        color = KejudTextSecondary
                    )
                    FlowRow(
                        modifier = Modifier.padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        selectedTimes.sorted().forEach { time ->
                            InputChip(
                                selected = true,
                                onClick = { selectedTimes = selectedTimes - time },
                                label = { Text(time) },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Hapus jam $time",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                        AssistChip(
                            onClick = { showTimePicker = true },
                            label = { Text("Tambah jam") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Tambah jam minum",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }

                error?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val timesCsv = selectedTimes.sorted().joinToString(", ")
                onSave(name, dosage, instruction, timesCsv) { err ->
                    if (err == null) onDismiss() else error = err
                }
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = 8,
            initialMinute = 0,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Pilih jam minum") },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val formatted = String.format(
                        Locale.getDefault(),
                        "%02d:%02d",
                        timePickerState.hour,
                        timePickerState.minute
                    )
                    if (formatted !in selectedTimes) {
                        selectedTimes = selectedTimes + formatted
                        error = null
                    }
                    showTimePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Batal") }
            }
        )
    }
}