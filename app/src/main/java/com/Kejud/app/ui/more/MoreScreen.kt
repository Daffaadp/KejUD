package com.kejud.app.ui.more

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kejud.app.data.prefs.UserPreferences
import com.kejud.app.data.prefs.UserProfile
import com.kejud.app.ui.AppViewModelProvider
import com.kejud.app.ui.components.InitialAvatar
import com.kejud.app.ui.components.KejudPanel
import com.kejud.app.ui.components.MenuRow
import com.kejud.app.ui.components.RowDivider
import com.kejud.app.ui.components.SectionCaption
import com.kejud.app.ui.theme.KejudBackground
import com.kejud.app.ui.theme.KejudInk
import com.kejud.app.ui.theme.KejudMuted
import com.kejud.app.ui.theme.KejudSpace
import com.kejud.app.ui.theme.KejudTheme
import com.kejud.app.ui.theme.UrgencyCritical
import com.kejud.app.ui.theme.UrgencyCriticalSoft
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MoreViewModel(private val prefs: UserPreferences) : ViewModel() {
    val profile: StateFlow<UserProfile> =
        prefs.profile.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserProfile())

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            prefs.logout()
            onDone()
        }
    }
}

/** Tab Lainnya (Figma "Lainnya"): profil, fitur pendukung, akun dan data, keluar. */
@Composable
fun MoreScreen(
    onOpenFirstAid: () -> Unit,
    onOpenHospitals: () -> Unit,
    onOpenShare: () -> Unit,
    onOpenCaregiver: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenSummary: () -> Unit,
    onEditProfile: () -> Unit,
    onLogout: () -> Unit,
    viewModel: MoreViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var confirmLogout by remember { mutableStateOf(false) }

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            title = { Text("Keluar akun?") },
            text = { Text("Catatan kejang, obat, dan jurnal pemicu di ponsel ini tidak dihapus. Anda akan kembali ke halaman awal.") },
            confirmButton = {
                TextButton(onClick = { confirmLogout = false; viewModel.logout(onLogout) }) {
                    Text("Keluar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmLogout = false }) { Text("Batal") } }
        )
    }

    MoreContent(
        profile = profile,
        onOpenFirstAid = onOpenFirstAid,
        onOpenHospitals = onOpenHospitals,
        onCallEmergency = {
            val number = profile.emergencyContact.filter { it.isDigit() || it == '+' }
            if (number.isNotEmpty()) {
                runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))) }
            } else onEditProfile()
        },
        onOpenShare = onOpenShare,
        onOpenCaregiver = onOpenCaregiver,
        onOpenReminders = onOpenReminders,
        onOpenSummary = onOpenSummary,
        onEditProfile = onEditProfile,
        onLogout = { confirmLogout = true }
    )
}

@Composable
fun MoreContent(
    profile: UserProfile,
    onOpenFirstAid: () -> Unit,
    onOpenHospitals: () -> Unit,
    onCallEmergency: () -> Unit,
    onOpenShare: () -> Unit,
    onOpenCaregiver: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenSummary: () -> Unit,
    onEditProfile: () -> Unit,
    onLogout: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(KejudBackground)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = KejudSpace.screen)
            .padding(top = KejudSpace.top, bottom = KejudSpace.s24)
    ) {
        Text("Lainnya", style = MaterialTheme.typography.headlineMedium, color = KejudInk)
        Spacer(Modifier.height(KejudSpace.s16))

        KejudPanel(contentPadding = PaddingValues(horizontal = KejudSpace.s16, vertical = 15.dp), onClick = onEditProfile) {
            Row(horizontalArrangement = Arrangement.spacedBy(KejudSpace.s12), verticalAlignment = Alignment.CenterVertically) {
                InitialAvatar(profile.name, 46.dp, MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, fontWeight = FontWeight.Bold))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        profile.name.ifBlank { "Lengkapi profil" },
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold), color = KejudInk
                    )
                    Text(
                        if (profile.keepDataLocalOnly) "Data tersimpan di ponsel ini" else "Data disinkronkan",
                        style = MaterialTheme.typography.bodySmall, color = KejudMuted
                    )
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Ubah profil", tint = KejudMuted, modifier = Modifier.size(18.dp))
            }
        }

        Spacer(Modifier.height(KejudSpace.s16))
        SectionCaption("Fitur pendukung")
        Spacer(Modifier.height(KejudSpace.s8))
        KejudPanel {
            MenuRow(
                Icons.Outlined.FavoriteBorder, "Panduan pertolongan pertama", onOpenFirstAid,
                subtitle = "Yang dilakukan dan dilarang saat kejang",
                iconBackground = UrgencyCriticalSoft, iconTint = UrgencyCritical
            )
            RowDivider()
            MenuRow(Icons.Outlined.LocationOn, "RS terdekat", onOpenHospitals, subtitle = "Diperingkat TOPSIS · rute Google Maps")
            RowDivider()
            MenuRow(
                Icons.Outlined.Phone, "Kontak darurat", onCallEmergency,
                subtitle = profile.emergencyContact.ifBlank { "Belum diatur · ketuk untuk mengisi" }
            )
        }

        Spacer(Modifier.height(KejudSpace.s16))
        SectionCaption("Akun dan data")
        Spacer(Modifier.height(KejudSpace.s8))
        KejudPanel {
            MenuRow(Icons.Outlined.Share, "Bagikan ke dokter", onOpenShare, subtitle = "Kirim ringkasan ke dokter")
            RowDivider()
            MenuRow(Icons.Outlined.Link, "Hubungkan pendamping", onOpenCaregiver, subtitle = "Tautkan akun keluarga atau pengasuh")
            RowDivider()
            MenuRow(Icons.Outlined.NotificationsNone, "Pengingat obat dan kontrol", onOpenReminders)
            RowDivider()
            MenuRow(Icons.Outlined.BarChart, "Ringkasan 30 hari", onOpenSummary, subtitle = "Ekspor PDF untuk konsultasi")
        }

        Spacer(Modifier.height(KejudSpace.s14))
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onLogout).padding(vertical = KejudSpace.s10),
            horizontalArrangement = Arrangement.spacedBy(KejudSpace.s8, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, tint = KejudMuted, modifier = Modifier.size(18.dp))
            Text("Keluar", style = MaterialTheme.typography.titleSmall, color = KejudMuted)
        }
    }
}

@Preview(name = "Lainnya", showBackground = true, widthDp = 390, heightDp = 780)
@Composable
private fun MorePreview() {
    KejudTheme {
        MoreContent(
            profile = UserProfile(name = "Rina Astuti", emergencyContact = "Ibu Sri · +62 813 2200 4411"),
            onOpenFirstAid = {}, onOpenHospitals = {}, onCallEmergency = {}, onOpenShare = {}, onOpenCaregiver = {},
            onOpenReminders = {}, onOpenSummary = {}, onEditProfile = {}, onLogout = {}
        )
    }
}
