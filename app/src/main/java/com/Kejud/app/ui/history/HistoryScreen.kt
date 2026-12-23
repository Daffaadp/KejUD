package com.kejud.app.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kejud.app.data.repository.SeizureRepository
import com.kejud.app.domain.model.SeizureRecord
import com.kejud.app.domain.spkk.ClinicalSnapshot
import com.kejud.app.ui.AppViewModelProvider
import com.kejud.app.ui.components.FilterPill
import com.kejud.app.ui.components.KejudTopBar
import com.kejud.app.ui.components.SectionCaption
import com.kejud.app.ui.preview.PreviewSamples
import com.kejud.app.ui.theme.KejudBackground
import com.kejud.app.ui.theme.KejudBorder
import com.kejud.app.ui.theme.KejudInk
import com.kejud.app.ui.theme.KejudMuted
import com.kejud.app.ui.theme.KejudRing
import com.kejud.app.ui.theme.KejudShapes
import com.kejud.app.ui.theme.KejudSpace
import com.kejud.app.ui.theme.KejudSurface
import com.kejud.app.ui.theme.KejudText
import com.kejud.app.ui.theme.KejudTheme
import com.kejud.app.ui.theme.UrgencyCritical
import com.kejud.app.ui.theme.UrgencyCriticalBorder
import com.kejud.app.ui.theme.UrgencyCriticalSoft
import com.kejud.app.ui.theme.UrgencyCriticalText
import com.kejud.app.ui.util.monthKey
import com.kejud.app.ui.util.toMinSecText
import com.kejud.app.ui.util.toMonthLabel
import com.kejud.app.ui.util.toShortDateTimeText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

enum class PeriodFilter(val label: String, val days: Int?) {
    SEVEN("7 hari", 7), THIRTY("30 hari", 30), ALL("Semua", null)
}

data class HistoryGroup(val monthLabel: String, val items: List<SeizureRecord>)

data class HistoryUiState(
    val filter: PeriodFilter = PeriodFilter.THIRTY,
    val count: Int = 0,
    val averageSeconds: Int = 0,
    val prolongedCount: Int = 0,
    val groups: List<HistoryGroup> = emptyList()
)

class HistoryViewModel(
    repository: SeizureRepository,
    private val clock: () -> Long = { System.currentTimeMillis() }
) : ViewModel() {

    private val filter = MutableStateFlow(PeriodFilter.THIRTY)

    val uiState: StateFlow<HistoryUiState> = combine(repository.observeAll(), filter) { all, f ->
        val since = f.days?.let { clock() - it * ClinicalSnapshot.DAY_MILLIS }
        val list = all.filter { since == null || it.timestamp >= since }.sortedByDescending { it.timestamp }
        HistoryUiState(
            filter = f,
            count = list.size,
            averageSeconds = if (list.isEmpty()) 0 else list.sumOf { it.durationSeconds } / list.size,
            prolongedCount = list.count { it.isProlonged },
            groups = list.groupBy { it.timestamp.monthKey() }.values
                .map { HistoryGroup(it.first().timestamp.toMonthLabel(), it) }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState())

    fun setFilter(f: PeriodFilter) { filter.value = f }
}

/** Riwayat kejang (Figma "RiwayatKejang"). Sebagai tab, bilah atas tidak memakai tombol kembali. */
@Composable
fun HistoryScreen(
    onOpenDetail: (Long) -> Unit,
    onAddManual: () -> Unit,
    viewModel: HistoryViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HistoryContent(state, viewModel::setFilter, onOpenDetail, onAddManual)
}

@Composable
fun HistoryContent(
    state: HistoryUiState,
    onFilter: (PeriodFilter) -> Unit,
    onOpenDetail: (Long) -> Unit,
    onAddManual: () -> Unit
) {
    Column(Modifier.fillMaxSize().background(KejudBackground)) {
        KejudTopBar("Riwayat kejang") {
            Row(horizontalArrangement = Arrangement.spacedBy(KejudSpace.s8)) {
                PeriodFilter.entries.forEach { f -> FilterPill(f.label, state.filter == f, { onFilter(f) }) }
            }
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = KejudSpace.screen, end = KejudSpace.screen, top = KejudSpace.s16, bottom = KejudSpace.s12),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            item(key = "stats") {
                Row(horizontalArrangement = Arrangement.spacedBy(KejudSpace.s10), modifier = Modifier.padding(bottom = 7.dp)) {
                    val period = state.filter.days?.let { "$it hari" } ?: "total"
                    StatTile("${state.count}", "kejang / $period", Modifier.weight(1f))
                    StatTile(state.averageSeconds.toMinSecText(), "durasi rata-rata", Modifier.weight(1f))
                    StatTile("${state.prolongedCount}", "lewat 5 menit", Modifier.weight(1f), alert = state.prolongedCount > 0)
                }
            }
            if (state.groups.isEmpty()) {
                item(key = "empty") {
                    Text(
                        "Belum ada catatan kejang pada periode ini.",
                        style = MaterialTheme.typography.bodyMedium, color = KejudMuted,
                        modifier = Modifier.padding(vertical = KejudSpace.s24)
                    )
                }
            }
            state.groups.forEach { g ->
                item(key = "h-${g.monthLabel}-${g.items.first().id}") {
                    SectionCaption(g.monthLabel, Modifier.padding(top = 7.dp))
                }
                items(g.items, key = { it.id }) { r -> SeizureRow(r) { onOpenDetail(r.id) } }
            }
        }
        Box(Modifier.padding(start = KejudSpace.screen, end = KejudSpace.screen, top = KejudSpace.s12, bottom = KejudSpace.s24)) {
            DarkActionButton("Catat kejang manual", onAddManual)
        }
    }
}

/** Tombol gelap (ink) 50 dp dengan ikon tambah, seperti Figma. */
@Composable
private fun DarkActionButton(text: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(KejudShapes.button)
            .background(KejudInk)
            .clickable(role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(KejudSpace.s8, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        Text(text, style = MaterialTheme.typography.titleMedium, color = Color.White)
    }
}

@Composable
private fun StatTile(value: String, label: String, modifier: Modifier = Modifier, alert: Boolean = false) {
    Column(
        modifier
            .clip(KejudShapes.note)
            .background(if (alert) UrgencyCriticalSoft else KejudSurface)
            .border(1.dp, if (alert) UrgencyCriticalBorder else KejudBorder, KejudShapes.note)
            .padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(value, style = KejudText.statValue, color = if (alert) UrgencyCritical else KejudInk)
        Text(label, style = MaterialTheme.typography.labelMedium, color = if (alert) UrgencyCriticalText else KejudMuted)
    }
}

/** Kartu kejadian dengan aksen kiri 4 dp: merah + chip durasi bila > 5 menit. */
@Composable
private fun SeizureRow(r: SeizureRecord, onClick: () -> Unit) {
    val prolonged = r.isProlonged
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(KejudShapes.note)
            .background(KejudSurface)
            .border(1.dp, if (prolonged) UrgencyCriticalBorder else KejudBorder, KejudShapes.note)
            .clickable(onClick = onClick)
    ) {
        Box(Modifier.width(4.dp).fillMaxHeight().background(if (prolonged) UrgencyCritical else KejudRing))
        Column(Modifier.weight(1f).padding(start = 14.dp, end = 15.dp, top = KejudSpace.s14, bottom = KejudSpace.s14)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(r.type.label, style = MaterialTheme.typography.titleMedium, color = KejudInk, modifier = Modifier.weight(1f))
                if (prolonged) {
                    Box(Modifier.clip(KejudShapes.pill).background(UrgencyCriticalSoft).padding(horizontal = 9.dp, vertical = 3.dp)) {
                        Text(r.durationSeconds.toMinSecText(), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = UrgencyCritical)
                    }
                } else {
                    Text(r.durationSeconds.toMinSecText(), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = KejudMuted)
                }
            }
            val line2 = buildList {
                add(r.timestamp.toShortDateTimeText())
                r.activity?.let { add(it.label.lowercase()) }
                r.triggers.firstOrNull()?.let { add(it.lowercase()) }
            }.joinToString(" · ")
            Text(line2, style = MaterialTheme.typography.bodyMedium, color = KejudMuted, modifier = Modifier.padding(top = 5.dp))
            val line3 = buildList {
                add("Dicatat oleh ${r.recordedBy.label.lowercase().removeSuffix(" sendiri")}")
                if (r.hasInjury) add("ada cedera")
            }.joinToString(" · ")
            Text(line3, style = MaterialTheme.typography.bodySmall, color = KejudMuted, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Preview(name = "Riwayat kejang", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun HistoryPreview() {
    val list = PreviewSamples.seizures
    KejudTheme {
        HistoryContent(
            state = HistoryUiState(
                filter = PeriodFilter.THIRTY,
                count = list.size,
                averageSeconds = list.sumOf { it.durationSeconds } / list.size,
                prolongedCount = list.count { it.isProlonged },
                groups = list.groupBy { it.timestamp.monthKey() }.values.map { HistoryGroup(it.first().timestamp.toMonthLabel(), it) }
            ),
            onFilter = {}, onOpenDetail = {}, onAddManual = {}
        )
    }
}
