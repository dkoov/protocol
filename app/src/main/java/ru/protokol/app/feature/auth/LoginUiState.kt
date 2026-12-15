package ru.protokol.app.feature.auth

import ru.protokol.app.core.ui.UiMessage

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val error: UiMessage? = null,
    /** true → экран сообщает навигации, что вход выполнен. */
    val isLoggedIn: Boolean = false,
)
