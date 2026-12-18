package ru.protokol.app.feature.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.protokol.app.R
import ru.protokol.app.core.ui.UiMessage
import ru.protokol.app.core.ui.toUiMessage
import ru.protokol.app.domain.model.RegisterOutcome
import ru.protokol.app.domain.repository.AuthRepository
import javax.inject.Inject

@HiltViewModel
class RegisterViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    fun onNameChange(value: String) = _uiState.update { it.copy(name = value, error = null) }
    fun onEmailChange(value: String) = _uiState.update { it.copy(email = value, error = null) }
    fun onPasswordChange(value: String) = _uiState.update { it.copy(password = value, error = null) }
    fun onConsentChange(value: Boolean) = _uiState.update { it.copy(consentGiven = value) }

    fun onTermsChange(value: Boolean) = _uiState.update { it.copy(termsAccepted = value) }

    fun onRegister() {
        val state = _uiState.value
        val error = when {
            !state.canSubmit -> R.string.error_fill_fields
            !Patterns.EMAIL_ADDRESS.matcher(state.email.trim()).matches() -> R.string.error_email_format
            state.password.length < MIN_PASSWORD_LENGTH -> R.string.error_password_short
            else -> null
        }
        if (error != null) {
            _uiState.update { it.copy(error = UiMessage.Res(error)) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            authRepository.register(state.name.trim(), state.email.trim(), state.password, state.consentGiven, state.termsAccepted)
                .onSuccess { outcome ->
                    _uiState.update {
                        when (outcome) {
                            RegisterOutcome.LoggedIn -> it.copy(isLoading = false, isRegistered = true)
                            is RegisterOutcome.NeedsVerification -> it.copy(isLoading = false, verifyEmail = outcome.email)
                        }
                    }
                }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, error = e.toUiMessage()) } }
        }
    }

    fun onNavigated() = _uiState.update { it.copy(isRegistered = false, verifyEmail = null) }
}
