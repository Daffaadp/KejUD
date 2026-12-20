package com.kejud.app.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.FilterChip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kejud.app.data.prefs.UserPreferences
import com.kejud.app.data.prefs.UserProfile
import com.kejud.app.ui.AppViewModelProvider
import com.kejud.app.ui.components.DateSelectDialog
import com.kejud.app.ui.components.parseDateParts
import com.kejud.app.ui.theme.KejudBackground
import com.kejud.app.ui.theme.KejudPink
import com.kejud.app.ui.theme.KejudTextSecondary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val name: String = "",
    val birthDate: String = "",
    val gender: String = "",
    val emergencyDigits: String = "",
    val livesAlone: Boolean = false,
    val keepLocalOnly: Boolean = true,
    val isSaving: Boolean = false,
    val saved: Boolean = false
)

class ProfileSetupViewModel(private val prefs: UserPreferences) : ViewModel() {
    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    fun onName(v: String) = _uiState.update { it.copy(name = v.take(30)) }
    fun onBirthDate(v: String) = _uiState.update { it.copy(birthDate = v.take(10)) }
    fun onGender(v: String) = _uiState.update { it.copy(gender = v) }
    fun onEmergency(v: String) = _uiState.update { it.copy(emergencyDigits = v.filter(Char::isDigit).removePrefix("0").take(13)) }
    fun onLivesAlone(v: Boolean) = _uiState.update { it.copy(livesAlone = v) }
    fun onKeepLocal(v: Boolean) = _uiState.update { it.copy(keepLocalOnly = v) }

    fun save() {
        val s = _uiState.value
        if (s.isSaving) return
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            prefs.saveProfile(
                UserProfile(
                    name = s.name.trim(),
                    birthDate = s.birthDate.trim(),
                    gender = s.gender,
                    emergencyContact = if (s.emergencyDigits.isBlank()) "" else "+62${s.emergencyDigits}",
                    livesAlone = s.livesAlone,
                    keepDataLocalOnly = s.keepLocalOnly
                )
            )
            _uiState.update { it.copy(isSaving = false, saved = true) }
        }
    }

    fun skip() {
        viewModelScope.launch {
            prefs.markOnboardingDone()
            _uiState.update { it.copy(saved = true) }
        }
    }
}

@Composable
fun ProfileSetupRoute(
    onDone: () -> Unit,
    viewModel: ProfileSetupViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.saved) { if (state.saved) onDone() }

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
            Text("Langkah 1 dari 2", style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary, modifier = Modifier.weight(1f))
            TextButton(onClick = viewModel::skip) { Text("Lewati") }
        }
        LinearProgressIndicator(progress = { 0.5f }, modifier = Modifier.fillMaxWidth(), color = KejudPink)
        Text("Lengkapi profil", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Data ini membantu menyesuaikan pemantauan. Semuanya bisa diisi nanti.",
            style = MaterialTheme.typography.bodyMedium, color = KejudTextSecondary
        )

        OutlinedTextField(
            value = state.name, onValueChange = viewModel::onName, singleLine = true,
            label = { Text("Nama panggilan") }, modifier = Modifier.fillMaxWidth()
        )
        // Kalender: ketuk kolom untuk memilih tanggal lahir (disimpan sebagai HH/BB/TTTT, sama seperti sebelumnya).
        var showBirthDialog by remember { mutableStateOf(false) }
        if (showBirthDialog) {
            val (y, m, d) = parseDateParts(state.birthDate, "/", yearFirst = false)
            val thisYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
            DateSelectDialog(
                title = "Tanggal lahir",
                initialYear = y, initialMonth = m, initialDay = d,
                minYear = 1900, maxYear = thisYear,
                defaultYear = thisYear - 20,
                notAfterToday = true,
                onDismiss = { showBirthDialog = false },
                onConfirm = { yy, mm, dd ->
                    viewModel.onBirthDate("%02d/%02d/%04d".format(dd, mm, yy))
                    showBirthDialog = false
                }
            )
        }
        Box(Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = state.birthDate, onValueChange = {}, readOnly = true, singleLine = true,
                label = { Text("Tanggal lahir (HH/BB/TTTT)") },
                placeholder = { Text("Pilih tanggal") },
                trailingIcon = { Icon(Icons.Filled.CalendarMonth, contentDescription = "Pilih tanggal lahir") },
                modifier = Modifier.fillMaxWidth()
            )
            // Lapisan transparan di atas kolom supaya seluruh kolom bisa diketuk.
            Box(Modifier.matchParentSize().clickable { showBirthDialog = true })
        }
        Text("Jenis kelamin", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Laki-laki", "Perempuan").forEach { g ->
                FilterChip(selected = state.gender == g, onClick = { viewModel.onGender(g) }, label = { Text(g) })
            }
        }
        OutlinedTextField(
            value = state.emergencyDigits, onValueChange = viewModel::onEmergency, singleLine = true,
            label = { Text("Kontak darurat (opsional)") }, prefix = { Text("+62 ") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth()
        )
        // Masukan kriteria C7 SAW (profil risiko). Tidak ada di Figma; ditambahkan karena dokumen PAIM memakainya.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Tinggal sendiri", style = MaterialTheme.typography.titleMedium)
                Text("Dipakai untuk menilai profil risiko.", style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary)
            }
            Switch(checked = state.livesAlone, onCheckedChange = viewModel::onLivesAlone)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = state.keepLocalOnly, onCheckedChange = viewModel::onKeepLocal)
            Text(
                "Simpan data hanya di ponsel ini sampai saya memilih berbagi ke dokter",
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Spacer(Modifier.height(4.dp))
        Button(
            onClick = viewModel::save,
            enabled = !state.isSaving,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = KejudPink)
        ) { Text("Simpan & lanjutkan") }
        // TODO: Langkah 2 dari 2 tidak ada di desain Figma.
    }
}
