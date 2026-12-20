package com.kejud.app.ui.util

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ID = Locale("id", "ID")
private val shortDateTime = DateTimeFormatter.ofPattern("d MMM, HH:mm", ID)
private val longDateTime = DateTimeFormatter.ofPattern("d MMMM, HH:mm", ID)
private val monthOnly = DateTimeFormatter.ofPattern("MMMM", ID)
private val dayLong = DateTimeFormatter.ofPattern("EEEE d MMMM", ID)
private val dayShort = DateTimeFormatter.ofPattern("d MMM", ID)
private val dayShortYear = DateTimeFormatter.ofPattern("d MMM yyyy", ID)
private val timeOnly = DateTimeFormatter.ofPattern("HH:mm", ID)

private fun Long.zoned() = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault())

fun Long.toShortDateTimeText(): String = zoned().format(shortDateTime)
fun Long.toLongDateTimeText(): String = zoned().format(longDateTime)
fun Long.toMonthLabel(): String = zoned().format(monthOnly).uppercase(ID)
fun Long.toDayLongText(): String = zoned().format(dayLong)
fun Long.toDayShortText(): String = zoned().format(dayShort)
fun Long.toDayShortYearText(): String = zoned().format(dayShortYear)
fun Long.toTimeText(): String = zoned().format(timeOnly)
fun Long.monthKey(): String = zoned().let { "${it.year}-${it.monthValue}" }

/** 312 -> "5:12" (lencana durasi di riwayat). */
fun Int.toMinSecText(): String = "${this / 60}:${"%02d".format(this % 60)}"

/** 312 -> "5 menit 12 detik". */
fun Int.toDurationWords(): String {
    val m = this / 60
    val s = this % 60
    return when {
        m == 0 -> "$s detik"
        s == 0 -> "$m menit"
        else -> "$m menit $s detik"
    }
}
