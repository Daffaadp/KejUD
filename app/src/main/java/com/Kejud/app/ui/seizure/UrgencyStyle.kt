package com.kejud.app.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.kejud.app.domain.model.UrgencyLevel

/** Warna + ikon level urgensi (status tidak boleh hanya warna: selalu dipasangkan dengan teks). */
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
