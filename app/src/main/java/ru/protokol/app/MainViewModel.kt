package ru.protokol.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import ru.protokol.app.domain.repository.AuthRepository
import javax.inject.Inject

/** Состояние сессии для навигации: null — ещё читаем DataStore, дальше вход или главная. */
@HiltViewModel
class MainViewModel @Inject constructor(
    authRepository: AuthRepository,
) : ViewModel() {
    val isLoggedIn: StateFlow<Boolean?> =
        authRepository.isLoggedIn.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Встреча, которую надо открыть (пришли из уведомления). */
    private val _openMeetingId = MutableStateFlow<String?>(null)
    val openMeetingId: StateFlow<String?> = _openMeetingId.asStateFlow()

    fun openMeeting(id: String) {
        _openMeetingId.value = id
    }

    fun onMeetingOpened() {
        _openMeetingId.value = null
    }
}
