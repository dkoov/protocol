package ru.protokol.app.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import ru.protokol.app.R
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val RuLocale: Locale = Locale.forLanguageTag("ru")
private val TimeFormatter = DateTimeFormatter.ofPattern("HH:mm", RuLocale)
private val DayMonthFormatter = DateTimeFormatter.ofPattern("d MMMM", RuLocale)
private val ShortDayMonthFormatter = DateTimeFormatter.ofPattern("d MMM", RuLocale)

/** 754 сек → «13 мин», 3900 сек → «1 ч 5 мин». */
@Composable
fun formatDuration(seconds: Int): String {
    val minutes = (seconds + 59) / 60
    return if (minutes < 60) {
        stringResource(R.string.duration_minutes, minutes)
    } else {
        stringResource(R.string.duration_hours_minutes, minutes / 60, minutes % 60)
    }
}

/** Таймер записи: 754 сек → «00:12:34». */
fun formatTimer(seconds: Long): String =
    "%02d:%02d:%02d".format(seconds / 3600, (seconds % 3600) / 60, seconds % 60)

/** Таймкод реплики: 312_000 мс → «05:12». */
fun formatTimecode(millis: Long): String {
    val total = millis / 1000
    return if (total >= 3600) {
        "%d:%02d:%02d".format(total / 3600, (total % 3600) / 60, total % 60)
    } else {
        "%02d:%02d".format(total / 60, total % 60)
    }
}

fun formatTime(dateTime: LocalDateTime): String = dateTime.format(TimeFormatter)

fun formatShortDate(date: LocalDate): String = date.format(ShortDayMonthFormatter)

/** «Сегодня, 10:00» / «Вчера, 14:30» / «3 ноября, 11:00». */
@Composable
fun formatMeetingDate(dateTime: LocalDateTime): String {
    val today = LocalDate.now()
    val date = dateTime.toLocalDate()
    val time = formatTime(dateTime)
    return when (date) {
        today -> stringResource(R.string.date_today_at, time)
        today.minusDays(1) -> stringResource(R.string.date_yesterday_at, time)
        else -> "${date.format(DayMonthFormatter)}, $time"
    }
}

private val WordSeparator = Regex("""\s+""")

internal fun initials(name: String): String = name.trim()
    .split(WordSeparator)
    .filter { it.isNotBlank() }
    .take(2)
    .joinToString("") { it.first().uppercase() }
    .ifEmpty { "?" }
