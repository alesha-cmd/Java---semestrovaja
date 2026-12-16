package com.weather.service;

import com.weather.api.WeatherApiClient;
import com.weather.db.CityRepository;
import com.weather.exceptions.CityNotFoundException;
import com.weather.exceptions.DatabaseException;
import com.weather.exceptions.WeatherApiException;
import com.weather.model.City;
import com.weather.model.DailyForecast;
import com.weather.model.WeatherData;
import com.weather.model.WeatherSnapshot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Сервисный слой приложения — «склейка» API погоды и БД.
 *
 * <p>Зависит только от интерфейсов {@link WeatherApiClient} и {@link CityRepository},
 * поэтому не зависит от конкретной реализации API (OpenWeatherMap / MapTiler)
 * и не зависит от конкретной СУБД (H2 / PostgreSQL). При смене СУБД этот класс
 * не меняется — подменяется реализация {@code CityRepository} в {@code WeatherApplication}.
 *
 * <p>Логирование:
 * <ul>
 *   <li>действия пользователя — {@code INFO} (уходит в консоль через logback);</li>
 *   <li>ошибки — {@code ERROR} (уходит в файл через logback);</li>
 *   <li>ожидаемые бизнес-ситуации (город не найден) — {@code WARN}.</li>
 * </ul>
 */
public class WeatherService {

    private static final Logger log = LoggerFactory.getLogger(WeatherService.class);

    private final WeatherApiClient apiClient;
    private final CityRepository cityRepository;

    public WeatherService(WeatherApiClient apiClient, CityRepository cityRepository) {
        this.apiClient = Objects.requireNonNull(apiClient, "apiClient");
        this.cityRepository = Objects.requireNonNull(cityRepository, "cityRepository");
        log.debug("WeatherService инициализирован");
    }

    // ------------------------------------------------------------------
    // 1. Поиск городов (подсказки при вводе в строку поиска)
    // ------------------------------------------------------------------

    /**
     * Поиск городов по строке запроса — подсказки (до 5 штук).
     *
     * @param query то, что ввёл пользователь
     * @return список найденных городов (пустой, если ничего не найдено — это не ошибка)
     */
    public List<City> searchCities(String query) throws WeatherApiException {
        if (query == null || query.isBlank()) {
            log.debug("Пустой запрос поиска — возвращаем пустой список");
            return List.of();
        }
        log.info("Пользователь ищет города: '{}'", query);
        try {
            List<City> cities = apiClient.searchCities(query);
            log.info("Найдено подсказок: {}", cities.size());
            return cities;
        } catch (WeatherApiException e) {
            log.error("Ошибка поиска городов по запросу '{}'", query, e);
            throw e;
        }
    }

    // ------------------------------------------------------------------
    // 2. Загрузка последнего выбранного города (при старте приложения)
    // ------------------------------------------------------------------

    /**
     * Возвращает город, выбранный пользователем в прошлый раз,
     * или {@code Optional.empty()}, если это первый запуск.
     */
    public Optional<City> getLastSelectedCity() throws DatabaseException {
        try {
            Optional<City> city = cityRepository.getLastSelectedCity();
            if (city.isPresent()) {
                log.info("Восстановлен последний выбранный город: {}", city.get());
            } else {
                log.info("Сохранённый город не найден (первый запуск)");
            }
            return city;
        } catch (DatabaseException e) {
            log.error("Ошибка загрузки последнего выбранного города", e);
            throw e;
        }
    }

    // ------------------------------------------------------------------
    // 3. Сохранение выбранного города (в БД)
    // ------------------------------------------------------------------

    /**
     * Сохраняет город в БД как «последний выбранный».
     *
     * <p>Обычно вызывается из {@link #selectAndLoad}, но может использоваться
     * и отдельно — например, если UI хочет сохранить выбор до загрузки прогноза.
     */
    public void selectCity(City city) throws DatabaseException {
        Objects.requireNonNull(city, "city");
        log.info("Пользователь выбрал город: {}", city);
        try {
            cityRepository.saveSelectedCity(city);
        } catch (DatabaseException e) {
            log.error("Ошибка сохранения города '{}' в БД", city, e);
            throw e;
        }
    }

    // ------------------------------------------------------------------
    // 4. Текущая погода (делегирование в API)
    // ------------------------------------------------------------------

    public WeatherData getCurrentWeather(City city)
            throws WeatherApiException, CityNotFoundException {
        Objects.requireNonNull(city, "city");
        log.info("Запрос текущей погоды для города: {}", city);
        try {
            WeatherData data = apiClient.getCurrentWeather(city);
            log.debug("Текущая погода получена: {}", data);
            return data;
        } catch (CityNotFoundException e) {
            // Ожидаемая бизнес-ситуация — не ERROR, а WARN (пользователь ввёл несуществующий город)
            log.warn("Город не найден в API погоды: {}", city);
            throw e;
        } catch (WeatherApiException e) {
            log.error("Ошибка запроса текущей погоды для '{}'", city, e);
            throw e;
        }
    }

    // ------------------------------------------------------------------
    // 5. Прогноз на 4 дня (делегирование в API)
    // ------------------------------------------------------------------

    public List<DailyForecast> getForecast(City city)
            throws WeatherApiException, CityNotFoundException {
        Objects.requireNonNull(city, "city");
        log.info("Запрос прогноза на 4 дня для города: {}", city);
        try {
            List<DailyForecast> forecast = apiClient.getForecast(city);
            log.debug("Прогноз получен, дней: {}", forecast.size());
            return forecast;
        } catch (CityNotFoundException e) {
            log.warn("Город не найден в API погоды (прогноз): {}", city);
            throw e;
        } catch (WeatherApiException e) {
            log.error("Ошибка запроса прогноза для '{}'", city, e);
            throw e;
        }
    }

    // ------------------------------------------------------------------
    // 6. Комбинированный сценарий: выбор города + загрузка + сохранение
    // ------------------------------------------------------------------

    /**
     * Полный сценарий выбора города из подсказок:
     * <ol>
     *   <li>Сначала запрашиваем текущую погоду — это <b>валидирует</b>, что город
     *       существует в API. Если город «битый» — сразу {@link CityNotFoundException},
     *       и в БД ничего не сохраняется (важно: пользователь не увидит
     *       «город не найден», а при следующем запуске не будет попытки
     *       загрузить этот город снова).</li>
     *   <li>Затем запрашиваем прогноз.</li>
     *   <li>Только после успеха обоих запросов сохраняем город в БД.</li>
     * </ol>
     *
     * <p>Такой порядок гарантирует, что в БД попадают только валидные города.
     *
     * @param city выбранный пользователем город
     * @return снимок: город + текущая погода + прогноз
     */
    public WeatherSnapshot selectAndLoad(City city)
            throws WeatherApiException, CityNotFoundException, DatabaseException {
        Objects.requireNonNull(city, "city");
        log.info("Выбор города и загрузка полной сводки: {}", city);

        // 1. Валидация + текущая погода
        WeatherData current = getCurrentWeather(city);

        // 2. Прогноз
        List<DailyForecast> forecast = getForecast(city);

        // 3. Сохранение — только после успеха обоих запросов
        selectCity(city);

        log.info("Сводка погоды для '{}' успешно загружена и сохранена", city);
        return new WeatherSnapshot(city, current, forecast);
    }

    // ------------------------------------------------------------------
    // 7. Восстановление последней сессии (при старте приложения)
    // ------------------------------------------------------------------

    /**
     * Восстанавливает сессию при запуске приложения:
     * <ul>
     *   <li>если в БД есть сохранённый город — запрашивает текущую погоду
     *       и прогноз, возвращает снимок;</li>
     *   <li>если города нет (первый запуск) — возвращает {@code Optional.empty()},
     *       UI показывает приглашение ввести город.</li>
     * </ul>
     *
     * @return снимок для последнего выбранного города или {@code Optional.empty()}
     */
    public Optional<WeatherSnapshot> restoreLastSession()
            throws DatabaseException, WeatherApiException, CityNotFoundException {
        log.info("Восстановление последней сессии...");

        Optional<City> saved = cityRepository.getLastSelectedCity();
        if (saved.isEmpty()) {
            log.info("Сохранённого города нет — ожидание ввода пользователя");
            return Optional.empty();
        }

        City city = saved.get();
        log.info("Найден сохранённый город: {}", city);

        WeatherData current = getCurrentWeather(city);
        List<DailyForecast> forecast = getForecast(city);

        log.info("Сессия восстановлена для города: {}", city);
        return Optional.of(new WeatherSnapshot(city, current, forecast));
    }

    // ------------------------------------------------------------------
    // 8. URL иконки — прокси к API-клиенту
    // ------------------------------------------------------------------

    public String getIconUrl(String iconCode) {
        return apiClient.getIconUrl(iconCode);
    }
}