package ru.protokol.app.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.Radius

/** Чип-фильтр: выбранный — чёрная заливка, остальные — белые с рамкой. Высота 40. */
@Composable
fun PChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = ProtokolTheme.colors
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(CircleShape)
            .background(if (selected) c.ink else c.surface, CircleShape)
            .border(1.dp, if (selected) c.ink else c.border, CircleShape)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = ProtokolType.captionStrong.copy(fontSize = ProtokolType.body.fontSize), color = if (selected) Color.White else c.ink)
    }
}

enum class TagTone { Neutral, Success, Danger, Accent }

/** Тег на карточке: «✓ Готово», «⚑ 03:40 · Задача», «Просрочено». Скругление 8. */
@Composable
fun PTag(text: String, modifier: Modifier = Modifier, tone: TagTone = TagTone.Neutral, icon: ImageVector? = null) {
    val c = ProtokolTheme.colors
    val (bg, fg) = when (tone) {
        TagTone.Neutral -> c.field to c.textMuted
        TagTone.Success -> c.successSoft to c.success
        TagTone.Danger -> c.dangerSoft to c.danger
        TagTone.Accent -> c.accentSoft to c.accent
    }
    Row(
        modifier = modifier
            .background(bg, RoundedCornerShape(Radius.xs))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(text, style = ProtokolType.tag, color = fg, maxLines = 1)
    }
}

/** Сегменты внутри встречи: «Итоги · Текст · Задачи». Подложка field, выбранный — белый. */
@Composable
fun PSegmented(items: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = ProtokolTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(c.field, RoundedCornerShape(Radius.md))
            .padding(4.dp),
    ) {
        items.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .height(40.dp)
                    .then(if (selected) Modifier.shadow(3.dp, RoundedCornerShape(Radius.sm), ambientColor = Color(0x14000000), spotColor = Color(0x14000000)) else Modifier)
                    .clip(RoundedCornerShape(Radius.sm))
                    .background(if (selected) c.surface else Color.Transparent)
                    .clickable(role = Role.Tab) { onSelect(index) },
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = ProtokolType.captionStrong.copy(fontSize = 14.sp), color = if (selected) c.ink else c.textMuted)
            }
        }
    }
}


/** Переключатель: включён — чёрный трек и белый кружок. */
@Composable
fun PToggle(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val c = ProtokolTheme.colors
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = c.ink,
            checkedBorderColor = c.ink,
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = c.surface2,
            uncheckedBorderColor = c.surface2,
        ),
        thumbContent = null,
    )
}

/** Кружок задачи: пустой, сделано (чёрный с галочкой), просрочено (красная обводка). */
@Composable
fun CheckCircle(checked: Boolean, modifier: Modifier = Modifier, overdue: Boolean = false, size: Dp = 26.dp) {
    val c = ProtokolTheme.colors
    val borderColor = when {
        checked -> c.ink
        overdue -> c.danger
        else -> c.textSubtle
    }
    Box(
        modifier = modifier
            .size(size)
            .background(if (checked) c.ink else Color.Transparent, CircleShape)
            .border(1.6.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(size * 0.6f))
    }
}

/** Квадратная галочка (согласия при регистрации). */
@Composable
fun PCheckbox(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val c = ProtokolTheme.colors
    Box(
        modifier = modifier
            .size(24.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(if (checked) c.ink else c.surface)
            .border(1.5.dp, if (checked) c.ink else c.textSubtle, RoundedCornerShape(7.dp))
            .clickable(role = Role.Checkbox) { onCheckedChange(!checked) },
        contentAlignment = Alignment.Center,
    ) {
        if (checked) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
    }
}
