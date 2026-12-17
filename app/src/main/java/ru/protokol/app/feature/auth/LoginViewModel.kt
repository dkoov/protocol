package ru.protokol.app.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.protokol.app.R
import ru.protokol.app.core.network.ApiException
import ru.protokol.app.core.ui.UiMessage
import ru.protokol.app.core.ui.toUiMessage
import ru.protokol.app.domain.repository.AuthRepository
import javax.inject.Inject

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.loginProviders().onSuccess { p -> _uiState.update { it.copy(providers = p) } }
        }
    }

    /** Адрес входа через VK ID / Яндекс ID — экран откроет его в браузере. */
    fun externalLoginUrl(provider: String): String = authRepository.externalLoginUrl(provider)

    fun onEmailChange(value: String) = _uiState.update { it.copy(email = value, error = null) }

    fun onPasswordChange(value: String) = _uiState.update { it.copy(password = value, error = null) }

    fun onLogin() {
        val state = _uiState.value
        if (state.isLoading) return
        if (state.email.isBlank() || state.password.isBlank()) {
            _uiState.update { it.copy(error = UiMessage.Res(R.string.error_fill_fields)) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            authRepository.login(state.email.trim(), state.password)
                .onSuccess { _uiState.update { it.copy(isLoading = false, isLoggedIn = true) } }
                .onFailure { e ->
                    if ((e as? ApiException)?.code == "email_not_verified") {
                        // Сервер уже отправил новый код — сразу ведём на его ввод.
                        _uiState.update { it.copy(isLoading = false, verifyEmail = state.email.trim()) }
                    } else {
                        _uiState.update { it.copy(isLoading = false, error = e.toUiMessage()) }
                    }
                }
        }
    }

    fun onNavigated() = _uiState.update { it.copy(isLoggedIn = false, verifyEmail = null) }
}
