package ru.protokol.app.feature.settings

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.protokol.app.core.datastore.UserPreferencesDataSource
import ru.protokol.app.domain.model.AudioQuality
import ru.protokol.app.domain.model.TranscriptionLanguage
import ru.protokol.app.domain.repository.AuthRepository
import ru.protokol.app.navigation.SettingsRoute
import java.io.File
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle,
    private val prefs: UserPreferencesDataSource,
    authRepository: AuthRepository,
) : ViewModel() {

    private val section = SettingsSection.valueOf(savedStateHandle.toRoute<SettingsRoute>().section)

    private data class Storage(
        val pendingRecordings: Int = 0,
        val pendingBytes: Long = 0,
        val cacheBytes: Long = 0,
        val cleared: Boolean = false,
    )

    private val storage = MutableStateFlow(Storage())

    val uiState: StateFlow<SettingsUiState> = combine(
        prefs.notifyWhenReady,
        prefs.transcriptionLanguage,
        prefs.audioQuality,
        storage,
        authRepository.currentUser,
    ) { notify, language, quality, st, user ->
        SettingsUiState(
            section = section,
            notifyWhenReady = notify,
            language = language,
            audioQuality = quality,
            pendingRecordings = st.pendingRecordings,
            pendingBytes = st.pendingBytes,
            cacheBytes = st.cacheBytes,
            isCacheCleared = st.cleared,
            email = user?.email.orEmpty(),
            canChangePassword = !user?.email.isNullOrBlank(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState(section = section))

    init {
        if (section == SettingsSection.STORAGE) viewModelScope.launch { measureStorage() }
    }

    fun onNotifyChange(enabled: Boolean) {
        viewModelScope.launch { prefs.setNotifyWhenReady(enabled) }
    }

    fun onLanguageSelect(language: TranscriptionLanguage) {
        viewModelScope.launch { prefs.setTranscriptionLanguage(language) }
    }

    fun onQualitySelect(quality: AudioQuality) {
        viewModelScope.launch { prefs.setAudioQuality(quality) }
    }

    /** Чистит только временные файлы. Неотправленные записи не трогаем — иначе встреча потеряется. */
    fun onClearCache() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { context.cacheDir.listFiles()?.forEach { it.deleteRecursively() } }
            measureStorage()
            storage.update { it.copy(cleared = true) }
        }
    }

    private suspend fun measureStorage() {
        val result = withContext(Dispatchers.IO) {
            val recordings = File(context.filesDir, "recordings").listFiles().orEmpty().filter { it.isFile }
            Storage(
                pendingRecordings = recordings.size,
                pendingBytes = recordings.sumOf { it.length() },
                cacheBytes = context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() },
            )
        }
        storage.update { result.copy(cleared = it.cleared) }
    }
}
