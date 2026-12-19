package ru.protokol.app.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType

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
                val cursorIndex = code.length.coerceAtMost(CODE_LENGTH - 1)
                repeat(CODE_LENGTH) { index ->
                    CodeCell(
                        digit = code.getOrNull(index),
                        active = focused && index == cursorIndex,
                        isError = isError,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        },
    )
}

@Composable
private fun CodeCell(digit: Char?, active: Boolean, isError: Boolean, modifier: Modifier) {
    val colors = ProtokolTheme.colors
    val shape = RoundedCornerShape(14.dp)
    val borderColor = when {
        isError -> colors.danger
        active -> colors.ink
        digit != null -> colors.border
        else -> Color.Transparent
    }

    Box(
        modifier = modifier
            .height(53.dp)
            .background(if (digit != null || active) colors.surface else colors.field, shape)
            .border(if (active || isError) 1.5.dp else 1.dp, borderColor, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (digit != null) {
            Text(
                text = digit.toString(),
                style = ProtokolType.heading.copy(fontSize = 24.sp, lineHeight = 30.sp),
                color = colors.ink,
            )
        } else if (active) {
            Box(Modifier.width(1.5.dp).height(24.dp).background(colors.ink))
        }
    }
}
