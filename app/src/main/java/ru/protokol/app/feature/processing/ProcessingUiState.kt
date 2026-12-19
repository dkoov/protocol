package ru.protokol.app.feature.processing

import androidx.annotation.StringRes
import ru.protokol.app.R
import ru.protokol.app.core.ui.UiMessage
import ru.protokol.app.domain.model.MeetingStatus

/** Этапы обработки на экране и соответствующий им статус встречи. */
enum class ProcessingStage(@StringRes val labelRes: Int, val status: MeetingStatus) {
    UPLOAD(R.string.stage_upload, MeetingStatus.UPLOADED),
    TRANSCRIPTION(R.string.stage_transcription, MeetingStatus.TRANSCRIBING),
    DIARIZATION(R.string.stage_diarization, MeetingStatus.DIARIZING),
    SUMMARY(R.string.stage_summary_tasks, MeetingStatus.SUMMARIZING),
    ;

    companion object {
        /** Этап экрана для статуса с сервера; `uploading` и `uploaded` — это один этап «Загрузка». */
        fun forStatus(status: MeetingStatus): ProcessingStage = when (status) {
            MeetingStatus.UPLOADING, MeetingStatus.UPLOADED -> UPLOAD
            MeetingStatus.TRANSCRIBING -> TRANSCRIPTION
            MeetingStatus.DIARIZING -> DIARIZATION
            MeetingStatus.SUMMARIZING, MeetingStatus.READY, MeetingStatus.FAILED -> SUMMARY
        }
    }
}

enum class StageState { DONE, ACTIVE, PENDING }

data class ProcessingUiState(
    val meetingTitle: String = "",
    /** Длительность записи, сек; 0 — ещё не знаем. */
    val durationSec: Int = 0,
    /** Индекс текущего этапа; == size → всё готово. */
    val currentStage: Int = 0,
    /** Общий прогресс 0..1. */
    val progress: Float = 0f,
    val isDone: Boolean = false,
    /** Не null → обработка на сервере упала, показываем причину. */
    val failure: String? = null,
    /** Сервер вернул минуты за неудачную обработку — показываем «Минуты не списаны». */
    val minutesRefunded: Boolean = false,
    val isDeleting: Boolean = false,
    /** Идёт запрос «Остановить обработку». */
    val isCancelling: Boolean = false,
    /** Встреча удалена — экран пора закрыть. */
    val isDeleted: Boolean = false,
    val error: UiMessage? = null,
) {
    fun stateOf(stage: ProcessingStage): StageState = when {
        stage.ordinal < currentStage -> StageState.DONE
        stage.ordinal == currentStage -> StageState.ACTIVE
        else -> StageState.PENDING
    }
}
