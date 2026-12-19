package ru.protokol.app.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType

/** Поля экранов входа по макету: 28dp (не 16, как на остальных экранах). */
internal val AuthSidePadding = 28.dp

/**
 * Каркас экранов входа: светлый фон, статус-бар, клавиатура и скролл. [header] - шапка на всю ширину
 * (кнопка «назад»), [footer] - нижняя строка, прижатая к низу экрана; без нижнего меню.
 */
@Composable
internal fun AuthFrame(
    header: (@Composable () -> Unit)? = null,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(ProtokolTheme.colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            header?.invoke()
            Column(Modifier.fillMaxWidth().padding(horizontal = AuthSidePadding), content = content)
        }
        if (footer != null) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = AuthSidePadding).padding(top = 12.dp, bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = footer,
            )
        }
    }
}

/** Подзаголовок экрана: 16sp, приглушённый. */
@Composable
internal fun AuthSubtitle(text: String, modifier: Modifier = Modifier, center: Boolean = false) {
    Text(
        text,
        style = ProtokolType.body.copy(fontSize = 16.sp),
        color = ProtokolTheme.colors.textMuted,
        textAlign = if (center) TextAlign.Center else TextAlign.Start,
        modifier = modifier,
    )
}

/** Индикатор шагов: две полоски, пройденные - чёрные. */
@Composable
internal fun AuthStepper(step: Int, total: Int = 2) {
    val c = ProtokolTheme.colors
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(total) { i ->
            Box(
                Modifier
                    .weight(1f)
                    .height(4.dp)
                    .background(if (i < step) c.ink else c.border, RoundedCornerShape(2.dp)),
            )
        }
    }
}

/** Ошибка под полем: иконка и красный текст, как у PTextField. */
@Composable
internal fun AuthFieldError(text: String, modifier: Modifier = Modifier) {
    val c = ProtokolTheme.colors
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = c.danger, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = ProtokolType.captionStrong, color = c.danger)
    }
}

/**
 * Ввод кода из письма: шесть ячеек 44x53, активная - с чёрной рамкой.
 * Внутри один скрытый BasicTextField, ячейки только рисуют его значение.
 */
@Composable
internal fun AuthCodeInput(
    code: String,
    onCodeChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    autoFocus: Boolean = false,
) {
    val c = ProtokolTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val focusRequester = remember { FocusRequester() }
    if (autoFocus) LaunchedEffect(Unit) { focusRequester.requestFocus() }
    BasicTextField(
        value = code,
        onValueChange = onCodeChange,
        interactionSource = interaction,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        cursorBrush = SolidColor(Color.Transparent),
        textStyle = ProtokolType.body.copy(color = Color.Transparent),
        modifier = modifier.fillMaxWidth().focusRequester(focusRequester),
        decorationBox = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(CODE_LENGTH) { i ->
                    val active = focused && i == code.length.coerceAtMost(CODE_LENGTH - 1)
                    val digit = code.getOrNull(i)
                    val shape = RoundedCornerShape(14.dp)
                    Box(
                        Modifier
                            .weight(1f)
                            .height(53.dp)
                            .background(if (digit != null || active) c.surface else c.field, shape)
                            .border(
                                width = if (active || isError) 1.5.dp else 1.dp,
                                color = when {
                                    isError -> c.danger
                                    active -> c.ink
                                    digit != null -> c.border
                                    else -> Color.Transparent
                                },
                                shape = shape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (digit != null) {
                            Text(digit.toString(), style = ProtokolType.heading.copy(fontSize = 24.sp, lineHeight = 30.sp), color = c.ink)
                        } else if (active) {
                            Box(Modifier.width(1.5.dp).height(24.dp).background(c.ink))
                        }
                    }
                }
            }
        },
    )
}

/** Текст, в котором часть - ссылка на документ (чёрная, жирная, подчёркнутая). */
@Composable
internal fun authLinkedText(parts: List<Pair<String, String?>>): AnnotatedString {
    val linkStyle = TextLinkStyles(
        SpanStyle(color = ProtokolTheme.colors.ink, fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline),
    )
    return buildAnnotatedString {
        parts.forEach { (text, url) ->
            if (url == null) append(text) else withLink(LinkAnnotation.Url(url, linkStyle)) { append(text) }
        }
    }
}

/** «m:ss» для таймера повторной отправки. */
internal fun formatResend(seconds: Int): String = "%d:%02d".format(seconds / 60, seconds % 60)
