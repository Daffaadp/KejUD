package com.kejud.app.ui.summary

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.core.content.FileProvider
import com.kejud.app.data.prefs.UserPreferences
import com.kejud.app.data.repository.MedicationRepository
import com.kejud.app.data.repository.MedicationScheduleRepository
import com.kejud.app.data.repository.SeizureRepository
import com.kejud.app.domain.medication.MedicationOverviewBuilder
import com.kejud.app.ui.AppViewModelProvider
import com.kejud.app.ui.components.KejudCard
import com.kejud.app.ui.components.LabeledRow
import com.kejud.app.ui.components.PrimaryButton
import com.kejud.app.ui.components.ScreenHeader
import com.kejud.app.ui.components.SecondaryButton
import com.kejud.app.ui.theme.KejudBackground
import com.kejud.app.ui.theme.KejudSurface
import com.kejud.app.ui.theme.KejudTextSecondary
import com.kejud.app.ui.util.toDayShortText
import com.kejud.app.ui.util.toDayShortYearText
import com.kejud.app.ui.util.toDurationWords
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.io.File

class ClinicalSummaryViewModel(
    seizureRepository: SeizureRepository,
    medicationRepository: MedicationRepository,
    scheduleRepository: MedicationScheduleRepository,
    userPreferences: UserPreferences,
    private val clock: () -> Long = { System.currentTimeMillis() }
) : ViewModel() {
    val summary: StateFlow<ClinicalSummary?> = combine(
        seizureRepository.observeAll(),
        medicationRepository.observeAll(),
        scheduleRepository.observeSchedules(),
        userPreferences.profile,
        userPreferences.reminderSettings
    ) { seizures, logs, schedules, profile, reminder ->
        val now = clock()
        val overview = MedicationOverviewBuilder.build(schedules, logs, reminder.ramadan, now)
        ClinicalSummary.build(
            seizures, schedules, overview.adherence30?.let { Math.round(it * 100).toInt() }, profile.name, now
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
fun ClinicalSummaryScreen(
    onBack: () -> Unit,
    onShare: () -> Unit,
    viewModel: ClinicalSummaryViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val s by viewModel.summary.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Column(Modifier.fillMaxSize().background(KejudBackground).statusBarsPadding()) {
        Column(Modifier.background(KejudSurface).padding(horizontal = 8.dp, vertical = 4.dp)) {
            ScreenHeader("Ringkasan untuk dokter", onBack = onBack)
            s?.let {
                Text(
                    "${it.fromMillis.toDayShortText()} – ${it.toMillis.toDayShortYearText()}" +
                            if (it.patientName.isNotBlank()) " · ${it.patientName}" else "",
                    style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val sum = s
            if (sum == null) Text("Memuat...", color = KejudTextSecondary) else {
                WeeklyChart(sum.weekly)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Tile("${sum.total}", "total kejang", Modifier.weight(1f))
                    Tile(sum.adherencePercent?.let { "$it%" } ?: "-", "kepatuhan obat", Modifier.weight(1f))
                    Tile("${sum.prolonged}", "lewat 5 menit", Modifier.weight(1f), alert = true)
                }
                KejudCard {
                    Column {
                        LabeledRow("Jenis kejang terbanyak", sum.topType ?: "-")
                        HorizontalDivider()
                        LabeledRow("Pemicu dominan", sum.topTrigger?.let { "${it.first} (${it.second}x)" } ?: "-")
                        HorizontalDivider()
                        LabeledRow("Kejang saat tidur", "${sum.nocturnal} dari ${sum.total} (${sum.nocturnalPercent}%)")
                        HorizontalDivider()
                        LabeledRow("Durasi rata-rata", sum.averageSeconds.toDurationWords())
                        HorizontalDivider()
                        LabeledRow("Kejadian cedera", "${sum.injuries} kali")
                    }
                }
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFFF7EEF1)).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Obat saat ini", style = MaterialTheme.typography.titleMedium)
                    if (sum.medications.isEmpty()) Text("Belum ada jadwal obat.", style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary)
                    sum.medications.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = KejudTextSecondary) }
                }
            }
        }
        Row(
            Modifier.background(KejudSurface).padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SecondaryButton("Ekspor PDF", { s?.let { exportAndShare(context, it) } }, Modifier.weight(1f))
            PrimaryButton("Bagikan", onShare, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Tile(value: String, label: String, modifier: Modifier = Modifier, alert: Boolean = false) {
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(if (alert) Color(0xFFFDECEF) else KejudSurface)
            .border(1.dp, if (alert) Color(0xFFF6C9D3) else Color(0xFFE6E2E2), RoundedCornerShape(14.dp)).padding(12.dp)
    ) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = if (alert) Color(0xFFC62828) else Color.Unspecified)
        Text(label, style = MaterialTheme.typography.bodySmall, color = if (alert) Color(0xFF9C2B2B) else KejudTextSecondary)
    }
}

@Composable
private fun WeeklyChart(weekly: List<Int>) {
    val max = (weekly.maxOrNull() ?: 0).coerceAtLeast(1)
    val peak = weekly.maxOrNull() ?: 0
    KejudCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("KEJANG PER MINGGU", style = MaterialTheme.typography.labelSmall, color = KejudTextSecondary)
            Row(Modifier.fillMaxWidth().height(130.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                weekly.forEachIndexed { i, n ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                        Text("$n", style = MaterialTheme.typography.titleMedium, color = if (n == peak && n > 0) Color(0xFFB4530F) else Color.Unspecified)
                        Box(
                            Modifier.fillMaxWidth().height((80f * n / max).coerceAtLeast(4f).dp)
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                .background(if (n == peak && n > 0) Color(0xFFB4530F) else Color(0xFFF4A6C0))
                        )
                        Text("Mg ${i + 1}", style = MaterialTheme.typography.bodySmall, color = KejudTextSecondary)
                    }
                }
            }
        }
    }
}

/** Membuat PDF sederhana (PdfDocument bawaan Android) di cache lalu membagikannya lewat FileProvider. */
private fun exportAndShare(context: Context, summary: ClinicalSummary) {
    val lines = summary.toPdfLines({ it.toDayShortYearText() }, { it.toDurationWords() })
    val doc = PdfDocument()
    val pageW = 595
    val pageH = 842
    val margin = 48f
    val body = Paint().apply { textSize = 12f; typeface = Typeface.DEFAULT }
    val title = Paint().apply { textSize = 18f; typeface = Typeface.DEFAULT_BOLD }
    var pageNo = 1
    var page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNo).create())
    var y = margin + 10f
    lines.forEachIndexed { idx, line ->
        val paint = if (idx == 0) title else body
        // Bungkus baris panjang secara sederhana.
        val wrapped = wrap(line, paint, pageW - 2 * margin)
        wrapped.forEach { part ->
            if (y > pageH - margin) {
                doc.finishPage(page); pageNo++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNo).create()); y = margin + 10f
            }
            page.canvas.drawText(part, margin, y, paint)
            y += if (idx == 0) 28f else 18f
        }
    }
    doc.finishPage(page)
    val dir = File(context.cacheDir, "exports").also { it.mkdirs() }
    val file = File(dir, "Ringkasan-KejUD.pdf")
    file.outputStream().use { doc.writeTo(it) }
    doc.close()
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val send = Intent(Intent.ACTION_SEND)
        .setType("application/pdf").putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    runCatching { context.startActivity(Intent.createChooser(send, "Bagikan ringkasan").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

private fun wrap(text: String, paint: Paint, width: Float): List<String> {
    if (text.isEmpty()) return listOf("")
    val out = mutableListOf<String>()
    var line = ""
    for (word in text.split(' ')) {
        val candidate = if (line.isEmpty()) word else "$line $word"
        if (paint.measureText(candidate) > width && line.isNotEmpty()) { out += line; line = word } else line = candidate
    }
    if (line.isNotEmpty()) out += line
    return out
}
