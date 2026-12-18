package ru.protokol.app.feature.auth

import ru.protokol.app.core.ui.UiMessage

const val MIN_PASSWORD_LENGTH = 8

data class RegisterUiState(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    /** Согласие на обработку персональных данных — отдельной галочкой, как требует 152-ФЗ. */
    val consentGiven: Boolean = false,
    val termsAccepted: Boolean = false,
    val isLoading: Boolean = false,
    val error: UiMessage? = null,
    val isRegistered: Boolean = false,
    /** Не null → на почту ушёл код, пора на экран ввода. */
    val verifyEmail: String? = null,
) {
    val canSubmit: Boolean
        get() = name.isNotBlank() && email.isNotBlank() && password.isNotBlank() && consentGiven && termsAccepted && !isLoading
}
