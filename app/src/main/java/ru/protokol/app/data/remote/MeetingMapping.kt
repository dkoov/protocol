package ru.protokol.app.data.remote

import java.time.LocalDateTime
import java.time.ZoneId
import ru.protokol.app.core.database.MeetingEntity
import ru.protokol.app.core.network.dto.MeetingCardDto
import ru.protokol.app.core.network.mapper.parseLocalDateTime
import ru.protokol.app.core.network.mapper.toDomain
import ru.protokol.app.domain.model.Meeting
import ru.protokol.app.domain.model.MeetingStatus

internal fun MeetingCardDto.toEntity(localAudioPath: String?) = MeetingEntity(
    id = id,
    title = title,
    startedAtEpochMs = parseLocalDateTime(startedAt).toEpochMs(),
    durationSec = durationSec,
    status = status.toDomain().name,
    localAudioPath = localAudioPath,
)

internal fun MeetingEntity.toDomain() = Meeting(
    id = id,
    title = title,
    startedAt = LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(startedAtEpochMs), ZoneId.systemDefault()),
    durationSec = durationSec,
    status = MeetingStatus.valueOf(status),
)

internal fun LocalDateTime.toEpochMs(): Long = atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
