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

/**
 * Качество записи с микрофона. Речь хорошо распознаётся уже на «экономном»,
 * «высокое» нужно, если запись хочется переслушивать.
 */
enum class AudioQuality(val sampleRate: Int, val bitRate: Int, val megabytesPerHour: Int) {
    ECONOMY(16_000, 32_000, 14),
    STANDARD(44_100, 64_000, 29),
    HIGH(48_000, 128_000, 58),
    ;

    companion object {
        fun of(name: String?): AudioQuality = entries.firstOrNull { it.name == name } ?: STANDARD
    }
}

/** Формат файла протокола. */
enum class ExportFormat(val query: String, val extension: String, val mimeType: String) {
    DOCX("docx", "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
    PDF("pdf", "pdf", "application/pdf"),
}
