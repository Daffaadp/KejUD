package com.kejud.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Figma memakai Inter. File font belum ada di res/font, jadi sementara memakai font sistem.
 * Setelah menaruh inter_regular/medium/semibold/bold.ttf di res/font, ganti nilai ini dengan
 * FontFamily(Font(R.font.inter_regular), Font(R.font.inter_medium, FontWeight.Medium), ...).
 */
val KejudFontFamily: FontFamily = FontFamily.Default

private fun style(size: Float, weight: FontWeight, lineHeight: Float? = null, spacing: Float = 0f) = TextStyle(
    fontFamily = KejudFontFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = (lineHeight ?: (size * 1.21f)).sp, // "leading normal" Inter ≈ 1,21 × ukuran
    letterSpacing = spacing.sp
)

/** Hierarki teks dari Figma. Ukuran tidak standar (34, 26, 23, 21) ada di [KejudText]. */
val KejudTypography = Typography(
    headlineMedium = style(22f, FontWeight.Bold),                    // judul tab: "Halo, Rina", "Lainnya"
    titleLarge = style(19f, FontWeight.Bold),                        // judul bilah atas layar detail
    titleMedium = style(15f, FontWeight.SemiBold),                   // judul kartu/baris riwayat
    titleSmall = style(14f, FontWeight.SemiBold),                    // judul baris daftar
    bodyLarge = style(15f, FontWeight.Normal),                       // nama obat
    bodyMedium = style(13f, FontWeight.Normal, lineHeight = 18.9f),  // isi kartu
    bodySmall = style(12f, FontWeight.Normal, lineHeight = 17.4f),   // keterangan
    labelLarge = style(15f, FontWeight.Bold),                        // teks tombol utama
    labelMedium = style(11f, FontWeight.Normal),                     // label navigasi bawah, catatan kecil
    labelSmall = style(12f, FontWeight.SemiBold, spacing = 0.4f)     // label bagian HURUF BESAR
)

/** Gaya teks khusus yang tidak masuk slot Material 3. */
object KejudText {
    val heroLevel = style(34f, FontWeight.Bold, spacing = -0.5f)   // "Tinggi" di Evaluasi urgensi
    val heroLevelSmall = style(32f, FontWeight.Bold)               // "Sedang" di Analisis pemicu
    val scoreLarge = style(26f, FontWeight.Bold)                   // "73" di kartu Beranda
    val statValue = style(23f, FontWeight.Bold)                    // angka ringkasan Riwayat
    val heroSuffix = style(22f, FontWeight.Bold)                   // "60%", "73"
    val emergencyButton = style(21f, FontWeight.Bold, spacing = -0.2f)
    val cardCaption = style(13f, FontWeight.SemiBold, spacing = 0.3f) // "URGENSI KONSULTASI"
    val heroCaption = style(12f, FontWeight.SemiBold, spacing = 0.5f)
    val note = style(11.5f, FontWeight.Normal, lineHeight = 17.3f)
    val segment = style(10.5f, FontWeight.Normal)
    val tiny = style(10f, FontWeight.Normal)
}
