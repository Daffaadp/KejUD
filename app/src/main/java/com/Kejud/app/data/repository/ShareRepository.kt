package com.kejud.app.data.repository

data class ShareRequest(
    val doctorName: String,
    val includeHistory: Boolean,
    val includeMedication: Boolean,
    val includeCaregiverNotes: Boolean,
    val includeMedia: Boolean,
    val accessDays: Int?   // null = sampai dicabut
)

interface ShareRepository {
    suspend fun share(request: ShareRequest): Result<Unit>
}

/**
 * Belum ada server dokter, jadi tidak ada data yang dikirim: selalu gagal dengan pesan yang jelas
 * (bukan pura-pura berhasil). Jalur yang tersedia saat ini adalah Ekspor PDF di layar Ringkasan.
 */
class FakeShareRepository : ShareRepository {
    override suspend fun share(request: ShareRequest): Result<Unit> = Result.failure(
        UnsupportedOperationException(
            "Pengiriman ke akun dokter belum tersedia karena membutuhkan server dan verifikasi dokter. " +
                    "Gunakan Ekspor PDF di layar Ringkasan untuk saat ini."
        )
    )
}
