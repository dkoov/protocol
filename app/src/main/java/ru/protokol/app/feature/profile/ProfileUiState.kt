package ru.protokol.app.feature.profile

import ru.protokol.app.core.ui.UiMessage
import ru.protokol.app.domain.model.TranscriptionLanguage
import ru.protokol.app.domain.model.User

data class ProfileUiState(
    val user: User? = null,
    val appVersion: String = "",
    val language: TranscriptionLanguage = TranscriptionLanguage.RU,
    val isLoggedOut: Boolean = false,
    val showDeleteConfirm: Boolean = false,
    val isDeleting: Boolean = false,
    val error: UiMessage? = null,
) {
    val minutesProgress: Float
        get() = user?.let { if (it.minutesLimit == 0) 0f else it.minutesUsed.toFloat() / it.minutesLimit } ?: 0f
}
