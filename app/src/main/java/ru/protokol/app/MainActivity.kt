package ru.protokol.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.ui.asString
import ru.protokol.app.navigation.AppNavHost

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Приложение всегда светлое (как макет), поэтому значки статус-бара и навигации — тёмные даже в тёмном режиме телефона.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handleIntent(intent)
        setContent {
            ProtokolTheme {
                val isLoggedIn by viewModel.isLoggedIn.collectAsStateWithLifecycle()
                val openMeetingId by viewModel.openMeetingId.collectAsStateWithLifecycle()
                val billingReturn by viewModel.billingReturn.collectAsStateWithLifecycle()
                val needsOnboarding by viewModel.needsOnboarding.collectAsStateWithLifecycle()
                val authError by viewModel.authError.collectAsStateWithLifecycle()
                authError?.let { error ->
                    val text = error.asString()
                    LaunchedEffect(error) {
                        Toast.makeText(this@MainActivity, text, Toast.LENGTH_LONG).show()
                        viewModel.onAuthErrorShown()
                    }
                }
                // Пока DataStore не прочитан, ничего не рисуем — это доли секунды.
                isLoggedIn?.let {
                    AppNavHost(
                        isLoggedIn = it,
                        openMeetingId = openMeetingId,
                        onMeetingOpened = viewModel::onMeetingOpened,
                        billingReturnPaymentId = billingReturn,
                        onBillingReturnHandled = viewModel::onBillingReturnHandled,
                        needsOnboarding = needsOnboarding,
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    /**
     * Нажали на уведомление «Итоги готовы» — открываем встречу.
     * Вернулись из браузера после входа через Яндекс — завершаем вход.
     * Вернулись со страницы оплаты — показываем «Тарифы и минуты».
     */
    private fun handleIntent(intent: Intent?) {
        intent?.getStringExtra(EXTRA_MEETING_ID)?.let(viewModel::openMeeting)
        val data = intent?.data
        if (data != null && data.scheme == "protokol" && data.host == "auth") {
            viewModel.onExternalLoginReturn(data.getQueryParameter("code"), data.getQueryParameter("error"))
            intent.data = null // чтобы при повороте экрана не обработать ссылку второй раз
        }
        if (data != null && data.scheme == "protokol" && data.host == "billing") {
            data.getQueryParameter("payment")?.let(viewModel::onBillingReturn)
            intent.data = null
        }
    }

    companion object {
        const val EXTRA_MEETING_ID = "meeting_id"
    }
}
