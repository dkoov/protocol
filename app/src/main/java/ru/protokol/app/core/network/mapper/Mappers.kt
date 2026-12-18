package ru.protokol.app.core.network.mapper

import ru.protokol.app.core.network.dto.MeetingCardDto
import ru.protokol.app.core.network.dto.MeetingDocumentDto
import ru.protokol.app.core.network.dto.MeetingDto
import ru.protokol.app.core.network.dto.MeetingStatusDto
import ru.protokol.app.core.network.dto.SegmentDto
import ru.protokol.app.core.network.dto.SpeakerDto
import ru.protokol.app.core.network.dto.SummaryDto
import ru.protokol.app.core.network.dto.TaskDto
import ru.protokol.app.core.network.dto.UserDto
import ru.protokol.app.domain.model.Meeting
import ru.protokol.app.domain.model.MeetingDocument
import ru.protokol.app.domain.model.MeetingStatus
import ru.protokol.app.domain.model.Segment
import ru.protokol.app.domain.model.Speaker
import ru.protokol.app.domain.model.Summary
import ru.protokol.app.domain.model.SummaryTopic
import ru.protokol.app.domain.model.Task
import ru.protokol.app.domain.model.BillingCatalog
import ru.protokol.app.domain.model.Payment
import ru.protokol.app.domain.model.PaymentStatus
import ru.protokol.app.domain.model.Plan
import ru.protokol.app.domain.model.Product
import ru.protokol.app.core.network.dto.PaymentDto
import ru.protokol.app.core.network.dto.ProductDto
import ru.protokol.app.core.network.dto.ProductListDto
import ru.protokol.app.domain.model.User
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * Преобразование DTO сервера в доменные модели и обратно.
 * Сервер работает в UTC, приложение показывает локальное время устройства.
 */

fun MeetingStatusDto.toDomain(): MeetingStatus = when (this) {
    MeetingStatusDto.UPLOADING -> MeetingStatus.UPLOADING
    MeetingStatusDto.UPLOADED -> MeetingStatus.UPLOADED
    MeetingStatusDto.TRANSCRIBING -> MeetingStatus.TRANSCRIBING
    MeetingStatusDto.DIARIZING -> MeetingStatus.DIARIZING
    MeetingStatusDto.SUMMARIZING -> MeetingStatus.SUMMARIZING
    MeetingStatusDto.READY -> MeetingStatus.READY
    MeetingStatusDto.FAILED -> MeetingStatus.FAILED
}

fun UserDto.toDomain(): User = User(
    name = name,
    email = email.orEmpty(),
    minutesUsed = minutesUsed,
    minutesLimit = minutesLimit,
    bonusMinutes = bonusMinutes,
    plan = if (plan == "pro") Plan.PRO else Plan.FREE,
    proUntil = proUntil?.let(::parseLocalDateTime),
)

fun ProductDto.toDomain(): Product = Product(
    id = id,
    isSubscription = kind == "subscription",
    title = title,
    description = description,
    priceRub = priceRub,
    minutes = minutes,
    days = days,
)

fun ProductListDto.toDomain(): BillingCatalog =
    BillingCatalog(products = items.map { it.toDomain() }, isTestMode = provider == "test")

fun PaymentDto.toDomain(): Payment = Payment(
    id = id,
    productId = productId,
    status = when (status) {
        "succeeded" -> PaymentStatus.SUCCEEDED
        "canceled" -> PaymentStatus.CANCELED
        else -> PaymentStatus.PENDING
    },
    confirmationUrl = confirmationUrl,
)

fun SpeakerDto.toDomain(): Speaker = Speaker(id = id, name = name, colorIndex = colorIndex)

fun SummaryDto.toDomain(): Summary = Summary(
    overview = overview,
    decisions = decisions,
    topics = topics.map { SummaryTopic(title = it.title, summary = it.summary) },
)

fun MeetingDocumentDto.toDomain(): MeetingDocument = MeetingDocument(id = id, filename = filename, charCount = charCount)

fun SegmentDto.toDomain(): Segment = Segment(id = id, speakerId = speakerId, startMs = startMs, text = text)

fun MeetingCardDto.toDomain(): Meeting = Meeting(
    id = id,
    title = title,
    startedAt = parseLocalDateTime(startedAt),
    durationSec = durationSec,
    status = status.toDomain(),
)

/** Полная встреча; реплики подгружаются отдельно и передаются через [segments]. */
fun MeetingDto.toDomain(segments: List<Segment> = emptyList()): Meeting = Meeting(
    id = id,
    title = title,
    startedAt = parseLocalDateTime(startedAt),
    durationSec = durationSec,
    status = status.toDomain(),
    speakers = speakers.map { it.toDomain() },
    segments = segments,
    summary = summary?.toDomain(),
    error = error,
)

fun TaskDto.toDomain(): Task = Task(
    id = id,
    meetingId = meetingId,
    meetingTitle = meetingTitle,
    title = title,
    assignee = assignee.orEmpty(),
    dueDate = dueDate?.let(LocalDate::parse),
    isDone = isDone,
)

// ---------------------------------------------------------------- дата и время

/** `2026-11-17T10:00:00Z` → локальное время устройства. */
fun parseLocalDateTime(iso: String, zone: ZoneId = ZoneId.systemDefault()): LocalDateTime =
    Instant.parse(normalizeIso(iso)).atZone(zone).toLocalDateTime()

/** Локальное время → ISO 8601 в UTC для отправки на сервер. */
fun LocalDateTime.toIsoUtc(zone: ZoneId = ZoneId.systemDefault()): String =
    atZone(zone).withZoneSameInstant(ZoneOffset.UTC).format(DateTimeFormatter.ISO_INSTANT)

fun LocalDate.toIsoDate(): String = format(DateTimeFormatter.ISO_LOCAL_DATE)

/** `Instant.parse` не принимает `+00:00` на старых API — приводим к `Z`. */
private fun normalizeIso(iso: String): String =
    if (iso.endsWith("+00:00")) iso.removeSuffix("+00:00") + "Z" else iso
