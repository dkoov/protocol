package ru.protokol.app.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Заголовок секции. Оставлен для старых экранов, новые используют [SectionLabel]. */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") uppercase: Boolean = false,
) = SectionLabel(text = title, modifier = modifier, action = actionText, onAction = onAction)
