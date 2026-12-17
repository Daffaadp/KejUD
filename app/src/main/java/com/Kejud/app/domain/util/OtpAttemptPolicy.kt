package com.kejud.app.domain.util

data class OtpAttemptState(val failures: Int = 0, val lockedUntilMillis: Long = 0L)

/** Maksimal 3 percobaan OTP salah; setelah itu kunci 15 menit (sesuai desain). Pure Kotlin. */
class OtpAttemptPolicy(
    val maxAttempts: Int = 3,
    val lockMillis: Long = 15 * 60_000L
) {
    fun isLocked(s: OtpAttemptState, now: Long): Boolean = s.lockedUntilMillis > now
    fun remainingAttempts(s: OtpAttemptState): Int = (maxAttempts - s.failures).coerceAtLeast(0)
    fun remainingLockMillis(s: OtpAttemptState, now: Long): Long = (s.lockedUntilMillis - now).coerceAtLeast(0L)

    fun recordFailure(s: OtpAttemptState, now: Long): OtpAttemptState {
        if (isLocked(s, now)) return s
        val failures = s.failures + 1
        return if (failures >= maxAttempts) OtpAttemptState(0, now + lockMillis) else OtpAttemptState(failures, 0L)
    }

    fun recordSuccess(): OtpAttemptState = OtpAttemptState()
}
