package ru.protokol.app.core.designsystem

import androidx.compose.ui.graphics.Color

// Токены из макета Figma («20 Styles - Стили»). Имена совпадают с макетом.
val Background = Color(0xFFF3F7FC) // фон экранов
val Surface = Color(0xFFFFFFFF) // карточки, таб-бар
val Field = Color(0xFFEAF0F8) // поля, сегменты, теги
val Surface2 = Color(0xFFDEE7F2) // скелетоны, подложки
val Border = Color(0xFFDCE5F0) // рамки и разделители
val Ink = Color(0xFF111318) // текст, главные кнопки, тёмные карточки
val TextMuted = Color(0xFF5F6675) // второстепенный текст
val TextSubtle = Color(0xFF98A1B0) // плейсхолдеры, неактивное
val Accent = Color(0xFF2B308B) // микрофон, прогресс, активное
val AccentPressed = Color(0xFF1F2370)
val AccentSoft = Color(0xFFE6E7F5) // подложка иконок и подсказок
val Danger = Color(0xFFD63B3B) // запись, просрочено, удаление
val DangerPressed = Color(0xFFB52E2E)
val DangerSoft = Color(0xFFFBEAEA) // подложка опасного
val Success = Color(0xFF2E8B57) // «Готово», выполнено
val SuccessSoft = Color(0xFFE4F3EA)
val InkPressed = Color(0xFF2A2D35)

// Цвета аватаров и спикеров (по кругу): тёмно-синий, сиреневый, чёрный, мягкий синий.
val SpeakerColors = listOf(
    Color(0xFF2B308B),
    Color(0xFF6A72D2),
    Color(0xFF111318),
    Color(0xFF4E57D6),
    Color(0xFF98A2E6),
)

fun speakerColor(index: Int): Color = SpeakerColors[index.mod(SpeakerColors.size)]
