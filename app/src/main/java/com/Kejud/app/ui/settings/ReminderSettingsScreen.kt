package com.kejud.app.ui.settings

import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kejud.app.data.prefs.ReminderSettings
import com.kejud.app.data.prefs.UserPreferences
import com.kejud.app.data.repository.MedicationScheduleRepository
import com.kejud.app.domain.medication.RamadanSettings
import com.kejud.app.domain.model.MedicationSchedule
import com.kejud.app.ui.AppViewModelProvider
import com.kejud.app.ui.components.DateSelectDialog
import com.kejud.app.ui.components.KejudCard
import com.kejud.app.ui.components.PrimaryButton
import com.kejud.app.ui.components.ScreenHeader
import com.kejud.app.ui.components.SectionLabel
import com.kejud.app.ui.components.parseDateParts
import com.kejud.app.ui.theme.KejudBackground
import com.kejud.app.ui.theme.KejudPink
import com.kejud.app.ui.theme.KejudPinkLight
import com.kejud.app.ui.theme.KejudSurface
import com.kejud.app.ui.theme.KejudTextSecondary
import com.kejud.app.data.worker.NotificationHelper
import com.kejud.app.data.worker.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReminderUiState(
    val loaded: Boolean = false,
    val schedules: List<MedicationSchedule> = emptyList(),
    val settings: ReminderSettings = ReminderSettings(),
    val saved: Boolean = false
)

class ReminderSettingsViewModel(
    private val scheduleRepository: MedicationScheduleRepository,
    private val prefs: UserPreferences,
    private val scheduler: ReminderScheduler
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReminderUiState())
    val uiState: StateFlow<ReminderUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            _uiState.value = ReminderUiState(
                loaded = true,
                schedules = scheduleRepository.getSchedules(),
                settings = prefs.reminderSettings.first()
            )
        }
    }

    fun setScheduleTime(id: Long, hhmm: String) = _uiState.update { s ->
        s.copy(schedules = s.schedules.map { if (it.id == id) it.copy(timeHhmm = hhmm) else it }, saved = false)
    }
    fun updateRamadan(f: (RamadanSettings) -> RamadanSettings) =
        _uiState.update { it.copy(settings = it.settings.copy(ramadan = f(it.settings.ramadan)), saved = false) }
    fun setDoctorReminder(v: Boolean) = _uiState.update { it.copy(settings = it.settings.copy(doctorReminder = v), saved = false) }
    fun setWeekly(v: Boolean) = _uiState.update { it.copy(settings = it.settings.copy(weeklySummary = v), saved = false) }

    /** Keluar akun: hapus tanda sesi lalu panggil [onDone] untuk pindah ke halaman awal. */
    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            prefs.logout()
            onDone()
        }
    }

    fun save() {
        val s = _uiState.value
        viewModelScope.launch {
            s.schedules.forEach { scheduleRepository.save(it) }
            prefs.saveReminderSettings(s.settings)
            scheduler.scheduleNextMedication()
            _uiState.update { it.copy(saved = true) }
        }
    }
}

@Composable
fun ReminderSettingsScreen(
    onBack: (() -> Unit)? = null,
    onLogout: () -> Unit = {},
    viewModel: ReminderSettingsViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var hasPermission by remember { mutableStateOf(NotificationHelper.hasPermission(context)) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasPermission = it }

    fun pickTime(current: String, onPicked: (String) -> Unit) {
        val h = current.substringBefore(':').toIntOrNull() ?: 7
        val m = current.substringAfter(':').toIntOrNull() ?: 0
        TimePickerDialog(context, { _, hh, mm -> onPicked("%02d:%02d".format(hh, mm)) }, h, m, true).show()
    }

    // Dialog tanggal Ramadan: "start" / "end" / null (tertutup). Disimpan sebagai yyyy-MM-dd,
    // format yang dibaca RamadanScheduleShifter.
    var dateTarget by remember { mutableStateOf<String?>(null) }
    dateTarget?.let { target ->
        val isStart = target == "start"
        val current = if (isStart) state.settings.ramadan.startDate else state.settings.ramadan.endDate
        val (y, m, d) = parseDateParts(current, "-", yearFirst = true)
        val thisYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
        DateSelectDialog(
            title = if (isStart) "Ramadan mulai" else "Ramadan selesai",
            initialYear = y, initialMonth = m, initialDay = d,
            minYear = thisYear - 1, maxYear = thisYear + 5,
            onDismiss = { dateTarget = null },
            onConfirm = { yy, mm, dd ->
                val value = "%04d-%02d-%02d".format(yy, mm, dd)
                viewModel.updateRamadan { if (isStart) it.copy(startDate = value) else it.copy(endDate = value) }
                dateTarget = null
            }
        )
    }

    var showLogoutDialog by remember { mutableStateOf(false) }
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Keluar akun?") },
            text = { Text("Catatan kejang dan obat di ponsel ini tidak dihapus. Kamu akan kembali ke halaman awal.") },
            confirmButton = {
                TextButton(onClick = {
                    showLogoutDialog = false
                    viewModel.logout(onLogout)
                }) { Text("Keluar", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showLogoutDialog = false }) { Text("Batal") } }
        )
    }

    Column(Modifier.fillMaxSize().background(KejudBackground).statusBarsPadding().navigationBarsPadding()) {
        Column(Modifier.background(KejudSurface).padding(horizontal = if (onBack != null) 8.dp else 20.dp, vertical = 8.dp)) {
            ScreenHeader("Pengingat obat dan kontrol", onBack = onBack)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                KejudCard(borderColor = KejudPink) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Izinkan notifikasi", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Dibutuhkan agar pengingat minum obat dan kontrol dokter dapat muncul.",
                            style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary
                        )
                        PrimaryButton("Izinkan", { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) })
                    }
                }
            }

            SectionLabel("Jam minum obat")
            KejudCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (state.schedules.isEmpty()) {
                        Text("Belum ada obat. Tambahkan di tab Obat.", style = MaterialTheme.typography.bodyMedium, color = KejudTextSecondary)
                    }
                    state.schedules.groupBy { it.displayName }.entries.forEachIndexed { i, (name, list) ->
                        if (i > 0) HorizontalDivider()
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(name, style = MaterialTheme.typography.titleMedium)
                                Text("${list.size} kali sehari", style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                list.forEach { sch ->
                                    TimeChip(sch.timeHhmm) { pickTime(sch.timeHhmm) { viewModel.setScheduleTime(sch.id, it) } }
                                }
                            }
                        }
                    }
                }
            }

            SectionLabel("Penyesuaian khusus")
            val r = state.settings.ramadan
            KejudCard(borderColor = if (r.enabled) KejudPink else com.kejud.app.ui.theme.KejudBorder) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Mode Ramadan", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Memindahkan jadwal minum obat ke waktu sahur dan setelah berbuka, lalu mengembalikannya otomatis setelah Ramadan berakhir.",
                                style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary
                            )
                        }
                        Switch(checked = r.enabled, onCheckedChange = { v -> viewModel.updateRamadan { it.copy(enabled = v) } })
                    }
                    if (r.enabled) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TimeBox("Sahur", r.sahurHhmm, Modifier.weight(1f)) { pickTime(r.sahurHhmm) { t -> viewModel.updateRamadan { it.copy(sahurHhmm = t) } } }
                            TimeBox("Setelah berbuka", r.iftarHhmm, Modifier.weight(1f)) { pickTime(r.iftarHhmm) { t -> viewModel.updateRamadan { it.copy(iftarHhmm = t) } } }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            DateBox("Mulai", r.startDate, Modifier.weight(1f)) { dateTarget = "start" }
                            DateBox("Selesai", r.endDate, Modifier.weight(1f)) { dateTarget = "end" }
                        }
                        Text(
                            "Isi tanggal Ramadan sesuai kalender Anda; setelah tanggal selesai jadwal kembali ke jam asli. Konsultasikan perubahan jadwal ini dengan dokter Anda sebelum menerapkannya.",
                            style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary
                        )
                    }
                }
            }

            SectionLabel("Pengingat lain")
            KejudCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SwitchRow("Kontrol dokter", "Saat urgensi tinggi atau sangat tinggi", state.settings.doctorReminder, viewModel::setDoctorReminder)
                    HorizontalDivider()
                    SwitchRow("Ringkasan mingguan", "Setiap Minggu pukul 20:00", state.settings.weeklySummary, viewModel::setWeekly)
                }
            }
            if (state.saved) Text("Pengaturan tersimpan.", color = Color_Green, style = MaterialTheme.typography.bodyMedium)

            SectionLabel("Akun")
            OutlinedButton(
                onClick = { showLogoutDialog = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) { Text("Keluar akun") }
        }
        Box(Modifier.background(KejudSurface).padding(horizontal = 20.dp, vertical = 12.dp)) {
            PrimaryButton("Simpan pengaturan", viewModel::save)
        }
    }
}

private val Color_Green = androidx.compose.ui.graphics.Color(0xFF2E7D32)

@Composable
private fun TimeChip(text: String, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(10.dp)).background(KejudPinkLight).clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) { Text(text, style = MaterialTheme.typography.titleMedium, color = KejudPink) }
}

@Composable
private fun TimeBox(label: String, time: String, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(12.dp)).background(KejudBackground).clickable(onClick = onClick).padding(12.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary)
        Text(time, style = MaterialTheme.typography.headlineMedium)
    }
}

@Composable
private fun DateBox(label: String, date: String, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(12.dp)).background(KejudBackground).clickable(onClick = onClick).padding(12.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary)
        Text(
            if (date.isBlank()) "Pilih tanggal" else date,
            style = MaterialTheme.typography.titleMedium,
            color = if (date.isBlank()) KejudTextSecondary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
