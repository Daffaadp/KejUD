package com.kejud.app.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kejud.app.data.repository.SeizureRepository
import com.kejud.app.domain.model.SeizureRecord
import com.kejud.app.ui.AppViewModelProvider
import com.kejud.app.ui.components.PrimaryButton
import com.kejud.app.ui.components.ScreenHeader
import com.kejud.app.ui.components.SelectChip
import com.kejud.app.ui.theme.KejudAlertBg
import com.kejud.app.ui.theme.KejudAlertBorder
import com.kejud.app.ui.theme.KejudBackground
import com.kejud.app.ui.theme.KejudBorder
import com.kejud.app.ui.theme.KejudSurface
import com.kejud.app.ui.theme.KejudTextSecondary
import com.kejud.app.ui.util.monthKey
import com.kejud.app.ui.util.toMinSecText
import com.kejud.app.ui.util.toMonthLabel
import com.kejud.app.ui.util.toShortDateTimeText
import com.kejud.app.domain.spkk.ClinicalSnapshot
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

@Composable
fun HistoryScreen(
    onOpenDetail: (Long) -> Unit,
    onAddManual: () -> Unit,
    viewModel: HistoryViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().background(KejudBackground).statusBarsPadding()) {
        Column(Modifier.background(KejudSurface).padding(horizontal = 20.dp, vertical = 8.dp)) {
            ScreenHeader("Riwayat kejang")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                PeriodFilter.entries.forEach { f -> SelectChip(f.label, state.filter == f, { viewModel.setFilter(f) }) }
            }
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "stats") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("${state.count}", "kejang / ${state.filter.label}", Modifier.weight(1f))
                    StatTile(state.averageSeconds.toMinSecText(), "durasi rata-rata", Modifier.weight(1f))
                    StatTile("${state.prolongedCount}", "lewat 5 menit", Modifier.weight(1f), alert = true)
                }
            }
            if (state.groups.isEmpty()) {
                item(key = "empty") {
                    Text(
                        "Belum ada catatan kejang pada periode ini.",
                        style = MaterialTheme.typography.bodyMedium, color = KejudTextSecondary,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                }
            }
            state.groups.forEach { g ->
                item(key = "h-${g.monthLabel}-${g.items.first().id}") {
                    Text(g.monthLabel, style = MaterialTheme.typography.labelSmall, color = KejudTextSecondary,
                        modifier = Modifier.padding(top = 6.dp))
                }
                items(g.items, key = { it.id }) { r -> SeizureRow(r) { onOpenDetail(r.id) } }
            }
        }
        Box(Modifier.background(KejudBackground).padding(horizontal = 20.dp, vertical = 12.dp)) {
            PrimaryButton("+  Catat kejang manual", onAddManual, container = Color(0xFF241F2B))
        }
    }
}

@Composable
private fun StatTile(value: String, label: String, modifier: Modifier = Modifier, alert: Boolean = false) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (alert) KejudAlertBg else KejudSurface)
            .border(1.dp, if (alert) KejudAlertBorder else KejudBorder, RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = if (alert) Color(0xFFC62828) else Color.Unspecified)
        Text(label, style = MaterialTheme.typography.bodySmall, color = if (alert) Color(0xFF9C2B2B) else KejudTextSecondary)
    }
}

@Composable
private fun SeizureRow(r: SeizureRecord, onClick: () -> Unit) {
    val prolonged = r.isProlonged
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(14.dp))
            .background(KejudSurface)
            .border(1.dp, if (prolonged) KejudAlertBorder else KejudBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Box(Modifier.width(4.dp).fillMaxHeight().background(if (prolonged) Color(0xFFC62828) else Color(0xFFD9CDD2)))
        Column(Modifier.weight(1f).padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(r.type.label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(
                    r.durationSeconds.toMinSecText(),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (prolonged) Color(0xFFC62828) else KejudTextSecondary,
                    fontWeight = FontWeight.Bold
                )
            }
            val line2 = buildList {
                add(r.timestamp.toShortDateTimeText())
                r.activity?.let { add(it.label.lowercase()) }
                r.triggers.firstOrNull()?.let { add(it.lowercase()) }
            }.joinToString(" · ")
            Text(line2, style = MaterialTheme.typography.bodyMedium, color = KejudTextSecondary)
            val line3 = buildList {
                add("Dicatat oleh ${r.recordedBy.label.lowercase().removeSuffix(" sendiri")}")
                if (r.hasInjury) add("ada cedera")
            }.joinToString(" · ")
            Text(line3, style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary)
        }
    }
}
