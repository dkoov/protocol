package ru.protokol.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.map
import ru.protokol.app.core.datastore.UserPreferencesDataSource
import ru.protokol.app.core.ui.UiMessage
import ru.protokol.app.core.ui.toUiMessage
import ru.protokol.app.domain.repository.AuthRepository
import javax.inject.Inject

/** Состояние сессии для навигации: null — ещё читаем DataStore, дальше вход или главная. */
@HiltViewModel
class MainViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    prefs: UserPreferencesDataSource,
) : ViewModel() {
    val isLoggedIn: StateFlow<Boolean?> =
        authRepository.isLoggedIn.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Показать знакомство с приложением после первого входа. */
    val needsOnboarding: StateFlow<Boolean> =
        prefs.onboardingDone.map { !it }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** Встреча, которую надо открыть (пришли из уведомления). */
    private val _openMeetingId = MutableStateFlow<String?>(null)
    val openMeetingId: StateFlow<String?> = _openMeetingId.asStateFlow()

    fun openMeeting(id: String) {
        _openMeetingId.value = id
    }

    fun onMeetingOpened() {
        _openMeetingId.value = null
    }

    /** Вернулись со страницы оплаты — показать экран «Тарифы и минуты» с этим платежом. */
    private val _billingReturn = MutableStateFlow<String?>(null)
    val billingReturn: StateFlow<String?> = _billingReturn.asStateFlow()

    fun onBillingReturn(paymentId: String) {
        _billingReturn.value = paymentId
    }

    fun onBillingReturnHandled() {
        _billingReturn.value = null
    }

    /** Ошибка входа через Яндекс — показать один раз. */
    private val _authError = MutableStateFlow<UiMessage?>(null)
    val authError: StateFlow<UiMessage?> = _authError.asStateFlow()

    /** Вернулись из браузера по ссылке protokol://auth?code=… (или ?error=…). */
    fun onExternalLoginReturn(code: String?, error: String?) {
        if (code.isNullOrBlank()) {
            _authError.value = UiMessage.Text(error ?: "Вход не удался")
            return
        }
        viewModelScope.launch {
            authRepository.completeExternalLogin(code).onFailure { e -> _authError.value = e.toUiMessage() }
        }
    }

    fun onAuthErrorShown() {
        _authError.value = null
    }
}
