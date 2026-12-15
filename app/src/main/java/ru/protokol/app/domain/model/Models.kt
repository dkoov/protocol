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

/** Итоги встречи. */
data class Summary(
    val overview: String,
    val decisions: List<String>,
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
)

/** Текущий пользователь и его тариф. */
data class User(
    val name: String,
    val email: String,
    val minutesUsed: Int,
    val minutesLimit: Int,
)

/** Ход серверной обработки: статус, прогресс внутри этапа 0..1 и причина сбоя для `FAILED`. */
data class ProcessingProgress(
    val status: MeetingStatus,
    val progress: Float,
    val error: String? = null,
)
