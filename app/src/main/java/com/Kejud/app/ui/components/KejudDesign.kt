package com.kejud.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kejud.app.ui.theme.KejudBorder
import com.kejud.app.ui.theme.KejudBorderStrong
import com.kejud.app.ui.theme.KejudDivider
import com.kejud.app.ui.theme.KejudInk
import com.kejud.app.ui.theme.KejudMuted
import com.kejud.app.ui.theme.KejudPrimary
import com.kejud.app.ui.theme.KejudPrimarySoft
import com.kejud.app.ui.theme.KejudShapes
import com.kejud.app.ui.theme.KejudSpace
import com.kejud.app.ui.theme.KejudSurface
import com.kejud.app.ui.theme.KejudSurfaceMuted
import com.kejud.app.ui.theme.KejudSurfaceMutedBorder
import com.kejud.app.ui.theme.KejudText
import com.kejud.app.ui.theme.KejudTheme
import com.kejud.app.ui.theme.UrgencyMidBorder
import com.kejud.app.ui.theme.UrgencyMidSoft
import com.kejud.app.ui.theme.UrgencyMidText

/**
 * Bilah atas layar detail (Figma: latar putih, garis bawah, padding atas 26 dp,
 * ikon kembali 22 dp, judul 19 sp tebal, subjudul 12 sp). Menangani inset status bar.
 */
@Composable
fun KejudTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    bottomContent: (@Composable ColumnScope.() -> Unit)? = null
) {
    Column(
        modifier
            .fillMaxWidth()
            .background(KejudSurface)
            .statusBarsPadding()
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = if (onBack != null) 8.dp else KejudSpace.screen, end = KejudSpace.screen, top = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = KejudInk, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(4.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = KejudInk)
                if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = KejudMuted)
            }
        }
        if (bottomContent != null) {
            Column(
                Modifier.fillMaxWidth().padding(start = KejudSpace.screen, end = KejudSpace.screen, top = KejudSpace.s12),
                content = bottomContent
            )
        }
        Spacer(Modifier.height(15.dp))
        HorizontalDivider(thickness = 1.dp, color = KejudBorder)
    }
}

/** Label bagian huruf besar ("KONTRIBUSI TIAP PEMICU"). */
@Composable
fun SectionCaption(text: String, modifier: Modifier = Modifier) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelSmall, color = KejudMuted, modifier = modifier)
}

/** Kartu putih bergaris 1 dp tanpa bayangan (gaya kartu di seluruh Figma). */
@Composable
fun KejudPanel(
    modifier: Modifier = Modifier,
    shape: Shape = KejudShapes.card,
    borderColor: Color = KejudBorder,
    borderWidth: Dp = 1.dp,
    background: Color = KejudSurface,
    contentPadding: PaddingValues = PaddingValues(horizontal = KejudSpace.s16, vertical = 1.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(background)
            .border(BorderStroke(borderWidth, borderColor), shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(contentPadding),
        content = content
    )
}

/** Garis pemisah antar-baris di dalam [KejudPanel]. */
@Composable
fun RowDivider() = HorizontalDivider(thickness = 1.dp, color = KejudDivider)

/** Baris menu Lainnya: kotak ikon 34 dp, judul 14 sp, subjudul 11,5 sp, chevron 16 dp. */
@Composable
fun MenuRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    iconBackground: Color = KejudPrimarySoft,
    iconTint: Color = KejudPrimary
) {
    Row(
        modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 11.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KejudSpace.s12)
    ) {
        Box(Modifier.size(34.dp).clip(KejudShapes.iconTile).background(iconBackground), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = KejudInk)
            if (subtitle != null) Text(subtitle, style = KejudText.note.copy(lineHeight = 14.sp), color = KejudMuted)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = KejudMuted, modifier = Modifier.size(18.dp))
    }
}

/** Bilah tombol bawah (putih, garis atas). Menangani inset navigation bar. */
@Composable
fun BottomActionBar(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Column(modifier.fillMaxWidth().background(KejudSurface)) {
        HorizontalDivider(thickness = 1.dp, color = KejudBorder)
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = KejudSpace.screen, end = KejudSpace.screen, top = 15.dp, bottom = KejudSpace.s24),
            horizontalArrangement = Arrangement.spacedBy(KejudSpace.s10),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

/** Tombol garis 52 dp (garis border-strong, teks primary). Lebarnya mengikuti isi kecuali diberi weight. */
@Composable
fun OutlineActionButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .height(52.dp)
            .clip(KejudShapes.button)
            .border(1.dp, KejudBorderStrong, KejudShapes.button)
            .clickable(onClick = onClick)
            .padding(horizontal = 19.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium, color = KejudPrimary, textAlign = TextAlign.Center)
    }
}

/** Trek progress datar (Figma: tinggi 6–8 dp, sudut membulat, trek divider). */
@Composable
fun ProgressTrack(
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    trackColor: Color = KejudDivider
) {
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(height / 2)
    Box(modifier.fillMaxWidth().height(height).clip(shape).background(trackColor)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(height).background(color))
    }
}

/** Avatar inisial bulat (Beranda 40 dp, Lainnya 46 dp). */
@Composable
fun InitialAvatar(name: String, size: Dp, textStyle: TextStyle, modifier: Modifier = Modifier) {
    Box(modifier.size(size).clip(CircleShape).background(KejudPrimarySoft), contentAlignment = Alignment.Center) {
        Text(name.trim().firstOrNull()?.uppercase() ?: "K", style = textStyle, color = KejudPrimary)
    }
}

/** Chip filter berbentuk pil (Riwayat: tinggi 36 dp; RS: padding 14×8). */
@Composable
fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .height(36.dp)
            .clip(KejudShapes.pill)
            .background(if (selected) KejudPrimary else com.kejud.app.ui.theme.KejudBackground)
            .border(1.dp, if (selected) KejudPrimary else KejudBorderStrong, KejudShapes.pill)
            .clickable(onClick = onClick)
            .padding(horizontal = 17.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (selected) Color.White else KejudMuted
        )
    }
}

/** Kartu catatan abu-abu dengan ikon info (mis. "GPS tidak aktif?", "Hasil ini alat bantu pemantauan"). */
@Composable
fun InfoNote(text: AnnotatedString, modifier: Modifier = Modifier, icon: ImageVector = Icons.Outlined.Info) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(KejudShapes.note)
            .background(KejudSurfaceMuted)
            .border(1.dp, KejudSurfaceMutedBorder, KejudShapes.note)
            .padding(horizontal = KejudSpace.s14, vertical = KejudSpace.s12),
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Icon(icon, contentDescription = null, tint = KejudMuted, modifier = Modifier.size(16.dp))
        Text(text, style = KejudText.note, color = KejudMuted)
    }
}

/**
 * Catatan etika CDSS: hasil SPK adalah alat bantu pemantauan, bukan diagnosis, dan tidak
 * menggantikan penilaian dokter (Figma HasilEvaluasi, kotak kuning di bawah daftar alasan).
 */
@Composable
fun ClinicalDisclaimer(modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(KejudShapes.note)
            .background(UrgencyMidSoft)
            .border(1.dp, UrgencyMidBorder, KejudShapes.note)
            .padding(horizontal = 15.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Icon(Icons.Outlined.ReportProblem, contentDescription = null, tint = UrgencyMidText, modifier = Modifier.size(17.dp))
        Text(
            buildAnnotatedString {
                append("Hasil evaluasi ini adalah alat bantu pemantauan, ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("bukan diagnosis medis") }
                append(", dan tidak menggantikan penilaian dokter.")
            },
            style = MaterialTheme.typography.labelMedium.copy(lineHeight = 17.1.sp),
            color = UrgencyMidText
        )
    }
}

/** Teks "awal **tebal** akhir" untuk catatan singkat. */
fun boldMiddle(start: String, bold: String, end: String = ""): AnnotatedString = buildAnnotatedString {
    append(start)
    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(bold) }
    append(end)
}

@Preview(name = "Komponen desain", showBackground = true, backgroundColor = 0xFFF9F6F8, widthDp = 390)
@Composable
private fun KejudDesignPreview() {
    KejudTheme {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            KejudTopBar("Analisis pemicu", subtitle = "7 hari terakhir · 3–9 Desember", onBack = {})
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionCaption("Kontribusi tiap pemicu")
                ProgressTrack(0.6f, KejudPrimary, height = 6.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterPill("7 hari", false, {})
                    FilterPill("30 hari", true, {})
                }
                InfoNote(boldMiddle("Hasil ini alat bantu pemantauan, ", "bukan diagnosis medis", "."))
                ClinicalDisclaimer()
            }
            BottomActionBar {
                OutlineActionButton("Isi jurnal", {})
                PrimaryButton("Lihat urgensi konsultasi", {}, Modifier.weight(1f))
            }
        }
    }
}
