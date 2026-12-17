package com.weather.ui;

import com.weather.model.City;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.util.Duration;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

/**
 * Настраивает поле поиска города и список подсказок.
 * HTTP-запрос выполняется в фоновом потоке, а не в JavaFX Application Thread.
 */
public class CitySearchComponent {
    @FunctionalInterface
    public interface SearchAction {
        List<City> search(String query) throws Exception;
    }

    private final TextField searchField;
    private final ListView<City> suggestionsList;
    private final ExecutorService executor;
    private final SearchAction searchAction;
    private final Consumer<City> citySelected;
    private final Consumer<Exception> errorHandler;
    private final Consumer<String> notFoundHandler;
    private final PauseTransition debounce = new PauseTransition(Duration.millis(350));
    private final AtomicLong requestSequence = new AtomicLong();

    private final javafx.beans.value.ChangeListener<String> textListener;
    private boolean closed;

    public CitySearchComponent(
            TextField searchField,
            ListView<City> suggestionsList,
            ExecutorService executor,
            SearchAction searchAction,
            Consumer<City> citySelected,
            Consumer<Exception> errorHandler,
            Consumer<String> notFoundHandler) {
        this.searchField = Objects.requireNonNull(searchField);
        this.suggestionsList = Objects.requireNonNull(suggestionsList);
        this.executor = Objects.requireNonNull(executor);
        this.searchAction = Objects.requireNonNull(searchAction);
        this.citySelected = Objects.requireNonNull(citySelected);
        this.errorHandler = Objects.requireNonNull(errorHandler);
        this.notFoundHandler = Objects.requireNonNull(notFoundHandler);

        suggestionsList.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(City city, boolean empty) {
                super.updateItem(city, empty);
                setText(empty || city == null ? null : city.toString());
            }
        });

        textListener = (observable, oldValue, newValue) -> scheduleSearch(newValue);
        searchField.textProperty().addListener(textListener);

        debounce.setOnFinished(event -> search(searchField.getText().trim(), false));

        suggestionsList.setOnMouseClicked(event -> {
            if (event.getClickCount() >= 1) {
                chooseSelectedCity();
            }
        });
        suggestionsList.setOnKeyPressed(event -> {
            if (event.getCode() == javafx.scene.input.KeyCode.ENTER) {
                chooseSelectedCity();
            } else if (event.getCode() == javafx.scene.input.KeyCode.ESCAPE) {
                hideSuggestions();
                searchField.requestFocus();
            }
        });
        searchField.setOnAction(event -> {
            String query = searchField.getText() == null ? "" : searchField.getText().trim();
            if (query.length() < 2) {
                return;
            }

            if (!suggestionsList.getItems().isEmpty()) {
                if (suggestionsList.getSelectionModel().getSelectedItem() == null) {
                    suggestionsList.getSelectionModel().selectFirst();
                }
                chooseSelectedCity();
            } else {
                debounce.stop();
                search(query, true);
            }
        });
    }

    private void scheduleSearch(String value) {
        debounce.stop();
        requestSequence.incrementAndGet();
        String query = value == null ? "" : value.trim();
        suggestionsList.getItems().clear();
        hideSuggestions();

        if (query.length() < 2) {
            return;
        }

        debounce.playFromStart();
    }

    private void search(String query, boolean alertIfEmpty) {
        if (closed || query.length() < 2) {
            return;
        }

        long requestId = requestSequence.get();
        executor.execute(() -> {
            try {
                List<City> result = searchAction.search(query);
                List<City> limited = result == null ? List.of() : result.stream().limit(5).toList();

                Platform.runLater(() -> {
                    if (closed || requestId != requestSequence.get()
                            || !query.equals(searchField.getText().trim())) {
                        return;
                    }
                    suggestionsList.getItems().setAll(limited);
                    suggestionsList.setVisible(!limited.isEmpty());
                    suggestionsList.setManaged(!limited.isEmpty());
                    if (limited.isEmpty() && alertIfEmpty) {
                        notFoundHandler.accept(query);
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    if (!closed && requestId == requestSequence.get()) {
                        hideSuggestions();
                        errorHandler.accept(e);
                    }
                });
            }
        });
    }

    private void chooseSelectedCity() {
        City city = suggestionsList.getSelectionModel().getSelectedItem();
        if (city != null) {
            debounce.stop();
            hideSuggestions();
            citySelected.accept(city);
        }
    }

    public void hideSuggestions() {
        suggestionsList.setVisible(false);
        suggestionsList.setManaged(false);
    }

    public void clear() {
        searchField.clear();
        suggestionsList.getItems().clear();
        hideSuggestions();
    }

    public void close() {
        closed = true;
        debounce.stop();
        searchField.textProperty().removeListener(textListener);
        searchField.setOnAction(null);
        suggestionsList.setOnMouseClicked(null);
        suggestionsList.setOnKeyPressed(null);
    }
}
