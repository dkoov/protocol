package ru.protokol.app.feature.recorder

import ru.protokol.app.core.ui.UiMessage
import ru.protokol.app.domain.model.TranscriptionLanguage
import java.time.LocalDateTime

data class RecorderUiState(
    val title: String = "",
    val elapsedMs: Long = 0,
    val isRecording: Boolean = false,
    val isPaused: Boolean = false,
    /** Когда началась запись — для подписи «Сегодня, 10:00». */
    val startedAt: LocalDateTime? = null,
    /** Язык распознавания из настроек — для подписи под названием. */
    val language: TranscriptionLanguage = TranscriptionLanguage.RU,
    /** Таймкоды меток, мс. */
    val marks: List<Long> = emptyList(),
    /** Текущая громкость 0..1 — для «дыхания» круга вокруг микрофона. */
    val level: Float = 0f,
    val isFinishing: Boolean = false,
    val error: UiMessage? = null,
    /** Запись сохранена, но встречу на сервере создать не вышло — можно повторить. */
    val canRetry: Boolean = false,
    /** Документы, выбранные до или во время записи: уйдут на сервер вместе со встречей. */
    val documentNames: List<String> = emptyList(),
    /** Не null → встреча создана, пора перейти на экран обработки. */
    val finishedMeetingId: String? = null,
) {
    val elapsedSec: Long get() = elapsedMs / 1000
}
