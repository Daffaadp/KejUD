package com.kejud.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.kejud.app.domain.model.UrgencyLevel

/** Warna penuh tiap kategori urgensi (latar kartu hero, chip, batang progress). */
fun UrgencyLevel.color(): Color = when (this) {
    UrgencyLevel.RENDAH -> UrgencyLow
    UrgencyLevel.SEDANG -> UrgencyMid
    UrgencyLevel.TINGGI -> UrgencyHigh
    UrgencyLevel.SANGAT_TINGGI -> UrgencyCritical
}

/** Warna teks sekunder di atas latar [color] (Figma: #ffd9c4 untuk Tinggi, #fff0d6 untuk Sedang). */
fun UrgencyLevel.onColorSoft(): Color = when (this) {
    UrgencyLevel.RENDAH -> Color(0xFFDCEFDD)
    UrgencyLevel.SEDANG -> Color(0xFFFFF0D6)
    UrgencyLevel.TINGGI -> Color(0xFFFFD9C4)
    UrgencyLevel.SANGAT_TINGGI -> Color(0xFFFFD6D6)
}

fun UrgencyLevel.icon(): ImageVector = when (this) {
    UrgencyLevel.RENDAH -> Icons.Filled.CheckCircle
    UrgencyLevel.SEDANG -> Icons.Filled.Info
    UrgencyLevel.TINGGI -> Icons.Filled.Warning
    UrgencyLevel.SANGAT_TINGGI -> Icons.Filled.Error
}

/** Jarak dari variabel Figma space-*. */
object KejudSpace {
    val xs = 4.dp      // space-4
    val s6 = 6.dp
    val s8 = 8.dp
    val s10 = 10.dp    // space-10
    val s12 = 12.dp    // space-12
    val s14 = 14.dp    // space-14
    val s16 = 16.dp
    val s18 = 18.dp    // space-18
    val screen = 20.dp // space-20: margin kiri-kanan layar
    val s24 = 24.dp
    val top = 28.dp    // space-28: jarak atas judul tab
}

/** Radius sudut dari Figma. Kartu tidak memakai bayangan, hanya garis 1 dp [KejudBorder]. */
object KejudShapes {
    val chip = RoundedCornerShape(7.dp)        // badge RS
    val segment = RoundedCornerShape(9.dp)     // segmented control jurnal
    val iconTile = RoundedCornerShape(10.dp)   // kotak ikon 34 dp di Lainnya
    val button = RoundedCornerShape(14.dp)     // tombol 52 dp
    val banner = RoundedCornerShape(12.dp)     // banner jurnal di Beranda
    val note = RoundedCornerShape(13.dp)       // kartu catatan/riwayat
    val card = RoundedCornerShape(14.dp)       // kartu daftar
    val cardLarge = RoundedCornerShape(16.dp)  // kartu Beranda
    val hero = RoundedCornerShape(18.dp)       // kartu hasil berwarna, tombol Kejang Sekarang
    val pill = RoundedCornerShape(999.dp)
}

private val KejudColorScheme = lightColorScheme(
    primary = KejudPrimary,
    onPrimary = Color.White,
    primaryContainer = KejudPrimarySoft,
    onPrimaryContainer = KejudPinkDark,
    secondary = KejudInk,
    onSecondary = Color.White,
    background = KejudBackground,
    onBackground = KejudInk,
    surface = KejudSurface,
    onSurface = KejudInk,
    surfaceVariant = KejudSurfaceMuted,
    onSurfaceVariant = KejudMuted,
    surfaceContainer = KejudSurface,
    surfaceContainerLow = KejudSurface,
    surfaceContainerHigh = KejudSurface,
    outline = KejudBorderStrong,
    outlineVariant = KejudBorder,
    error = UrgencyCritical,
    errorContainer = UrgencyCriticalSoft
)

private val KejudMaterialShapes = Shapes(
    extraSmall = RoundedCornerShape(7.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp)
)

@Composable
fun KejudTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KejudColorScheme,
        typography = KejudTypography,
        shapes = KejudMaterialShapes,
        content = content
    )
}
