package com.kejud.app.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kejud.app.ui.theme.KejudBackground
import com.kejud.app.ui.theme.KejudBorder
import com.kejud.app.ui.theme.KejudMuted
import com.kejud.app.ui.theme.KejudPrimary
import com.kejud.app.ui.theme.KejudSurface
import com.kejud.app.ui.theme.KejudTheme

data class TabItem(val route: String, val label: String, val icon: ImageVector)

/** Empat tab sesuai Figma (Beranda, Riwayat, Obat, Lainnya). */
val MainTabs = listOf(
    TabItem(Routes.DASHBOARD, "Beranda", Icons.Outlined.Home),
    TabItem(Routes.HISTORY, "Riwayat", Icons.AutoMirrored.Outlined.Notes),
    TabItem(Routes.MEDICATION, "Obat", Icons.Outlined.Medication),
    TabItem(Routes.MORE, "Lainnya", Icons.Outlined.GridView)
)

/**
 * Kerangka utama aplikasi: bilah navigasi bawah hanya tampil di rute tab.
 * Inset status bar ditangani tiap layar (bilah atas), inset navigation bar oleh bilah bawah.
 */
@Composable
fun MainScaffold(
    currentRoute: String?,
    onTabSelected: (String) -> Unit,
    content: @Composable (PaddingValues) -> Unit
) {
    Scaffold(
        containerColor = KejudBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (currentRoute in Routes.TABS) KejudBottomBar(currentRoute, onTabSelected)
        },
        content = content
    )
}

/** Navigasi bawah Figma: putih, garis atas, ikon 22 dp, label 11 sp; tab aktif berwarna primary + semibold. */
@Composable
fun KejudBottomBar(currentRoute: String?, onTabSelected: (String) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().background(KejudSurface)) {
        HorizontalDivider(thickness = 1.dp, color = KejudBorder)
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(top = 11.dp, bottom = 20.dp)) {
            MainTabs.forEach { tab ->
                val selected = currentRoute == tab.route
                val color = if (selected) KejudPrimary else KejudMuted
                Column(
                    Modifier
                        .weight(1f)
                        .selectable(
                            selected = selected,
                            onClick = { if (!selected) onTabSelected(tab.route) },
                            role = Role.Tab,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = false, radius = 32.dp)
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(tab.icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
                    Text(
                        tab.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = color
                    )
                }
            }
        }
    }
}

@Preview(name = "Navigasi bawah", widthDp = 390)
@Composable
private fun KejudBottomBarPreview() {
    KejudTheme { KejudBottomBar(Routes.DASHBOARD, {}) }
}
