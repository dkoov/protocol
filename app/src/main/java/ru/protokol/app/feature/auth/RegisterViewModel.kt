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
import ru.protokol.app.domain.repository.AuthRepository
import javax.inject.Inject

@HiltViewModel
class RegisterViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    fun onNameChange(value: String) = _uiState.update { it.copy(name = value, errorRes = null) }
    fun onEmailChange(value: String) = _uiState.update { it.copy(email = value, errorRes = null) }
    fun onPasswordChange(value: String) = _uiState.update { it.copy(password = value, errorRes = null) }
    fun onConsentChange(value: Boolean) = _uiState.update { it.copy(consentGiven = value) }

    fun onRegister() {
        val state = _uiState.value
        if (!state.canSubmit) {
            _uiState.update { it.copy(errorRes = R.string.error_fill_fields) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            authRepository.register(state.name.trim(), state.email.trim(), state.password)
            _uiState.update { it.copy(isLoading = false, isRegistered = true) }
        }
    }

    fun onNavigated() = _uiState.update { it.copy(isRegistered = false) }
}
