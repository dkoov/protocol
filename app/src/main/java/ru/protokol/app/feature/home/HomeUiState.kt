package ru.protokol.app.feature.home

import ru.protokol.app.core.ui.UiMessage
import ru.protokol.app.domain.model.Meeting

data class HomeUiState(
    val userName: String = "",
    val recentMeetings: List<Meeting> = emptyList(),
    /** Идёт импорт аудиофайла: копирование и создание встречи. */
    val isImporting: Boolean = false,
    val error: UiMessage? = null,
    /** Не null → встреча из файла создана, пора на экран обработки. */
    val importedMeetingId: String? = null,
    /** Идёт запись с микрофона — вместо «Готовы записать встречу?» карточка с таймером. */
    val isRecording: Boolean = false,
    val recordingTitle: String = "",
    val recordingElapsedMs: Long = 0,
)
