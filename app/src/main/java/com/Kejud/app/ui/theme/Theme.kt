package com.kejud.app.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.kejud.app.domain.model.UrgencyLevel

// Warna diambil dari desain Figma (perkiraan dari gambar).
val KejudPink = Color(0xFFD81B5E)
val KejudPinkDark = Color(0xFFB0124A)
val KejudPinkLight = Color(0xFFFCE7EE)
val KejudBackground = Color(0xFFF7F5F5)
val KejudSurface = Color(0xFFFFFFFF)
val KejudBorder = Color(0xFFE6E2E2)
val KejudTextPrimary = Color(0xFF1C1B1F)
val KejudTextSecondary = Color(0xFF6B6670)
val KejudAlertBg = Color(0xFFFDECEF)
val KejudAlertBorder = Color(0xFFF6C9D3)
val KejudWarnBg = Color(0xFFFFF3DC)
val KejudWarnBorder = Color(0xFFF3DDA6)
val KejudWarnText = Color(0xFF7A5200)

val KejudLogoGradient = Brush.linearGradient(listOf(Color(0xFFE8457C), Color(0xFFB0124A)))

fun UrgencyLevel.color(): Color = when (this) {
    UrgencyLevel.RENDAH -> Color(0xFF2E7D32)
    UrgencyLevel.SEDANG -> Color(0xFFB7791F)
    UrgencyLevel.TINGGI -> Color(0xFFEF6C00)
    UrgencyLevel.SANGAT_TINGGI -> Color(0xFFC62828)
}

fun UrgencyLevel.icon(): ImageVector = when (this) {
    UrgencyLevel.RENDAH -> Icons.Filled.CheckCircle
    UrgencyLevel.SEDANG -> Icons.Filled.Info
    UrgencyLevel.TINGGI -> Icons.Filled.Warning
    UrgencyLevel.SANGAT_TINGGI -> Icons.Filled.Error
}

private val KejudColorScheme = lightColorScheme(
    primary = KejudPink,
    onPrimary = Color.White,
    primaryContainer = KejudPinkLight,
    onPrimaryContainer = KejudPinkDark,
    background = KejudBackground,
    onBackground = KejudTextPrimary,
    surface = KejudSurface,
    onSurface = KejudTextPrimary,
    onSurfaceVariant = KejudTextSecondary,
    outline = KejudBorder,
    error = Color(0xFFC62828)
)

private val KejudTypography = Typography(
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
    bodyMedium = TextStyle(fontSize = 13.sp, lineHeight = 19.sp),
    bodySmall = TextStyle(fontSize = 11.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 10.sp, letterSpacing = 0.6.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
)

@Composable
fun KejudTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KejudColorScheme,
        typography = KejudTypography,
        content = content
    )
}
