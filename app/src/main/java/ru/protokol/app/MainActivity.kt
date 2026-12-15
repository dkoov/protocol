package ru.protokol.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.navigation.AppNavHost

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handleIntent(intent)
        setContent {
            ProtokolTheme {
                val isLoggedIn by viewModel.isLoggedIn.collectAsStateWithLifecycle()
                val openMeetingId by viewModel.openMeetingId.collectAsStateWithLifecycle()
                // Пока DataStore не прочитан, ничего не рисуем — это доли секунды.
                isLoggedIn?.let {
                    AppNavHost(
                        isLoggedIn = it,
                        openMeetingId = openMeetingId,
                        onMeetingOpened = viewModel::onMeetingOpened,
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    /** Нажали на уведомление «Итоги готовы» — открываем эту встречу. */
    private fun handleIntent(intent: Intent?) {
        intent?.getStringExtra(EXTRA_MEETING_ID)?.let(viewModel::openMeeting)
    }

    companion object {
        const val EXTRA_MEETING_ID = "meeting_id"
    }
}
