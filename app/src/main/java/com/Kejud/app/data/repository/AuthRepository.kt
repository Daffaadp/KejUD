package com.kejud.app.data.repository

import kotlinx.coroutines.delay

interface AuthRepository {
    /** Meminta pengiriman OTP ke nomor E.164 (mis. +628123456789). */
    suspend fun requestOtp(phoneE164: String): Result<Unit>

    /** Memverifikasi kode OTP. */
    suspend fun verifyOtp(phoneE164: String, code: String): Result<Unit>
}

/**
 * Implementasi tiruan untuk pengembangan UI: OTP selalu "123456".
 * Ganti dengan implementasi sungguhan (mis. Firebase Auth) tanpa mengubah ViewModel.
 */
class FakeAuthRepository(
    private val latencyMillis: Long = 700L
) : AuthRepository {

    override suspend fun requestOtp(phoneE164: String): Result<Unit> {
        delay(latencyMillis)
        return Result.success(Unit)
    }

    override suspend fun verifyOtp(phoneE164: String, code: String): Result<Unit> {
        delay(latencyMillis)
        return if (code == DUMMY_OTP) Result.success(Unit)
        else Result.failure(IllegalArgumentException("Kode OTP salah."))
    }

    companion object {
        const val DUMMY_OTP = "123456"
    }
}
