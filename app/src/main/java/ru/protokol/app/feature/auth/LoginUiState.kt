package ru.protokol.app.feature.auth

import androidx.annotation.StringRes

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    @StringRes val errorRes: Int? = null,
    /** true → экран сообщает навигации, что вход выполнен. */
    val isLoggedIn: Boolean = false,
)
