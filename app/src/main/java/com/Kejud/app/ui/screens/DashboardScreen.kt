package com.kejud.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kejud.app.domain.model.RiskAssessmentResult
import com.kejud.app.ui.AppViewModelProvider
import com.kejud.app.ui.components.DisclaimerCard
import com.kejud.app.ui.components.KejudCard
import com.kejud.app.ui.medication.DoseRow
import com.kejud.app.domain.medication.DoseStatus
import com.kejud.app.ui.theme.KejudBackground
import com.kejud.app.ui.theme.KejudBorder
import com.kejud.app.ui.theme.KejudPink
import com.kejud.app.ui.theme.KejudSurface
import com.kejud.app.ui.theme.KejudTextSecondary
import com.kejud.app.ui.theme.color
import com.kejud.app.ui.theme.icon
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val SeizureRed = Color(0xFFC62828)

/** Beranda: tombol Kejang Sekarang, kartu Urgensi Konsultasi, dan pintasan. */
@Composable
fun DashboardScreen(
    onStartTimer: () -> Unit,
    onOpenRisk: () -> Unit,
    onOpenHospitals: () -> Unit,
    onOpenFirstAid: () -> Unit,
    onOpenSummary: () -> Unit,
    viewModel: DashboardViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val today = remember { LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale("id", "ID"))) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KejudBackground)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (state.patientName.isBlank()) "Halo" else "Halo, ${state.patientName}",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(today, style = MaterialTheme.typography.bodyMedium, color = KejudTextSecondary)
            }
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(KejudPink),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    state.patientName.firstOrNull()?.uppercase() ?: "K",
                    color = Color.White, fontWeight = FontWeight.Bold
                )
            }
        }

        Button(
            onClick = onStartTimer,
            modifier = Modifier.fillMaxWidth().height(96.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SeizureRed)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Kejang Sekarang", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text("Tekan saat kejang dimulai", style = MaterialTheme.typography.bodySmall, color = Color.White)
            }
        }

        when {
            state.isLoading -> CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
            state.errorMessage != null -> Text(state.errorMessage.orEmpty(), color = MaterialTheme.colorScheme.error)
            else -> state.assessment?.let {
                UrgencyCard(it, it.seizureCount14, state.medication?.missed7Days ?: 0, onOpenRisk)
            }
        }

        state.medication?.let { med ->
            if (med.todayDoses.isNotEmpty()) {
                val taken = med.todayDoses.count { it.status == DoseStatus.TAKEN_ON_TIME || it.status == DoseStatus.TAKEN_LATE }
                KejudCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("OBAT HARI INI", style = MaterialTheme.typography.labelSmall, color = KejudTextSecondary, modifier = Modifier.weight(1f))
                            Text("$taken dari ${med.todayDoses.size} diminum", style = MaterialTheme.typography.bodySmall, color = Color(0xFF2E7D32))
                        }
                        med.todayDoses.forEach { DoseRow(it, onTake = { viewModel.markTaken(it) }) }
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ShortcutTile("Pertolongan pertama", onOpenFirstAid, Modifier.weight(1f))
            ShortcutTile("RS rujukan terdekat", onOpenHospitals, Modifier.weight(1f))
            ShortcutTile("Ringkasan 30 hari", onOpenSummary, Modifier.weight(1f))
        }
        Spacer(Modifier.height(4.dp))
        DisclaimerCard()
    }
}

@Composable
private fun UrgencyCard(result: RiskAssessmentResult, count14: Int, missed: Int, onClick: () -> Unit) {
    val level = result.urgencyLevel
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(KejudSurface)
            .border(1.dp, KejudBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("URGENSI KONSULTASI", style = MaterialTheme.typography.labelSmall, color = KejudTextSecondary)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(level.icon(), contentDescription = null, tint = level.color(), modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(6.dp))
            Text(level.label, style = MaterialTheme.typography.titleMedium, color = level.color(), modifier = Modifier.weight(1f))
            Text("${Math.round(result.sawScore)} dari 100", style = MaterialTheme.typography.titleMedium)
        }
        LinearProgressIndicator(
            progress = { (result.sawScore / 100.0).toFloat().coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(),
            color = level.color()
        )
        Text(
            "$count14 kejang dalam 14 hari · $missed dosis terlewat",
            style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary
        )
    }
}

@Composable
private fun ShortcutTile(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(72.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(KejudSurface)
            .border(1.dp, KejudBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
    }
}

