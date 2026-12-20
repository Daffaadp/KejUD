package com.kejud.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kejud.app.domain.model.UrgencyLevel
import com.kejud.app.ui.AppViewModelProvider
import com.kejud.app.ui.components.DisclaimerCard
import com.kejud.app.ui.theme.KejudBackground
import com.kejud.app.ui.theme.KejudPink
import com.kejud.app.ui.theme.KejudSurface
import com.kejud.app.ui.theme.KejudTextSecondary
import com.kejud.app.ui.theme.color

/** Layar Hasil Evaluasi: skor SAW, kategori, dan alasan skor (kontribusi tiap kriteria). */
@Composable
fun RiskAnalysisDetailScreen(
    onFindHospital: () -> Unit,
    onBack: () -> Unit,
    onOpenSummary: () -> Unit,
    viewModel: DashboardViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val result = state.assessment

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KejudBackground)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Evaluasi urgensi", style = MaterialTheme.typography.headlineMedium)
        if (result == null) {
            Text("Memuat...", color = KejudTextSecondary)
        } else {
            val level = result.urgencyLevel
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(level.color())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("URGENSI KONSULTASI DOKTER", color = Color.White, style = MaterialTheme.typography.labelSmall)
                Text(level.label, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Text("${Math.round(result.sawScore)}/100", color = Color.White, style = MaterialTheme.typography.titleMedium)
            }

            // Skala 4 segmen: Rendah 0-24, Sedang 25-49, Tinggi 50-74, Sangat tinggi 75-100.
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                UrgencyLevel.entries.forEach { l ->
                    val active = l == level
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                                .background(if (active) l.color() else l.color().copy(alpha = 0.25f))
                        )
                        Text(
                            l.label,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.Normal),
                            color = if (active) l.color() else KejudTextSecondary
                        )
                    }
                }
            }

            Text(result.recommendationText, style = MaterialTheme.typography.bodyMedium)
            if (result.safetyRuleApplied) {
                Text(
                    "Kategori dinaikkan oleh aturan pengaman: 2 bangkitan memanjang atau lebih dalam 7 hari.",
                    style = MaterialTheme.typography.bodySmall, color = level.color()
                )
            }

            Text("Mengapa skornya ${Math.round(result.sawScore)}", style = MaterialTheme.typography.titleMedium)
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(KejudSurface).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (result.contributions.isEmpty()) {
                    Text("Belum ada faktor yang menambah skor.", style = MaterialTheme.typography.bodyMedium, color = KejudTextSecondary)
                }
                result.contributions.forEach { c ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(c.detail, style = MaterialTheme.typography.bodyMedium)
                            Text("${c.code} · ${c.label}", style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary)
                        }
                        Text("+${c.points}", style = MaterialTheme.typography.titleMedium, color = KejudPink)
                    }
                }
            }
            Text(
                "Kondisi (Decision Tree, simpul ${result.treeNode}): ${result.conditionLevel.label}",
                style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary
            )
        }
        DisclaimerCard()
        Button(
            onClick = onFindHospital,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = KejudPink)
        ) { Text("Cari RS") }
        OutlinedButton(onClick = onOpenSummary, modifier = Modifier.fillMaxWidth()) { Text("Lihat ringkasan 30 hari") }
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Kembali") }
    }
}
