package ru.protokol.app.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.protokol.app.core.designsystem.AccentPressed
import ru.protokol.app.core.designsystem.DangerPressed
import ru.protokol.app.core.designsystem.InkPressed
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.Radius

// ------------------------------------------------------------------ кнопки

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

// ------------------------------------------------------------------ чипы, теги, сегменты, переключатели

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

// ------------------------------------------------------------------ поле ввода

/**
 * Поле ввода макета: подпись сверху; пустое — подложка field; в фокусе — белое с чёрной рамкой;
 * ошибка — красная рамка и текст с иконкой. Высота 52, скругление 14.
 */
@Composable
fun PTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    leadingIcon: ImageVector? = null,
    isPassword: Boolean = false,
    error: String? = null,
    helper: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    textStyle: TextStyle = ProtokolType.body,
) {
    val c = ProtokolTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    var visible by rememberSaveable { mutableStateOf(false) }
    val shape = RoundedCornerShape(Radius.md)
    val filledLook = focused || error != null
    Column(modifier.fillMaxWidth()) {
        if (label != null) {
            Text(label, style = ProtokolType.captionStrong, color = c.textMuted, modifier = Modifier.padding(bottom = 8.dp))
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = singleLine,
            textStyle = textStyle.copy(color = c.ink),
            cursorBrush = SolidColor(c.ink),
            interactionSource = interaction,
            visualTransformation = if (isPassword && !visible) PasswordVisualTransformation('•') else VisualTransformation.None,
            keyboardOptions = if (isPassword && keyboardOptions == KeyboardOptions.Default) KeyboardOptions(keyboardType = KeyboardType.Password) else keyboardOptions,
            keyboardActions = keyboardActions,
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .background(if (filledLook) c.surface else c.field, shape)
                        .border(
                            width = if (filledLook) 1.5.dp else 0.dp,
                            color = when {
                                error != null -> c.danger
                                focused -> c.ink
                                else -> Color.Transparent
                            },
                            shape = shape,
                        )
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (leadingIcon != null) {
                        Icon(leadingIcon, contentDescription = null, tint = c.textMuted, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                    }
                    Box(Modifier.weight(1f).padding(vertical = 14.dp)) {
                        if (value.isEmpty() && placeholder != null) {
                            Text(placeholder, style = textStyle, color = c.textSubtle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        inner()
                    }
                    if (isPassword) {
                        Icon(
                            if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = null,
                            tint = c.textMuted,
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .size(22.dp)
                                .clip(CircleShape)
                                .clickable { visible = !visible },
                        )
                    }
                }
            },
        )
        if (error != null) {
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = c.danger, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(error, style = ProtokolType.captionStrong, color = c.danger)
            }
        } else if (helper != null) {
            Box(Modifier.padding(top = 8.dp)) { helper() }
        }
    }
}

// ------------------------------------------------------------------ карточки, строки, заголовки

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

// ------------------------------------------------------------------ микрофон и иконка приложения

private val MicCap = PathParser().parsePathString("M33.3 32.6 A16.55 16.55 0 0 1 66.4 32.6 V53 A16.55 16.55 0 0 1 33.3 53 Z").toPath()
private val MicWaves = listOf(
    "M28 27 C36 20, 44 21, 50 27.5 S 62 34, 72 28 V 80 H 28 Z",
    "M28 36 C36 29, 44 30, 50 36.5 S 62 43, 72 37 V 80 H 28 Z",
    "M28 45 C36 38, 44 39, 50 45.5 S 62 52, 72 46 V 80 H 28 Z",
    "M28 54 C36 47, 44 48, 50 54.5 S 62 61, 72 55 V 80 H 28 Z",
    "M28 62 C36 55, 44 56, 50 62.5 S 62 69, 72 63 V 80 H 28 Z",
).map { PathParser().parsePathString(it).toPath() }
private val MicStand = PathParser().parsePathString("M25.6 50.5 V53.5 A24.3 24.3 0 0 0 74.2 53.5 V50.5").toPath()

private val BlueWaves = listOf(Color(0xFF2F35A2), Color(0xFF454BB8), Color(0xFF6A72D2), Color(0xFF98A2E6), Color(0xFFC5CCF5), Color(0xFFF2F4FF))
private val RedWaves = listOf(Color(0xFFC23434), Color(0xFFD25454), Color(0xFFE27C7C), Color(0xFFEFA6A6), Color(0xFFF7CDCD), Color(0xFFFFF1F1))

/**
 * Микрофон с волнами из иконки приложения (тот же рисунок, что в Figma). Без фона — рисуется поверх кнопки.
 * recording — красные волны.
 */
@Composable
fun MicGlyph(modifier: Modifier = Modifier, recording: Boolean = false) {
    val waves = if (recording) RedWaves else BlueWaves
    val stand = if (recording) Brush.verticalGradient(listOf(Color(0xFFF7CDCD), Color(0xFFFFF4F4))) else Brush.verticalGradient(listOf(Color(0xFFAEBBF6), Color(0xFFF4F6FF)))
    Canvas(modifier) {
        val k = size.minDimension / 100f
        scale(k, k, pivot = Offset.Zero) {
            clipPath(MicCap) {
                drawRect(waves[0], topLeft = Offset(28f, 12f), size = androidx.compose.ui.geometry.Size(44f, 70f))
                MicWaves.forEachIndexed { i, p -> drawPath(p, waves[i + 1]) }
            }
            drawPath(MicStand, stand, style = Stroke(width = 6.6f, cap = StrokeCap.Round))
            drawLine(waves.last(), Offset(49.9f, 79.5f), Offset(49.9f, 86f), strokeWidth = 8.6f, cap = StrokeCap.Round)
        }
    }
}

/** Иконка приложения: микрофон на тёмно-синем скруглённом квадрате. */
@Composable
fun AppIcon(modifier: Modifier = Modifier, size: Dp = 88.dp) {
    Box(
        modifier = modifier
            .size(size)
            .shadow(size * 0.12f, RoundedCornerShape(size * 0.25f), ambientColor = Color(0x552B308B), spotColor = Color(0x552B308B))
            .background(ProtokolTheme.colors.brandGradient, RoundedCornerShape(size * 0.25f)),
        contentAlignment = Alignment.Center,
    ) {
        MicGlyph(Modifier.size(size))
    }
}

/** Круглая кнопка микрофона (60 / 64 / 120): синяя в покое, красная во время записи. */
@Composable
fun MicButton(onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 64.dp, recording: Boolean = false, contentDescription: String? = null) {
    val c = ProtokolTheme.colors
    val color = if (recording) c.danger else c.accent
    Box(
        modifier = modifier
            .size(size)
            .shadow(size * 0.18f, CircleShape, ambientColor = color.copy(alpha = 0.35f), spotColor = color.copy(alpha = 0.35f))
            .background(color, CircleShape)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClickLabel = contentDescription, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        MicGlyph(Modifier.size(size * 0.82f), recording = recording)
    }
}
