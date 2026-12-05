package ru.protokol.app.feature.profile

import ru.protokol.app.domain.model.User

data class ProfileUiState(
    val user: User? = null,
    val appVersion: String = "",
    val isLoggedOut: Boolean = false,
) {
    val minutesProgress: Float
        get() = user?.let { if (it.minutesLimit == 0) 0f else it.minutesUsed.toFloat() / it.minutesLimit } ?: 0f
}
