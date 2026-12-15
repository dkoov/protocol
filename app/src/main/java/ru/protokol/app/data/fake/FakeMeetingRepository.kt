package ru.protokol.app.data.fake

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import ru.protokol.app.domain.model.Meeting
import ru.protokol.app.domain.model.MeetingStatus
import ru.protokol.app.domain.model.ProcessingProgress
import ru.protokol.app.domain.repository.MeetingRepository
import java.io.File
import java.time.LocalDateTime
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

private const val STEPS_PER_STAGE = 10
private const val STEP_MS = 140L

/**
 * Демо-режим без сервера (`-PfakeBackend=true`): встречи в памяти, обработка имитируется таймером.
 * Нужен для превью, для показа без сети и как запасной вариант на защите.
 */
@Singleton
class FakeMeetingRepository @Inject constructor() : MeetingRepository {

    private val meetings = MutableStateFlow(FakeData.meetings())

    override fun observeMeetings(): Flow<List<Meeting>> =
        meetings.asStateFlow().map { list -> list.sortedByDescending { it.startedAt } }

    override fun observeMeeting(id: String): Flow<Meeting?> =
        meetings.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun refreshMeetings(): Result<Unit> = Result.success(Unit)

    override suspend fun createMeeting(
        title: String,
        startedAt: LocalDateTime,
        durationSec: Int,
        marks: List<Long>,
        audioPath: String?,
    ): Result<String> {
        val id = UUID.randomUUID().toString()
        meetings.update {
            it + Meeting(id = id, title = title, startedAt = startedAt, durationSec = durationSec, status = MeetingStatus.UPLOADING)
        }
        audioPath?.let { File(it).delete() } // в демо-режиме файл никуда не отправляется
        return Result.success(id)
    }

    override suspend fun uploadAudio(id: String): Result<Unit> {
        setStatus(id, MeetingStatus.UPLOADED)
        return Result.success(Unit)
    }

    override fun observeProcessing(id: String): Flow<ProcessingProgress> = flow {
        val stages = listOf(
            MeetingStatus.UPLOADED,
            MeetingStatus.TRANSCRIBING,
            MeetingStatus.DIARIZING,
            MeetingStatus.SUMMARIZING,
        )
        for (status in stages) {
            setStatus(id, status)
            repeat(STEPS_PER_STAGE) { step ->
                emit(ProcessingProgress(status, step.toFloat() / STEPS_PER_STAGE))
                delay(STEP_MS)
            }
        }
        setStatus(id, MeetingStatus.READY)
        emit(ProcessingProgress(MeetingStatus.READY, 1f))
    }

    override suspend fun renameSpeaker(meetingId: String, speakerId: String, newName: String): Result<Unit> {
        meetings.update { list ->
            list.map { meeting ->
                if (meeting.id != meetingId) return@map meeting
                meeting.copy(speakers = meeting.speakers.map { if (it.id == speakerId) it.copy(name = newName) else it })
            }
        }
        return Result.success(Unit)
    }

    override suspend fun clearLocal() = Unit

    private fun setStatus(id: String, status: MeetingStatus) {
        meetings.update { list ->
            list.map { meeting ->
                if (meeting.id != id) return@map meeting
                if (status == MeetingStatus.READY && meeting.summary == null) {
                    val (speakers, segments, summary) = FakeData.processedContent()
                    meeting.copy(status = status, speakers = speakers, segments = segments, summary = summary)
                } else {
                    meeting.copy(status = status)
                }
            }
        }
    }
}
