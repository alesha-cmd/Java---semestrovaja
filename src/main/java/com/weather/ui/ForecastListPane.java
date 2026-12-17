package com.weather.ui;

import com.weather.model.DailyForecast;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/** Формирует краткий список прогноза на следующие дни. */
public class ForecastListPane {
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.forLanguageTag("ru-RU"));

    private final ListView<DailyForecast> forecastList;
    private final Function<String, String> iconUrlProvider;

    public ForecastListPane(ListView<DailyForecast> forecastList,
                            Function<String, String> iconUrlProvider) {
        this.forecastList = forecastList;
        this.iconUrlProvider = iconUrlProvider;
        forecastList.setCellFactory(list -> new ForecastCell());
    }

    public void display(List<DailyForecast> forecast) {
        forecastList.getItems().setAll(forecast == null ? List.of() : forecast);
    }

    private final class ForecastCell extends ListCell<DailyForecast> {
        private final HBox root = new HBox(14);
        private final ImageView icon = new ImageView();
        private final VBox descriptions = new VBox(4);
        private final Label dateLabel = new Label();
        private final Label descriptionLabel = new Label();
        private final Label temperatureLabel = new Label();

        private ForecastCell() {
            root.setAlignment(Pos.CENTER_LEFT);
            root.setPadding(new Insets(7, 10, 7, 10));
            icon.setFitWidth(48);
            icon.setFitHeight(48);
            icon.setPreserveRatio(true);
            dateLabel.getStyleClass().add("forecast-date");
            descriptionLabel.getStyleClass().add("forecast-description");
            descriptions.getChildren().addAll(dateLabel, descriptionLabel);
            HBox.setHgrow(descriptions, Priority.ALWAYS);
            temperatureLabel.getStyleClass().add("forecast-temperature");
            root.getChildren().addAll(icon, descriptions, temperatureLabel);
        }

        @Override
        protected void updateItem(DailyForecast item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                setGraphic(null);
                setText(null);
                return;
            }

            String date = item.getDate() == null ? "" : DATE_FORMAT.format(item.getDate());
            if (!date.isEmpty()) {
                date = date.substring(0, 1).toUpperCase(Locale.forLanguageTag("ru-RU")) + date.substring(1);
            }
            dateLabel.setText(date);
            descriptionLabel.setText(item.getDescription() == null ? "" : item.getDescription());
            temperatureLabel.setText(String.format(Locale.forLanguageTag("ru-RU"), "%.1f °C", item.getTemperature()));

            String url = item.getIconCode() == null ? null : iconUrlProvider.apply(item.getIconCode());
            icon.setImage(url == null || url.isBlank() ? null : new Image(url, true));
            setGraphic(root);
            setText(null);
        }
    }
}
