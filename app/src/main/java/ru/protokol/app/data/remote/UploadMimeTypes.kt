package ru.protokol.app.data.remote

import java.io.File
import ru.protokol.app.domain.model.LocalFile

/** Сервер определяет формат по расширению или типу; системный тип у Word-файлов бывает пустым. */
internal fun documentMimeType(file: LocalFile): String = when (file.displayName.substringAfterLast('.').lowercase()) {
    "pdf" -> "application/pdf"
    "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    "txt" -> "text/plain"
    "md" -> "text/markdown"
    else -> file.mimeType
}

internal fun audioMimeType(file: File): String = when (file.extension.lowercase()) {
    "ogg", "oga", "opus" -> "audio/ogg"
    "wav" -> "audio/wav"
    "mp3" -> "audio/mpeg"
    "flac" -> "audio/flac"
    "aac" -> "audio/aac"
    "webm" -> "audio/webm"
    "m4a", "mp4" -> "audio/mp4"
    else -> "application/octet-stream" // сервер определит формат по расширению имени
}
