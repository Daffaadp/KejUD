package com.kejud.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private val NAMA_BULAN = listOf(
    "Januari", "Februari", "Maret", "April", "Mei", "Juni",
    "Juli", "Agustus", "September", "Oktober", "November", "Desember"
)

private fun jumlahHari(year: Int, month: Int): Int = when (month) {
    2 -> if ((year % 4 == 0 && year % 100 != 0) || year % 400 == 0) 29 else 28
    4, 6, 9, 11 -> 30
    else -> 31
}

/** Memecah teks tanggal jadi (tahun, bulan, hari). Null kalau kosong atau formatnya tidak cocok. */
fun parseDateParts(text: String, separator: String, yearFirst: Boolean): Triple<Int?, Int?, Int?> {
    val p = text.split(separator)
    if (p.size != 3) return Triple(null, null, null)
    val a = p[0].toIntOrNull()
    val b = p[1].toIntOrNull()
    val c = p[2].toIntOrNull()
    return if (yearFirst) Triple(a, b, c) else Triple(c, b, a)
}

/**
 * Dialog pilih tanggal: Tanggal, Bulan, dan Tahun masing-masing berupa daftar pilihan.
 * Kalau [notAfterToday] true, tanggal di masa depan otomatis dibulatkan ke hari ini.
 */
@Composable
fun DateSelectDialog(
    title: String,
    initialYear: Int?,
    initialMonth: Int?,
    initialDay: Int?,
    minYear: Int,
    maxYear: Int,
    onDismiss: () -> Unit,
    onConfirm: (year: Int, month: Int, day: Int) -> Unit,
    defaultYear: Int? = null,
    notAfterToday: Boolean = false
) {
    val today = remember { java.util.Calendar.getInstance() }
    val todayY = today.get(java.util.Calendar.YEAR)
    val todayM = today.get(java.util.Calendar.MONTH) + 1
    val todayD = today.get(java.util.Calendar.DAY_OF_MONTH)

    var year by remember { mutableIntStateOf((initialYear ?: defaultYear ?: todayY).coerceIn(minYear, maxYear)) }
    var month by remember { mutableIntStateOf((initialMonth ?: todayM).coerceIn(1, 12)) }
    var day by remember { mutableIntStateOf(initialDay ?: todayD) }

    val maxDay = jumlahHari(year, month)
    val safeDay = day.coerceIn(1, maxDay)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PickerField(
                    value = safeDay.toString(),
                    options = (1..maxDay).map { it.toString() },
                    modifier = Modifier.weight(0.8f)
                ) { day = it + 1 }
                PickerField(
                    value = NAMA_BULAN[month - 1],
                    options = NAMA_BULAN,
                    modifier = Modifier.weight(1.5f)
                ) { month = it + 1 }
                PickerField(
                    value = year.toString(),
                    options = (maxYear downTo minYear).map { it.toString() },
                    modifier = Modifier.weight(1f)
                ) { year = maxYear - it }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                var y = year
                var m = month
                var d = safeDay
                if (notAfterToday && (y > todayY || (y == todayY && (m > todayM || (m == todayM && d > todayD))))) {
                    y = todayY; m = todayM; d = todayD
                }
                onConfirm(y, m, d)
            }) { Text("Pilih") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun PickerField(
    value: String,
    options: List<String>,
    modifier: Modifier,
    onSelect: (index: Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 8.dp)
        ) {
            Text(value, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEachIndexed { i, label ->
                DropdownMenuItem(text = { Text(label) }, onClick = { onSelect(i); expanded = false })
            }
        }
    }
}
