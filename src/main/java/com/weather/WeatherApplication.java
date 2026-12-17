package com.weather;

import com.weather.api.OpenWeatherApiClient;
import com.weather.api.WeatherApiClient;
import com.weather.config.AppConfig;
import com.weather.db.CityRepository;
import com.weather.db.DatabaseManager;
import com.weather.db.PostgresCityRepository;
import com.weather.demo.DemoWeatherApiClient;
import com.weather.demo.InMemoryCityRepository;
import com.weather.exceptions.ConfigurationException;
import com.weather.exceptions.DatabaseException;
import com.weather.model.City;
import com.weather.service.WeatherService;
import com.weather.ui.AlertHelper;
import com.weather.ui.MainController;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URL;

/** Запускает JavaFX и собирает зависимости приложения. */
public class WeatherApplication extends Application {
    private static final Logger log = LoggerFactory.getLogger(WeatherApplication.class);
    private MainController mainController;

    @Override
    public void start(Stage stage) {
        try {
            WeatherService weatherService = createWeatherService();
            URL fxml = getClass().getResource("/fxml/main-view.fxml");
            if (fxml == null) {
                throw new IllegalStateException("Не найден файл /fxml/main-view.fxml");
            }

            FXMLLoader loader = new FXMLLoader(fxml);
            Parent root = loader.load();
            mainController = loader.getController();
            mainController.setWeatherService(weatherService);

            URL css = getClass().getResource("/css/weather.css");
            if (css != null) {
                root.getStylesheets().add(css.toExternalForm());
            }

            Scene scene = new Scene(root, 850, 720);
            stage.setTitle("Погода");
            stage.setMinWidth(680);
            stage.setMinHeight(600);
            stage.setScene(scene);
            stage.setOnCloseRequest(event -> shutdown());
            stage.show();

            mainController.restoreLastSession();
            log.info("JavaFX-приложение запущено");
        } catch (Exception e) {
            log.error("Не удалось запустить приложение", e);
            AlertHelper.showFatalError("Не удалось запустить приложение", buildStartupMessage(e));
            shutdown();
            Platform.exit();
        }
    }

    /**
     * Создаёт сервис погоды в зависимости от выбранного режима.
     *
     * DEMO — тестовые данные, без API и БД.
     * API — настоящий OpenWeatherMap и временное хранилище в памяти.
     * LIVE — настоящий OpenWeatherMap и PostgreSQL.
     */
    private WeatherService createWeatherService()
            throws ConfigurationException, DatabaseException {

        String mode = System.getenv().getOrDefault("WEATHER_MODE", "demo");

        City initialCity = new City("Рига", "LV", 56.9496, 24.1052);

        // Демонстрационный режим
        if ("demo".equalsIgnoreCase(mode)) {
            log.info("Запуск в DEMO-режиме");

            return new WeatherService(
                    new DemoWeatherApiClient(),
                    new InMemoryCityRepository(initialCity)
            );
        }

        // Настоящий API
        AppConfig config = new AppConfig();
        WeatherApiClient apiClient = new OpenWeatherApiClient(config);

        // Настоящий API, но без PostgreSQL
        if ("api".equalsIgnoreCase(mode)) {
            log.info("Запуск в API-режиме: OpenWeatherMap + InMemoryRepository");

            return new WeatherService(
                    apiClient,
                    new InMemoryCityRepository(initialCity)
            );
        }

        // Настоящий API и PostgreSQL
        if ("live".equalsIgnoreCase(mode)) {
            log.info("Запуск в LIVE-режиме: OpenWeatherMap + PostgreSQL");

            DatabaseManager databaseManager = new DatabaseManager(config);
            databaseManager.initSchemaIfNeeded();

            CityRepository cityRepository =
                    new PostgresCityRepository(databaseManager);

            return new WeatherService(apiClient, cityRepository);
        }

        throw new IllegalArgumentException("Неизвестный режим приложения: " + mode);
    }

    private String buildStartupMessage(Exception exception) {
        String message = exception.getMessage();
        if (message == null || message.isBlank()) {
            message = exception.getClass().getSimpleName();
        }
        return message + "\n\nВ демо-режиме приложение не требует PostgreSQL или API-ключа."
                + "\nПодробности находятся в logs/errors.log.";
    }

    private void shutdown() {
        if (mainController != null) {
            mainController.shutdown();
        }
    }

    @Override
    public void stop() {
        shutdown();
    }
}
