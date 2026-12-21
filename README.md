# Такси журнал

Учёт поездок такси, вариант 28. Солиев Данила Денисович, 24ИТ17.

Водитель открывает смену, записывает поездки и расходы, сверяет показания одометра и выгружает сводку. Программа работает офлайн. Kotlin, Jetpack Compose, ViewModel, Coroutines, Room и SQLite. Android 8.0 и выше.

[Скачать APK](https://github.com/Danila24IT17/TaxiJournal/releases/download/v1.0/TaxiJournal-1.0.apk) · [Итоговый отчёт](<Итоговый отчёт — Солиев.pdf>) · [Задания 01–08](docs/) · [Тест-кейсы](docs/07_Тест-кейсы_Солиев.xlsx)

[Макеты Figma](https://www.figma.com/design/nzGyjOwDQdx22M76TsOnO5/Taxi-Journal?node-id=1-1291) · [Интерактивный прототип](https://www.figma.com/proto/nzGyjOwDQdx22M76TsOnO5/Taxi-Journal?page-id=1%3A1289&node-id=1-1291&starting-point-node-id=1%3A1291&scaling=min-zoom)

## Проверки

В [протоколах](Протоколы_07/) собраны результаты 66 успешных запусков. На JVM выполнен 21 тест, на Android 8 и 14 — по 13 проверок базы и 9 сценариев интерфейса. Отдельный тест на Android 14 измеряет время поиска и открытия статистики на 5 000 поездках.

## Сборка и запуск

Открыть корень репозитория в Android Studio с установленным Android SDK 37. Выбрать встроенную JDK, выполнить Gradle Sync и запустить app. Для установки без сборки открыть TaxiJournal-1.0.apk на смартфоне.

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
.\gradlew.bat connectedDebugAndroidTest
.\gradlew.bat taxiCoverage
```

Используйте тестовое устройство. Перед каждым UI-тестом очищается база отладочного пакета ru.soliev.taxi.testing. Релиз использует отдельное хранилище ru.soliev.taxi. Для подписания собственного релиза задайте TAXI_KEY (путь к хранилищу с ключом taxi) и TAXI_PASSWORD (пароль ключа и хранилища), затем выполните assembleRelease. Закрытый ключ в комплект не входит.

## Данные

```mermaid
erDiagram
    Shift ||--o{ Ride : "поездки"
    Shift o|--o{ Expense : "расходы"
    expense_type ||--o{ Expense : "тип"
    Shift {
        int id PK
        string started_at
        int start_odometer
        int end_odometer
        string ended_at
        string status
        string note
    }
    Ride {
        int id PK
        int shift_id FK
        float amount
        float distance_km
        string ride_at
        string note
    }
    expense_type {
        int id PK
        string name UK
    }
    Expense {
        int id PK
        int expense_type_id FK
        int shift_id FK
        float amount
        string spent_at
        string note
    }
    Car {
        string plate PK
        string brand
        string model
    }
```

Удаление смены удаляет её поездки. Расходы остаются без смены. Используемую категорию удалить нельзя. Автомобили хранятся отдельно. Экспорт CSV содержит сводку, восстановление из CSV не предусмотрено.

## Экраны

<img src="screens/home.png" width="200" alt="Смена"> <img src="screens/ride.png" width="200" alt="Поездка"> <img src="screens/costs.png" width="200" alt="Расходы"> <img src="screens/stats.png" width="200" alt="Статистика">

