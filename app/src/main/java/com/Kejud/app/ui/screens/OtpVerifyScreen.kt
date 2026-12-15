package com.kejud.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kejud.app.domain.util.PhoneNumberValidator
import com.kejud.app.ui.AppViewModelProvider
import com.kejud.app.ui.auth.OtpViewModel
import com.kejud.app.ui.components.KejudLogo
import com.kejud.app.ui.theme.KejudBackground
import com.kejud.app.ui.theme.KejudBorder
import com.kejud.app.ui.theme.KejudPink
import com.kejud.app.ui.theme.KejudSurface
import com.kejud.app.ui.theme.KejudTextSecondary

@Composable
fun OtpVerifyRoute(
    onVerified: () -> Unit,
    viewModel: OtpViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.isVerified) {
        if (state.isVerified) onVerified()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KejudBackground)
            .statusBarsPadding()
            .padding(20.dp)
    ) {
        Spacer(Modifier.height(32.dp))
        KejudLogo(size = 48.dp)
        Spacer(Modifier.height(16.dp))
        Text("Verifikasi OTP", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(6.dp))
        Text(
            "Masukkan 6 digit kode yang dikirim ke ${PhoneNumberValidator.COUNTRY_CODE} ${PhoneNumberValidator.format(state.phoneDigits)}.",
            style = MaterialTheme.typography.bodyMedium,
            color = KejudTextSecondary
        )
        Spacer(Modifier.height(20.dp))

        OutlinedTextField(
            value = state.code,
            onValueChange = viewModel::onCodeChanged,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("123456") },
            singleLine = true,
            isError = state.errorMessage != null,
            supportingText = state.errorMessage?.let { msg -> { Text(msg) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = KejudSurface,
                unfocusedContainerColor = KejudSurface,
                focusedBorderColor = KejudPink,
                unfocusedBorderColor = KejudBorder
            )
        )
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = viewModel::onVerifyClicked,
            enabled = !state.isVerifying,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = KejudPink, contentColor = Color.White)
        ) {
            if (state.isVerifying) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = Color.White)
            } else {
                Text("Verifikasi", style = MaterialTheme.typography.labelLarge)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "Mode pengembangan: gunakan kode 123456.",
            style = MaterialTheme.typography.bodySmall,
            color = KejudTextSecondary
        )
    }
}
