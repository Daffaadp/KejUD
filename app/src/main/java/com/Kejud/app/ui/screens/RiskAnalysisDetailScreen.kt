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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kejud.app.domain.model.FactorContribution
import com.kejud.app.domain.model.RiskAssessmentResult
import com.kejud.app.domain.model.UrgencyLevel
import com.kejud.app.domain.spkk.TriggerRiskResult
import com.kejud.app.ui.AppViewModelProvider
import com.kejud.app.ui.components.BottomActionBar
import com.kejud.app.ui.components.ClinicalDisclaimer
import com.kejud.app.ui.components.KejudPanel
import com.kejud.app.ui.components.KejudTopBar
import com.kejud.app.ui.components.MenuRow
import com.kejud.app.ui.components.OutlineActionButton
import com.kejud.app.ui.components.PrimaryButton
import com.kejud.app.ui.components.RowDivider
import com.kejud.app.ui.components.SectionCaption
import com.kejud.app.ui.preview.PreviewSamples
import com.kejud.app.ui.theme.KejudBackground
import com.kejud.app.ui.theme.KejudInk
import com.kejud.app.ui.theme.KejudMuted
import com.kejud.app.ui.theme.KejudPrimary
import com.kejud.app.ui.theme.KejudShapes
import com.kejud.app.ui.theme.KejudSpace
import com.kejud.app.ui.theme.KejudSurfaceMuted
import com.kejud.app.ui.theme.KejudSurfaceMutedBorder
import com.kejud.app.ui.theme.KejudText
import com.kejud.app.ui.theme.KejudTheme
import com.kejud.app.ui.theme.UrgencyCritical
import com.kejud.app.ui.theme.UrgencyCriticalSoft
import com.kejud.app.ui.theme.UrgencyHigh
import com.kejud.app.ui.theme.UrgencyMid
import com.kejud.app.ui.theme.color
import com.kejud.app.ui.theme.onColorSoft
import java.util.Locale

private val ID = Locale("id", "ID")

/** Evaluasi urgensi (Figma "HasilEvaluasi"): skor SAW, kategori, alasan skor, ringkasan CF, catatan CDSS. */
@Composable
fun RiskAnalysisDetailScreen(
    onFindHospital: () -> Unit,
    onBack: () -> Unit,
    onOpenSummary: () -> Unit,
    onOpenTriggerAnalysis: () -> Unit,
    viewModel: DashboardViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    RiskAnalysisDetailContent(state.assessment, state.triggerRisk, onBack, onFindHospital, onOpenSummary, onOpenTriggerAnalysis)
}

@Composable
fun RiskAnalysisDetailContent(
    result: RiskAssessmentResult?,
    trigger: TriggerRiskResult?,
    onBack: () -> Unit,
    onFindHospital: () -> Unit,
    onOpenSummary: () -> Unit,
    onOpenTriggerAnalysis: () -> Unit
) {
    Column(Modifier.fillMaxSize().background(KejudBackground)) {
        KejudTopBar("Evaluasi urgensi", onBack = onBack)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = KejudSpace.screen, vertical = KejudSpace.s16)
        ) {
            if (result == null) {
                CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally), color = KejudPrimary)
            } else {
                val score = Math.round(result.sawScore).toInt()
                UrgencyHero(result, score)
                Spacer(Modifier.height(KejudSpace.s12))
                SectionCaption("Mengapa skornya $score · SAW")
                Spacer(Modifier.height(9.dp))
                ReasonList(result.contributions)
                Spacer(Modifier.height(KejudSpace.s12))
                TriggerSummaryCard(trigger, onOpenTriggerAnalysis)
                Spacer(Modifier.height(KejudSpace.s12))
                ClinicalDisclaimer()
                // Rujukan RS (TOPSIS) ditawarkan saat urgensi Tinggi atau Sangat tinggi.
                if (result.urgencyLevel >= UrgencyLevel.TINGGI) {
                    Spacer(Modifier.height(KejudSpace.s12))
                    KejudPanel {
                        MenuRow(
                            Icons.Outlined.LocalHospital, "Cari RS rujukan",
                            onClick = onFindHospital, subtitle = "Poli saraf terdekat, diperingkat TOPSIS",
                            iconBackground = UrgencyCriticalSoft, iconTint = UrgencyCritical
                        )
                    }
                }
            }
        }
        BottomActionBar {
            OutlineActionButton("Analisis pemicu", onOpenTriggerAnalysis)
            PrimaryButton("Lihat ringkasan 30 hari", onOpenSummary, Modifier.weight(1f))
        }
    }
}

@Composable
private fun UrgencyHero(result: RiskAssessmentResult, score: Int) {
    val level = result.urgencyLevel
    val soft = level.onColorSoft()
    Column(
        Modifier
            .fillMaxWidth()
            .clip(KejudShapes.hero)
            .background(level.color())
            .padding(horizontal = KejudSpace.screen, vertical = KejudSpace.s18)
    ) {
        Text("URGENSI KONSULTASI DOKTER", style = KejudText.heroCaption, color = soft)
        Spacer(Modifier.height(KejudSpace.s8))
        Row(horizontalArrangement = Arrangement.spacedBy(KejudSpace.s10)) {
            Text(level.label, style = KejudText.heroLevel, color = Color.White)
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold)) { append("$score") }
                    withStyle(SpanStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium)) { append("/100") }
                },
                color = soft
            )
        }
        Spacer(Modifier.height(KejudSpace.s16))
        // Skala 4 kategori: Rendah 0–24, Sedang 25–49, Tinggi 50–74, Sangat tinggi 75–100. Segmen aktif penuh putih.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(KejudSpace.xs)) {
            UrgencyLevel.entries.forEach { l ->
                Box(
                    Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp))
                        .background(if (l.ordinal <= level.ordinal) Color.White else Color.White.copy(alpha = 0.35f))
                )
            }
        }
        Spacer(Modifier.height(7.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            UrgencyLevel.entries.forEach { l ->
                Text(
                    l.label, style = KejudText.tiny.copy(fontWeight = if (l == level) FontWeight.Bold else FontWeight.Normal),
                    color = soft
                )
            }
        }
        Spacer(Modifier.height(KejudSpace.s14))
        HorizontalDivider(thickness = 1.dp, color = Color.White)
        Spacer(Modifier.height(15.dp))
        Text(result.recommendationText, style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 19.5.sp), color = Color.White)
        if (result.safetyRuleApplied) {
            Spacer(Modifier.height(KejudSpace.s8))
            Text(
                "Kategori dinaikkan oleh aturan pengaman: 2 bangkitan > 5 menit atau lebih dalam 7 hari.",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = Color.White
            )
        }
    }
}

/** Warna titik/poin: ≥ 20 kritis, ≥ 15 tinggi, selebihnya sedang (mengikuti contoh Figma). */
private fun pointColor(points: Int): Color = when {
    points >= 20 -> UrgencyCritical
    points >= 15 -> UrgencyHigh
    else -> UrgencyMid
}

@Composable
private fun ReasonList(items: List<FactorContribution>) {
    KejudPanel(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = KejudSpace.s16, vertical = 5.dp)) {
        if (items.isEmpty()) {
            Text(
                "Belum ada faktor yang menambah skor.",
                style = MaterialTheme.typography.bodyMedium, color = KejudMuted,
                modifier = Modifier.padding(vertical = KejudSpace.s10)
            )
        }
        items.forEachIndexed { i, c ->
            if (i > 0) RowDivider()
            val tint = pointColor(c.points)
            Row(
                Modifier.fillMaxWidth().padding(top = 9.dp, bottom = KejudSpace.s10),
                horizontalArrangement = Arrangement.spacedBy(11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(tint))
                Text(c.detail, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp), color = KejudInk, modifier = Modifier.weight(1f))
                Text("+${c.points}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = tint)
            }
        }
    }
}

@Composable
private fun TriggerSummaryCard(trigger: TriggerRiskResult?, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(KejudShapes.note)
            .background(KejudSurfaceMuted)
            .border(1.dp, KejudSurfaceMutedBorder, KejudShapes.note)
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.spacedBy(KejudSpace.s12),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            val title = if (trigger?.hasData == true) "Risiko dari pemicu: ${trigger.percent}% · ${trigger.category.label}"
            else "Risiko dari pemicu: belum ada jurnal"
            Text(title, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = KejudInk)
            val dominant = trigger?.dominant?.label?.lowercase(ID)
            Text(
                "Certainty Factor dari jurnal pemicu 7 hari dan nilai CF pakar." + (dominant?.let { " Dominan: $it." } ?: ""),
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp), color = KejudMuted
            )
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Buka analisis pemicu", tint = KejudMuted, modifier = Modifier.size(16.dp))
    }
}

@Preview(name = "Evaluasi urgensi", showBackground = true, widthDp = 390, heightDp = 900)
@Composable
private fun RiskAnalysisDetailPreview() {
    KejudTheme {
        RiskAnalysisDetailContent(PreviewSamples.assessment, PreviewSamples.triggerRisk, {}, {}, {}, {})
    }
}
