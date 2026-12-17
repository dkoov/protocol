package ru.protokol.app.feature.auth

import ru.protokol.app.core.ui.UiMessage
import ru.protokol.app.domain.model.LoginProviders

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val error: UiMessage? = null,
    /** true → экран сообщает навигации, что вход выполнен. */
    val isLoggedIn: Boolean = false,
    /** Не null → почта не подтверждена, пора на экран ввода кода. */
    val verifyEmail: String? = null,
    /** Какие кнопки внешнего входа показывать. */
    val providers: LoginProviders = LoginProviders(),
)
