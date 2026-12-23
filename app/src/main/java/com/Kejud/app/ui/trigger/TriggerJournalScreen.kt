package com.kejud.app.ui.trigger

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kejud.app.data.prefs.UserPreferences
import com.kejud.app.domain.spkk.BeliefLevel
import com.kejud.app.domain.spkk.TriggerFactor
import com.kejud.app.domain.spkk.TriggerJournalEntry
import com.kejud.app.ui.AppViewModelProvider
import com.kejud.app.ui.components.BottomActionBar
import com.kejud.app.ui.components.KejudPanel
import com.kejud.app.ui.components.KejudTopBar
import com.kejud.app.ui.components.PrimaryButton
import com.kejud.app.ui.components.RowDivider
import com.kejud.app.ui.preview.PreviewSamples
import com.kejud.app.ui.theme.KejudBackground
import com.kejud.app.ui.theme.KejudDisabled
import com.kejud.app.ui.theme.KejudDivider
import com.kejud.app.ui.theme.KejudInk
import com.kejud.app.ui.theme.KejudMuted
import com.kejud.app.ui.theme.KejudPrimary
import com.kejud.app.ui.theme.KejudShapes
import com.kejud.app.ui.theme.KejudSpace
import com.kejud.app.ui.theme.KejudSurface
import com.kejud.app.ui.theme.KejudSurfaceMuted
import com.kejud.app.ui.theme.KejudText
import com.kejud.app.ui.theme.KejudTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val ID = Locale("id", "ID")

data class JournalDay(val date: LocalDate, val recorded: Boolean, val isToday: Boolean) {
    /** Huruf awal nama hari: S, S, R, K, J, S, M. */
    val initial: String get() = date.dayOfWeek.getDisplayName(TextStyle.FULL, ID).take(1).uppercase(ID)
}

data class TriggerJournalUiState(
    val today: LocalDate = LocalDate.now(),
    val levels: Map<TriggerFactor, BeliefLevel> = emptyMap(),
    /** 7 hari terakhir, hari ini paling kanan. */
    val week: List<JournalDay> = emptyList(),
    val isSaving: Boolean = false
) {
    fun level(f: TriggerFactor) = levels[f] ?: BeliefLevel.NONE
    /** "5 dari 6 hari tercatat": 6 hari sebelum hari ini. */
    val recordedBeforeToday: Int get() = week.count { it.recorded && !it.isToday }
}

/** Jurnal pemicu harian (masukan pengguna untuk Certainty Factor). */
class TriggerJournalViewModel(
    private val prefs: UserPreferences,
    private val todayProvider: () -> LocalDate = { LocalDate.now(ZoneId.systemDefault()) }
) : ViewModel() {

    /** null = belum diubah pengguna; pakai isian tersimpan untuk hari ini. */
    private val edits = MutableStateFlow<Map<TriggerFactor, BeliefLevel>?>(null)
    private val saving = MutableStateFlow(false)

    val uiState: StateFlow<TriggerJournalUiState> = combine(prefs.triggerJournal, edits, saving) { journal, edited, isSaving ->
        val today = todayProvider()
        val recorded = journal.map { it.date }.toSet()
        TriggerJournalUiState(
            today = today,
            levels = edited ?: journal.firstOrNull { it.date == today }?.levels.orEmpty(),
            week = (6 downTo 0).map { back ->
                val d = today.minusDays(back.toLong())
                JournalDay(d, d in recorded, back == 0)
            },
            isSaving = isSaving
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TriggerJournalUiState())

    fun setLevel(factor: TriggerFactor, level: BeliefLevel) {
        edits.value = (edits.value ?: uiState.value.levels) + (factor to level)
    }

    fun save(onDone: () -> Unit) {
        viewModelScope.launch {
            saving.value = true
            prefs.saveTriggerJournal(TriggerJournalEntry(todayProvider(), uiState.value.levels))
            saving.value = false
            onDone()
        }
    }
}

@Composable
fun TriggerJournalScreen(
    onBack: () -> Unit,
    viewModel: TriggerJournalViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    TriggerJournalContent(
        state = state,
        onBack = onBack,
        onLevelChange = viewModel::setLevel,
        onSave = { viewModel.save(onBack) }
    )
}

@Composable
fun TriggerJournalContent(
    state: TriggerJournalUiState,
    onBack: () -> Unit,
    onLevelChange: (TriggerFactor, BeliefLevel) -> Unit,
    onSave: () -> Unit
) {
    val dateLabel = state.today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", ID))
    Column(Modifier.fillMaxSize().background(KejudBackground)) {
        KejudTopBar("Jurnal pemicu", subtitle = "Hari ini · $dateLabel", onBack = onBack)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = KejudSpace.screen)
                .padding(top = KejudSpace.s14, bottom = KejudSpace.s16)
        ) {
            WeekStrip(state)
            Spacer(Modifier.height(KejudSpace.s10))
            Text("Seberapa berat pemicu yang Anda alami hari ini?", style = MaterialTheme.typography.bodySmall, color = KejudMuted)
            Spacer(Modifier.height(KejudSpace.s8))
            KejudPanel(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 13.dp, vertical = 3.dp)) {
                TriggerFactor.entries.forEachIndexed { i, f ->
                    if (i > 0) RowDivider()
                    TriggerRow(f, state.level(f)) { onLevelChange(f, it) }
                }
            }
            Spacer(Modifier.height(KejudSpace.s8))
            Row(horizontalArrangement = Arrangement.spacedBy(KejudSpace.s6), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Shield, contentDescription = null, tint = KejudMuted, modifier = Modifier.size(14.dp))
                Text(
                    "Daftar pemicu disusun dan dinilai oleh pakar (dokter saraf).",
                    style = MaterialTheme.typography.labelMedium, color = KejudMuted
                )
            }
        }
        BottomActionBar {
            PrimaryButton(if (state.isSaving) "Menyimpan..." else "Simpan jurnal", onSave, Modifier.weight(1f), enabled = !state.isSaving)
        }
    }
}

@Composable
private fun WeekStrip(state: TriggerJournalUiState) {
    KejudPanel(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 15.dp, vertical = 13.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Minggu ini", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = KejudInk)
                Text("${state.recordedBeforeToday} dari 6 hari tercatat", style = MaterialTheme.typography.labelMedium, color = KejudMuted)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(KejudSpace.xs)) {
                state.week.forEach { DayDot(it) }
            }
        }
    }
}

/** Bulatan hari 22 dp: terisi primary bila tercatat, abu bila terlewat, bergaris untuk hari ini yang belum diisi. */
@Composable
private fun DayDot(day: JournalDay) {
    val outlined = day.isToday && !day.recorded
    val bg = when {
        day.recorded -> KejudPrimary
        outlined -> KejudSurface
        else -> KejudDivider
    }
    val fg = when {
        day.recorded -> Color.White
        outlined -> KejudPrimary
        else -> KejudDisabled
    }
    val label = day.date.format(DateTimeFormatter.ofPattern("EEEE d MMMM", ID)) + if (day.recorded) ", tercatat" else ", belum tercatat"
    Box(
        Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(bg)
            .then(if (outlined) Modifier.border(1.dp, KejudPrimary, CircleShape) else Modifier)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Text(day.initial, style = KejudText.tiny.copy(fontWeight = FontWeight.SemiBold), color = fg)
    }
}

@Composable
private fun TriggerRow(factor: TriggerFactor, selected: BeliefLevel, onSelect: (BeliefLevel) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 7.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(KejudSpace.s10),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(factor.label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = KejudInk)
            Text(factor.hint, style = KejudText.segment, color = KejudMuted)
        }
        BeliefSegmented(factor.label, selected, onSelect)
    }
}

/**
 * Segmented control 5 tingkat (lebar 200 dp, Figma). "Tidak" terpilih tampil putih berbayang;
 * tingkat lain terpilih tampil primary.
 */
@Composable
private fun BeliefSegmented(name: String, selected: BeliefLevel, onSelect: (BeliefLevel) -> Unit) {
    Row(
        Modifier
            .width(200.dp)
            .clip(KejudShapes.segment)
            .background(KejudSurfaceMuted)
            .padding(2.dp)
            .selectableGroup()
    ) {
        BeliefLevel.entries.forEach { level ->
            val isSelected = level == selected
            val segShape = RoundedCornerShape(7.dp)
            Box(
                Modifier
                    .weight(1f)
                    .height(28.dp)
                    .then(
                        when {
                            !isSelected -> Modifier
                            level == BeliefLevel.NONE -> Modifier.shadow(1.5.dp, segShape).background(KejudSurface, segShape)
                            else -> Modifier.background(KejudPrimary, segShape)
                        }
                    )
                    .clip(segShape)
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(level) })
                    .semantics { contentDescription = "$name: ${level.label}" },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    level.shortLabel,
                    style = KejudText.segment.copy(fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal, letterSpacing = (-0.1).sp),
                    color = when {
                        !isSelected -> KejudMuted
                        level == BeliefLevel.NONE -> KejudInk
                        else -> Color.White
                    },
                    maxLines = 1, overflow = TextOverflow.Clip, textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Preview(name = "Jurnal pemicu", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun TriggerJournalPreview() {
    val today = PreviewSamples.today
    val recorded = PreviewSamples.journal.map { it.date }.toSet()
    KejudTheme {
        TriggerJournalContent(
            state = TriggerJournalUiState(
                today = today,
                levels = mapOf(TriggerFactor.SLEEP_DEPRIVATION to BeliefLevel.MODERATE, TriggerFactor.STRESS to BeliefLevel.SLIGHT),
                week = (6 downTo 0).map { val d = today.minusDays(it.toLong()); JournalDay(d, d in recorded, it == 0) }
            ),
            onBack = {}, onLevelChange = { _, _ -> }, onSave = {}
        )
    }
}
