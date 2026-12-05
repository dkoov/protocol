package ru.protokol.app.feature.recorder

data class RecorderUiState(
    val title: String = "",
    val elapsedMs: Long = 0,
    val isPaused: Boolean = false,
    /** Таймкоды меток, мс. */
    val marks: List<Long> = emptyList(),
    /** Последние амплитуды 0..1 для волны (фейковые). */
    val amplitudes: List<Float> = emptyList(),
    val isFinishing: Boolean = false,
    /** Не null → встреча создана, пора перейти на экран обработки. */
    val finishedMeetingId: String? = null,
) {
    val elapsedSec: Long get() = elapsedMs / 1000
}
