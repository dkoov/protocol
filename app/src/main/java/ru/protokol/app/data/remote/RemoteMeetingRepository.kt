package ru.protokol.app.data.remote

import android.content.Context
import androidx.room.withTransaction
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import ru.protokol.app.core.database.MeetingDao
import ru.protokol.app.core.datastore.UserPreferencesDataSource
import ru.protokol.app.core.database.MeetingEntity
import ru.protokol.app.core.database.ProtokolDatabase
import ru.protokol.app.core.network.ApiException
import ru.protokol.app.core.network.ProtokolApi
import ru.protokol.app.core.network.dto.CreateMeetingRequest
import ru.protokol.app.core.network.dto.MeetingCardDto
import ru.protokol.app.core.network.dto.RenameSpeakerRequest
import ru.protokol.app.core.network.dto.UpdateMeetingRequest
import ru.protokol.app.core.network.mapper.parseLocalDateTime
import ru.protokol.app.core.network.mapper.toDomain
import ru.protokol.app.core.network.mapper.toIsoUtc
import ru.protokol.app.core.network.runApi
import ru.protokol.app.domain.model.ExportFormat
import ru.protokol.app.domain.model.LocalFile
import ru.protokol.app.domain.model.Meeting
import ru.protokol.app.domain.model.MeetingDocument
import ru.protokol.app.domain.model.MeetingStatus
import ru.protokol.app.domain.model.ProcessingProgress
import ru.protokol.app.domain.model.Segment
import ru.protokol.app.domain.repository.MeetingRepository
import java.io.File
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

private const val PAGE_SIZE = 200
private const val TRANSCRIPT_PAGE_SIZE = 1000
private const val POLL_INTERVAL_MS = 2_000L

/**
 * Встречи с сервера. Карточки кэшируются в Room (архив работает без сети),
 * подробности встречи — итоги, спикеры, реплики — держатся в памяти.
 */
@Singleton
class RemoteMeetingRepository @Inject constructor(
    private val api: ProtokolApi,
    private val db: ProtokolDatabase,
    private val dao: MeetingDao,
    private val prefs: UserPreferencesDataSource,
    @ApplicationContext private val context: Context,
) : MeetingRepository {

    /** Полные встречи, которые уже открывали: id → встреча с итогами и репликами. */
    private val details = MutableStateFlow<Map<String, Meeting>>(emptyMap())

    /** Документы встреч: id встречи → список. */
    private val documents = MutableStateFlow<Map<String, List<MeetingDocument>>>(emptyMap())

    override fun observeMeetings(): Flow<List<Meeting>> = channelFlow {
        launch { refreshMeetings() }
        dao.observeAll().collect { list -> send(list.map { it.toDomain() }) }
    }

    override fun observeMeeting(id: String): Flow<Meeting?> = channelFlow {
        launch { loadDetails(id) }
        combine(dao.observeById(id), details.map { it[id] }) { entity, full ->
            when {
                full != null && entity != null -> full.copy(status = MeetingStatus.valueOf(entity.status))
                full != null -> full
                else -> entity?.toDomain()
            }
        }.collect { send(it) }
    }

    override suspend fun refreshMeetings(): Result<Unit> = runApi {
        val cards = mutableListOf<MeetingCardDto>()
        var cursor: String? = null
        do {
            val page = api.getMeetings(cursor = cursor, limit = PAGE_SIZE)
            cards += page.items
            cursor = page.nextCursor
        } while (cursor != null)

        db.withTransaction {
            // Путь к ещё не загруженному файлу знает только телефон — сохраняем его при обновлении.
            val localPaths = dao.getAll().associate { it.id to it.localAudioPath }
            dao.upsertAll(cards.map { it.toEntity(localPaths[it.id]) })
            dao.deleteAllExcept(cards.map { it.id })
        }
    }

    override suspend fun createMeeting(
        title: String,
        startedAt: LocalDateTime,
        durationSec: Int,
        marks: List<Long>,
        audioPath: String?,
    ): Result<String> = runApi {
        val dto = api.createMeeting(
            CreateMeetingRequest(
                title = title,
                startedAt = startedAt.toIsoUtc(),
                durationSec = durationSec,
                marks = marks,
                language = prefs.transcriptionLanguage.first().code,
            ),
        )
        dao.upsert(
            MeetingEntity(
                id = dto.id,
                title = dto.title,
                startedAtEpochMs = parseLocalDateTime(dto.startedAt).toEpochMs(),
                durationSec = dto.durationSec,
                status = dto.status.toDomain().name,
                localAudioPath = audioPath,
            ),
        )
        dto.id
    }

    override suspend fun uploadAudio(id: String): Result<Unit> {
        val entity = dao.getById(id) ?: return Result.success(Unit) // встречу удалили — грузить нечего
        val path = entity.localAudioPath ?: return Result.success(Unit) // уже загружено
        val file = File(path)
        if (!file.exists()) {
            dao.updateLocalAudioPath(id, null)
            return Result.failure(IllegalStateException("Файл записи не найден: $path"))
        }
        val part = MultipartBody.Part.createFormData(
            name = "file",
            filename = file.name,
            body = file.asRequestBody(mimeTypeOf(file).toMediaType()),
        )
        val result = runApi { api.uploadAudio(id, part) }
        val uploaded = result.isSuccess ||
            (result.exceptionOrNull() as? ApiException)?.code == "audio_already_uploaded"
        if (!uploaded) return result.map { }

        result.getOrNull()?.let { dao.updateStatus(id, it.status.toDomain().name) }
        dao.updateLocalAudioPath(id, null)
        file.delete()
        return Result.success(Unit)
    }

    override fun observeProcessing(id: String): Flow<ProcessingProgress> = flow {
        while (true) {
            val response = runApi { api.getMeetingStatus(id) }.getOrNull()
            if (response != null) {
                val status = response.status.toDomain()
                dao.updateStatus(id, status.name)
                emit(ProcessingProgress(status, response.progress, response.error, response.minutesRefunded))
                if (status == MeetingStatus.READY) {
                    loadDetails(id)
                    return@flow
                }
                if (status == MeetingStatus.FAILED) return@flow
            }
            // Нет связи — просто пробуем снова: обработка на сервере идёт независимо от нас.
            delay(POLL_INTERVAL_MS)
        }
    }

    override suspend fun renameSpeaker(meetingId: String, speakerId: String, newName: String): Result<Unit> =
        runApi { api.renameSpeaker(meetingId, speakerId, RenameSpeakerRequest(newName)) }.map { speaker ->
            details.update { map ->
                val meeting = map[meetingId] ?: return@update map
                val speakers = meeting.speakers.map { if (it.id == speaker.id) speaker.toDomain() else it }
                map + (meetingId to meeting.copy(speakers = speakers))
            }
        }

    override suspend fun renameMeeting(meetingId: String, title: String): Result<Unit> =
        runApi { api.updateMeeting(meetingId, UpdateMeetingRequest(title = title)) }.map { dto ->
            dao.getById(meetingId)?.let { dao.upsert(it.copy(title = dto.title)) }
            details.update { map -> map[meetingId]?.let { map + (meetingId to it.copy(title = dto.title)) } ?: map }
        }

    override suspend fun fetchProcessing(id: String): Result<ProcessingProgress> =
        runApi { api.getMeetingStatus(id) }.map { response ->
            val status = response.status.toDomain()
            dao.updateStatus(id, status.name)
            if (status == MeetingStatus.READY) loadDetails(id)
            ProcessingProgress(status, response.progress, response.error, response.minutesRefunded)
        }

    override fun observeDocuments(meetingId: String): Flow<List<MeetingDocument>> = channelFlow {
        launch {
            runApi { api.getDocuments(meetingId) }
                .onSuccess { page -> documents.update { it + (meetingId to page.items.map { d -> d.toDomain() }) } }
        }
        documents.map { it[meetingId].orEmpty() }.collect { send(it) }
    }

    override suspend fun addDocument(meetingId: String, file: LocalFile): Result<Unit> {
        val local = File(file.path)
        val part = MultipartBody.Part.createFormData(
            name = "file",
            filename = file.displayName,
            body = local.asRequestBody(documentMimeType(file).toMediaType()),
        )
        return runApi { api.uploadDocument(meetingId, part) }
            .map { dto -> documents.update { it + (meetingId to it[meetingId].orEmpty() + dto.toDomain()) } }
            .also { local.delete() }
    }

    override suspend fun deleteDocument(meetingId: String, documentId: String): Result<Unit> =
        runApi { api.deleteDocument(meetingId, documentId) }.map {
            documents.update { map -> map + (meetingId to map[meetingId].orEmpty().filterNot { it.id == documentId }) }
        }

    override suspend fun exportProtocol(
        meetingId: String,
        format: ExportFormat,
        withTranscript: Boolean,
    ): Result<LocalFile> = runApi {
        val title = details.value[meetingId]?.title ?: dao.getById(meetingId)?.title ?: "Протокол"
        val name = title.replace(Regex("""[\\/:*?"<>|\s]+"""), " ").trim().take(80).ifEmpty { "Протокол" } +
            "." + format.extension
        api.exportMeeting(meetingId, format.query, withTranscript, ZoneId.systemDefault().id).use { body ->
            withContext(Dispatchers.IO) {
                val dir = File(context.cacheDir, "exports").apply { mkdirs() }
                dir.listFiles()?.forEach { it.delete() } // прошлые выгрузки не копим
                val file = File(dir, name)
                body.byteStream().use { input -> file.outputStream().use { input.copyTo(it) } }
                LocalFile(path = file.absolutePath, displayName = name, mimeType = format.mimeType)
            }
        }
    }

    override suspend fun resummarize(meetingId: String): Result<Unit> =
        runApi { api.resummarize(meetingId) }.map { response ->
            dao.updateStatus(meetingId, response.status.toDomain().name)
        }

    override suspend fun deleteMeeting(meetingId: String): Result<Unit> = runApi {
        api.deleteMeeting(meetingId)
    }.recoverCatching { e ->
        // Встречи уже нет на сервере — всё равно убираем её с телефона.
        if ((e as? ApiException)?.isNotFound != true) throw e
    }.onSuccess { removeLocal(meetingId) }

    /** Убирает встречу с телефона: запись, строку в базе и кэш. */
    private suspend fun removeLocal(meetingId: String) {
        dao.getById(meetingId)?.localAudioPath?.let { File(it).delete() }
        dao.delete(meetingId)
        details.update { it - meetingId }
        documents.update { it - meetingId }
    }

    override suspend fun cancelProcessing(meetingId: String): Result<Int> = runApi {
        api.cancelProcessing(meetingId).minutesCharged
    }.recoverCatching { e ->
        // Встречи уже нет на сервере — списывать нечего, просто убираем её с телефона.
        if ((e as? ApiException)?.isNotFound != true) throw e
        0
    }.onSuccess { removeLocal(meetingId) }

    override suspend fun clearLocal() {
        details.value = emptyMap()
        documents.value = emptyMap()
        dao.getAll().mapNotNull { it.localAudioPath }.forEach { File(it).delete() }
        dao.deleteAll()
    }

    /** Подгружает встречу целиком; расшифровку — только когда она готова. */
    private suspend fun loadDetails(id: String) {
        runApi {
            val dto = api.getMeeting(id)
            val status = dto.status.toDomain()
            val segments = if (status == MeetingStatus.READY) loadTranscript(id) else emptyList()
            dao.getById(id)?.let { dao.upsert(it.copy(title = dto.title, status = status.name)) }
            details.update { it + (id to dto.toDomain(segments)) }
        }
    }

    private suspend fun loadTranscript(id: String): List<Segment> {
        val segments = mutableListOf<Segment>()
        var cursor: String? = null
        do {
            val page = api.getTranscript(id, cursor = cursor, limit = TRANSCRIPT_PAGE_SIZE)
            segments += page.items.map { it.toDomain() }
            cursor = page.nextCursor
        } while (cursor != null)
        return segments
    }
}

private fun MeetingCardDto.toEntity(localAudioPath: String?) = MeetingEntity(
    id = id,
    title = title,
    startedAtEpochMs = parseLocalDateTime(startedAt).toEpochMs(),
    durationSec = durationSec,
    status = status.toDomain().name,
    localAudioPath = localAudioPath,
)

private fun MeetingEntity.toDomain() = Meeting(
    id = id,
    title = title,
    startedAt = LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(startedAtEpochMs), ZoneId.systemDefault()),
    durationSec = durationSec,
    status = MeetingStatus.valueOf(status),
)

private fun LocalDateTime.toEpochMs(): Long = atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

/** Сервер определяет формат по расширению или типу; системный тип у Word-файлов бывает пустым. */
private fun documentMimeType(file: LocalFile): String = when (file.displayName.substringAfterLast('.').lowercase()) {
    "pdf" -> "application/pdf"
    "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    "txt" -> "text/plain"
    "md" -> "text/markdown"
    else -> file.mimeType
}

private fun mimeTypeOf(file: File): String = when (file.extension.lowercase()) {
    "ogg", "oga", "opus" -> "audio/ogg"
    "wav" -> "audio/wav"
    "mp3" -> "audio/mpeg"
    "flac" -> "audio/flac"
    "aac" -> "audio/aac"
    "webm" -> "audio/webm"
    "m4a", "mp4" -> "audio/mp4"
    else -> "application/octet-stream" // сервер определит формат по расширению имени
}
