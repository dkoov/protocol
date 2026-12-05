package ru.protokol.app.core.designsystem

import androidx.compose.ui.graphics.Color

// Бренд
val Indigo = Color(0xFF4F46E5)
val Violet = Color(0xFF7C3AED)

// Светлая палитра
val TextPrimaryLight = Color(0xFF12142A)
val TextSecondaryLight = Color(0xFF6A6F85)
val BackgroundLight = Color(0xFFFBFBFD)
val SurfaceLight = Color(0xFFFFFFFF)
val SurfaceSoftLight = Color(0xFFF4F5FA)
val LineLight = Color(0xFFE4E6EF)

// Тёмная палитра (заготовка, будет уточнена дизайнером)
val IndigoDark = Color(0xFF8B85FF)
val VioletDark = Color(0xFFA78BFA)
val TextPrimaryDark = Color(0xFFECEDF5)
val TextSecondaryDark = Color(0xFF9EA2B8)
val BackgroundDark = Color(0xFF0E1020)
val SurfaceDark = Color(0xFF171A2E)
val SurfaceSoftDark = Color(0xFF1F2238)
val LineDark = Color(0xFF2C3050)

// Семантические
val Success = Color(0xFF16A34A)
val Danger = Color(0xFFE5484D)

// Цвета спикеров (по кругу)
val SpeakerColors = listOf(
    Color(0xFF4F46E5),
    Color(0xFF0EA5E9),
    Color(0xFF16A34A),
    Color(0xFFDB2777),
    Color(0xFFD97706),
)

fun speakerColor(index: Int): Color = SpeakerColors[index.mod(SpeakerColors.size)]
