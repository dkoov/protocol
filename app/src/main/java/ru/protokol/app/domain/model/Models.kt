package ru.protokol.app.domain.model

import java.time.LocalDate
import java.time.LocalDateTime

/** Этапы жизни встречи. Значения совпадают с enum в openapi.yaml (на сервере — snake_case). */
enum class MeetingStatus {
    /** Встреча создана, файл ещё не загружен на сервер. */
    UPLOADING,
    UPLOADED,
    TRANSCRIBING,
    DIARIZING,
    SUMMARIZING,
    READY,
    FAILED;

    val isProcessing: Boolean
        get() = this != READY && this != FAILED
}

/** Участник встречи, выделенный диаризацией. [colorIndex] — индекс в палитре спикеров. */
data class Speaker(
    val id: String,
    val name: String,
    val colorIndex: Int,
)

/** Реплика расшифровки. */
data class Segment(
    val id: String,
    val speakerId: String,
    val startMs: Long,
    val text: String,
)

/** Итоги встречи: краткое резюме, решения и подробный протокол по темам. */
data class Summary(
    val overview: String,
    val decisions: List<String>,
    val topics: List<SummaryTopic> = emptyList(),
)

data class SummaryTopic(
    val title: String,
    val summary: String,
)

/** Документ к встрече (регламент, договор, ТЗ), на который опирается нейросеть. */
data class MeetingDocument(
    val id: String,
    val filename: String,
    val charCount: Int,
)

/** Файл, выбранный пользователем и скопированный в память приложения. */
data class LocalFile(
    val path: String,
    val displayName: String,
    val mimeType: String,
)

/** Задача, извлечённая из встречи. */
data class Task(
    val id: String,
    val meetingId: String,
    val meetingTitle: String,
    val title: String,
    val assignee: String,
    val dueDate: LocalDate?,
    val isDone: Boolean,
)

data class Meeting(
    val id: String,
    val title: String,
    val startedAt: LocalDateTime,
    val durationSec: Int,
    val status: MeetingStatus,
    val speakers: List<Speaker> = emptyList(),
    val segments: List<Segment> = emptyList(),
    val summary: Summary? = null,
    /** Причина сбоя обработки или неудачного пересчёта итогов. */
    val error: String? = null,
)

/** Текущий пользователь и его тариф. */
data class User(
    val name: String,
    val email: String,
    val minutesUsed: Int,
    /** Лимит этого месяца с учётом тарифа. */
    val minutesLimit: Int,
    /** Купленные минуты: не сгорают, тратятся после месячных. */
    val bonusMinutes: Int = 0,
    val plan: Plan = Plan.FREE,
    /** До какого момента действует «Про» (местное время). */
    val proUntil: LocalDateTime? = null,
) {
    val monthlyLeft: Int get() = (minutesLimit - minutesUsed).coerceAtLeast(0)
}

enum class Plan { FREE, PRO }

/** Ход серверной обработки: статус, прогресс внутри этапа 0..1 и причина сбоя для `FAILED`. */
data class ProcessingProgress(
    val status: MeetingStatus,
    val progress: Float,
    val error: String? = null,
)

/** Чем закончилась регистрация. */
sealed interface RegisterOutcome {
    data object LoggedIn : RegisterOutcome

    /** На почту ушёл код — без него войти нельзя. */
    data class NeedsVerification(val email: String) : RegisterOutcome
}

/** Какие способы входа включены на сервере. */
data class LoginProviders(val vk: Boolean = false, val yandex: Boolean = false)
