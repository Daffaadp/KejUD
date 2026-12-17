package com.kejud.app.ui.caregiver

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kejud.app.data.prefs.UserPreferences
import com.kejud.app.ui.AppViewModelProvider
import com.kejud.app.ui.components.ChipGroup
import com.kejud.app.ui.components.PrimaryButton
import com.kejud.app.ui.components.ScreenHeader
import com.kejud.app.ui.components.SecondaryButton
import com.kejud.app.ui.theme.KejudBackground
import com.kejud.app.ui.theme.KejudTextSecondary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

object PatientCode {
    val REGEX = Regex("^KJD-[A-Z0-9]{4}$")
    fun isValid(code: String) = REGEX.matches(code)
}

data class ConnectUiState(
    val code: String = "",
    val relation: String = RELATIONS.first(),
    val error: String? = null,
    val info: String? = null,
    val linked: Boolean = false
) {
    companion object { val RELATIONS = listOf("Orang tua", "Pasangan", "Saudara", "Pengasuh", "Lainnya") }
}

class ConnectPatientViewModel(private val prefs: UserPreferences) : ViewModel() {
    private val _uiState = MutableStateFlow(ConnectUiState())
    val uiState: StateFlow<ConnectUiState> = _uiState.asStateFlow()

    fun onCode(raw: String) = _uiState.update { it.copy(code = raw.uppercase().take(8), error = null) }
    fun onRelation(r: String) = _uiState.update { it.copy(relation = r) }
    fun onScanQr() = _uiState.update { it.copy(info = "Pindai QR belum tersedia.") }

    fun connect() {
        val s = _uiState.value
        if (!PatientCode.isValid(s.code)) {
            _uiState.update { it.copy(error = "Format kode: KJD-XXXX (huruf besar dan angka).") }
            return
        }
        viewModelScope.launch {
            // Tanpa server, tautan hanya disimpan di ponsel ini.
            prefs.saveLinkedPatient(s.code, s.relation)
            prefs.markOnboardingDone()
            _uiState.update { it.copy(linked = true) }
        }
    }

    fun skip() {
        viewModelScope.launch { prefs.markOnboardingDone(); _uiState.update { it.copy(linked = true) } }
    }
}

@Composable
fun ConnectPatientRoute(
    onDone: () -> Unit,
    onBack: () -> Unit,
    viewModel: ConnectPatientViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val s by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(s.linked) { if (s.linked) onDone() }

    Column(
        Modifier.fillMaxSize().background(KejudBackground).statusBarsPadding()
            .verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScreenHeader("Hubungkan pasien", onBack = onBack)
        Text("Pendamping · Langkah 1 dari 2", style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary)
        Text("Catat kejang atas nama orang terdekat", style = MaterialTheme.typography.bodyMedium, color = KejudTextSecondary)
        Text("Kode pasien", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = s.code, onValueChange = viewModel::onCode, singleLine = true,
            placeholder = { Text("KJD-XXXX") }, isError = s.error != null,
            supportingText = { Text(s.error ?: "Minta pasien membuka Profil › Bagikan ke pendamping.") },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
            modifier = Modifier.fillMaxWidth()
        )
        Text("Hubungan Anda dengan pasien", style = MaterialTheme.typography.titleMedium)
        ChipGroup(ConnectUiState.RELATIONS, { it == s.relation }, viewModel::onRelation, { it })
        PrimaryButton("Hubungkan", viewModel::connect)
        SecondaryButton("Pindai QR dari ponsel pasien", viewModel::onScanQr)
        s.info?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary) }
        Text(
            "Pasien sedang tidak sadar? Anda tetap bisa mencatat sekarang dan menghubungkan nanti.",
            style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary
        )
        SecondaryButton("Lanjut tanpa menghubungkan", viewModel::skip)
    }
}
