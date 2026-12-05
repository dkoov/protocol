package ru.protokol.app.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Цвета, которых нет в M3 ColorScheme. */
@Immutable
data class ProtokolColors(
    val textPrimary: Color,
    val textSecondary: Color,
    val surfaceSoft: Color,
    val line: Color,
    val success: Color,
    val recording: Color,
    val gradientStart: Color,
    val gradientEnd: Color,
) {
    val brandGradient: Brush get() = Brush.linearGradient(listOf(gradientStart, gradientEnd))
}

private val LightProtokolColors = ProtokolColors(
    textPrimary = TextPrimaryLight,
    textSecondary = TextSecondaryLight,
    surfaceSoft = SurfaceSoftLight,
    line = LineLight,
    success = Success,
    recording = Danger,
    gradientStart = Indigo,
    gradientEnd = Violet,
)

private val DarkProtokolColors = ProtokolColors(
    textPrimary = TextPrimaryDark,
    textSecondary = TextSecondaryDark,
    surfaceSoft = SurfaceSoftDark,
    line = LineDark,
    success = Success,
    recording = Danger,
    gradientStart = Indigo,
    gradientEnd = Violet,
)

private val LightScheme = lightColorScheme(
    primary = Indigo,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE8E7FC),
    onPrimaryContainer = Indigo,
    secondary = Violet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEFE7FD),
    onSecondaryContainer = Violet,
    background = BackgroundLight,
    onBackground = TextPrimaryLight,
    surface = SurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfaceSoftLight,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = SurfaceLight,
    surfaceContainerLow = SurfaceLight,
    surfaceContainer = SurfaceSoftLight,
    surfaceContainerHigh = SurfaceSoftLight,
    surfaceContainerHighest = LineLight,
    outline = LineLight,
    outlineVariant = LineLight,
    error = Danger,
    onError = Color.White,
)

private val DarkScheme = darkColorScheme(
    primary = IndigoDark,
    onPrimary = Color(0xFF14123D),
    primaryContainer = Color(0xFF2E2A7A),
    onPrimaryContainer = Color(0xFFE2E0FF),
    secondary = VioletDark,
    onSecondary = Color(0xFF240B4D),
    background = BackgroundDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceSoftDark,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = BackgroundDark,
    surfaceContainerLow = SurfaceDark,
    surfaceContainer = SurfaceSoftDark,
    surfaceContainerHigh = SurfaceSoftDark,
    surfaceContainerHighest = LineDark,
    outline = LineDark,
    outlineVariant = LineDark,
    error = Danger,
    onError = Color.White,
)

val ProtokolShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

/** Общие размеры. */
object Dimens {
    val ScreenPadding = 20.dp
    val CardPadding = 16.dp
    val ItemSpacing = 12.dp
}

private val LocalProtokolColors = staticCompositionLocalOf { LightProtokolColors }

@Composable
fun ProtokolTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    // TODO: тёмная тема заложена, но пока не вычитана дизайнером. Dynamic color не используем — бренд важнее.
    val scheme = if (darkTheme) DarkScheme else LightScheme
    val extra = if (darkTheme) DarkProtokolColors else LightProtokolColors
    CompositionLocalProvider(LocalProtokolColors provides extra) {
        MaterialTheme(
            colorScheme = scheme,
            typography = ProtokolTypography,
            shapes = ProtokolShapes,
            content = content,
        )
    }
}

/** Доступ к расширенным цветам: `ProtokolTheme.colors.textSecondary`. */
object ProtokolTheme {
    val colors: ProtokolColors
        @Composable
        @ReadOnlyComposable
        get() = LocalProtokolColors.current
}
