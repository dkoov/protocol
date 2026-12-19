package ru.protokol.app.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import ru.protokol.app.R

/**
 * Шрифты из макета: Manrope — интерфейс, Playfair Display — заголовки экранов и крупные числа
 * (таймер, проценты, минуты). Оба — переменные шрифты Google Fonts (лицензия OFL), лежат в res/font.
 */
private fun variable(res: Int, weight: Int) = Font(
    res,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

val Manrope = FontFamily(
    variable(R.font.manrope, 400),
    variable(R.font.manrope, 500),
    variable(R.font.manrope, 600),
    variable(R.font.manrope, 700),
)

val Playfair = FontFamily(
    variable(R.font.playfair_display, 600),
    variable(R.font.playfair_display, 700),
)

private fun ls(px: Double, size: Int): TextUnit = (px / size).em

/** Именованные стили из макета: `ProtokolType.title`, `ProtokolType.caption` и т. д. */
object ProtokolType {
    /** 12:47 — таймер, проценты. Playfair 600 · 56/64 · ls −1.5 */
    val display = TextStyle(fontFamily = Playfair, fontWeight = FontWeight(600), fontSize = 56.sp, lineHeight = 64.sp, letterSpacing = ls(-1.5, 56), fontFeatureSettings = "lnum, tnum")

    /** Заголовок экрана «Встречи». Playfair 600 · 32/40 */
    val title = TextStyle(fontFamily = Playfair, fontWeight = FontWeight(600), fontSize = 32.sp, lineHeight = 40.sp, letterSpacing = ls(-0.3, 32))

    /** Заголовок встречи «Планёрка отдела продаж». Playfair 600 · 24/30 */
    val titleS = TextStyle(fontFamily = Playfair, fontWeight = FontWeight(600), fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = ls(-0.2, 24))

    /** «Привет, Анна». Manrope 700 · 20/28 */
    val heading = TextStyle(fontFamily = Manrope, fontWeight = FontWeight(700), fontSize = 20.sp, lineHeight = 28.sp, letterSpacing = ls(-0.2, 20))

    /** Заголовок группы, имя в профиле. Manrope 700 · 17/24 */
    val subheading = TextStyle(fontFamily = Manrope, fontWeight = FontWeight(700), fontSize = 17.sp, lineHeight = 24.sp, letterSpacing = ls(-0.1, 17))

    /** Основной текст. Manrope 500 · 15/22 */
    val body = TextStyle(fontFamily = Manrope, fontWeight = FontWeight(500), fontSize = 15.sp, lineHeight = 22.sp)

    /** Название строки, задачи. Manrope 600 · 15/22 */
    val bodyStrong = TextStyle(fontFamily = Manrope, fontWeight = FontWeight(600), fontSize = 15.sp, lineHeight = 22.sp)

    /** «Сегодня, 10:00 · 42 мин». Manrope 500 · 13/18 */
    val caption = TextStyle(fontFamily = Manrope, fontWeight = FontWeight(500), fontSize = 13.sp, lineHeight = 18.sp)

    /** «Забыли пароль?». Manrope 600 · 13/18 */
    val captionStrong = TextStyle(fontFamily = Manrope, fontWeight = FontWeight(600), fontSize = 13.sp, lineHeight = 18.sp)

    /** «НЕДАВНИЕ ВСТРЕЧИ» — писать текст ЗАГЛАВНЫМИ. Manrope 700 · 12/16 · ls 1.2 */
    val label = TextStyle(fontFamily = Manrope, fontWeight = FontWeight(700), fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = ls(1.2, 12))

    /** Текст кнопок. Manrope 700 · 15/20 */
    val button = TextStyle(fontFamily = Manrope, fontWeight = FontWeight(700), fontSize = 15.sp, lineHeight = 20.sp)

    /** Подписи вкладок. Manrope 600 · 11/14 */
    val tab = TextStyle(fontFamily = Manrope, fontWeight = FontWeight(600), fontSize = 11.sp, lineHeight = 14.sp)

    /** Теги «Готово», «03:40 · Задача». Manrope 600 · 12/16 */
    val tag = TextStyle(fontFamily = Manrope, fontWeight = FontWeight(600), fontSize = 12.sp, lineHeight = 16.sp)
}

/** Стили Material 3 сопоставлены со стилями макета — старые экраны и стандартные компоненты берут их отсюда. */
val ProtokolTypography = Typography(
    displayLarge = ProtokolType.display,
    displayMedium = ProtokolType.display.copy(fontSize = 44.sp, lineHeight = 52.sp),
    displaySmall = ProtokolType.title.copy(fontSize = 36.sp, lineHeight = 44.sp),
    headlineLarge = ProtokolType.title,
    headlineMedium = ProtokolType.title.copy(fontSize = 28.sp, lineHeight = 36.sp),
    headlineSmall = ProtokolType.titleS,
    titleLarge = ProtokolType.heading,
    titleMedium = ProtokolType.subheading,
    titleSmall = ProtokolType.bodyStrong,
    bodyLarge = ProtokolType.body,
    bodyMedium = ProtokolType.body.copy(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = ProtokolType.caption,
    labelLarge = ProtokolType.button,
    labelMedium = ProtokolType.captionStrong,
    labelSmall = ProtokolType.tab,
)
