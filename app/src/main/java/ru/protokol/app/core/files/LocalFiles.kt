package ru.protokol.app.core.files

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.protokol.app.domain.model.LocalFile
import java.io.File
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Файлы, выбранные пользователем в системном диалоге. Ссылка `content://` живёт недолго,
 * поэтому файл сразу копируется в память приложения: оттуда его спокойно заберёт фоновая загрузка.
 */
@Singleton
class LocalFiles @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    /** Аудио для импорта — в ту же папку, что и записи с микрофона. */
    suspend fun importAudio(uri: Uri): LocalFile = copy(uri, File(context.filesDir, "recordings"))

    /** Документ к встрече — во временную папку, после отправки на сервер удаляется. */
    suspend fun importDocument(uri: Uri): LocalFile = copy(uri, File(context.cacheDir, "documents"))

    /** Длительность аудио в миллисекундах; null — файл не читается как аудио. */
    suspend fun audioDurationMs(path: String): Long? = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(path)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
        } catch (e: RuntimeException) {
            null
        } finally {
            retriever.release()
        }
    }

    private suspend fun copy(uri: Uri, dir: File): LocalFile = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val name = displayName(uri) ?: "file"
        val mime = resolver.getType(uri) ?: "application/octet-stream"
        dir.mkdirs()
        val ext = name.substringAfterLast('.', "").takeIf { it.isNotBlank() && it.length <= 5 }
        val target = File(dir, "import_${UUID.randomUUID()}" + (ext?.let { ".$it" } ?: ""))
        val input = resolver.openInputStream(uri) ?: throw IOException("Не удалось открыть файл")
        input.use { src -> target.outputStream().use { dst -> src.copyTo(dst) } }
        LocalFile(path = target.absolutePath, displayName = name, mimeType = mime)
    }

    private fun displayName(uri: Uri): String? =
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
}
