package ru.protokol.app.feature.settings

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.protokol.app.core.datastore.UserPreferencesDataSource
import ru.protokol.app.domain.model.TranscriptionLanguage
import ru.protokol.app.domain.repository.AuthRepository
import ru.protokol.app.navigation.SettingsRoute
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val prefs: UserPreferencesDataSource,
    authRepository: AuthRepository,
) : ViewModel() {

    private val section = SettingsSection.valueOf(savedStateHandle.toRoute<SettingsRoute>().section)

    val uiState: StateFlow<SettingsUiState> = combine(
        prefs.notifyWhenReady,
        prefs.transcriptionLanguage,
        authRepository.currentUser,
    ) { notify, language, user ->
        SettingsUiState(
            section = section,
            notifyWhenReady = notify,
            language = language,
            email = user?.email.orEmpty(),
            canChangePassword = !user?.email.isNullOrBlank(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState(section = section))

    fun onNotifyChange(enabled: Boolean) {
        viewModelScope.launch { prefs.setNotifyWhenReady(enabled) }
    }

    fun onLanguageSelect(language: TranscriptionLanguage) {
        viewModelScope.launch { prefs.setTranscriptionLanguage(language) }
    }
}
