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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kejud.app.domain.medication.DoseInstance
import com.kejud.app.domain.medication.DoseStatus
import com.kejud.app.domain.medication.MedicationOverview
import com.kejud.app.domain.model.RiskAssessmentResult
import com.kejud.app.domain.spkk.TriggerRiskResult
import com.kejud.app.ui.AppViewModelProvider
import com.kejud.app.ui.components.InitialAvatar
import com.kejud.app.ui.components.KejudPanel
import com.kejud.app.ui.components.ProgressTrack
import com.kejud.app.ui.components.RowDivider
import com.kejud.app.ui.components.boldMiddle
import com.kejud.app.ui.preview.PreviewSamples
import com.kejud.app.ui.theme.KejudBackground
import com.kejud.app.ui.theme.KejudDisabled
import com.kejud.app.ui.theme.KejudEmergency
import com.kejud.app.ui.theme.KejudInk
import com.kejud.app.ui.theme.KejudMuted
import com.kejud.app.ui.theme.KejudPrimary
import com.kejud.app.ui.theme.KejudPrimaryBorder
import com.kejud.app.ui.theme.KejudPrimarySoft
import com.kejud.app.ui.theme.KejudRing
import com.kejud.app.ui.theme.KejudShapes
import com.kejud.app.ui.theme.KejudSpace
import com.kejud.app.ui.theme.KejudText
import com.kejud.app.ui.theme.KejudTheme
import com.kejud.app.ui.theme.UrgencyLow
import com.kejud.app.ui.theme.color
import com.kejud.app.ui.util.toTimeText
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ID = Locale("id", "ID")

/** Beranda (Figma "Beranda"): Kejang Sekarang, banner jurnal, urgensi konsultasi, obat hari ini, pintasan. */
@Composable
fun DashboardScreen(
    onStartTimer: () -> Unit,
    onOpenRisk: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenTriggerAnalysis: () -> Unit,
    onOpenSummary: () -> Unit,
    viewModel: DashboardViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val today = remember { LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM", ID)) }
    DashboardContent(
        state = state,
        todayLabel = today,
        onStartTimer = onStartTimer,
        onOpenRisk = onOpenRisk,
        onOpenJournal = onOpenJournal,
        onOpenTriggerAnalysis = onOpenTriggerAnalysis,
        onOpenSummary = onOpenSummary,
        onTakeDose = viewModel::markTaken
    )
}

@Composable
fun DashboardContent(
    state: DashboardUiState,
    todayLabel: String,
    onStartTimer: () -> Unit,
    onOpenRisk: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenTriggerAnalysis: () -> Unit,
    onOpenSummary: () -> Unit,
    onTakeDose: (DoseInstance) -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(KejudBackground)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = KejudSpace.screen)
            .padding(top = KejudSpace.top, bottom = KejudSpace.s24)
    ) {
        Greeting(state.patientName, todayLabel)

        Spacer(Modifier.height(KejudSpace.screen))
        EmergencyButton(onStartTimer)
        Spacer(Modifier.height(KejudSpace.s8))
        Text(
            "Tekan saat kejang dimulai. Pewaktu berjalan otomatis.",
            style = MaterialTheme.typography.bodySmall, color = KejudMuted,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
        )
        if (!state.isLoading && !state.journalFilledToday) {
            Spacer(Modifier.height(KejudSpace.s12))
            JournalBanner(onOpenJournal)
        }

        Spacer(Modifier.height(KejudSpace.s18))
        when {
            state.isLoading -> CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally), color = KejudPrimary)
            state.errorMessage != null -> Text(state.errorMessage, color = MaterialTheme.colorScheme.error)
            else -> state.assessment?.let { UrgencyCard(it, state.triggerRisk, onOpenRisk) }
        }

        state.medication?.takeIf { it.todayDoses.isNotEmpty() }?.let {
            Spacer(Modifier.height(KejudSpace.s14))
            TodayMedicationCard(it, onTakeDose)
        }

        Spacer(Modifier.height(KejudSpace.s14))
        Row(horizontalArrangement = Arrangement.spacedBy(KejudSpace.s12)) {
            ShortcutTile(Icons.Outlined.Edit, "Jurnal\npemicu", onOpenJournal, Modifier.weight(1f))
            ShortcutTile(Icons.Outlined.Lightbulb, "Analisis\npemicu", onOpenTriggerAnalysis, Modifier.weight(1f))
            ShortcutTile(Icons.Outlined.BarChart, "Ringkasan\n30 hari", onOpenSummary, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Greeting(name: String, todayLabel: String) {
    Row(verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(KejudSpace.xs)) {
            Text(todayLabel, style = MaterialTheme.typography.bodyMedium, color = KejudMuted)
            Text(
                if (name.isBlank()) "Halo" else "Halo, $name",
                style = MaterialTheme.typography.headlineMedium, color = KejudInk
            )
        }
        InitialAvatar(name, 40.dp, MaterialTheme.typography.titleMedium)
    }
}

/** Tombol darurat 88 dp, merah emergency, bayangan merah lembut (Figma drop-shadow 0 4 7 #d32f2f47). */
@Composable
private fun EmergencyButton(onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(88.dp)
            .shadow(7.dp, KejudShapes.hero, ambientColor = KejudEmergency, spotColor = KejudEmergency)
            .clip(KejudShapes.hero)
            .background(KejudEmergency)
            .clickable(role = Role.Button, onClickLabel = "Mulai pewaktu kejang", onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(KejudSpace.s12, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Outlined.Schedule, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
        Text("Kejang Sekarang", style = KejudText.emergencyButton, color = Color.White)
    }
}

@Composable
private fun JournalBanner(onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(KejudShapes.banner)
            .background(KejudPrimarySoft)
            .border(1.dp, KejudPrimaryBorder, KejudShapes.banner)
            .clickable(onClick = onClick)
            .padding(horizontal = KejudSpace.s14, vertical = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(KejudSpace.s10),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Outlined.Edit, contentDescription = null, tint = KejudPrimary, modifier = Modifier.size(17.dp))
        Text(
            boldMiddle("", "Jurnal pemicu hari ini", " belum diisi"),
            style = MaterialTheme.typography.bodyMedium, color = KejudInk, modifier = Modifier.weight(1f)
        )
        Text("Isi", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = KejudPrimary)
    }
}

@Composable
private fun UrgencyCard(result: RiskAssessmentResult, trigger: TriggerRiskResult?, onClick: () -> Unit) {
    val level = result.urgencyLevel
    val score = Math.round(result.sawScore).toInt()
    KejudPanel(shape = KejudShapes.cardLarge, contentPadding = androidx.compose.foundation.layout.PaddingValues(17.dp), onClick = onClick) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("URGENSI KONSULTASI", style = KejudText.cardCaption, color = KejudMuted, modifier = Modifier.weight(1f))
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Lihat evaluasi", tint = KejudMuted, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(KejudSpace.s10))
        Row(horizontalArrangement = Arrangement.spacedBy(KejudSpace.s10), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.clip(KejudShapes.pill).background(level.color()).padding(horizontal = KejudSpace.s12, vertical = 5.dp)) {
                Text(level.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
            }
            Text("$score", style = KejudText.scoreLarge, color = KejudInk)
            Text("dari 100", style = MaterialTheme.typography.bodyMedium, color = KejudMuted, modifier = Modifier.align(Alignment.Top))
        }
        Spacer(Modifier.height(KejudSpace.s12))
        ProgressTrack(fraction = (result.sawScore / 100.0).toFloat(), color = level.color(), height = 8.dp)
        Spacer(Modifier.height(KejudSpace.s10))
        Text(triggerSummary(trigger), style = MaterialTheme.typography.bodyMedium, color = KejudMuted)
        if (result.safetyRuleApplied) {
            Text(
                "Dinaikkan aturan pengaman: ≥ 2 bangkitan > 5 menit dalam 7 hari.",
                style = MaterialTheme.typography.bodySmall, color = level.color()
            )
        }
    }
}

internal fun triggerSummary(t: TriggerRiskResult?): String = when {
    t == null || !t.hasData -> "Belum ada jurnal pemicu 7 hari terakhir"
    t.dominant == null -> "Risiko pemicu ${t.percent}% · tidak ada pemicu tercatat"
    else -> "Risiko pemicu ${t.percent}% · dominan ${t.dominant!!.label.lowercase(ID)}"
}

@Composable
private fun TodayMedicationCard(med: MedicationOverview, onTake: (DoseInstance) -> Unit) {
    val taken = med.todayDoses.count { it.isTaken }
    KejudPanel(shape = KejudShapes.cardLarge, contentPadding = androidx.compose.foundation.layout.PaddingValues(17.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("OBAT HARI INI", style = KejudText.cardCaption, color = KejudMuted, modifier = Modifier.weight(1f))
            Text(
                "$taken dari ${med.todayDoses.size} diminum",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = UrgencyLow
            )
        }
        Spacer(Modifier.height(KejudSpace.s12))
        med.todayDoses.forEachIndexed { i, dose ->
            if (i > 0) RowDivider()
            DoseLine(dose, onTake = { onTake(dose) })
        }
    }
}

private val DoseInstance.isTaken get() = status == DoseStatus.TAKEN_ON_TIME || status == DoseStatus.TAKEN_LATE

/** Baris dosis Figma: centang hijau 22 dp + teks dicoret bila sudah; cincin 26 dp + jam primary bila belum. */
@Composable
private fun DoseLine(dose: DoseInstance, onTake: () -> Unit) {
    val taken = dose.isTaken
    val missed = dose.status == DoseStatus.MISSED
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = !taken, onClickLabel = "Tandai sudah diminum", onClick = onTake)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(KejudSpace.s12),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(26.dp), contentAlignment = Alignment.Center) {
            if (taken) {
                Box(Modifier.size(22.dp).clip(CircleShape).background(UrgencyLow), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Check, contentDescription = "Sudah diminum", tint = Color.White, modifier = Modifier.size(13.dp))
                }
            } else {
                Box(Modifier.size(26.dp).border(2.dp, if (missed) MaterialTheme.colorScheme.error else KejudRing, CircleShape))
            }
        }
        Text(
            dose.schedule.displayName,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = if (taken) FontWeight.Normal else FontWeight.Medium),
            color = if (taken) KejudDisabled else KejudInk,
            textDecoration = if (taken) TextDecoration.LineThrough else null,
            modifier = Modifier.weight(1f)
        )
        Text(
            if (missed) "terlewat" else dose.scheduledMillis.toTimeText(),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (taken) FontWeight.Normal else FontWeight.SemiBold),
            color = when {
                taken -> KejudDisabled
                missed -> MaterialTheme.colorScheme.error
                else -> KejudPrimary
            }
        )
    }
}

@Composable
private fun ShortcutTile(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    KejudPanel(
        modifier = modifier,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 11.dp, vertical = 15.dp),
        onClick = onClick
    ) {
        Icon(icon, contentDescription = null, tint = KejudPrimary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(KejudSpace.s10))
        Text(
            label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = KejudInk, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
        )
    }
}

@Preview(name = "Beranda", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun DashboardPreview() {
    KejudTheme {
        DashboardContent(
            state = PreviewSamples.dashboard, todayLabel = "Selasa, 9 Desember",
            onStartTimer = {}, onOpenRisk = {}, onOpenJournal = {}, onOpenTriggerAnalysis = {},
            onOpenSummary = {}, onTakeDose = {}
        )
    }
}
