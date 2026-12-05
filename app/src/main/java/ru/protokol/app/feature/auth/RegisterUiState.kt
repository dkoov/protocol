package ru.protokol.app.feature.auth

import androidx.annotation.StringRes

data class RegisterUiState(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val consentGiven: Boolean = false,
    val isLoading: Boolean = false,
    @StringRes val errorRes: Int? = null,
    val isRegistered: Boolean = false,
) {
    val canSubmit: Boolean
        get() = name.isNotBlank() && email.isNotBlank() && password.isNotBlank() && consentGiven && !isLoading
}
