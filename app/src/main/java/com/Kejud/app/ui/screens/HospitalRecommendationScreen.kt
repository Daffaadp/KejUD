package com.kejud.app.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kejud.app.domain.model.HospitalRankedItem
import com.kejud.app.ui.AppViewModelProvider
import com.kejud.app.ui.components.PrimaryButton
import com.kejud.app.ui.components.ScreenHeader
import com.kejud.app.ui.components.SelectChip
import com.kejud.app.ui.location.LocationHelper
import com.kejud.app.ui.theme.KejudBackground
import com.kejud.app.ui.theme.KejudBorder
import com.kejud.app.ui.theme.KejudPink
import com.kejud.app.ui.theme.KejudPinkLight
import com.kejud.app.ui.theme.KejudSurface
import com.kejud.app.ui.theme.KejudTextSecondary
import java.util.Locale

private val ID = Locale("id", "ID")

/** RS rujukan diurutkan TOPSIS (filter keras dulu, lalu peringkat). Tanpa lokasi, bobot jarak dialihkan ke kriteria lain. */
@Composable
fun HospitalRecommendationScreen(
    onBack: () -> Unit,
    viewModel: HospitalViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    fun fetchLocation() {
        LocationHelper.lastKnown(context)?.let { (lat, lon) -> viewModel.onLocationUpdated(lat, lon) }
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { fetchLocation() }
    LaunchedEffect(Unit) { fetchLocation() }

    Column(Modifier.fillMaxSize().background(KejudBackground).statusBarsPadding()) {
        Column(Modifier.background(KejudSurface).padding(horizontal = 8.dp, vertical = 4.dp)) {
            ScreenHeader("RS rujukan terbaik", onBack = onBack)
            Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectChip("Poli Saraf", state.filters.neurology, viewModel::toggleNeurology)
                SelectChip("BPJS", state.filters.bpjs, viewModel::toggleBpjs)
                SelectChip("IGD 24 jam", state.filters.emergency24h, viewModel::toggleEmergency)
            }
        }
        Text(
            if (state.hasLocation) "Diurutkan dengan TOPSIS dari 5 kriteria"
            else "Diurutkan dengan TOPSIS dari 4 kriteria (jarak diabaikan)",
            style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when {
                state.isLoading -> item { CircularProgressIndicator() }
                state.ranking.isEmpty() -> item {
                    Text("Tidak ada rumah sakit yang cocok dengan filter.", color = KejudTextSecondary)
                }
                else -> items(state.ranking, key = { it.hospital.id }) { HospitalCard(it) }
            }
            item(key = "gps") {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(KejudPinkLight.copy(alpha = 0.5f)).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        if (state.hasLocation) "Lokasi terakhir ponsel dipakai untuk menghitung jarak."
                        else "GPS tidak aktif? Bobot kriteria jarak dialihkan ke kriteria lainnya.",
                        style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary
                    )
                    if (!state.hasLocation) {
                        TextButton(onClick = {
                            permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
                        }) { Text("Izinkan lokasi", color = KejudPink) }
                    }
                    if (state.isOfflineMode) Text(state.errorMessage.orEmpty(), style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HospitalCard(item: HospitalRankedItem) {
    val h = item.hospital
    val first = item.rank == 1
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(KejudSurface)
            .border(if (first) 2.dp else 1.dp, if (first) KejudPink else KejudBorder, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).background(if (first) KejudPink else KejudPinkLight),
                contentAlignment = Alignment.Center
            ) { Text("${item.rank}", color = if (first) Color.White else KejudPink, style = MaterialTheme.typography.titleMedium) }
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(h.name, style = MaterialTheme.typography.titleMedium)
                Text(h.address, style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary)
            }
            Text(
                "%.2f".format(ID, item.preferenceScore), style = MaterialTheme.typography.titleMedium,
                color = if (first) KejudPink else KejudTextSecondary
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            item.distanceKm?.let { Badge("%.1f km".format(ID, it), Color(0xFFF5EFF1), Color(0xFF241F2B)) }
            if (h.hasNeurologyClinic) Badge("Poli Saraf", Color(0xFFE6F4E7), Color(0xFF2E7D32))
            if (h.acceptsBpjs) Badge("BPJS", Color(0xFFE6F4E7), Color(0xFF2E7D32))
            else Badge("Tanpa BPJS", Color(0xFFFDECEF), Color(0xFFB3261E))
            if (h.is24Hours) Badge("IGD 24 jam", Color(0xFFE6F4E7), Color(0xFF2E7D32))
            Badge("%.1f / 5".format(ID, h.rating), Color(0xFFF5EFF1), Color(0xFF241F2B))
        }
        if (first) {
            PrimaryButton("Buka Rute di Maps", {
                val uri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${h.latitude},${h.longitude}")
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
            })
        }
    }
}

@Composable
private fun Badge(text: String, bg: Color, fg: Color) {
    Box(Modifier.clip(RoundedCornerShape(8.dp)).background(bg).padding(horizontal = 10.dp, vertical = 6.dp)) {
        Text(text, style = MaterialTheme.typography.bodySmall, color = fg)
    }
}
