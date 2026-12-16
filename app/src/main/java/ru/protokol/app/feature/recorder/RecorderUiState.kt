package ru.protokol.app.feature.recorder

import ru.protokol.app.core.ui.UiMessage

data class RecorderUiState(
    val title: String = "",
    val elapsedMs: Long = 0,
    val isRecording: Boolean = false,
    val isPaused: Boolean = false,
    /** Таймкоды меток, мс. */
    val marks: List<Long> = emptyList(),
    /** Последние амплитуды 0..1 для волны. */
    val amplitudes: List<Float> = emptyList(),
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
