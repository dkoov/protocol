package ru.protokol.app.feature.meetingdetails

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.Radius
import ru.protokol.app.core.designsystem.initials
import ru.protokol.app.core.designsystem.speakerColor
import ru.protokol.app.domain.model.Speaker

/**
 * Участники: перекрывающиеся кружки с инициалами (до трёх и «+N») и «Анна, Игорь и ещё 3».
 * Тап по кружку — переименовать участника; по «+N» или подписи — список всех участников.
 */
@Composable
internal fun ParticipantsRow(speakers: List<Speaker>, onSpeakerClick: (Speaker) -> Unit, modifier: Modifier = Modifier) {
    val c = ProtokolTheme.colors
    var listOpen by remember { mutableStateOf(false) }
    val shown = speakers.take(3)
    val rest = speakers.size - shown.size
    val names = speakers.map { it.shortName }
    val label = when (names.size) {
        1 -> names[0]
        2 -> stringResource(R.string.meetings_speakers_two, names[0], names[1])
        else -> stringResource(R.string.meetings_speakers_more, names[0], names[1], names.size - 2)
    }
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box {
            shown.forEachIndexed { i, speaker ->
                SpeakerAvatar(
                    speaker = speaker,
                    size = 28.dp,
                    ring = true,
                    onClick = { onSpeakerClick(speaker) },
                    modifier = Modifier.padding(start = 24.dp * i),
                )
            }
            if (rest > 0) {
                Box(
                    Modifier
                        .padding(start = 24.dp * shown.size)
                        .size(28.dp)
                        .border(2.dp, c.background, CircleShape)
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(c.field)
                        .clickable { listOpen = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("+$rest", style = ProtokolType.tag.copy(fontSize = 11.sp), color = c.textMuted)
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            Text(
                label,
                style = ProtokolType.caption.copy(fontSize = 14.sp),
                color = c.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .clip(RoundedCornerShape(Radius.xs))
                    .clickable { listOpen = true }
                    .padding(horizontal = 2.dp, vertical = 4.dp),
            )
            DropdownMenu(
                expanded = listOpen,
                onDismissRequest = { listOpen = false },
                shape = RoundedCornerShape(Radius.lg),
                containerColor = c.surface,
                border = BorderStroke(1.dp, c.border),
                shadowElevation = 8.dp,
            ) {
                speakers.forEach { speaker ->
                    DropdownMenuItem(
                        text = { Text(speaker.name, style = ProtokolType.bodyStrong, color = c.ink) },
                        leadingIcon = { SpeakerAvatar(speaker, size = 28.dp) },
                        trailingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null, tint = c.textSubtle, modifier = Modifier.size(18.dp)) },
                        onClick = {
                            listOpen = false
                            onSpeakerClick(speaker)
                        },
                    )
                }
            }
        }
    }
}

/** Спикер без имени: сервер называет его «Спикер 3». */
private val UnnamedSpeaker = Regex("""^Спикер\s*\d+$""")

internal val Speaker.isUnnamed: Boolean get() = UnnamedSpeaker.matches(name.trim())

/** Имя для подписи «Анна, Игорь и ещё 3»: первое слово, а у неназванного — «Спикер 3» целиком. */
internal val Speaker.shortName: String get() = if (isUnnamed) name.trim() else name.trim().substringBefore(' ')

/**
 * Кружок с инициалами спикера. Цвет — из палитры спикеров: тёмные цвета — заливка с белыми буквами,
 * светлые — мягкая подложка с синими буквами (как «ИК» в макете). ring — белая обводка для перекрытия.
 */
@Composable
internal fun SpeakerAvatar(
    speaker: Speaker,
    size: Dp,
    modifier: Modifier = Modifier,
    ring: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    if (speaker.isUnnamed) {
        UnknownAvatar(size, modifier, ring, onClick)
        return
    }
    val c = ProtokolTheme.colors
    val color = speakerColor(speaker.colorIndex)
    val light = color.luminance() > 0.15f
    val bg = if (light) color.copy(alpha = 0.3f).compositeOver(c.surface) else color
    val fg = if (light) c.accent else Color.White
    Box(
        modifier
            .size(size)
            .then(if (ring) Modifier.border(2.dp, c.background, CircleShape).padding(2.dp) else Modifier)
            .clip(CircleShape)
            .background(bg)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials(speaker.name),
            style = ProtokolType.captionStrong.copy(fontSize = (size.value * 0.36f).sp),
            color = fg,
            maxLines = 1,
        )
    }
}

/** Неназванный спикер: пунктирный кружок с «?». */
@Composable
internal fun UnknownAvatar(size: Dp, modifier: Modifier = Modifier, ring: Boolean = false, onClick: (() -> Unit)? = null) {
    val c = ProtokolTheme.colors
    Box(
        modifier
            .size(size)
            .then(if (ring) Modifier.border(2.dp, c.background, CircleShape).padding(2.dp) else Modifier)
            .clip(CircleShape)
            .background(c.field)
            .drawBehind {
                drawCircle(
                    color = c.textMuted,
                    radius = this.size.minDimension / 2 - 0.5.dp.toPx(),
                    style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))),
                )
            }
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Text("?", style = ProtokolType.captionStrong.copy(fontSize = (size.value * 0.36f).sp), color = c.textMuted)
    }
}
