package ru.protokol.app.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ru.protokol.app.core.designsystem.AccentPressed
import ru.protokol.app.core.designsystem.DangerPressed
import ru.protokol.app.core.designsystem.InkPressed
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.Radius

/** Виды кнопок из макета «Components → Button». */
enum class ButtonKind { Primary, Accent, Secondary, Text, Danger }

/**
 * Кнопка макета: primary — чёрная, accent — синяя («Начать запись»), secondary — белая с чёрной рамкой,
 * text — без фона, danger — красная. Высота 52 (small — 36), скругление 16.
 */
@Composable
fun PButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.Primary,
    icon: ImageVector? = null,
    leading: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    small: Boolean = false,
) {
    val c = ProtokolTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val active = enabled && !loading
    val (bg, fg, border) = when (kind) {
        ButtonKind.Primary -> Triple(if (!enabled) c.field else if (pressed) InkPressed else c.ink, if (!enabled) c.textSubtle else Color.White, null)
        ButtonKind.Accent -> Triple(if (!enabled) c.accentSoft else if (pressed) AccentPressed else c.accent, if (!enabled) Color(0xFF9EA2DA) else Color.White, null)
        ButtonKind.Secondary -> Triple(if (pressed) c.field else c.surface, if (!enabled) c.textSubtle else c.ink, if (!enabled) c.border else c.ink)
        ButtonKind.Text -> Triple(if (pressed) c.field else Color.Transparent, if (!enabled) c.textSubtle else c.ink, null)
        ButtonKind.Danger -> Triple(if (!enabled) Color(0xFFF1C9C9) else if (pressed) DangerPressed else c.danger, Color.White, null)
    }
    val shape = RoundedCornerShape(if (small) 12.dp else Radius.lg)
    Row(
        modifier = modifier
            .then(if (small) Modifier.height(36.dp) else Modifier.fillMaxWidth().height(52.dp))
            .clip(shape)
            .background(bg, shape)
            .then(if (border != null) Modifier.border(1.5.dp, border, shape) else Modifier)
            .clickable(interactionSource = interaction, indication = null, enabled = active, role = Role.Button, onClick = onClick)
            .padding(horizontal = if (small) 14.dp else 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(20.dp), color = fg, strokeWidth = 2.dp, strokeCap = StrokeCap.Round)
        } else {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(10.dp))
            } else if (icon != null) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(if (small) 18.dp else 20.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text, style = if (small) ProtokolType.captionStrong.copy(fontSize = ProtokolType.button.fontSize) else ProtokolType.button, color = fg, maxLines = 1)
        }
    }
}

/** Круглая кнопка в шапке экрана: назад, колокольчик, «ещё». 44×44, белая с рамкой. */
@Composable
fun HeaderIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: Boolean = false,
) {
    val c = ProtokolTheme.colors
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(c.surface, CircleShape)
            .border(1.dp, c.border, CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = c.ink, modifier = Modifier.size(22.dp))
        if (badge) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 10.dp, end = 11.dp)
                    .size(8.dp)
                    .background(c.accent, CircleShape)
                    .border(1.5.dp, c.surface, CircleShape),
            )
        }
    }
}
