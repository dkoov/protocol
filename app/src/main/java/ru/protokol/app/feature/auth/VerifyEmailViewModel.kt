package ru.protokol.app.feature.auth

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.protokol.app.R
import ru.protokol.app.core.ui.UiMessage
import ru.protokol.app.core.ui.toUiMessage
import ru.protokol.app.domain.repository.AuthRepository
import ru.protokol.app.navigation.VerifyEmailRoute
import javax.inject.Inject

const val CODE_LENGTH = 6
private const val RESEND_COOLDOWN_SEC = 60

data class VerifyEmailUiState(
    val email: String = "",
    val code: String = "",
    val isLoading: Boolean = false,
    val error: UiMessage? = null,
    /** Сколько секунд ждать до повторной отправки; 0 — можно отправить. */
    val resendInSec: Int = RESEND_COOLDOWN_SEC,
    val isDone: Boolean = false,
)

@HiltViewModel
class VerifyEmailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val email = savedStateHandle.toRoute<VerifyEmailRoute>().email
    private val _uiState = MutableStateFlow(VerifyEmailUiState(email = email))
    val uiState: StateFlow<VerifyEmailUiState> = _uiState.asStateFlow()
    private var countdown: Job? = null

    init {
        startCountdown() // код только что ушёл при регистрации или входе
    }

    fun onCodeChange(value: String) =
        _uiState.update { it.copy(code = value.filter(Char::isDigit).take(CODE_LENGTH), error = null) }

    fun onConfirm() {
        val code = _uiState.value.code
        if (code.length != CODE_LENGTH || _uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            authRepository.verifyEmail(email, code)
                .onSuccess { _uiState.update { it.copy(isLoading = false, isDone = true) } }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, error = e.toUiMessage()) } }
        }
    }

    fun onResend() {
        viewModelScope.launch {
            authRepository.resendCode(email)
                .onSuccess {
                    _uiState.update { it.copy(error = UiMessage.Res(R.string.code_sent)) }
                    startCountdown()
                }
                .onFailure { e -> _uiState.update { it.copy(error = e.toUiMessage()) } }
        }
    }

    fun onNavigated() = _uiState.update { it.copy(isDone = false) }

    private fun startCountdown() {
        countdown?.cancel()
        countdown = viewModelScope.launch {
            for (left in RESEND_COOLDOWN_SEC downTo 0) {
                _uiState.update { it.copy(resendInSec = left) }
                if (left > 0) delay(1_000)
            }
        }
    }
}
