package ru.protokol.app.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Статус встречи, как его отдаёт сервер (snake_case). */
@Serializable
enum class MeetingStatusDto {
    @SerialName("uploading") UPLOADING,
    @SerialName("uploaded") UPLOADED,
    @SerialName("transcribing") TRANSCRIBING,
    @SerialName("diarizing") DIARIZING,
    @SerialName("summarizing") SUMMARIZING,
    @SerialName("ready") READY,
    @SerialName("failed") FAILED,
}

/** Карточка для списков: без спикеров и итогов. */
@Serializable
data class MeetingCardDto(
    val id: String,
    val title: String,
    val startedAt: String,
    val durationSec: Int,
    val status: MeetingStatusDto,
    val createdAt: String,
)

@Serializable
data class MeetingDto(
    val id: String,
    val title: String,
    val startedAt: String,
    val durationSec: Int,
    val status: MeetingStatusDto,
    val createdAt: String,
    val speakers: List<SpeakerDto> = emptyList(),
    val summary: SummaryDto? = null,
    val marks: List<Long> = emptyList(),
    val error: String? = null,
)

@Serializable
data class MeetingPageDto(
    val items: List<MeetingCardDto>,
    val nextCursor: String? = null,
)

@Serializable
data class CreateMeetingRequest(
    val title: String,
    val startedAt: String,
    val durationSec: Int,
    val marks: List<Long> = emptyList(),
    /** «ru», «en» или «auto». */
    val language: String? = null,
)

@Serializable
data class UpdateMeetingRequest(
    val title: String? = null,
)

/** Ответ на «Остановить обработку»: сколько минут списано за уже распознанную речь. */
@Serializable
data class CancelMeetingResponseDto(val minutesCharged: Int = 0)

@Serializable
data class MeetingStatusResponseDto(
    val meetingId: String,
    val status: MeetingStatusDto,
    val progress: Float,
    val error: String? = null,
    val updatedAt: String? = null,
    /** Обработка не удалась, минуты за встречу вернули на счёт. */
    val minutesRefunded: Boolean = false,
)

@Serializable
data class SpeakerDto(
    val id: String,
    val name: String,
    val colorIndex: Int,
)

@Serializable
data class SummaryDto(
    val overview: String,
    val decisions: List<String>,
    val topics: List<SummaryTopicDto> = emptyList(),
)

@Serializable
data class SummaryTopicDto(
    val title: String,
    val summary: String,
)

@Serializable
data class MeetingDocumentDto(
    val id: String,
    val filename: String,
    val charCount: Int,
    val createdAt: String,
)

@Serializable
data class MeetingDocumentListDto(
    val items: List<MeetingDocumentDto>,
)

@Serializable
data class SegmentDto(
    val id: String,
    val speakerId: String,
    val startMs: Long,
    val endMs: Long,
    val text: String,
)

@Serializable
data class TranscriptDto(
    val meetingId: String,
    val speakers: List<SpeakerDto>,
    val items: List<SegmentDto>,
    val nextCursor: String? = null,
)

@Serializable
data class RenameSpeakerRequest(
    val name: String,
)
