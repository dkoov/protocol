package ru.protokol.app.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.protokol.app.core.designsystem.ProtokolTheme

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
