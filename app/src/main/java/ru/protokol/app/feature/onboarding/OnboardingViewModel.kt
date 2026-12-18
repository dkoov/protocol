package ru.protokol.app.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import ru.protokol.app.core.datastore.UserPreferencesDataSource
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val prefs: UserPreferencesDataSource,
) : ViewModel() {

    /** Запоминаем, что знакомство показано, — больше само не откроется. */
    fun onFinish(then: () -> Unit) {
        viewModelScope.launch {
            prefs.setOnboardingDone()
            then()
        }
    }
}
