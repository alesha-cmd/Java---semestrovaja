package com.weather.ui;

import com.weather.exceptions.CityNotFoundException;
import com.weather.exceptions.DatabaseException;
import com.weather.exceptions.WeatherApiException;
import com.weather.model.City;
import com.weather.model.WeatherSnapshot;
import com.weather.service.WeatherService;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/** Главный контроллер: связывает FXML с WeatherService и UI-компонентами. */
public class MainController {
    private static final Logger log = LoggerFactory.getLogger(MainController.class);

    @FXML private TextField citySearchField;
    @FXML private ListView<City> suggestionsList;
    @FXML private VBox weatherBox;
    @FXML private Label cityTitleLabel;
    @FXML private Label descriptionLabel;
    @FXML private ImageView weatherIconView;
    @FXML private Label tempLabel;
    @FXML private Label feelsLikeLabel;
    @FXML private Label minMaxLabel;
    @FXML private Label humidityPressureLabel;
    @FXML private Label windLabel;
    @FXML private Label cloudsPrecipLabel;
    @FXML private ListView<com.weather.model.DailyForecast> forecastList;
    @FXML private Label statusLabel;
    @FXML private ProgressIndicator loadingIndicator;
    @FXML private Button clearSearchButton;

    private final ExecutorService executor = Executors.newFixedThreadPool(3, runnable -> {
        Thread thread = new Thread(runnable, "weather-worker");
        thread.setDaemon(true);
        return thread;
    });

    private WeatherService weatherService;
    private CitySearchComponent citySearchComponent;
    private WeatherDisplayPane weatherDisplayPane;
    private ForecastListPane forecastListPane;
    private boolean shutdown;

    @FXML
    private void initialize() {
        weatherDisplayPane = new WeatherDisplayPane(
                cityTitleLabel,
                descriptionLabel,
                weatherIconView,
                tempLabel,
                feelsLikeLabel,
                minMaxLabel,
                humidityPressureLabel,
                windLabel,
                cloudsPrecipLabel
        );
        hideWeather();
        setLoading(false);
        setStatus("Введите название города для поиска");
    }

    /** Вызывается из WeatherApplication сразу после загрузки FXML. */
    public void setWeatherService(WeatherService weatherService) {
        this.weatherService = weatherService;

        citySearchComponent = new CitySearchComponent(
                citySearchField,
                suggestionsList,
                executor,
                query -> this.weatherService.searchCities(query),
                this::loadSelectedCity,
                this::handleSearchError,
                query -> AlertHelper.showWarning("Город не найден",
                        "По запросу «" + query + "» города не найдены.")
        );

        forecastListPane = new ForecastListPane(
                forecastList,
                this.weatherService::getIconUrl
        );
    }

    /** Восстанавливает последнюю выбранную погоду при запуске. */
    public void restoreLastSession() {
        if (weatherService == null) {
            return;
        }

        setStatus("Загружаем последний выбранный город...");
        setLoading(true);
        runInBackground(
                weatherService::restoreLastSession,
                result -> {
                    setLoading(false);
                    if (result.isPresent()) {
                        showWeather(result.get());
                        setStatus("Последний выбранный город загружен");
                    } else {
                        setStatus("Выберите город с помощью строки поиска");
                    }
                },
                error -> {
                    setLoading(false);
                    setStatus("Не удалось восстановить предыдущую сессию");
                    AlertHelper.showError("Ошибка загрузки", userMessage(error));
                }
        );
    }

    private void loadSelectedCity(City city) {
        setLoading(true);
        setStatus("Загружаем погоду для " + city + "...");

        runInBackground(
                () -> weatherService.selectAndLoad(city),
                snapshot -> {
                    setLoading(false);
                    showWeather(snapshot);
                    setStatus("Погода обновлена");
                },
                error -> {
                    setLoading(false);
                    setStatus("Не удалось загрузить погоду");
                    handleWeatherError(error);
                }
        );
    }

    private void showWeather(WeatherSnapshot snapshot) {
        String iconUrl = weatherService.getIconUrl(snapshot.current().getIconCode());
        weatherDisplayPane.display(snapshot, iconUrl);
        forecastListPane.display(snapshot.forecast());
        weatherBox.setVisible(true);
        weatherBox.setManaged(true);
    }

    @FXML
    private void onClearSearch() {
        if (citySearchComponent != null) {
            citySearchComponent.clear();
        } else {
            citySearchField.clear();
        }
        citySearchField.requestFocus();
    }

    private <T> void runInBackground(
            Callable<T> operation,
            Consumer<T> onSuccess,
            Consumer<Exception> onError) {
        executor.execute(() -> {
            try {
                T result = operation.call();
                Platform.runLater(() -> {
                    if (!shutdown) {
                        onSuccess.accept(result);
                    }
                });
            } catch (Exception e) {
                log.error("Ошибка фоновой операции", e);
                Platform.runLater(() -> {
                    if (!shutdown) {
                        onError.accept(e);
                    }
                });
            }
        });
    }

    private void handleSearchError(Exception error) {
        log.error("Ошибка поиска города", error);
        setStatus("Ошибка поиска городов");
        AlertHelper.showError("Ошибка поиска", userMessage(error));
    }

    private void handleWeatherError(Exception error) {
        if (error instanceof CityNotFoundException) {
            AlertHelper.showWarning("Город не найден", error.getMessage());
        } else if (error instanceof WeatherApiException) {
            AlertHelper.showError("Ошибка сервиса погоды", userMessage(error));
        } else if (error instanceof DatabaseException) {
            AlertHelper.showError("Ошибка базы данных", userMessage(error));
        } else {
            AlertHelper.showError("Ошибка", userMessage(error));
        }
    }

    private String userMessage(Exception error) {
        String message = error.getMessage();
        return message == null || message.isBlank()
                ? "Произошла непредвиденная ошибка. Подробности находятся в logs/errors.log."
                : message;
    }

    private void hideWeather() {
        weatherBox.setVisible(false);
        weatherBox.setManaged(false);
    }

    private void setLoading(boolean loading) {
        loadingIndicator.setVisible(loading);
        loadingIndicator.setManaged(loading);
        citySearchField.setDisable(loading);
        clearSearchButton.setDisable(loading);
    }

    private void setStatus(String message) {
        statusLabel.setText(message);
    }

    public void shutdown() {
        shutdown = true;
        if (citySearchComponent != null) {
            citySearchComponent.close();
        }
        executor.shutdownNow();
    }
}
