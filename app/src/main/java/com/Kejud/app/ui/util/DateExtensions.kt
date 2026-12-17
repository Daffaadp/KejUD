package com.kejud.app.ui.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Epoch millis -> "14 Des 2026, 21:13". */
fun Long.toFormattedDateTime(): String =
    SimpleDateFormat("d MMM yyyy, HH:mm", Locale("id", "ID")).format(Date(this))
