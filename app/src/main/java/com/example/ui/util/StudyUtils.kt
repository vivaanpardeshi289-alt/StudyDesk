package com.example.ui.util

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.text.format.Formatter
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.data.model.SubjectColor
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs

data class PickedDocumentInfo(
    val uriString: String,
    val displayName: String,
    val mimeType: String,
    val sizeLabel: String,
    val extractedTextPreview: String
)

@Composable
fun SubjectColor.resolvedContainer(): Color =
    if (isSystemInDarkTheme()) darkContainer else softContainer

@Composable
fun SubjectColor.resolvedOnContainer(): Color =
    if (isSystemInDarkTheme()) onDarkContainer else onSoftContainer

fun formatShortDate(millis: Long): String =
    SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(millis))

fun formatShortDateTime(millis: Long): String =
    SimpleDateFormat("MMM d • h:mm a", Locale.getDefault()).format(Date(millis))

fun formatTimeOnly(millis: Long): String =
    SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(millis))

fun formatMonthYear(year: Int, monthZeroIndexed: Int): String {
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, monthZeroIndexed)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    return SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
}

fun dayKeyFromMillis(millis: Long): Triple<Int, Int, Int> {
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    return Triple(
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH),
        cal.get(Calendar.DAY_OF_MONTH)
    )
}

fun buildCalendarMonthCells(year: Int, monthZeroIndexed: Int): List<Int?> {
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, monthZeroIndexed)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // 1 = Sun .. 7 = Sat
    val leadingBlanks = (firstDayOfWeek - Calendar.SUNDAY).coerceAtLeast(0)
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    return buildList {
        repeat(leadingBlanks) { add(null) }
        for (day in 1..daysInMonth) add(day)
        while (size % 7 != 0) add(null)
    }
}

fun dueCountdownLabel(dueAtMillis: Long, nowMillis: Long = System.currentTimeMillis()): Pair<String, Boolean> {
    val diff = dueAtMillis - nowMillis
    if (diff < 0) {
        val daysLate = TimeUnit.MILLISECONDS.toDays(abs(diff))
        val label = when {
            daysLate == 0L -> "Due earlier today"
            daysLate == 1L -> "1 day overdue"
            else -> "$daysLate days overdue"
        }
        return label to true
    }
    val hoursLeft = TimeUnit.MILLISECONDS.toHours(diff)
    val daysLeft = TimeUnit.MILLISECONDS.toDays(diff)
    val label = when {
        hoursLeft < 1 -> "Due in <1h"
        hoursLeft < 24 -> "Due in ${hoursLeft}h"
        daysLeft == 1L -> "Due tomorrow"
        else -> "In $daysLeft days"
    }
    return label to false
}

fun examCountdownShort(examAtMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
    val diff = examAtMillis - nowMillis
    if (diff <= 0) return "Completed"
    val days = TimeUnit.MILLISECONDS.toDays(diff)
    val hours = TimeUnit.MILLISECONDS.toHours(diff) % 24
    return when {
        days == 0L && hours == 0L -> "< 1 hr left"
        days == 0L -> "${hours}h left"
        days == 1L -> "1d ${hours}h"
        else -> "${days}d ${hours}h"
    }
}

fun extractPickedDocumentInfo(context: Context, uri: Uri): PickedDocumentInfo {
    val resolver: ContentResolver = context.contentResolver
    try {
        resolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION
        )
    } catch (_: SecurityException) {
        // Non-persistable URI provider; still readable for current session.
    }

    var name = uri.lastPathSegment ?: "Attached File"
    var sizeBytes = -1L

    resolver.query(uri, null, null, null, null)?.use { cursor ->
        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
        if (cursor.moveToFirst()) {
            if (nameIdx != -1) {
                cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { name = it }
            }
            if (sizeIdx != -1 && !cursor.isNull(sizeIdx)) {
                sizeBytes = cursor.getLong(sizeIdx)
            }
        }
    }

    val mimeType = resolver.getType(uri) ?: if (name.endsWith(".pdf", ignoreCase = true)) {
        "application/pdf"
    } else if (name.endsWith(".txt", ignoreCase = true) || name.endsWith(".md", ignoreCase = true)) {
        "text/plain"
    } else {
        "application/octet-stream"
    }

    val sizeLabel = if (sizeBytes > 0) {
        Formatter.formatShortFileSize(context, sizeBytes)
    } else {
        "Attached"
    }

    val extractedText = if (mimeType.startsWith("text/") || name.endsWith(".md", ignoreCase = true) || name.endsWith(".txt", ignoreCase = true)) {
        try {
            resolver.openInputStream(uri)?.use { stream ->
                BufferedReader(InputStreamReader(stream)).use { reader ->
                    val sb = StringBuilder()
                    var line: String? = reader.readLine()
                    while (line != null && sb.length < 3200) {
                        sb.append(line).append('\n')
                        line = reader.readLine()
                    }
                    sb.toString().trim().take(3500)
                }
            } ?: ""
        } catch (_: Exception) {
            ""
        }
    } else {
        ""
    }

    return PickedDocumentInfo(
        uriString = uri.toString(),
        displayName = name.take(160),
        mimeType = mimeType.take(100),
        sizeLabel = sizeLabel.take(40),
        extractedTextPreview = extractedText
    )
}

fun openResourceUri(
    context: Context,
    rawUrl: String,
    mimeType: String = "",
    onError: (String) -> Unit
) {
    val trimmed = rawUrl.trim()
    if (trimmed.isEmpty()) {
        onError("No link or file attached.")
        return
    }
    val normalized = if (!trimmed.contains("://")) "https://$trimmed" else trimmed
    val uri = Uri.parse(normalized)
    val intent = Intent(Intent.ACTION_VIEW).apply {
        if (mimeType.isNotBlank() && normalized.startsWith("content://")) {
            setDataAndType(uri, mimeType)
        } else {
            data = uri
        }
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        onError("No compatible viewer app found for this resource.")
    }
}
