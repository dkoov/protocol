package ru.protokol.app.data.fake

import ru.protokol.app.domain.model.Meeting
import ru.protokol.app.domain.model.MeetingStatus
import ru.protokol.app.domain.model.Segment
import ru.protokol.app.domain.model.Speaker
import ru.protokol.app.domain.model.Summary
import ru.protokol.app.domain.model.SummaryTopic
import ru.protokol.app.domain.model.Task
import ru.protokol.app.domain.model.User
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Демо-данные до появления сервера. Даты считаются относительно «сейчас», чтобы группировка выглядела живой. */
internal object FakeData {

    private val today: LocalDate get() = LocalDate.now()

    private fun at(daysAgo: Long, hour: Int, minute: Int = 0): LocalDateTime =
        LocalDateTime.of(today.minusDays(daysAgo), LocalTime.of(hour, minute))

    private val anna = Speaker(id = "s1", name = "Анна", colorIndex = 0)
    private val oleg = Speaker(id = "s2", name = "Олег", colorIndex = 1)
    private val maria = Speaker(id = "s3", name = "Мария", colorIndex = 3)
    private val speaker4 = Speaker(id = "s4", name = "Спикер 4", colorIndex = 4)

    val user = User(
        name = "Анна Смирнова",
        email = "anna.smirnova@example.ru",
        minutesUsed = 126,
        minutesLimit = 300,
    )

    fun meetings(): List<Meeting> = listOf(
        Meeting(
            id = "m1",
            title = "Планёрка отдела продаж",
            startedAt = at(daysAgo = 0, hour = 10),
            durationSec = 32 * 60 + 14,
            status = MeetingStatus.READY,
            speakers = listOf(anna, oleg, maria),
            segments = salesSegments,
            summary = Summary(
                overview = "Обсудили воронку за прошлую неделю: конверсия из встречи в КП выросла до 38%, " +
                    "но «Альфа» и «Вектор» затягивают ответ. Решили ускорить подготовку КП и " +
                    "до пятницы провести повторные звонки по зависшим сделкам.",
                decisions = listOf(
                    "КП для «Альфы» отправляем до четверга, без согласования скидки свыше 10%",
                    "Повторные звонки по зависшим сделкам — до пятницы",
                    "Еженедельный отчёт по воронке переносим на понедельник, 9:30",
                ),
                topics = listOf(
                    SummaryTopic("Воронка за неделю", "Двенадцать встреч, КП отправлено по пяти, конверсия выросла до 38%."),
                    SummaryTopic(
                        "Сделка с «Альфой»",
                        "Клиент просит скидку 15%. Больше 10% без согласования с финансами давать нельзя, " +
                            "Олег отправит обновлённое КП до четверга.",
                    ),
                    SummaryTopic("Зависшие сделки", "«Вектор» молчит вторую неделю — Мария обзвонит до пятницы."),
                ),
            ),
        ),
        Meeting(
            id = "m2",
            title = "Интервью с кандидатом на аналитика",
            startedAt = at(daysAgo = 0, hour = 13, minute = 30),
            durationSec = 47 * 60,
            status = MeetingStatus.TRANSCRIBING,
        ),
        Meeting(
            id = "m3",
            title = "Созвон с подрядчиком",
            startedAt = at(daysAgo = 1, hour = 15),
            durationSec = 24 * 60 + 40,
            status = MeetingStatus.READY,
            speakers = listOf(oleg, maria, speaker4),
            segments = contractorSegments,
            summary = Summary(
                overview = "Подрядчик подтвердил сдачу первого этапа интеграции к 25-му числу. " +
                    "Остались вопросы по доступам к тестовому стенду и формату актов.",
                decisions = listOf(
                    "Доступы к стенду выдаём до среды",
                    "Акты подписываем через ЭДО, без бумажных оригиналов",
                ),
            ),
        ),
        Meeting(
            id = "m4",
            title = "Синк с маркетингом",
            startedAt = at(daysAgo = 3, hour = 11),
            durationSec = 18 * 60,
            status = MeetingStatus.FAILED,
        ),
        Meeting(
            id = "m5",
            title = "Ретро спринта 47",
            startedAt = at(daysAgo = 9, hour = 16),
            durationSec = 58 * 60 + 5,
            status = MeetingStatus.READY,
            speakers = listOf(anna, oleg, maria),
            segments = retroSegments,
            summary = Summary(
                overview = "Спринт закрыт на 85%: не успели миграцию отчётов. Хорошо сработали парные ревью, " +
                    "мешали срочные запросы от продаж посреди спринта.",
                decisions = listOf(
                    "Срочные запросы — только через дежурного",
                    "Миграцию отчётов переносим в спринт 48 первым приоритетом",
                ),
            ),
        ),
    )

    fun tasks(): List<Task> = listOf(
        Task("t1", "m1", "Планёрка отдела продаж", "Подготовить КП для «Альфы»", "Олег", today.plusDays(1), false),
        Task("t2", "m1", "Планёрка отдела продаж", "Обзвонить зависшие сделки по «Вектору»", "Мария", today.plusDays(2), false),
        Task("t3", "m1", "Планёрка отдела продаж", "Обновить шаблон отчёта по воронке", "Анна", today.plusDays(4), false),
        Task("t4", "m3", "Созвон с подрядчиком", "Выдать подрядчику доступы к тестовому стенду", "Олег", today.minusDays(1), false),
        Task("t5", "m3", "Созвон с подрядчиком", "Настроить обмен актами через ЭДО", "Мария", today.plusDays(6), false),
        Task("t6", "m5", "Ретро спринта 47", "Назначить дежурного на спринт 48", "Анна", today.minusDays(7), true),
        Task("t7", "m5", "Ретро спринта 47", "Расписать план миграции отчётов", "Олег", today.minusDays(5), true),
    )

    /** Контент, которым «наполняется» только что записанная встреча после фейковой обработки. */
    fun processedContent(): Triple<List<Speaker>, List<Segment>, Summary> = Triple(
        listOf(anna, oleg),
        listOf(
            Segment("n1", "s1", 0, "Давайте быстро пройдёмся по статусу и решим, что делаем до конца недели."),
            Segment("n2", "s2", 9_000, "По моей части всё по плану, жду только финальные цифры от бухгалтерии."),
            Segment("n3", "s1", 21_000, "Хорошо, тогда фиксируем: цифры до среды, отчёт — в четверг."),
        ),
        Summary(
            overview = "Короткий статус: работы идут по плану, блокер — цифры от бухгалтерии.",
            decisions = listOf("Отчёт отправляем в четверг после получения цифр"),
            topics = listOf(
                SummaryTopic("Статус работ", "По плану, ждём финальные цифры от бухгалтерии."),
                SummaryTopic("Отчёт", "Цифры — до среды, отчёт уходит в четверг."),
            ),
        ),
    )

    private val salesSegments = listOf(
        Segment("a1", "s1", 0, "Коллеги, доброе утро. Начнём с воронки за прошлую неделю."),
        Segment("a2", "s2", 6_000, "Встреч было двенадцать, КП отправили по пяти. Конверсия выросла до тридцати восьми процентов."),
        Segment("a3", "s1", 19_000, "Отлично. Что по «Альфе»? Они обещали ответ ещё в среду."),
        Segment("a4", "s2", 25_000, "Ждут обновлённое КП. Просят скидку пятнадцать процентов, я пока не соглашался."),
        Segment("a5", "s3", 38_000, "Больше десяти без согласования с финансами давать нельзя, предлагаю так и написать."),
        Segment("a6", "s1", 47_000, "Согласна. Олег, сможешь подготовить КП до четверга?"),
        Segment("a7", "s2", 52_000, "Да, сделаю."),
        Segment("a8", "s3", 55_000, "По «Вектору» тишина вторую неделю. Я их обзвоню до пятницы."),
        Segment("a9", "s1", 63_000, "Хорошо. И давайте отчёт по воронке переносить на понедельник, на девять тридцать."),
    )

    private val contractorSegments = listOf(
        Segment("c1", "s2", 0, "Добрый день! Хотели уточнить сроки по первому этапу интеграции."),
        Segment("c2", "s4", 5_000, "Добрый. Первый этап сдаём к двадцать пятому, если получим доступы к стенду."),
        Segment("c3", "s2", 14_000, "Доступы выдадим до среды. Что ещё блокирует?"),
        Segment("c4", "s4", 20_000, "Формат актов. Нам удобнее через ЭДО."),
        Segment("c5", "s3", 26_000, "Нам тоже. Тогда без бумажных оригиналов, я настрою обмен."),
    )

    private val retroSegments = listOf(
        Segment("r1", "s1", 0, "Начинаем ретро спринта сорок семь. Сначала — что прошло хорошо."),
        Segment("r2", "s3", 7_000, "Парные ревью. Багов на стенде стало заметно меньше."),
        Segment("r3", "s2", 15_000, "А мешали срочные запросы от продаж посреди спринта, из-за них не успели миграцию."),
        Segment("r4", "s1", 26_000, "Предлагаю пускать срочное только через дежурного."),
        Segment("r5", "s3", 33_000, "Поддерживаю. И миграцию — первым приоритетом в сорок восьмом."),
    )
}
