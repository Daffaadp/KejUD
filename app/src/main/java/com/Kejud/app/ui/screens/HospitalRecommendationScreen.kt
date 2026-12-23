package com.kejud.app.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kejud.app.domain.model.Hospital
import com.kejud.app.domain.model.HospitalRankedItem
import com.kejud.app.ui.AppViewModelProvider
import com.kejud.app.ui.components.KejudTopBar
import com.kejud.app.ui.location.LocationHelper
import com.kejud.app.ui.theme.KejudBackground
import com.kejud.app.ui.theme.KejudBorder
import com.kejud.app.ui.theme.KejudBorderStrong
import com.kejud.app.ui.theme.KejudInk
import com.kejud.app.ui.theme.KejudMuted
import com.kejud.app.ui.theme.KejudPrimary
import com.kejud.app.ui.theme.KejudPrimarySoft
import com.kejud.app.ui.theme.KejudShapes
import com.kejud.app.ui.theme.KejudSpace
import com.kejud.app.ui.theme.KejudSurface
import com.kejud.app.ui.theme.KejudSurfaceMuted
import com.kejud.app.ui.theme.KejudSurfaceMutedBorder
import com.kejud.app.ui.theme.KejudTheme
import com.kejud.app.ui.theme.UrgencyCriticalSoft
import com.kejud.app.ui.theme.UrgencyCriticalText
import com.kejud.app.ui.theme.UrgencyLow
import com.kejud.app.ui.theme.UrgencyLowSoft
import java.util.Locale

private val ID = Locale("id", "ID")

/**
 * RS rujukan (Figma "RSRujukan"). Urutan dari TOPSIS (filter keras dulu, lalu peringkat);
 * tanpa lokasi, bobot jarak dialihkan ke kriteria lain.
 */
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

    HospitalRecommendationContent(
        state = state,
        onBack = onBack,
        onToggleNeurology = viewModel::toggleNeurology,
        onToggleBpjs = viewModel::toggleBpjs,
        onToggleEmergency = viewModel::toggleEmergency,
        onRequestLocation = {
            permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
        },
        onOpenRoute = { h ->
            val uri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${h.latitude},${h.longitude}")
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
        }
    )
}

@Composable
fun HospitalRecommendationContent(
    state: HospitalUiState,
    onBack: () -> Unit,
    onToggleNeurology: () -> Unit,
    onToggleBpjs: () -> Unit,
    onToggleEmergency: () -> Unit,
    onRequestLocation: () -> Unit,
    onOpenRoute: (Hospital) -> Unit
) {
    Column(Modifier.fillMaxSize().background(KejudBackground)) {
        KejudTopBar("RS terdekat", onBack = onBack) {
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                HospitalFilterChip("Poli Saraf", state.filters.neurology, onToggleNeurology)
                HospitalFilterChip("BPJS", state.filters.bpjs, onToggleBpjs)
                HospitalFilterChip("IGD 24 jam", state.filters.emergency24h, onToggleEmergency)
            }
        }
        LazyColumn(
            modifier = Modifier.weight(1f).navigationBarsPadding(),
            contentPadding = PaddingValues(start = KejudSpace.screen, end = KejudSpace.screen, top = KejudSpace.s14, bottom = KejudSpace.s24),
            verticalArrangement = Arrangement.spacedBy(KejudSpace.s10)
        ) {
            item(key = "caption") {
                Text(
                    if (state.hasLocation) "Fitur pendukung · diperingkat TOPSIS dari 5 kriteria, termasuk jarak"
                    else "Fitur pendukung · diperingkat TOPSIS dari 4 kriteria (jarak diabaikan)",
                    style = MaterialTheme.typography.labelMedium, color = KejudMuted
                )
            }
            when {
                state.isLoading -> item(key = "loading") {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = KejudPrimary) }
                }
                state.ranking.isEmpty() -> item(key = "empty") {
                    Text("Tidak ada rumah sakit yang cocok dengan filter.", style = MaterialTheme.typography.bodyMedium, color = KejudMuted)
                }
                else -> items(state.ranking, key = { it.hospital.id }) { HospitalCard(it, onOpenRoute) }
            }
            item(key = "gps") { LocationNote(state, onRequestLocation) }
        }
    }
}

/** Chip filter RS: aktif primary (padding 13×7), tidak aktif bergaris border-strong (padding 14×8). */
@Composable
private fun HospitalFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(KejudShapes.pill)
            .background(if (selected) KejudPrimary else KejudBackground)
            .then(if (selected) Modifier else Modifier.border(1.dp, KejudBorderStrong, KejudShapes.pill))
            .clickable(role = Role.Checkbox, onClick = onClick)
            .padding(horizontal = if (selected) 13.dp else KejudSpace.s14, vertical = if (selected) 7.dp else KejudSpace.s8)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal),
            color = if (selected) Color.White else KejudMuted
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HospitalCard(item: HospitalRankedItem, onOpenRoute: (Hospital) -> Unit) {
    val h = item.hospital
    val first = item.rank == 1
    val shape = RoundedCornerShape(15.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(KejudSurface)
            .border(1.dp, if (first) KejudPrimary else KejudBorder, shape)
            .padding(KejudSpace.s16),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            Box(
                Modifier.size(26.dp).clip(RoundedCornerShape(8.dp)).background(if (first) KejudPrimary else KejudPrimarySoft),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "${item.rank}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (first) Color.White else KejudPrimary
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(h.name, style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold), color = KejudInk)
                Text(h.address, style = MaterialTheme.typography.bodySmall, color = KejudMuted)
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(KejudSpace.s6), verticalArrangement = Arrangement.spacedBy(KejudSpace.s6)) {
            item.distanceKm?.let { InfoBadge("%.1f km".format(ID, it)) }
            if (h.hasNeurologyClinic) PositiveBadge("Poli Saraf")
            if (h.acceptsBpjs) PositiveBadge("BPJS") else NegativeBadge("Tanpa BPJS")
            if (h.is24Hours) PositiveBadge("IGD 24 jam")
            InfoBadge("%.1f / 5".format(ID, h.rating))
        }
        if (first) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(KejudPrimary)
                    .clickable(role = Role.Button) { onOpenRoute(h) },
                horizontalArrangement = Arrangement.spacedBy(KejudSpace.s8, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Navigation, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Text("Buka Rute di Maps", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
            }
        }
    }
}

@Composable
private fun Badge(text: String, bg: Color, fg: Color) {
    Box(Modifier.clip(KejudShapes.chip).background(bg).padding(horizontal = 9.dp, vertical = 5.dp)) {
        Text(text, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = fg)
    }
}

@Composable private fun InfoBadge(text: String) = Badge(text, KejudSurfaceMuted, KejudInk)
@Composable private fun PositiveBadge(text: String) = Badge(text, UrgencyLowSoft, UrgencyLow)
@Composable private fun NegativeBadge(text: String) = Badge(text, UrgencyCriticalSoft, UrgencyCriticalText)

@Composable
private fun LocationNote(state: HospitalUiState, onRequestLocation: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(KejudShapes.note)
            .background(KejudSurfaceMuted)
            .border(1.dp, KejudSurfaceMutedBorder, KejudShapes.note)
            .padding(horizontal = KejudSpace.s14, vertical = KejudSpace.s12),
        verticalArrangement = Arrangement.spacedBy(KejudSpace.s6)
    ) {
        Text(
            if (state.hasLocation) "Lokasi terakhir ponsel dipakai untuk menghitung jarak."
            else "GPS tidak aktif? Bobot kriteria jarak dialihkan ke kriteria lainnya.",
            style = MaterialTheme.typography.labelMedium, color = KejudMuted
        )
        if (!state.hasLocation) {
            Text(
                "Izinkan lokasi",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = KejudPrimary,
                modifier = Modifier.clickable(role = Role.Button, onClick = onRequestLocation).padding(vertical = 4.dp)
            )
        }
        if (state.isOfflineMode) Text(state.errorMessage.orEmpty(), style = MaterialTheme.typography.labelMedium, color = KejudMuted)
    }
}

@Preview(name = "RS terdekat", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun HospitalPreview() {
    fun h(id: String, name: String, addr: String, bpjs: Boolean, rating: Double) =
        Hospital(id, name, addr, -7.75, 110.4, hasNeurologyClinic = true, acceptsBpjs = bpjs, rating = rating, is24Hours = true, phoneNumber = null)
    KejudTheme {
        HospitalRecommendationContent(
            state = HospitalUiState(
                isLoading = false, hasLocation = true,
                ranking = listOf(
                    HospitalRankedItem(h("1", "RS JIH Yogyakarta", "Jl. Ring Road Utara, Condongcatur", false, 4.7), 3.1, 0.82, 1),
                    HospitalRankedItem(h("2", "RSUP Dr. Sardjito", "Jl. Kesehatan No.1, Sekip, Sleman", true, 4.6), 4.8, 0.74, 2),
                    HospitalRankedItem(h("3", "RSUD Sleman", "Jl. Bhayangkara No.48, Murangan", true, 4.2), 9.2, 0.51, 3)
                )
            ),
            onBack = {}, onToggleNeurology = {}, onToggleBpjs = {}, onToggleEmergency = {}, onRequestLocation = {}, onOpenRoute = {}
        )
    }
}
