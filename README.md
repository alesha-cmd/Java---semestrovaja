# Приложение «Погода» 🌤️

Семестровая работа по дисциплине **«Программирование на Java»**.
Клиентское приложение на JavaFX, которое показывает текущую погоду и прогноз
на 4 дня для выбранного города. Данные берутся из OpenWeatherMap API,
выбранный город сохраняется в PostgreSQL и восстанавливается при следующем
запуске.

---

## 👥 Участники команды

| Роль | Участник | Зона ответственности |
|---|---|---|
| Участник 1 | _ФИО_ | JavaFX UI: `MainController`, `CitySearchComponent`, `WeatherDisplayPane`, `ForecastListPane`, `AlertHelper`, `Main`, `WeatherApplication`, `main-view.fxml` |
| Участник 2 | _ФИО_ | Сетевой слой и модели: `OpenWeatherApiClient`, `WeatherApiClient`, `WeatherUrlBuilder`, все DTO (`City`, `WeatherData`, `DailyForecast`, `CurrentWeatherResponse`, `ForecastResponse`, `GeocodingResponse`) |
| Участник 3 | _ФИО_ | Конфигурация, БД, сервисный слой, сборка: `AppConfig`, `DatabaseManager`, `CityRepository`, `PostgresCityRepository`, `WeatherService`, `pom.xml`, `application.properties.example`, `logback.xml`, `sql/schema.sql`, `README.md` |

---

## 📋 Вариант задания

**Вариант 2. Приложение «Погода».**

Требования варианта:
1. JavaFX-клиент, использующий API `openweathermap.org`.
2. Регистрация на сайте и получение API-ключа.
3. Строка поиска города с подсказками (до 5 вариантов) — Geocoding API.
4. Выбранный город сохраняется в БД и восстанавливается при следующем запуске.
5. Для выбранного города отображается текущий прогноз: температура, ощущаемая
   температура, min/max за день, влажность, давление, скорость и направление
   ветра, облачность, осадки, иконка погоды.
6. Под текущим прогнозом — краткий прогноз на 4 последующих дня.
7. Если город не найден — показывается MessageBox.
8. Кастомные классы исключений.
9. Логирование: действия пользователя — в консоль, ошибки — в файл.
10. SLF4J + Logback.

---

## ✨ Что умеет приложение

- 🔍 **Поиск города** — при вводе названия появляются подсказки (до 5 городов).
  Для поиска используется OpenWeatherMap Geocoding API.
- 🌡️ **Текущая погода** — температура, ощущаемая, min/max за день, влажность,
  давление, скорость и направление ветра, облачность, осадки, иконка и
  текстовое описание.
- 📅 **Прогноз на 4 дня** — краткая сводка по каждому дню.
- 💾 **Запоминание города** — выбранный город сохраняется в PostgreSQL;
  при следующем запуске прогноз для него загружается автоматически.
- ⚠️ **Уведомления об ошибках** — если город не найден или сеть недоступна,
  показывается MessageBox.
- 📝 **Логирование** — действия пользователя пишутся в консоль, ошибки — в файл
  `logs/errors.log`.

---

## 🛠 Технологический стек

| Технология | Версия | Назначение |
|---|---|---|
| Java | 17 | Язык разработки |
| JavaFX | 21.0.4 | Графический интерфейс |
| Maven | 3.9+ | Сборка проекта |
| Gson | 2.11.0 | Парсинг JSON от OpenWeatherMap |
| PostgreSQL | 14+ | Хранение выбранного города |
| PostgreSQL JDBC Driver | 42.7.4 | Подключение к БД |
| SLF4J | 2.0.13 | API логирования |
| Logback | 1.5.6 | Реализация логирования |
| OpenWeatherMap API | 2.5 / Geocoding 1.0 | Источник данных о погоде |

---

## 🏗 Архитектура проекта

Проект разделён на слои (файловая декомпозиция и принципы SOLID):

```
weather-app/
├── pom.xml                                    # Maven-конфигурация
├── README.md                                  # Этот файл
├── .gitignore                                 # Исключения для Git
└── src/main/
    ├── java/com/weather/
    │   ├── Main.java                          # Точка входа
    │   ├── WeatherApplication.java            # JavaFX Application
    │   │
    │   ├── ui/                                # Слой представления (JavaFX)
    │   │   ├── MainController.java            # Контроллер главного экрана
    │   │   ├── CitySearchComponent.java       # Строка поиска с подсказками
    │   │   ├── WeatherDisplayPane.java        # Панель текущей погоды
    │   │   ├── ForecastListPane.java          # Панель прогноза на 4 дня
    │   │   └── AlertHelper.java               # Показ MessageBox
    │   │
    │   ├── model/                             # Доменные модели и DTO
    │   │   ├── City.java                      # Город (домен)
    │   │   ├── WeatherData.java               # Текущая погода (домен)
    │   │   ├── DailyForecast.java             # День прогноза (домен)
    │   │   ├── WeatherSnapshot.java           # Снимок: город + погода + прогноз
    │   │   ├── GeocodingResponse.java         # DTO: Geocoding API
    │   │   ├── CurrentWeatherResponse.java    # DTO: /data/2.5/weather
    │   │   └── ForecastResponse.java          # DTO: /data/2.5/forecast
    │   │
    │   ├── api/                               # Сетевой слой
    │   │   ├── WeatherApiClient.java          # Интерфейс API-клиента
    │   │   ├── OpenWeatherApiClient.java      # Реализация (HTTP + Gson)
    │   │   └── WeatherUrlBuilder.java         # Построитель URL-ов
    │   │
    │   ├── db/                                # Слой работы с БД
    │   │   ├── DatabaseManager.java           # Управление соединениями
    │   │   ├── CityRepository.java            # Интерфейс репозитория
    │   │   └── PostgresCityRepository.java    # Реализация для PostgreSQL
    │   │
    │   ├── service/                           # Сервисный слой
    │   │   └── WeatherService.java            # Склейка API + БД + логика
    │   │
    │   ├── config/                            # Конфигурация
    │   │   └── AppConfig.java                 # Чтение application.properties
    │   │
    │   └── exceptions/                        # Кастомные исключения
    │       ├── WeatherApiException.java
    │       ├── CityNotFoundException.java
    │       ├── DatabaseException.java
    │       └── ConfigurationException.java
    │
    └── resources/
        ├── application.properties.example     # Шаблон конфигурации
        ├── logback.xml                        # Настройки логирования
        ├── sql/schema.sql                     # SQL-скрипт создания БД
        └── fxml/main-view.fxml                # Разметка главного экрана
```

**Поток данных:**

```
Пользователь
    ↓
CitySearchComponent / MainController (UI)
    ↓
WeatherService (бизнес-логика)
    ├──→ WeatherApiClient (интерфейс) → OpenWeatherApiClient → OpenWeatherMap API
    └──→ CityRepository (интерфейс)   → PostgresCityRepository → PostgreSQL
```

`WeatherService` зависит только от **интерфейсов**, поэтому смена СУБД (H2 →
PostgreSQL) или API-провайдера не затрагивает сервисный слой и UI.

---

## 🗄 ER-диаграмма базы данных

```mermaid
erDiagram
    CITIES {
        INTEGER id PK "Всегда 1 — хранится только последний выбранный город"
        name VARCHAR(255) "Название города"
        country VARCHAR(10) "Код страны ISO (RU, US, GB...)"
        lat DOUBLE_PRECISION "Широта"
        lon DOUBLE_PRECISION "Долгота"
        updated_at TIMESTAMP "Когда город был выбран последний раз"
    }
```

**Инвариант:** в таблице `cities` всегда не более одной строки (`id = 1`).
При выборе нового города старая запись заменяется атомарным
`INSERT ... ON CONFLICT (id) DO UPDATE`.

---

## ⚙️ Настройка и запуск

### Шаг 1. Требования

- **JDK 17+** (проверить: `java -version`)
- **Maven 3.9+** (проверить: `mvn -version`)
- **PostgreSQL 14+** (локально или в Docker)
- **API-ключ OpenWeatherMap**

### Шаг 2. Получение API-ключа

1. Регистрация на <https://home.openweathermap.org/users/sign_up>.
2. В разделе **API keys** получить ключ: <https://home.openweathermap.org/api_keys>.
3. Скопировать ключ (активируется в течение ~10–60 минут после регистрации).

### Шаг 3. Запуск PostgreSQL

```sql
-- Через psql или pgAdmin:
CREATE DATABASE weatherdb;
```

### Шаг 4. Конфигурация приложения

Заполнить свои данные в файле `src/main/resources/application.properties`:

```properties
# API-ключ OpenWeatherMap
weather.api.key=ВАШ_API_КЛЮЧ_ЗДЕСЬ

# Параметры подключения к PostgreSQL
db.url=jdbc:postgresql://localhost:5432/weatherdb
db.user=postgres
db.password=postgres
```

### Шаг 5. Сборка и запуск

```bash
# Сборка
mvn clean package

# Запуск через Maven + JavaFX plugin
mvn javafx:run
```

При первом запуске `DatabaseManager.initSchemaIfNeeded()` автоматически
создаст таблицу `cities` (скрипт `sql/schema.sql` идемпотентен —
`CREATE TABLE IF NOT EXISTS`).

## 🚀 Как пользоваться

1. Запустить приложение (`mvn javafx:run`).
2. **При первом запуске** экран пустой — ввести название города в строку поиска
   (например, «Москва» или «London»).
3. Появятся **подсказки** (до 5 вариантов). Выбрать нужный город.
4. Приложение:
   - загрузит **текущую погоду** (температура, влажность, ветер, иконка и т.д.);
   - покажет **прогноз на 4 дня** под текущим прогнозом;
   - **сохранит** город в PostgreSQL.
5. **При следующем запуске** прогноз для последнего выбранного города
   загрузится автоматически.
6. Если ввести город, которого нет в базе OpenWeatherMap, — появится
   **MessageBox** «Город не найден».

---

## 📝 Логирование

- **Действия пользователя** (поиск города, выбор, загрузка погоды) — `INFO`,
  выводятся **в консоль**.
- **Ошибки** (сетевые сбои, ошибки БД, ошибки API) — `ERROR`,
  записываются **в файл** `logs/errors.log`.
- **Ожидаемые бизнес-ситуации** (город не найден) — `WARN`, в консоль.

Конфигурация — в `src/main/resources/logback.xml`.

Пример `logback.xml`:

```xml
<configuration>
    <appender name="CONSOLE" class="ch.qos.logback.core.ConsoleAppender">
        <encoder>
            <pattern>%d{HH:mm:ss.SSS} %-5level %logger{36} - %msg%n</pattern>
        </encoder>
    </appender>

    <appender name="FILE" class="ch.qos.logback.core.FileAppender">
        <file>logs/errors.log</file>
        <filter class="ch.qos.logback.classic.filter.ThresholdFilter">
            <level>ERROR</level>
        </filter>
        <encoder>
            <pattern>%d{yyyy-MM-dd HH:mm:ss.SSS} %-5level %logger{36} - %msg%n%ex%n</pattern>
        </encoder>
    </appender>

    <root level="INFO">
        <appender-ref ref="CONSOLE"/>
        <appender-ref ref="FILE"/>
    </root>
</configuration>
```

---

## 🔧 Возможные проблемы и решения

| Проблема | Причина | Решение |
|---|---|---|
| `ConfigurationException: Файл конфигурации 'application.properties' не найден` | Не создан `application.properties` | Выполните шаг 4: скопируйте `.example` → `application.properties` |
| `ConfigurationException: Не задан обязательный параметр 'weather.api.key'` | Пустой API-ключ | Заполните `weather.api.key` в `application.properties` |
| `DatabaseException: Не удалось подключиться к БД` | PostgreSQL не запущен / неверный URL/логин/пароль | Проверьте, что PostgreSQL запущен, база `weatherdb` создана, параметры `db.*` корректны |
| `Не найден драйвер PostgreSQL` | Зависимость не подключена | Убедитесь, что в `pom.xml` есть `org.postgresql:postgresql` |
| OpenWeatherMap возвращает `401 Unauthorized` | API-ключ ещё не активирован | Подождите 10–60 минут после регистрации или перевыпустите ключ |
| OpenWeatherMap возвращает `404` | Город не найден | Проверьте название города — приложение покажет MessageBox |
| Прогноз на 4 дня пустой | OpenWeatherMap `/forecast` отдаёт 5 дней с шагом 3 часа | Убедитесь, что `OpenWeatherApiClient.getForecast` группирует записи по дням (см. код) |
| Подсказки показывают «Moscow», а не «Москва» | Geocoding API возвращает `name` латиницей | Опционально: добавить `local_names.ru` в `GeocodingResponse` (см. раздел «Известные ограничения») |
| Иконка не загружается | Нет доступа к `openweathermap.org` | Проверьте интернет-соединение / прокси |

---

## 📌 Известные ограничения

- **Прогноз на 4 дня** строится из 3-часовых записей OpenWeatherMap:
  для каждого будущего дня берётся замер, ближайший к 12:00, а `min`/`max`
  вычисляются по всем замерам дня.
- **Название города** в подсказках отображается латиницей (`name` из Geocoding
  API). Для русского названия нужно добавить в `GeocodingResponse` поле
  `local_names` и брать `local_names.ru` (см. код в `OpenWeatherApiClient.searchCities`).
- **Давление** показывается в гПа (как отдаёт OpenWeatherMap). Для перевода
  в мм рт. ст. умножьте на `0.750062` в UI.
- **Хранится только последний выбранный город** — история не ведётся. Это
  соответствует п. 4 задания.

---

## 🧪 Тестирование

Юнит-тесты (JUnit 5) находятся в `src/test/java/`.

Пример теста для `AppConfig` (не требует реального API-ключа и БД):

```java
Properties p = new Properties();
p.setProperty("weather.api.key", "test-key");
p.setProperty("db.url", "jdbc:postgresql://localhost:5432/test");
AppConfig cfg = new AppConfig(p);
assertEquals("test-key", cfg.getApiKey());
```

Запуск тестов:

```bash
mvn test
```

---

## 📚 Полезные ссылки

- [OpenWeatherMap Current Weather API](https://openweathermap.org/current)
- [OpenWeatherMap 5 day / 3 hour forecast](https://openweathermap.org/forecast5)
- [OpenWeatherMap Geocoding API](https://openweathermap.org/api/geocoding-api)
- [OpenWeatherMap Weather icons](https://openweathermap.org/weather-conditions)
- [JavaFX Documentation](https://openjfx.io/)
- [PostgreSQL JDBC Driver](https://jdbc.postgresql.org/)
- [SLF4J + Logback](https://logback.qos.ch/)

---

## 📄 Лицензия

Учебный проект. Семестровая работа по дисциплине «Программирование на Java».
