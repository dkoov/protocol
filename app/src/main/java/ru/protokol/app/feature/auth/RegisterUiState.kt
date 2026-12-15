package ru.protokol.app.feature.auth

import ru.protokol.app.core.ui.UiMessage

const val MIN_PASSWORD_LENGTH = 8

data class RegisterUiState(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val consentGiven: Boolean = false,
    val isLoading: Boolean = false,
    val error: UiMessage? = null,
    val isRegistered: Boolean = false,
) {
    val canSubmit: Boolean
        get() = name.isNotBlank() && email.isNotBlank() && password.isNotBlank() && consentGiven && !isLoading
}
