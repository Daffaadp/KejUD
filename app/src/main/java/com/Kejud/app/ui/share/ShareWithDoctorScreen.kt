package com.kejud.app.ui.share

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kejud.app.data.repository.ShareRepository
import com.kejud.app.data.repository.ShareRequest
import com.kejud.app.ui.AppViewModelProvider
import com.kejud.app.ui.components.KejudCard
import com.kejud.app.ui.components.PrimaryButton
import com.kejud.app.ui.components.ScreenHeader
import com.kejud.app.ui.components.SectionLabel
import com.kejud.app.ui.components.SelectChip
import com.kejud.app.ui.theme.KejudBackground
import com.kejud.app.ui.theme.KejudPink
import com.kejud.app.ui.theme.KejudSurface
import com.kejud.app.ui.theme.KejudTextSecondary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ShareUiState(
    val history: Boolean = true,
    val medication: Boolean = true,
    val caregiverNotes: Boolean = true,
    /** Mati secara default (desain). */
    val media: Boolean = false,
    val accessDays: Int? = 30,
    val consent: Boolean = false,
    val message: String? = null
) {
    val canShare: Boolean get() = consent
}

class ShareViewModel(private val repository: ShareRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(ShareUiState())
    val uiState: StateFlow<ShareUiState> = _uiState.asStateFlow()

    fun setHistory(v: Boolean) = _uiState.update { it.copy(history = v) }
    fun setMedication(v: Boolean) = _uiState.update { it.copy(medication = v) }
    fun setNotes(v: Boolean) = _uiState.update { it.copy(caregiverNotes = v) }
    fun setMedia(v: Boolean) = _uiState.update { it.copy(media = v) }
    fun setAccess(days: Int?) = _uiState.update { it.copy(accessDays = days) }
    fun setConsent(v: Boolean) = _uiState.update { it.copy(consent = v) }

    fun share() {
        val s = _uiState.value
        if (!s.canShare) return
        viewModelScope.launch {
            val r = repository.share(ShareRequest(DOCTOR_NAME, s.history, s.medication, s.caregiverNotes, s.media, s.accessDays))
            _uiState.update { it.copy(message = r.exceptionOrNull()?.message ?: "Data dibagikan.") }
        }
    }

    companion object { const val DOCTOR_NAME = "dr. Andi Pratama, Sp.N" }
}

@Composable
fun ShareWithDoctorScreen(
    onBack: () -> Unit,
    viewModel: ShareViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val s by viewModel.uiState.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().background(KejudBackground).statusBarsPadding()) {
        Column(Modifier.background(KejudSurface).padding(horizontal = 8.dp, vertical = 4.dp)) {
            ScreenHeader("Bagikan ke dokter", onBack = onBack)
            Text("Anda yang menentukan apa yang boleh dilihat", style = MaterialTheme.typography.bodySmall,
                color = KejudTextSecondary, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionLabel("Dokter penerima")
            KejudCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp).clip(CircleShape).background(KejudPink), contentAlignment = Alignment.Center) {
                        Text("AP", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    }
                    Column(Modifier.padding(start = 12.dp)) {
                        Text(ShareViewModel.DOCTOR_NAME, style = MaterialTheme.typography.titleMedium)
                        // Tidak menampilkan lencana "Terverifikasi": belum ada verifikasi dokter yang nyata.
                        Text("Neurologi · contoh data lokal, belum terverifikasi", style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary)
                    }
                }
            }
            SectionLabel("Data yang dibagikan")
            KejudCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToggleRow("Riwayat kejang dan skor urgensi", "Termasuk alasan pembentuk skor", s.history, viewModel::setHistory)
                    HorizontalDivider()
                    ToggleRow("Jadwal dan kepatuhan obat", "Log minum obat 30 hari", s.medication, viewModel::setMedication)
                    HorizontalDivider()
                    ToggleRow("Catatan pendamping", "Identitas pencatat tiap kejadian", s.caregiverNotes, viewModel::setNotes)
                    HorizontalDivider()
                    ToggleRow("Foto dan video kejadian", "Lampiran bukti cedera atau bangkitan", s.media, viewModel::setMedia)
                }
            }
            SectionLabel("Lama akses")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectChip("30 hari", s.accessDays == 30, { viewModel.setAccess(30) })
                SelectChip("90 hari", s.accessDays == 90, { viewModel.setAccess(90) })
                SelectChip("Sampai dicabut", s.accessDays == null, { viewModel.setAccess(null) })
            }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFFFCE7EE)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = s.consent, onCheckedChange = viewModel::setConsent)
                Text(
                    "Saya setuju data di atas dilihat oleh dokter ini untuk pemantauan. Akses bisa dicabut kapan saja di Pengaturan.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            s.message?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
        }
        Box(Modifier.background(KejudSurface).padding(horizontal = 20.dp, vertical = 12.dp)) {
            PrimaryButton("Bagikan sekarang", viewModel::share, enabled = s.canShare)
        }
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
