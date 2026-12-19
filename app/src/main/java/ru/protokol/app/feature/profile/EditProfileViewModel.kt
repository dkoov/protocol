package ru.protokol.app.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.protokol.app.core.ui.UiMessage
import ru.protokol.app.core.ui.toUiMessage
import ru.protokol.app.domain.repository.AuthRepository
import javax.inject.Inject

data class EditProfileUiState(
    val name: String = "",
    val email: String = "",
    val originalName: String = "",
    val originalEmail: String = "",
    val isSaving: Boolean = false,
    /** На новую почту ушёл код — экран показывает поле для кода. */
    val codeSentTo: String? = null,
    val code: String = "",
    val error: UiMessage? = null,
    /** Всё сохранено — экран закрывается. */
    val isDone: Boolean = false,
) {
    val canSave: Boolean
        get() = !isSaving && name.isNotBlank() && email.isNotBlank() &&
            (name.trim() != originalName || email.trim().lowercase() != originalEmail.lowercase())
}

/**
 * Редактирование профиля: имя меняется сразу, почта — после кода из письма на новый адрес
 * (если сервер подтверждает почту). Пароль меняется отдельно — через «Конфиденциальность».
 */
@HiltViewModel
class EditProfileViewModel @Inject constructor(
    private val auth: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditProfileUiState())
    val uiState: StateFlow<EditProfileUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val user = auth.currentUser.filterNotNull().first()
            _uiState.update {
                it.copy(name = user.name, email = user.email, originalName = user.name, originalEmail = user.email)
            }
        }
    }

    fun onNameChange(value: String) = _uiState.update { it.copy(name = value.take(100), error = null) }

    fun onEmailChange(value: String) = _uiState.update { it.copy(email = value.trim(), error = null) }

    fun onCodeChange(value: String) {
        _uiState.update { it.copy(code = value, error = null) }
        if (value.length == CODE_LENGTH) onConfirmCode()
    }

    fun onSave() {
        val s = _uiState.value
        if (!s.canSave) return
        _uiState.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            val name = s.name.trim()
            if (name != s.originalName) {
                auth.updateName(name).onFailure { e -> return@launch fail(e) }
                _uiState.update { it.copy(originalName = name) }
            }
            val email = s.email.trim().lowercase()
            if (email != s.originalEmail.lowercase()) {
                auth.changeEmail(email)
                    .onSuccess { needCode ->
                        _uiState.update {
                            if (needCode) it.copy(isSaving = false, codeSentTo = email) else it.copy(isSaving = false, isDone = true)
                        }
                    }
                    .onFailure { e -> fail(e) }
            } else {
                _uiState.update { it.copy(isSaving = false, isDone = true) }
            }
        }
    }

    fun onConfirmCode() {
        val s = _uiState.value
        if (s.isSaving || s.code.length != CODE_LENGTH) return
        _uiState.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            auth.confirmEmailChange(s.code)
                .onSuccess { _uiState.update { it.copy(isSaving = false, isDone = true) } }
                .onFailure { e -> _uiState.update { it.copy(isSaving = false, code = "", error = e.toUiMessage()) } }
        }
    }

    /** Отправить код ещё раз — тот же запрос смены почты. */
    fun onResendCode() {
        val email = _uiState.value.codeSentTo ?: return
        viewModelScope.launch {
            auth.changeEmail(email).onFailure { e -> fail(e) }
        }
    }

    private fun fail(e: Throwable) = _uiState.update { it.copy(isSaving = false, error = e.toUiMessage()) }

    private companion object {
        const val CODE_LENGTH = 6
    }
}
