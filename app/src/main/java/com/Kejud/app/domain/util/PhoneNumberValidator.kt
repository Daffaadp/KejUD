package com.kejud.app.domain.util

/** Validasi nomor HP Indonesia. Input pengguna tanpa kode negara (+62 sudah ada di UI). */
object PhoneNumberValidator {
    const val COUNTRY_CODE = "+62"
    private const val MIN_DIGITS = 9
    private const val MAX_DIGITS = 12

    /** Hanya digit; angka 0 di depan dibuang (0812... -> 812...); dibatasi 12 digit. */
    fun sanitize(raw: String): String =
        raw.filter { it.isDigit() }
            .trimStart('0')
            .take(MAX_DIGITS)

    /** Nomor seluler Indonesia diawali 8 (setelah +62) dan panjang 9–12 digit. */
    fun isValid(sanitized: String): Boolean =
        sanitized.length in MIN_DIGITS..MAX_DIGITS && sanitized.startsWith("8")

    fun toE164(sanitized: String): String = COUNTRY_CODE + sanitized

    /** Format tampilan: 812 3456 7890 */
    fun format(sanitized: String): String =
        if (sanitized.length <= 3) sanitized
        else sanitized.take(3) + " " + sanitized.drop(3).chunked(4).joinToString(" ")
}
