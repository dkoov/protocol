package ru.protokol.app.core.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import ru.protokol.app.R
import ru.protokol.app.core.network.ApiException
import java.io.IOException

/** Сообщение для экрана: либо строковый ресурс, либо готовый текст с сервера. */
sealed interface UiMessage {
    data class Res(@StringRes val id: Int, val args: List<Any> = emptyList()) : UiMessage
    data class Text(val text: String) : UiMessage
}

@Composable
fun UiMessage.asString(): String = when (this) {
    is UiMessage.Res -> stringResource(id, *args.toTypedArray())
    is UiMessage.Text -> text
}

/** Ошибка сервера показывается его текстом, обрыв сети и прочее — общими фразами. */
fun Throwable.toUiMessage(): UiMessage = when (this) {
    is ApiException -> UiMessage.Text(message)
    is IOException -> UiMessage.Res(R.string.error_network)
    else -> UiMessage.Res(R.string.error_unknown)
}
