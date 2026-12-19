package ru.protokol.app.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Цвета макета, которых нет в Material ColorScheme. Доступ: `ProtokolTheme.colors.accent`.
 * Старые имена (`textSecondary`, `line`, `surfaceSoft`...) оставлены и указывают на токены макета.
 */
@Immutable
data class ProtokolColors(
    val background: Color = Background,
    val surface: Color = Surface,
    val field: Color = Field,
    val surface2: Color = Surface2,
    val border: Color = Border,
    val ink: Color = Ink,
    val textMuted: Color = TextMuted,
    val textSubtle: Color = TextSubtle,
    val accent: Color = Accent,
    val accentSoft: Color = AccentSoft,
    val danger: Color = Danger,
    val dangerSoft: Color = DangerSoft,
    val success: Color = Success,
    val successSoft: Color = SuccessSoft,
) {
    val textPrimary: Color get() = ink
    val textSecondary: Color get() = textMuted
    val surfaceSoft: Color get() = this.field
    val line: Color get() = border
    val recording: Color get() = danger

    /** Фон иконки приложения: тёмно-синий градиент. */
    val brandGradient: Brush get() = Brush.linearGradient(listOf(Color(0xFF262C9A), Color(0xFF141A63)))
}

private val LightScheme = lightColorScheme(
    primary = Ink,
    onPrimary = Color.White,
    primaryContainer = AccentSoft,
    onPrimaryContainer = Accent,
    secondary = Accent,
    onSecondary = Color.White,
    secondaryContainer = AccentSoft,
    onSecondaryContainer = Accent,
    tertiary = Accent,
    background = Background,
    onBackground = Ink,
    surface = Surface,
    onSurface = Ink,
    surfaceVariant = Field,
    onSurfaceVariant = TextMuted,
    surfaceContainerLowest = Surface,
    surfaceContainerLow = Surface,
    surfaceContainer = Surface,
    surfaceContainerHigh = Surface,
    surfaceContainerHighest = Field,
    surfaceTint = Color.Transparent,
    outline = Border,
    outlineVariant = Border,
    error = Danger,
    onError = Color.White,
    errorContainer = DangerSoft,
    onErrorContainer = Danger,
    scrim = Color(0x66111318),
)

/** Скругления из макета: xs 8 · sm 10 · md 14 · lg 16 · xl 20 · 2xl 24. */
object Radius {
    val xs = 8.dp
    val sm = 10.dp
    val md = 14.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
}

val ProtokolShapes = Shapes(
    extraSmall = RoundedCornerShape(Radius.xs),
    small = RoundedCornerShape(Radius.sm),
    medium = RoundedCornerShape(Radius.md),
    large = RoundedCornerShape(Radius.xl),
    extraLarge = RoundedCornerShape(Radius.xxl),
)

/** Отступы: сетка 8, поля экрана 16, между блоками главной 28, между карточками списка 8. */
object Dimens {
    val ScreenPadding = 16.dp
    val CardPadding = 16.dp
    val ItemSpacing = 8.dp
    val BlockSpacing = 28.dp

    /** Сколько места снизу оставить списку, чтобы последний элемент не прятался под плавающим меню. */
    val TabBarClearance = 112.dp
}

private val LocalProtokolColors = staticCompositionLocalOf { ProtokolColors() }

/**
 * Тема приложения. Макет сделан только в светлом варианте, поэтому тёмная тема пока не используется:
 * приложение всегда светлое, как в Figma.
 */
@Composable
fun ProtokolTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalProtokolColors provides ProtokolColors()) {
        MaterialTheme(
            colorScheme = LightScheme,
            typography = ProtokolTypography,
            shapes = ProtokolShapes,
            content = content,
        )
    }
}

object ProtokolTheme {
    val colors: ProtokolColors
        @Composable
        @ReadOnlyComposable
        get() = LocalProtokolColors.current
}
