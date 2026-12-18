package ru.protokol.app.domain.model

/** Язык записи, который уходит на сервер вместе с новой встречей. */
enum class TranscriptionLanguage(val code: String) {
    RU("ru"),
    EN("en"),
    AUTO("auto"),
    ;

    companion object {
        fun of(code: String?): TranscriptionLanguage = entries.firstOrNull { it.code == code } ?: RU
    }
}

/** Формат файла протокола. */
enum class ExportFormat(val query: String, val extension: String, val mimeType: String) {
    DOCX("docx", "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
    PDF("pdf", "pdf", "application/pdf"),
}
