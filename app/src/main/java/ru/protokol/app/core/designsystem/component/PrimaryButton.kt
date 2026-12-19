package ru.protokol.app.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector

/** Главная кнопка экрана — чёрная кнопка макета. Оставлена для старых экранов, новые используют [PButton]. */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
) = PButton(text = text, onClick = onClick, modifier = modifier, enabled = enabled, loading = loading, icon = icon)
