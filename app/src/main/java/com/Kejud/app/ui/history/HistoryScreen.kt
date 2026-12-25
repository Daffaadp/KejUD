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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kejud.app.data.repository.SeizureRepository
import com.kejud.app.domain.model.SeizureRecord
import com.kejud.app.domain.spkk.ClinicalSnapshot
import com.kejud.app.ui.AppViewModelProvider
import com.kejud.app.ui.components.PrimaryButton
import com.kejud.app.ui.components.ScreenHeader
import com.kejud.app.ui.components.SelectChip
import com.kejud.app.ui.theme.KejudAlertBg
import com.kejud.app.ui.theme.KejudAlertBorder
import com.kejud.app.ui.theme.KejudBackground
import com.kejud.app.ui.theme.KejudBorder
import com.kejud.app.ui.theme.KejudPink
import com.kejud.app.ui.theme.KejudSurface
import com.kejud.app.ui.theme.KejudTextSecondary
import com.kejud.app.ui.util.monthKey
import com.kejud.app.ui.util.toMinSecText
import com.kejud.app.ui.util.toMonthLabel
import com.kejud.app.ui.util.toShortDateTimeText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class PeriodFilter(val label: String, val days: Int?) {
    SEVEN("7 hari", 7), THIRTY("30 hari", 30), ALL("Semua", null)
}

data class HistoryGroup(val monthLabel: String, val items: List<SeizureRecord>)

data class TrendPoint(val label: String, val count: Int)

data class HistoryUiState(
    val filter: PeriodFilter = PeriodFilter.THIRTY,
    val count: Int = 0,
    val averageSeconds: Int = 0,
    val prolongedCount: Int = 0,
    val topTrigger: Pair<String, Int>? = null,
    val trendPoints: List<TrendPoint> = emptyList(),
    val groups: List<HistoryGroup> = emptyList()
)

class HistoryViewModel(
    repository: SeizureRepository,
    private val clock: () -> Long = { System.currentTimeMillis() }
) : ViewModel() {

    private val filter = MutableStateFlow(PeriodFilter.THIRTY)

    val uiState: StateFlow<HistoryUiState> = combine(repository.observeAll(), filter) { all, f ->
        val now = clock()
        val since = f.days?.let { now - it * ClinicalSnapshot.DAY_MILLIS }
        val list = all.filter { since == null || it.timestamp >= since }.sortedByDescending { it.timestamp }
        val groups = list.groupBy { it.timestamp.monthKey() }.values
            .map { HistoryGroup(it.first().timestamp.toMonthLabel(), it) }

        val topTrigger = list
            .flatMap { it.triggers }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .groupingBy { it.lowercase() }
            .eachCount()
            .maxByOrNull { it.value }
            ?.let { entry ->
                entry.key.replaceFirstChar { c -> c.uppercase() } to entry.value
            }

        val trendPoints = buildTrendPoints(list, f, now, groups)

        HistoryUiState(
            filter = f,
            count = list.size,
            averageSeconds = if (list.isEmpty()) 0 else list.sumOf { it.durationSeconds } / list.size,
            prolongedCount = list.count { it.isProlonged },
            topTrigger = topTrigger,
            trendPoints = trendPoints,
            groups = groups
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState())

    fun setFilter(f: PeriodFilter) { filter.value = f }

    private fun buildTrendPoints(
        list: List<SeizureRecord>,
        filter: PeriodFilter,
        now: Long,
        groups: List<HistoryGroup>
    ): List<TrendPoint> {
        if (list.isEmpty()) return emptyList()
        val dayMs = ClinicalSnapshot.DAY_MILLIS
        return when (filter) {
            PeriodFilter.SEVEN -> {
                val fmt = SimpleDateFormat("EEE", Locale("id", "ID"))
                (6 downTo 0).map { offset ->
                    val start = now - (offset + 1) * dayMs
                    val end = now - offset * dayMs
                    val label = fmt.format(Date(end)).take(3)
                    val c = list.count { it.timestamp in start..end }
                    TrendPoint(label, c)
                }
            }
            PeriodFilter.THIRTY -> {
                (3 downTo 0).map { weekOffset ->
                    val start = now - (weekOffset + 1) * 7L * dayMs
                    val end = now - weekOffset * 7L * dayMs
                    val label = if (weekOffset == 0) "Ini" else "M-${weekOffset}"
                    val c = list.count { it.timestamp in start..end }
                    TrendPoint(label, c)
                }
            }
            PeriodFilter.ALL -> {
                groups.take(6).reversed().map { g ->
                    TrendPoint(g.monthLabel.take(3), g.items.size)
                }
            }
        }
    }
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
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "stats") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("${state.count}", "kejang / ${state.filter.label}", Modifier.weight(1f))
                    StatTile(state.averageSeconds.toMinSecText(), "durasi rata-rata", Modifier.weight(1f))
                    StatTile("${state.prolongedCount}", "lewat 5 menit", Modifier.weight(1f), alert = true)
                }
            }
            state.topTrigger?.let { (trigger, total) ->
                item(key = "top-trigger") {
                    TopTriggerCard(trigger, total)
                }
            }
            if (state.trendPoints.isNotEmpty()) {
                item(key = "trend-chart") {
                    TrendChartCard(state.trendPoints, state.filter.label)
                }
            }
            if (state.groups.isEmpty()) {
                item(key = "empty") {
                    EmptyHistoryState()
                }
            }
            state.groups.forEach { g ->
                item(key = "h-${g.monthLabel}-${g.items.first().id}") {
                    Text(
                        g.monthLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = KejudTextSecondary,
                        modifier = Modifier.padding(top = 6.dp)
                    )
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
private fun TopTriggerCard(trigger: String, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(KejudSurface)
            .border(1.dp, KejudBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                "Pemicu paling sering",
                style = MaterialTheme.typography.labelSmall,
                color = KejudTextSecondary
            )
            Text(
                trigger,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
        Text(
            "${count}×",
            style = MaterialTheme.typography.titleMedium,
            color = KejudPink,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun TrendChartCard(points: List<TrendPoint>, periodLabel: String) {
    val maxCount = (points.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(KejudSurface)
            .border(1.dp, KejudBorder, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            "Tren frekuensi kejang ($periodLabel)",
            style = MaterialTheme.typography.labelSmall,
            color = KejudTextSecondary
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            points.forEach { point ->
                val ratio = point.count.toFloat() / maxCount.toFloat()
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    if (point.count > 0) {
                        Text(
                            "${point.count}",
                            style = MaterialTheme.typography.labelSmall,
                            color = KejudTextSecondary,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((56f * ratio).coerceAtLeast(if (point.count > 0) 8f else 4f).dp)
                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                            .background(if (point.count > 0) KejudPink else Color(0xFFEDE3E8))
                    )
                    Text(
                        point.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = KejudTextSecondary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyHistoryState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(KejudSurface)
                .border(1.dp, KejudBorder, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.DateRange,
                contentDescription = null,
                tint = KejudTextSecondary,
                modifier = Modifier.size(28.dp)
            )
        }
        Text(
            "Belum ada catatan kejang",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Text(
            "Catat episode kejang atau tekan tombol di bawah untuk menambah manual pada periode ini.",
            style = MaterialTheme.typography.bodySmall,
            color = KejudTextSecondary,
            textAlign = TextAlign.Center
        )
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