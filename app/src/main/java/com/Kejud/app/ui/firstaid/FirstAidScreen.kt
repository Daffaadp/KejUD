package com.kejud.app.ui.firstaid

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kejud.app.data.repository.FirstAidContent
import com.kejud.app.data.repository.FirstAidRepository
import com.kejud.app.ui.AppViewModelProvider
import com.kejud.app.ui.components.PrimaryButton
import com.kejud.app.ui.components.ScreenHeader
import com.kejud.app.ui.theme.KejudBackground
import com.kejud.app.ui.theme.KejudPink
import com.kejud.app.ui.theme.KejudSurface
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class FirstAidViewModel(repository: FirstAidRepository) : ViewModel() {
    val content: StateFlow<FirstAidContent?> =
        repository.observe().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

private val Green = Color(0xFF2E7D32)
private val Red = Color(0xFFC62828)

/** Panduan pertolongan pertama; isi dibaca dari Room sehingga tersedia luring. */
@Composable
fun FirstAidScreen(
    onBack: () -> Unit,
    onFindEmergency: () -> Unit,
    viewModel: FirstAidViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val content by viewModel.content.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().background(KejudBackground).statusBarsPadding()) {
        Column(Modifier.background(KejudSurface).padding(horizontal = 8.dp, vertical = 4.dp)) {
            ScreenHeader("Pertolongan pertama", onBack = onBack, trailing = {
                Box(Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFFE6F4E7)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                    Text("✓ Luring", style = MaterialTheme.typography.bodySmall, color = Green)
                }
            })
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            content?.let { c ->
                SectionCard("Lakukan", Green, c.doSteps, Color(0xFFCFE8D1))
                SectionCard("Jangan", Red, c.dontSteps, Color(0xFFF6C9D3), footnote = c.myth)
                c.seekHelp?.let { InfoCard("Cari pertolongan medis bila", it, Color(0xFFFDECEF), Red) }
                c.bathSafety?.let { InfoCard("Keselamatan saat mandi", it, Color(0xFFFCE7EE), Color(0xFF241F2B)) }
            }
        }
        Box(Modifier.background(KejudSurface).padding(horizontal = 20.dp, vertical = 12.dp)) {
            PrimaryButton("Cari IGD terdekat", onFindEmergency, container = Color(0xFFD32F2F))
        }
    }
}

@Composable
private fun SectionCard(title: String, color: Color, lines: List<String>, border: Color, footnote: String? = null) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(KejudSurface)
            .border(1.dp, border, RoundedCornerShape(16.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = color)
        lines.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
        if (footnote != null) {
            HorizontalDivider()
            Text(footnote, style = MaterialTheme.typography.bodySmall, color = Color(0xFF9C2B2B))
        }
    }
}

@Composable
private fun InfoCard(title: String, body: String, bg: Color, titleColor: Color) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(bg).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = titleColor)
        Text(body, style = MaterialTheme.typography.bodyMedium)
    }
}
