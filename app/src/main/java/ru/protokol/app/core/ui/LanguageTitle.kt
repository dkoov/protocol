package ru.protokol.app.core.ui

import androidx.annotation.StringRes
import ru.protokol.app.R
import ru.protokol.app.domain.model.TranscriptionLanguage

@StringRes
internal fun languageTitle(language: TranscriptionLanguage): Int = when (language) {
    TranscriptionLanguage.RU -> R.string.language_ru
    TranscriptionLanguage.EN -> R.string.language_en
    TranscriptionLanguage.AUTO -> R.string.language_auto
}
