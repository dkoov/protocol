package ru.protokol.app.data.fake

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import ru.protokol.app.domain.model.Meeting
import ru.protokol.app.domain.model.MeetingStatus
import ru.protokol.app.domain.repository.MeetingRepository
import java.time.LocalDateTime
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** Хранит встречи в памяти. TODO: заменить на реализацию Room + Retrofit. */
@Singleton
class FakeMeetingRepository @Inject constructor() : MeetingRepository {

    private val meetings = MutableStateFlow(FakeData.meetings())

    override fun observeMeetings(): Flow<List<Meeting>> =
        meetings.asStateFlow().map { list -> list.sortedByDescending { it.startedAt } }

    override fun observeMeeting(id: String): Flow<Meeting?> =
        meetings.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun createMeeting(title: String, durationSec: Int): String {
        val id = UUID.randomUUID().toString()
        val meeting = Meeting(
            id = id,
            title = title,
            startedAt = LocalDateTime.now().minusSeconds(durationSec.toLong()),
            durationSec = durationSec,
            status = MeetingStatus.UPLOADED,
        )
        meetings.update { it + meeting }
        return id
    }

    override suspend fun updateStatus(id: String, status: MeetingStatus) {
        meetings.update { list ->
            list.map { meeting ->
                if (meeting.id != id) return@map meeting
                if (status == MeetingStatus.READY && meeting.summary == null) {
                    // Фейковая «обработка»: наполняем встречу демо-контентом.
                    val (speakers, segments, summary) = FakeData.processedContent()
                    meeting.copy(status = status, speakers = speakers, segments = segments, summary = summary)
                } else {
                    meeting.copy(status = status)
                }
            }
        }
    }

    override suspend fun renameSpeaker(meetingId: String, speakerId: String, newName: String) {
        meetings.update { list ->
            list.map { meeting ->
                if (meeting.id != meetingId) {
                    meeting
                } else {
                    meeting.copy(
                        speakers = meeting.speakers.map { if (it.id == speakerId) it.copy(name = newName) else it },
                    )
                }
            }
        }
    }
}
