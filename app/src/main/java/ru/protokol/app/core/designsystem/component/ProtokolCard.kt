package ru.protokol.app.core.designsystem.component

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Белая карточка с рамкой. Оставлена для старых экранов, новые используют [PCard]. */
@Composable
fun ProtokolCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) = PCard(modifier = modifier, content = content)
