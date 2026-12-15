package com.kejud.app.ui.auth

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kejud.app.data.repository.AuthRepository
import com.kejud.app.domain.util.PhoneNumberValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// ---------------- Login (nomor HP) ----------------

@Immutable
data class LoginUiState(
    /** Digit nomor HP tanpa +62 dan tanpa angka 0 di depan. */
    val phoneDigits: String = "",
    val errorMessage: String? = null,
    val isSending: Boolean = false,
    /** Bila tidak null: OTP sudah terkirim ke nomor ini, UI harus navigasi lalu memanggil [LoginViewModel.onOtpNavigationHandled]. */
    val otpSentTo: String? = null
) {
    val canSubmit: Boolean get() = !isSending
}

class LoginViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onPhoneChanged(raw: String) {
        _uiState.update { it.copy(phoneDigits = PhoneNumberValidator.sanitize(raw), errorMessage = null) }
    }

    fun onSendOtpClicked() {
        val state = _uiState.value
        if (state.isSending) return

        if (!PhoneNumberValidator.isValid(state.phoneDigits)) {
            _uiState.update { it.copy(errorMessage = "Nomor HP tidak valid. Contoh: 812 3456 7890") }
            return
        }

        _uiState.update { it.copy(isSending = true, errorMessage = null) }
        viewModelScope.launch {
            authRepository.requestOtp(PhoneNumberValidator.toE164(state.phoneDigits))
                .onSuccess {
                    _uiState.update { it.copy(isSending = false, otpSentTo = state.phoneDigits) }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(isSending = false, errorMessage = e.message ?: "Gagal mengirim kode OTP.")
                    }
                }
        }
    }

    fun onOtpNavigationHandled() {
        _uiState.update { it.copy(otpSentTo = null) }
    }
}

// ---------------- Verifikasi OTP ----------------

@Immutable
data class OtpUiState(
    val phoneDigits: String,
    val code: String = "",
    val isVerifying: Boolean = false,
    val errorMessage: String? = null,
    val isVerified: Boolean = false
)

class OtpViewModel(
    savedStateHandle: SavedStateHandle,
    private val authRepository: AuthRepository
) : ViewModel() {

    // Argumen navigasi; null-safety eksplisit, bukan "!!".
    private val phoneDigits: String = requireNotNull(savedStateHandle.get<String>(PHONE_ARG)) {
        "Argumen '$PHONE_ARG' wajib ada"
    }

    private val _uiState = MutableStateFlow(OtpUiState(phoneDigits = phoneDigits))
    val uiState: StateFlow<OtpUiState> = _uiState.asStateFlow()

    fun onCodeChanged(raw: String) {
        _uiState.update { it.copy(code = raw.filter(Char::isDigit).take(OTP_LENGTH), errorMessage = null) }
    }

    fun onVerifyClicked() {
        val state = _uiState.value
        if (state.isVerifying) return
        if (state.code.length != OTP_LENGTH) {
            _uiState.update { it.copy(errorMessage = "Masukkan $OTP_LENGTH digit kode OTP.") }
            return
        }
        _uiState.update { it.copy(isVerifying = true, errorMessage = null) }
        viewModelScope.launch {
            authRepository.verifyOtp(PhoneNumberValidator.toE164(phoneDigits), state.code)
                .onSuccess { _uiState.update { it.copy(isVerifying = false, isVerified = true) } }
                .onFailure { e ->
                    _uiState.update { it.copy(isVerifying = false, errorMessage = e.message ?: "Verifikasi gagal.") }
                }
        }
    }

    companion object {
        const val PHONE_ARG = "phone"
        const val OTP_LENGTH = 6
    }
}
