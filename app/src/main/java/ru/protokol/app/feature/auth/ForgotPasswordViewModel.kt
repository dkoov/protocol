package ru.protokol.app.feature.auth

import android.util.Patterns
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.protokol.app.R
import ru.protokol.app.core.ui.UiMessage
import ru.protokol.app.core.ui.toUiMessage
import ru.protokol.app.domain.repository.AuthRepository
import ru.protokol.app.navigation.ForgotPasswordRoute
import javax.inject.Inject

data class ForgotPasswordUiState(
    val email: String = "",
    val code: String = "",
    val newPassword: String = "",
    val codeSent: Boolean = false,
    val isLoading: Boolean = false,
    val error: UiMessage? = null,
    val isDone: Boolean = false,
)

@HiltViewModel
class ForgotPasswordViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ForgotPasswordUiState(email = savedStateHandle.toRoute<ForgotPasswordRoute>().email),
    )
    val uiState: StateFlow<ForgotPasswordUiState> = _uiState.asStateFlow()

    fun onEmailChange(value: String) = _uiState.update { it.copy(email = value, error = null) }
    fun onCodeChange(value: String) =
        _uiState.update { it.copy(code = value.filter(Char::isDigit).take(CODE_LENGTH), error = null) }
    fun onPasswordChange(value: String) = _uiState.update { it.copy(newPassword = value, error = null) }

    fun onSubmit() {
        val s = _uiState.value
        if (s.isLoading) return
        val email = s.email.trim()
        val error = when {
            !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> R.string.error_email_format
            s.codeSent && s.code.length != CODE_LENGTH -> R.string.error_code_format
            s.codeSent && s.newPassword.length < MIN_PASSWORD_LENGTH -> R.string.error_password_short
            else -> null
        }
        if (error != null) {
            _uiState.update { it.copy(error = UiMessage.Res(error)) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            if (!s.codeSent) {
                authRepository.forgotPassword(email)
                    .onSuccess { _uiState.update { it.copy(isLoading = false, codeSent = true) } }
                    .onFailure { e -> _uiState.update { it.copy(isLoading = false, error = e.toUiMessage()) } }
            } else {
                authRepository.resetPassword(email, s.code, s.newPassword)
                    .onSuccess { _uiState.update { it.copy(isLoading = false, isDone = true) } }
                    .onFailure { e -> _uiState.update { it.copy(isLoading = false, error = e.toUiMessage()) } }
            }
        }
    }

    fun onNavigated() = _uiState.update { it.copy(isDone = false) }
}
