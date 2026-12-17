package com.kejud.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kejud.app.domain.model.HospitalRankedItem
import com.kejud.app.ui.AppViewModelProvider
import com.kejud.app.ui.theme.KejudBackground
import com.kejud.app.ui.theme.KejudBorder
import com.kejud.app.ui.theme.KejudPink
import com.kejud.app.ui.theme.KejudSurface
import com.kejud.app.ui.theme.KejudTextSecondary

/** RS rujukan diurutkan TOPSIS. Lokasi (GPS) belum dihubungkan: jarak diabaikan dan bobot dinormalkan ulang. */
@Composable
fun HospitalRecommendationScreen(viewModel: HospitalViewModel = viewModel(factory = AppViewModelProvider.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier.fillMaxSize().background(KejudBackground).statusBarsPadding().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("RS rujukan terbaik", style = MaterialTheme.typography.headlineMedium)
        Text(
            if (state.hasLocation) "Urut berdasarkan TOPSIS dari 5 kriteria"
            else "Urut berdasarkan TOPSIS dari 4 kriteria (lokasi belum aktif, jarak diabaikan)",
            style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary
        )
        state.errorMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary) }
        when {
            state.isLoading -> CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
            state.ranking.isEmpty() -> Text("Belum ada data rumah sakit.", color = KejudTextSecondary)
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.ranking, key = { it.hospital.id }) { HospitalCard(it) }
            }
        }
    }
}

@Composable
private fun HospitalCard(item: HospitalRankedItem) {
    val h = item.hospital
    val first = item.rank == 1
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(KejudSurface)
            .border(if (first) 2.dp else 1.dp, if (first) KejudPink else KejudBorder, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("#${item.rank}", style = MaterialTheme.typography.titleMedium, color = KejudPink)
            Text(h.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
            Text("%.2f".format(item.preferenceScore), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        Text(h.address, style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary)
        val badges = buildList {
            if (h.hasNeurologyClinic) add("Poli Saraf")
            add(if (h.acceptsBpjs) "BPJS" else "Tanpa BPJS")
            if (h.is24Hours) add("IGD 24 jam")
        }
        Text(
            buildString {
                append(badges.joinToString(" · "))
                append(" · Rating %.1f".format(h.rating))
                item.distanceKm?.let { append(" · %.1f km".format(it)) }
            },
            style = MaterialTheme.typography.bodySmall
        )
    }
}
