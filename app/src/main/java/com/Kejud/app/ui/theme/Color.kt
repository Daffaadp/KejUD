package com.kejud.app.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/*
 * Token warna dari variabel Figma "KeJUD" (frame Beranda, HasilEvaluasi, AnalisisPemicu, RSRujukan).
 * Nama di komentar = nama variabel Figma.
 */

// ---- Merek dan permukaan ----
val KejudPrimary = Color(0xFFD81B60)          // primary
val KejudPrimarySoft = Color(0xFFFDECF2)      // primary-soft
val KejudPrimaryBorder = Color(0xFFF8C8D8)    // primary-border
val KejudPrimaryMuted = Color(0xFFE77AA3)     // batang kontribusi CF ke-2 dst. (AnalisisPemicu)
val KejudEmergency = Color(0xFFD32F2F)        // emergency (tombol Kejang Sekarang)

val KejudBackground = Color(0xFFF9F6F8)       // background
val KejudSurface = Color(0xFFFFFFFF)          // surface
val KejudSurfaceMuted = Color(0xFFF7F1F4)     // isi segmented control, chip netral, kartu catatan
val KejudSurfaceMutedBorder = Color(0xFFEADFE5)

val KejudInk = Color(0xFF241C2B)              // ink (teks utama, tombol gelap)
val KejudMuted = Color(0xFF6E6670)            // muted (teks sekunder)
val KejudDisabled = Color(0xFFADA2A8)         // disabled
val KejudBorder = Color(0xFFEEE6EA)           // border
val KejudBorderStrong = Color(0xFFE0D5DB)     // border-strong (tombol garis, chip filter)
val KejudDivider = Color(0xFFF4EEF1)          // divider (garis antar-baris, trek progress)
val KejudRing = Color(0xFFD9CCD3)             // cincin dosis belum diminum, aksen riwayat normal

// ---- Indikator urgensi (urgency/*) ----
val UrgencyLow = Color(0xFF2E7D32)            // urgency/low
val UrgencyLowSoft = Color(0xFFE8F3E9)        // urgency/low-soft
val UrgencyMid = Color(0xFFA87900)            // urgency/mid
val UrgencyMidSoft = Color(0xFFFFF6E8)        // urgency/mid-soft
val UrgencyMidBorder = Color(0xFFF0DCBC)      // urgency/mid-border
val UrgencyMidText = Color(0xFF6B4A00)        // teks di atas mid-soft
val UrgencyHigh = Color(0xFFC14A10)           // urgency/high
val UrgencyCritical = Color(0xFFC62828)       // urgency/critical
val UrgencyCriticalSoft = Color(0xFFFFF2F2)   // urgency/critical-soft
val UrgencyCriticalBorder = Color(0xFFF3CFCF) // urgency/critical-border
val UrgencyCriticalText = Color(0xFF9A4242)   // teks di atas critical-soft

// ---- Nama lama (dipakai layar yang belum diubah); kini menunjuk ke token Figma ----
val KejudPink = KejudPrimary
val KejudPinkDark = Color(0xFFB0124A)
val KejudPinkLight = KejudPrimarySoft
val KejudTextPrimary = KejudInk
val KejudTextSecondary = KejudMuted
val KejudAlertBg = UrgencyCriticalSoft
val KejudAlertBorder = UrgencyCriticalBorder
val KejudWarnBg = UrgencyMidSoft
val KejudWarnBorder = UrgencyMidBorder
val KejudWarnText = UrgencyMidText

val KejudLogoGradient = Brush.linearGradient(listOf(Color(0xFFE8457C), KejudPinkDark))
