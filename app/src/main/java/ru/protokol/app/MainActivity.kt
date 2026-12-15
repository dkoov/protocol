package ru.protokol.app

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
        setContent {
            ProtokolTheme {
                val isLoggedIn by viewModel.isLoggedIn.collectAsStateWithLifecycle()
                // Пока DataStore не прочитан, ничего не рисуем — это доли секунды.
                isLoggedIn?.let { AppNavHost(isLoggedIn = it) }
            }
        }
    }
}
