package com.kejud.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kejud.app.ui.components.ActionCard
import com.kejud.app.ui.components.DisclaimerCard
import com.kejud.app.ui.components.KejudLogo
import com.kejud.app.ui.theme.KejudBackground
import com.kejud.app.ui.theme.KejudTextSecondary
import com.kejud.app.ui.theme.KejudTheme

/** Layar "Main": pilih peran (Pasien/pendamping atau Dokter). */
@Composable
fun MainScreen(
    onPatientClick: () -> Unit,
    onDoctorClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(KejudBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Spacer(Modifier.height(56.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            KejudLogo(size = 64.dp)
            Spacer(Modifier.height(16.dp))
            Text("Kejud", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Pendamping pencatatan kejang epilepsi. Berjalan tanpa koneksi internet.",
                style = MaterialTheme.typography.bodyMedium,
                color = KejudTextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }

        Spacer(Modifier.height(28.dp))

        Text(
            text = "SAYA MENGGUNAKAN APLIKASI INI SEBAGAI",
            style = MaterialTheme.typography.labelSmall,
            color = KejudTextSecondary,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ActionCard(
                icon = Icons.Filled.Groups,
                title = "Pasien dan pendamping",
                description = "Satu akun pasien, dipakai bersama pendamping",
                onClick = onPatientClick
            )
            ActionCard(
                icon = Icons.Filled.MedicalServices,
                title = "Dokter · tenaga ahli",
                description = "Memantau pasien dan memberi rekomendasi",
                onClick = onDoctorClick
            )
        }

        Spacer(Modifier.weight(1f))
        DisclaimerCard()
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 780)
@Composable
private fun MainScreenPreview() {
    KejudTheme { MainScreen(onPatientClick = {}, onDoctorClick = {}) }
}
