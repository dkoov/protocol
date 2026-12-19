package ru.protokol.app.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.protokol.app.BuildConfig
import ru.protokol.app.core.ui.UiMessage
import ru.protokol.app.core.ui.toUiMessage
import ru.protokol.app.core.datastore.UserPreferencesDataSource
import ru.protokol.app.domain.repository.AuthRepository
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    prefs: UserPreferencesDataSource,
) : ViewModel() {

    private data class LocalState(
        val loggedOut: Boolean = false,
        val showDeleteConfirm: Boolean = false,
        val isDeleting: Boolean = false,
        val error: UiMessage? = null,
    )

    private val local = MutableStateFlow(LocalState())

    val uiState: StateFlow<ProfileUiState> = combine(authRepository.currentUser, prefs.transcriptionLanguage, local) { user, language, l ->
        ProfileUiState(
            user = user,
            appVersion = BuildConfig.VERSION_NAME,
            language = language,
            isLoggedOut = l.loggedOut,
            showDeleteConfirm = l.showDeleteConfirm,
            isDeleting = l.isDeleting,
            error = l.error,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState(appVersion = BuildConfig.VERSION_NAME))

    init {
        // Минуты тарифа меняются после каждой записи — перечитываем при открытии профиля.
        viewModelScope.launch { authRepository.refreshUser() }
    }

    fun onLogout() {
        viewModelScope.launch {
            authRepository.logout()
            local.update { it.copy(loggedOut = true) }
        }
    }

    fun onDeleteAccount() = local.update { it.copy(showDeleteConfirm = true, error = null) }

    fun onDeleteDismiss() = local.update { it.copy(showDeleteConfirm = false) }

    fun onDeleteConfirm() {
        local.update { it.copy(showDeleteConfirm = false, isDeleting = true) }
        viewModelScope.launch {
            authRepository.deleteAccount()
                .onSuccess { local.update { it.copy(isDeleting = false, loggedOut = true) } }
                .onFailure { e -> local.update { it.copy(isDeleting = false, error = e.toUiMessage()) } }
        }
    }

    fun onNavigated() = local.update { it.copy(loggedOut = false) }
}
