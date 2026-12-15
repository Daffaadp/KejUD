package com.kejud.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kejud.app.domain.model.RiskAssessmentResult
import com.kejud.app.ui.AppViewModelProvider
import com.kejud.app.ui.components.DisclaimerCard
import com.kejud.app.ui.theme.KejudBackground
import com.kejud.app.ui.theme.KejudBorder
import com.kejud.app.ui.theme.KejudPink
import com.kejud.app.ui.theme.KejudSurface
import com.kejud.app.ui.theme.KejudTextSecondary
import com.kejud.app.ui.util.toFormattedDateTime

/** Dashboard sementara: menampilkan hasil Decision Tree + SAW dari data Room. */
@Composable
fun DashboardScreen(viewModel: DashboardViewModel = viewModel(factory = AppViewModelProvider.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KejudBackground)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Ringkasan", style = MaterialTheme.typography.headlineMedium)

        when {
            state.isLoading -> CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
            state.errorMessage != null -> Text(state.errorMessage.orEmpty(), color = MaterialTheme.colorScheme.error)
            state.assessment != null -> AssessmentCard(state.assessment!!, state.totalSeizureRecords)
        }

        Spacer(Modifier.height(4.dp))
        DisclaimerCard()
    }
}

@Composable
private fun AssessmentCard(result: RiskAssessmentResult, totalRecords: Int) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(KejudSurface)
            .border(1.dp, KejudBorder, RoundedCornerShape(14.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Urgensi konsultasi: ${result.urgencyLevel.label}", style = MaterialTheme.typography.titleMedium, color = KejudPink)
        Text("Kondisi (Decision Tree): ${result.conditionLevel.label}", style = MaterialTheme.typography.bodyMedium)
        Text("Skor SAW: %.1f / 100".format(result.sawScore), style = MaterialTheme.typography.bodyMedium)
        LinearProgressIndicator(
            progress = { (result.sawScore / 100.0).toFloat().coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(),
            color = KejudPink
        )
        Text(
            "${result.windowDays} hari terakhir · $totalRecords catatan · ${result.evaluatedAt.toFormattedDateTime()}",
            style = MaterialTheme.typography.bodySmall,
            color = KejudTextSecondary
        )
        result.explainableFactors.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
        Text(result.recommendationText, style = MaterialTheme.typography.bodyMedium, color = KejudTextSecondary)
    }
}
