package ru.protokol.app.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.protokol.app.domain.repository.AuthRepository
import javax.inject.Inject

private const val APP_VERSION = "0.1.0" // TODO: брать из BuildConfig.VERSION_NAME

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val loggedOut = MutableStateFlow(false)

    val uiState: StateFlow<ProfileUiState> = combine(authRepository.currentUser, loggedOut) { user, out ->
        ProfileUiState(user = user, appVersion = APP_VERSION, isLoggedOut = out)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState(appVersion = APP_VERSION))

    fun onLogout() {
        viewModelScope.launch {
            authRepository.logout()
            loggedOut.value = true
        }
    }

    fun onDeleteAccount() {
        // TODO: диалог подтверждения + запрос на удаление аккаунта и данных (152-ФЗ)
        onLogout()
    }

    fun onNavigated() {
        loggedOut.value = false
    }
}
