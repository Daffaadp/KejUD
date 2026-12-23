package com.kejud.app.ui.trigger

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.VerifiedUser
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kejud.app.domain.spkk.TriggerContribution
import com.kejud.app.domain.spkk.TriggerRiskCategory
import com.kejud.app.domain.spkk.TriggerRiskResult
import com.kejud.app.ui.AppViewModelProvider
import com.kejud.app.ui.components.BottomActionBar
import com.kejud.app.ui.components.InfoNote
import com.kejud.app.ui.components.KejudPanel
import com.kejud.app.ui.components.KejudTopBar
import com.kejud.app.ui.components.OutlineActionButton
import com.kejud.app.ui.components.PrimaryButton
import com.kejud.app.ui.components.ProgressTrack
import com.kejud.app.ui.components.RowDivider
import com.kejud.app.ui.components.SectionCaption
import com.kejud.app.ui.components.boldMiddle
import com.kejud.app.ui.preview.PreviewSamples
import com.kejud.app.ui.screens.DashboardViewModel
import com.kejud.app.ui.theme.KejudBackground
import com.kejud.app.ui.theme.KejudInk
import com.kejud.app.ui.theme.KejudMuted
import com.kejud.app.ui.theme.KejudPrimary
import com.kejud.app.ui.theme.KejudPrimaryMuted
import com.kejud.app.ui.theme.KejudShapes
import com.kejud.app.ui.theme.KejudSpace
import com.kejud.app.ui.theme.KejudText
import com.kejud.app.ui.theme.KejudTheme
import com.kejud.app.ui.theme.UrgencyHigh
import com.kejud.app.ui.theme.UrgencyLow
import com.kejud.app.ui.theme.UrgencyMid
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ID = Locale("id", "ID")

private fun TriggerRiskCategory.color(): Color = when (this) {
    TriggerRiskCategory.RENDAH -> UrgencyLow
    TriggerRiskCategory.SEDANG -> UrgencyMid
    TriggerRiskCategory.TINGGI -> UrgencyHigh
}

private fun TriggerRiskCategory.softText(): Color = when (this) {
    TriggerRiskCategory.RENDAH -> Color(0xFFDCEFDD)
    TriggerRiskCategory.SEDANG -> Color(0xFFFFF0D6)
    TriggerRiskCategory.TINGGI -> Color(0xFFFFD9C4)
}

/** Warna cincin penanda pada skala (Figma: #6b4a00 untuk Sedang). */
private fun TriggerRiskCategory.markerRing(): Color = when (this) {
    TriggerRiskCategory.RENDAH -> Color(0xFF1B4D1E)
    TriggerRiskCategory.SEDANG -> Color(0xFF6B4A00)
    TriggerRiskCategory.TINGGI -> Color(0xFF7A2E08)
}

private fun Double.fmt(decimals: Int) = "%.${decimals}f".format(ID, this)

/** Analisis pemicu (Figma "AnalisisPemicu"): hasil Certainty Factor jurnal 7 hari dan saran pencegahan pakar. */
@Composable
fun TriggerAnalysisScreen(
    onBack: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenUrgency: () -> Unit,
    viewModel: DashboardViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    TriggerAnalysisContent(state.triggerRisk, state.isLoading, onBack, onOpenJournal, onOpenUrgency)
}

@Composable
fun TriggerAnalysisContent(
    result: TriggerRiskResult?,
    isLoading: Boolean,
    onBack: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenUrgency: () -> Unit
) {
    val range = result?.let {
        val f = DateTimeFormatter.ofPattern("d", ID)
        val f2 = DateTimeFormatter.ofPattern("d MMMM", ID)
        "${it.windowStart.format(if (it.windowStart.month == it.windowEnd.month) f else f2)}–${it.windowEnd.format(f2)}"
    }
    Column(Modifier.fillMaxSize().background(KejudBackground)) {
        KejudTopBar("Analisis pemicu", subtitle = "7 hari terakhir" + (range?.let { " · $it" } ?: ""), onBack = onBack)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = KejudSpace.screen)
                .padding(top = KejudSpace.s14, bottom = KejudSpace.s16)
        ) {
            when {
                isLoading || result == null -> CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally), color = KejudPrimary)
                !result.hasData -> InfoNote(
                    AnnotatedString("Belum ada jurnal pemicu dalam 7 hari terakhir. Isi jurnal setiap hari agar risiko pemicu dapat dihitung.")
                )
                else -> AnalysisBody(result)
            }
            Spacer(Modifier.height(KejudSpace.s10))
            InfoNote(boldMiddle("Hasil ini alat bantu pemantauan, ", "bukan diagnosis medis", "."))
        }
        BottomActionBar {
            OutlineActionButton("Isi jurnal", onOpenJournal)
            PrimaryButton("Lihat urgensi konsultasi", onOpenUrgency, Modifier.weight(1f))
        }
    }
}

@Composable
private fun AnalysisBody(result: TriggerRiskResult) {
    RiskHero(result)
    Spacer(Modifier.height(KejudSpace.s12))
    SectionCaption("Kontribusi tiap pemicu")
    Spacer(Modifier.height(KejudSpace.s8))
    KejudPanel {
        if (result.contributions.isEmpty()) {
            Text(
                "Tidak ada pemicu yang dialami dalam 7 hari terakhir.",
                style = MaterialTheme.typography.bodyMedium, color = KejudMuted,
                modifier = Modifier.padding(vertical = KejudSpace.s12)
            )
        }
        result.contributions.forEachIndexed { i, c ->
            if (i > 0) RowDivider()
            ContributionRow(c, if (i == 0) KejudPrimary else KejudPrimaryMuted)
        }
        if (result.contributions.isNotEmpty()) {
            RowDivider()
            Text(
                combinedFormula(result),
                style = KejudText.note.copy(lineHeight = 14.sp),
                color = KejudMuted,
                modifier = Modifier.padding(vertical = 9.dp)
            )
        }
    }
    if (result.contributions.isNotEmpty()) {
        Spacer(Modifier.height(KejudSpace.s12))
        SectionCaption("Saran pencegahan dari pakar")
        Spacer(Modifier.height(KejudSpace.s8))
        KejudPanel {
            result.contributions.take(3).forEachIndexed { i, c ->
                if (i > 0) RowDivider()
                Column(Modifier.padding(top = KejudSpace.s10, bottom = 11.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(c.factor.label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = KejudInk)
                    Text(c.factor.prevention, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp, lineHeight = 18.8.sp), color = KejudMuted)
                }
            }
            Row(
                Modifier.padding(top = 2.dp, bottom = KejudSpace.s10),
                horizontalArrangement = Arrangement.spacedBy(KejudSpace.s6),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = UrgencyLow, modifier = Modifier.size(14.dp))
                // Nilai CF dan saran masih usulan awal (BPMN panel A); ganti dengan nama pakar setelah ditetapkan.
                Text("Usulan awal · menunggu penetapan dokter saraf", style = MaterialTheme.typography.labelMedium, color = KejudMuted)
            }
        }
    }
}

/** Kartu hero berwarna kategori: label, persen, skala 3 segmen dengan penanda, pemicu dominan. */
@Composable
private fun RiskHero(result: TriggerRiskResult) {
    val cat = result.category
    val soft = cat.softText()
    Column(
        Modifier
            .fillMaxWidth()
            .clip(KejudShapes.hero)
            .background(cat.color())
            .padding(horizontal = 19.dp, vertical = 17.dp)
    ) {
        Text("RISIKO KEJANG DARI PEMICU", style = KejudText.heroCaption, color = soft)
        Spacer(Modifier.height(KejudSpace.s6))
        Row(horizontalArrangement = Arrangement.spacedBy(KejudSpace.s10)) {
            Text(cat.label, style = KejudText.heroLevelSmall, color = Color.White)
            Text("${result.percent}%", style = KejudText.heroSuffix, color = soft)
        }
        Spacer(Modifier.height(KejudSpace.s16))
        CategoryScale(result.percent, cat.markerRing())
        Spacer(Modifier.height(7.dp))
        Row(Modifier.fillMaxWidth()) {
            Text("Rendah <40%", style = KejudText.tiny, color = soft, modifier = Modifier.weight(1f))
            Text("Sedang 40–69%", style = KejudText.tiny, color = soft, modifier = Modifier.weight(1f))
            Text("Tinggi ≥70%", style = KejudText.tiny, color = soft, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
        }
        Spacer(Modifier.height(KejudSpace.s12))
        HorizontalDivider(thickness = 1.dp, color = Color.White)
        Spacer(Modifier.height(13.dp))
        val dominant = result.dominant
        Text(
            if (dominant != null) boldMiddle("Pemicu dominan: ", dominant.label.lowercase(ID))
            else AnnotatedString("Tidak ada pemicu dominan"),
            style = MaterialTheme.typography.bodyMedium, color = Color.White
        )
    }
}

/** Skala 3 segmen (<40, 40–69, ≥70). Penanda diletakkan proporsional di dalam segmen kategorinya. */
@Composable
private fun CategoryScale(percent: Int, ring: Color) {
    val p = percent.coerceIn(0, 100)
    val position = when {
        p < 40 -> (p / 40f) / 3f
        p < 70 -> (1f + (p - 40) / 30f) / 3f
        else -> (2f + (p - 70) / 30f) / 3f
    }
    BoxWithConstraints(Modifier.fillMaxWidth().height(14.dp), contentAlignment = Alignment.CenterStart) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(KejudSpace.xs)) {
            repeat(3) { Box(Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color.White)) }
        }
        Box(
            Modifier
                .offset(x = (maxWidth - 14.dp) * position)
                .size(14.dp)
                .clip(CircleShape)
                .background(Color.White)
                .border(3.dp, ring, CircleShape)
        )
    }
}

@Composable
private fun ContributionRow(c: TriggerContribution, barColor: Color) {
    Column(Modifier.padding(top = KejudSpace.s10, bottom = 11.dp), verticalArrangement = Arrangement.spacedBy(KejudSpace.s6)) {
        Row(Modifier.fillMaxWidth()) {
            Text(c.factor.label, style = MaterialTheme.typography.titleSmall, color = KejudInk, modifier = Modifier.weight(1f))
            Text(c.cf.fmt(2), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = barColor)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(KejudSpace.s10), verticalAlignment = Alignment.CenterVertically) {
            ProgressTrack(c.cf.toFloat(), barColor, Modifier.weight(1f), height = 6.dp)
            Text(
                "CF pakar × Anda = ${c.factor.expertCf.fmt(1)} × ${c.belief.cf.fmt(1)}",
                style = MaterialTheme.typography.labelMedium, color = KejudMuted
            )
        }
    }
}

/** Rumus gabungan seperti di Figma untuk 2 pemicu; untuk lebih dari 2 ditampilkan bentuk umumnya. */
private fun combinedFormula(r: TriggerRiskResult): AnnotatedString {
    val cfs = r.contributions.map { it.cf }
    val total = r.combinedCf.fmt(2)
    val prefix = when (cfs.size) {
        1 -> "Gabungan: ${cfs[0].fmt(2)} = "
        2 -> "Gabungan: ${cfs[0].fmt(2)} + ${cfs[1].fmt(2)} × (1 − ${cfs[0].fmt(2)}) = "
        else -> "Gabungan ${cfs.size} pemicu, satu per satu: CF gab + CFᵢ × (1 − CF gab) = "
    }
    return boldMiddle(prefix, total)
}

@Preview(name = "Analisis pemicu", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun TriggerAnalysisPreview() {
    KejudTheme { TriggerAnalysisContent(PreviewSamples.triggerRisk, false, {}, {}, {}) }
}

@Preview(name = "Analisis pemicu · kosong", showBackground = true, widthDp = 390, heightDp = 600)
@Composable
private fun TriggerAnalysisEmptyPreview() {
    KejudTheme {
        TriggerAnalysisContent(
            com.kejud.app.domain.spkk.CertaintyFactorCalculator().evaluate(emptyList(), PreviewSamples.today),
            false, {}, {}, {}
        )
    }
}
