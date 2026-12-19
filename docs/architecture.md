# Как запись становится протоколом

[Приложение](../README.md) · [Контракт API](../openapi.yaml) · [Сервер](https://github.com/dkoov/protocol-backend)

Рассмотрим встречу длиной 70 секунд. На телефоне пользователь завершает запись. Сервер получает файл и начинает обработку. Пока она идёт, приложение показывает прогресс. Когда встреча готова, пользователь открывает итоги и задачи.

```text
Android
  RecordingService → UploadWorker → Retrofit
                                      │ POST /v1/meetings/{meetingId}/audio
                                      ▼
FastAPI ────────────────→ Хранилище аудио и документов
  │
  ├─ локально ──────────→ Фоновый поток ─┐
  └─ в Docker → Redis ──→ RQ worker ─────┤
                                         ▼
                             Обработка встречи
                             ├─ Демо по таймеру
                             └─ OpenRouter
                                         │
                                         ▼
Android ← FastAPI ← SQLAlchemy ← SQLite или PostgreSQL
```

## 1. Запись и загрузка

[RecorderViewModel](../app/src/main/java/ru/protokol/app/feature/recorder/RecorderViewModel.kt) обрабатывает действия пользователя. [RecordingService](../app/src/main/java/ru/protokol/app/service/RecordingService.kt) продолжает запись в фоне. После завершения [UploadWorker](../app/src/main/java/ru/protokol/app/worker/UploadWorker.kt) вызывает репозиторий для загрузки звука.

[RemoteMeetingRepository](../app/src/main/java/ru/protokol/app/data/remote/RemoteMeetingRepository.kt) связывает приложение с [API Retrofit](../app/src/main/java/ru/protokol/app/core/network/ProtokolApi.kt). В автономном режиме его заменяет [FakeMeetingRepository](../app/src/main/java/ru/protokol/app/data/fake/FakeMeetingRepository.kt). В этом случае все следующие серверные шаги пропускаются.

## 2. Сервер и очередь

К запросам из контракта добавляется префикс `/v1`.

| Запрос | Что происходит |
| --- | --- |
| `POST /meetings` | Создаётся встреча. Длительность округляется вверх до целой минуты. За 70 секунд сначала списываются две минуты. |
| `POST /meetings/{meetingId}/audio` | Сервис сохраняет аудио и передаёт идентификатор встречи в очередь. |
| `GET /meetings/{meetingId}/status` | Приложение получает этап, прогресс и сведения об ошибке. |
| `POST /meetings/{meetingId}/cancel` | Сервер пересчитывает минуты и удаляет незавершённую встречу. |
| `GET /meetings/{meetingId}/transcript` | Приложение получает реплики с отметками времени. |
| `GET /meetings/{meetingId}/tasks` | Приложение загружает поручения по этой встрече. |

[Маршруты встреч](https://github.com/dkoov/protocol-backend/blob/main/app/api/meetings.py) принимают запросы. [Очередь](https://github.com/dkoov/protocol-backend/blob/main/app/services/queue.py) определяет, где выполнить задачу. В локальном режиме запускается поток внутри API. В Docker через Redis задачу получает отдельный процесс RQ. На телефоне WorkManager отвечает за загрузку файла, на сервере RQ — за его обработку.

## 3. Распознавание и итоги

[Обработчик](https://github.com/dkoov/protocol-backend/blob/main/app/services/processing.py) выбирает режим. При `fake` он подставляет демонстрационные реплики. При `openrouter` сервер делит запись на фрагменты, отправляет их на распознавание, сопоставляет говорящих и формирует итоги.

В `app/services/ai/transcript_parser.py` время внутри фрагмента переводится в миллисекунды от начала встречи. Если фрагмент начинается на 60-й секунде, а реплика звучит через 2 секунды, её начало в протоколе — 62 000 мс. Этот расчёт проверяет `tests/test_transcript_parser.py`.

[Экран обработки](../app/src/main/java/ru/protokol/app/feature/processing/ProcessingViewModel.kt) следит за статусом. [Экран встречи](../app/src/main/java/ru/protokol/app/feature/meetingdetails/MeetingDetailsViewModel.kt) показывает результат. Пользователь может уточнить имена, отредактировать задачи и запросить экспорт.

## 4. Что произойдёт при отмене или сбое

Если остановить распознавание на 25% записи длиной 70 секунд, сервер учтёт 17 полных секунд и оставит списанной одну минуту. Обработчик заметит удаление встречи при следующем обновлении прогресса. На этапе подготовки итогов речь уже распознана полностью, поэтому останутся списанными обе минуты.

При сбое первичной обработки сервер возвращает списанные минуты. Месячные минуты можно вернуть в том же расчётном периоде. Примеры есть в [тестах отмены](https://github.com/dkoov/protocol-backend/blob/main/tests/test_cancel.py) и [тестах возврата](https://github.com/dkoov/protocol-backend/blob/main/tests/test_profile_and_refund.py).
