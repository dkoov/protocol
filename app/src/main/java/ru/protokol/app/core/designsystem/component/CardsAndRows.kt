package ru.protokol.app.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.Radius

enum class CardTone { Default, Dark, AccentSoft }

/** Карточка макета: белая с рамкой (радиус 20), тёмная (радиус 24) или сиреневая подложка. */
@Composable
fun PCard(
    modifier: Modifier = Modifier,
    tone: CardTone = CardTone.Default,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = ProtokolTheme.colors
    val shape = RoundedCornerShape(if (tone == CardTone.Dark) Radius.xxl else Radius.xl)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                when (tone) {
                    CardTone.Default -> c.surface
                    CardTone.Dark -> c.ink
                    CardTone.AccentSoft -> c.accentSoft
                },
                shape,
            )
            .then(if (tone == CardTone.Default) Modifier.border(1.dp, c.border, shape) else Modifier)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(contentPadding),
        content = content,
    )
}

/** Заголовок секции: «НЕДАВНИЕ ВСТРЕЧИ» + ссылка справа («Все»). */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, action: String? = null, onAction: (() -> Unit)? = null, color: Color = ProtokolTheme.colors.textMuted) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text.uppercase(), style = ProtokolType.label, color = color, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) {
            Text(
                action,
                style = ProtokolType.captionStrong.copy(fontSize = 14.sp),
                color = ProtokolTheme.colors.ink,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            )
        }
    }
}

/** Заголовок экрана Playfair («Встречи», «Задачи», «Профиль») с необязательными элементами справа. */
@Composable
fun ScreenTitle(text: String, modifier: Modifier = Modifier, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = ProtokolType.title, color = ProtokolTheme.colors.ink, modifier = Modifier.weight(1f))
        trailing()
    }
}

/** Иконка в скруглённом квадрате (строки настроек, карточки встреч). */
@Composable
fun IconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    tint: Color = ProtokolTheme.colors.accent,
    background: Color = ProtokolTheme.colors.accentSoft,
) {
    Box(
        modifier = modifier.size(size).background(background, RoundedCornerShape(if (size >= 44.dp) Radius.md else 12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}

/**
 * Строка списка в карточке: иконка, заголовок, подпись; справа значение и стрелка, переключатель
 * или ничего. danger — красная («Удалить аккаунт»).
 */
@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    subtitle: String? = null,
    value: String? = null,
    danger: Boolean = false,
    chevron: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val c = ProtokolTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .heightIn(min = 40.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            IconBadge(
                icon,
                tint = if (danger) c.danger else c.ink,
                background = if (danger) c.dangerSoft else c.field,
            )
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = ProtokolType.bodyStrong.copy(fontSize = 16.sp), color = if (danger) c.danger else c.ink)
            if (subtitle != null) Text(subtitle, style = ProtokolType.caption, color = c.textMuted)
        }
        if (value != null) {
            Text(value, style = ProtokolType.body, color = c.textMuted, modifier = Modifier.padding(start = 8.dp))
        }
        when {
            trailing != null -> Box(Modifier.padding(start = 8.dp)) { trailing() }
            chevron && onClick != null && !danger -> Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = c.textSubtle,
                modifier = Modifier.padding(start = 4.dp).size(24.dp),
            )
        }
    }
}

/** Разделитель между строками внутри карточки (с отступом под иконку). */
@Composable
fun RowDivider(modifier: Modifier = Modifier, startIndent: Dp = 16.dp) {
    Box(
        modifier
            .padding(start = startIndent, end = 16.dp)
            .fillMaxWidth()
            .height(1.dp)
            .background(ProtokolTheme.colors.border),
    )
}

/** Пустое состояние или «нет связи»: круглая иконка, заголовок, текст. */
@Composable
fun EmptyState(icon: ImageVector, title: String, modifier: Modifier = Modifier, text: String? = null, error: Boolean = false) {
    val c = ProtokolTheme.colors
    Column(modifier.fillMaxWidth().padding(vertical = 28.dp, horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(64.dp).background(if (error) c.dangerSoft else c.accentSoft, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = if (error) c.danger else c.accent, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(title, style = ProtokolType.subheading, color = c.ink)
        if (text != null) {
            Spacer(Modifier.height(4.dp))
            Text(text, style = ProtokolType.caption, color = c.textMuted, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}
