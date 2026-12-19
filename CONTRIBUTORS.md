# Вклад участников

[Android](https://github.com/dkoov/protocol) и [сервер](https://github.com/dkoov/protocol-backend) находятся в разных репозиториях. Ссылки ниже ведут на изменения и обсуждения в каждом из них.

## Timofey Prohorovskiy · [@dkoov](https://github.com/dkoov)

- Описал [контракт API в Android-репозитории](https://github.com/dkoov/protocol/pull/2). На сервере подготовил [модели и миграции](https://github.com/dkoov/protocol-backend/pull/1), [регистрацию и вход](https://github.com/dkoov/protocol-backend/pull/2).
- Реализовал [загрузку записей и задачи](https://github.com/dkoov/protocol-backend/pull/3), [обработку аудио и документов](https://github.com/dkoov/protocol-backend/pull/4), [экспорт протокола и вход через Яндекс](https://github.com/dkoov/protocol-backend/pull/5).
- Добавил [редактирование профиля и возврат минут](https://github.com/dkoov/protocol-backend/pull/7), [остановку обработки](https://github.com/dkoov/protocol-backend/pull/8). Вынес [разбор расшифровки и представления админки](https://github.com/dkoov/protocol-backend/pull/9) в отдельные файлы.
- В Android исправил [очистку исполнителя задачи](https://github.com/dkoov/protocol/pull/17) и добавил проверки на сохранение срока.

## Milena P · [@MilaChou](https://github.com/MilaChou)

- Подключила [сетевой слой Android](https://github.com/dkoov/protocol/pull/1), [вход и запись звука](https://github.com/dkoov/protocol/pull/3), [загрузку файлов и уведомления](https://github.com/dkoov/protocol/pull/4).
- Реализовала [настройки и отправку протокола](https://github.com/dkoov/protocol/pull/7), [экран тарифов](https://github.com/dkoov/protocol/pull/8), [удаление встреч и фильтр задач](https://github.com/dkoov/protocol/pull/11). Подготовила [общие компоненты интерфейса и нижнее меню](https://github.com/dkoov/protocol/pull/12).
- Обновила [вход и профиль](https://github.com/dkoov/protocol/pull/13), [экраны встречи и записи](https://github.com/dkoov/protocol/pull/14), добавила [редактирование задач и отмену обработки](https://github.com/dkoov/protocol/pull/15). Разделила [экраны на компоненты и добавила тесты](https://github.com/dkoov/protocol/pull/16).
- На сервере добавила [панель администратора и юридические страницы](https://github.com/dkoov/protocol-backend/pull/6).

## Как работали вместе

Сначала согласовали поля запросов и ответов в OpenAPI. Изменения делали в отдельных ветках, а перед слиянием проверяли код друг друга. Например, у остановки обработки есть две части. [Милена проверила пересчёт минут на сервере](https://github.com/dkoov/protocol-backend/pull/8#pullrequestreview-6418485564), а [Тимофей проверил изменения экранов Android](https://github.com/dkoov/protocol/pull/15#pullrequestreview-6423264114).

При проверке редактирования задач обнаружили, что после очистки исполнителя возвращалось старое имя. Исправление прошло [ревью Милены](https://github.com/dkoov/protocol/pull/17#pullrequestreview-6423688283).
