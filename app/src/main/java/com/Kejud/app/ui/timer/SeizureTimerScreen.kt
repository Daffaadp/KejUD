package com.kejud.app.ui.timer

import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kejud.app.ui.AppViewModelProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

data class TimerUiState(val elapsedSeconds: Int = 0) {
    /** Layar darurat muncul tepat pada 05:00 (desain). */
    val isOverFiveMinutes: Boolean get() = elapsedSeconds >= ALERT_SECONDS
    val progress: Float get() = (elapsedSeconds / ALERT_SECONDS.toFloat()).coerceIn(0f, 1f)

    companion object { const val ALERT_SECONDS = 300 }
}

fun Int.toClockText(): String = "%02d:%02d".format(this / 60, this % 60)

/**
 * Waktu dihitung dari selisih SystemClock.elapsedRealtime (bukan menjumlahkan delay),
 * dan titik mulai disimpan di SavedStateHandle agar bertahan saat proses dimatikan sistem.
 */
class SeizureTimerViewModel(
    savedStateHandle: SavedStateHandle,
    private val elapsedClock: () -> Long = { SystemClock.elapsedRealtime() },
    wallClock: () -> Long = { System.currentTimeMillis() }
) : ViewModel() {

    private val startElapsed: Long = savedStateHandle.get<Long>(KEY_ELAPSED)
        ?: elapsedClock().also { savedStateHandle[KEY_ELAPSED] = it }
    val startWallMillis: Long = savedStateHandle.get<Long>(KEY_WALL)
        ?: wallClock().also { savedStateHandle[KEY_WALL] = it }

    private fun elapsedSeconds(): Int = ((elapsedClock() - startElapsed) / 1000L).toInt().coerceAtLeast(0)

    val uiState: StateFlow<TimerUiState> = flow {
        while (true) {
            emit(TimerUiState(elapsedSeconds()))
            delay(250)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TimerUiState(elapsedSeconds()))

    fun finalDurationSeconds(): Int = elapsedSeconds().coerceAtLeast(1)

    companion object {
        private const val KEY_ELAPSED = "start_elapsed"
        private const val KEY_WALL = "start_wall"
    }
}

private val RunningBg = Color(0xFF1F1B24)
private val AlertBg = Color(0xFFC62828)

@Composable
fun SeizureTimerRoute(
    onStopped: (durationSeconds: Int, startMillis: Long) -> Unit,
    onBack: () -> Unit,
    onOpenGuide: () -> Unit,
    viewModel: SeizureTimerViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Layar tetap menyala selama pewaktu berjalan.
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    SeizureTimerScreen(
        state = state,
        onStop = { onStopped(viewModel.finalDurationSeconds(), viewModel.startWallMillis) },
        // ACTION_DIAL (bukan ACTION_CALL): tidak butuh izin, pengguna menekan panggil sendiri.
        onEmergency = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:112"))) },
        onBack = onBack,
        onOpenGuide = onOpenGuide
    )
}

@Composable
fun SeizureTimerScreen(
    state: TimerUiState,
    onStop: () -> Unit,
    onEmergency: () -> Unit,
    onBack: () -> Unit,
    onOpenGuide: () -> Unit
) {
    val over = state.isOverFiveMinutes
    // Saat darurat, tombol kembali tidak boleh membuang pewaktu secara tidak sengaja.
    BackHandler(enabled = over) { }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (over) AlertBg else RunningBg)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (over) {
            Text("⚠", color = Color.White, fontSize = 40.sp)
            Text(
                state.elapsedSeconds.toClockText(),
                color = Color.White, fontSize = 72.sp, fontWeight = FontWeight.Bold
            )
            Text("Kejang sudah lewat 5 menit", color = Color.White, style = MaterialTheme.typography.headlineMedium)
            Text(
                "Ini kondisi gawat darurat. Segera cari pertolongan medis sekarang juga.",
                color = Color.White, style = MaterialTheme.typography.bodyMedium
            )
            Column(
                modifier = Modifier.fillMaxWidth().background(Color.White, androidx.compose.foundation.shape.RoundedCornerShape(20.dp)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("SAMBIL MENUNGGU BANTUAN", color = AlertBg, style = MaterialTheme.typography.labelSmall)
                listOf(
                    "Tetap miringkan tubuh ke satu sisi agar tidak tersedak",
                    "Jangan masukkan benda apa pun ke dalam mulut",
                    "Catat jam mulai kejang untuk diberitahukan ke petugas"
                ).forEachIndexed { i, t ->
                    Row {
                        Text("${i + 1}", color = AlertBg, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 10.dp))
                        Text(t, color = Color(0xFF241F2B), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            Button(
                onClick = onEmergency,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = AlertBg)
            ) { Text("Hubungi IGD terdekat (112)") }
            OutlinedButton(onClick = onOpenGuide, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Text("Buka panduan pertolongan pertama", color = Color.White)
            }
        } else {
            Text("KEJANG BERLANGSUNG", color = Color.White, style = MaterialTheme.typography.labelSmall)
            Text(
                state.elapsedSeconds.toClockText(),
                color = Color.White, fontSize = 72.sp, fontWeight = FontWeight.Bold
            )
            Text("menit : detik", color = Color(0xFFBDB6C4), style = MaterialTheme.typography.bodySmall)
            LinearProgressIndicator(
                progress = { state.progress },
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFFE8457C),
                trackColor = Color(0xFF3A3441)
            )
            Text("Peringatan otomatis pada 05:00", color = Color(0xFFBDB6C4), style = MaterialTheme.typography.bodySmall)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF2A2531))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("LAKUKAN SEKARANG", color = Color.White, style = MaterialTheme.typography.labelSmall)
                // Empat langkah di bawah berasal dari desain Figma.
                listOf(
                    "Miringkan tubuh ke satu sisi",
                    "Jauhkan benda keras dan tajam",
                    "Jangan tahan gerakan tubuhnya",
                    "Jangan masukkan apa pun ke mulut"
                ).forEachIndexed { i, t ->
                    Text(t, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                }
                TextButton(onClick = onOpenGuide) { Text("Buka panduan lengkap", color = Color(0xFFF48FB1)) }
            }
        }

        Spacer(Modifier.height(4.dp))
        if (over) {
            // Lewat 5 menit: hanya bantuan darurat dan panduan. Form dilengkapi setelah pasien ditangani petugas medis.
            TextButton(onClick = onStop) {
                Text(
                    "Pasien sudah ditangani petugas medis · isi catatan kejadian",
                    color = Color(0xFFFFCDD2), style = MaterialTheme.typography.bodySmall
                )
            }
        } else {
            Button(
                onClick = onStop,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = RunningBg)
            ) { Text("Kejang Berhenti") }
            OutlinedButton(
                onClick = onEmergency,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) { Text("Butuh bantuan darurat", color = Color.White) }
            OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                Text("Batalkan pewaktu", color = Color.White)
            }
        }
    }
}
