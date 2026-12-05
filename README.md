# Протокол

Android-приложение для записи рабочих совещаний: расшифровка по спикерам, резюме, решения и задачи.

Сейчас это каркас: все экраны работают на тестовых данных, сервер в разработке.

## Стек

Kotlin, Jetpack Compose, Material 3, Hilt, Navigation Compose, Room, Retrofit.

## Запуск

Нужен Android SDK (платформа android-37), путь к нему указывается в `local.properties`.

```bash
./gradlew assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`
