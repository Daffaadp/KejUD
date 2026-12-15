package com.kejud.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kejud.app.domain.util.PhoneNumberValidator
import com.kejud.app.ui.AppViewModelProvider
import com.kejud.app.ui.auth.LoginUiState
import com.kejud.app.ui.auth.LoginViewModel
import com.kejud.app.ui.components.ActionCard
import com.kejud.app.ui.components.EmergencyBanner
import com.kejud.app.ui.components.KejudLogo
import com.kejud.app.ui.theme.KejudBackground
import com.kejud.app.ui.theme.KejudBorder
import com.kejud.app.ui.theme.KejudPink
import com.kejud.app.ui.theme.KejudSurface
import com.kejud.app.ui.theme.KejudTextSecondary
import com.kejud.app.ui.theme.KejudTheme

/** Stateful: menghubungkan [LoginViewModel] ke UI dan menangani event navigasi. */
@Composable
fun LoginPasienRoute(
    onOtpSent: (phoneDigits: String) -> Unit,
    onOpenTimer: () -> Unit,
    onUseWithoutAccount: () -> Unit,
    onCaregiver: () -> Unit,
    onDoctorLogin: () -> Unit,
    viewModel: LoginViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Event satu-kali: navigasi lalu konsumsi, agar tidak terulang saat rotasi layar.
    LaunchedEffect(state.otpSentTo) {
        state.otpSentTo?.let { phone ->
            onOtpSent(phone)
            viewModel.onOtpNavigationHandled()
        }
    }

    LoginPasienScreen(
        state = state,
        onPhoneChanged = viewModel::onPhoneChanged,
        onSendOtp = viewModel::onSendOtpClicked,
        onOpenTimer = onOpenTimer,
        onUseWithoutAccount = onUseWithoutAccount,
        onCaregiver = onCaregiver,
        onDoctorLogin = onDoctorLogin
    )
}

/** Stateless: mudah di-preview dan dites. */
@Composable
fun LoginPasienScreen(
    state: LoginUiState,
    onPhoneChanged: (String) -> Unit,
    onSendOtp: () -> Unit,
    onOpenTimer: () -> Unit,
    onUseWithoutAccount: () -> Unit,
    onCaregiver: () -> Unit,
    onDoctorLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(KejudBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        EmergencyBanner(
            icon = Icons.Filled.Timer,
            text = "Ada kejang? Buka pewaktu tanpa masuk",
            onClick = onOpenTimer
        )

        Spacer(Modifier.height(28.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            KejudLogo(size = 40.dp)
            Spacer(Modifier.width(12.dp))
            Column {
                Text("Masuk ke Kejud", style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp))
                Text(
                    "Masuk dengan nomor HP pasien",
                    style = MaterialTheme.typography.bodySmall,
                    color = KejudTextSecondary
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        Text("Nomor HP", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .height(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFF0EDED))
                    .border(BorderStroke(1.dp, KejudBorder), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(PhoneNumberValidator.COUNTRY_CODE, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.width(8.dp))
            OutlinedTextField(
                value = state.phoneDigits,
                onValueChange = onPhoneChanged,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
                placeholder = { Text("812 3456 7890", color = KejudTextSecondary) },
                singleLine = true,
                isError = state.errorMessage != null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = KejudSurface,
                    unfocusedContainerColor = KejudSurface,
                    focusedBorderColor = KejudPink,
                    unfocusedBorderColor = KejudBorder
                )
            )
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = state.errorMessage ?: "Kode OTP dikirim lewat SMS ke nomor pasien.",
            style = MaterialTheme.typography.bodySmall,
            color = if (state.errorMessage != null) MaterialTheme.colorScheme.error else KejudTextSecondary
        )

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = onSendOtp,
            enabled = state.canSubmit,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = KejudPink, contentColor = Color.White)
        ) {
            if (state.isSending) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = Color.White
                )
            } else {
                Text("Kirim kode OTP", style = MaterialTheme.typography.labelLarge)
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = KejudBorder)
            Text(
                "atau",
                style = MaterialTheme.typography.bodySmall,
                color = KejudTextSecondary,
                modifier = Modifier.padding(horizontal = 10.dp)
            )
            HorizontalDivider(modifier = Modifier.weight(1f), color = KejudBorder)
        }

        Spacer(Modifier.height(14.dp))

        OutlinedButton(
            onClick = onUseWithoutAccount,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, Color(0xFFF1C2D1)),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = KejudSurface, contentColor = KejudPink)
        ) {
            Text("Gunakan tanpa akun", style = MaterialTheme.typography.labelLarge)
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = "Data tetap tersimpan di ponsel ini. Akun hanya dibutuhkan untuk berbagi data ke dokter.",
            style = MaterialTheme.typography.bodySmall,
            color = KejudTextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(48.dp))

        ActionCard(
            icon = Icons.Filled.PersonAdd,
            title = "Saya pendamping",
            description = "Hubungkan dengan kode pasien, tanpa OTP",
            onClick = onCaregiver,
            showChevron = true
        )

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onDoctorLogin)
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.MedicalServices,
                contentDescription = null,
                tint = KejudTextSecondary,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "Anda dokter? Masuk di halaman dokter",
                style = MaterialTheme.typography.bodySmall,
                color = KejudTextSecondary
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 780)
@Composable
private fun LoginPasienPreview() {
    KejudTheme {
        LoginPasienScreen(
            state = LoginUiState(),
            onPhoneChanged = {}, onSendOtp = {}, onOpenTimer = {},
            onUseWithoutAccount = {}, onCaregiver = {}, onDoctorLogin = {}
        )
    }
}
