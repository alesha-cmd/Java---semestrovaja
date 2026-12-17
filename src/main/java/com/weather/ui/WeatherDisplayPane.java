package com.weather.ui;

import com.weather.model.WeatherData;
import com.weather.model.WeatherSnapshot;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

import java.util.Locale;

/** Отображает текущую погоду в элементах главного окна. */
public class WeatherDisplayPane {
    private final Label cityTitleLabel;
    private final Label descriptionLabel;
    private final ImageView weatherIconView;
    private final Label tempLabel;
    private final Label feelsLikeLabel;
    private final Label minMaxLabel;
    private final Label humidityPressureLabel;
    private final Label windLabel;
    private final Label cloudsPrecipLabel;

    public WeatherDisplayPane(
            Label cityTitleLabel,
            Label descriptionLabel,
            ImageView weatherIconView,
            Label tempLabel,
            Label feelsLikeLabel,
            Label minMaxLabel,
            Label humidityPressureLabel,
            Label windLabel,
            Label cloudsPrecipLabel) {
        this.cityTitleLabel = cityTitleLabel;
        this.descriptionLabel = descriptionLabel;
        this.weatherIconView = weatherIconView;
        this.tempLabel = tempLabel;
        this.feelsLikeLabel = feelsLikeLabel;
        this.minMaxLabel = minMaxLabel;
        this.humidityPressureLabel = humidityPressureLabel;
        this.windLabel = windLabel;
        this.cloudsPrecipLabel = cloudsPrecipLabel;
    }

    public void display(WeatherSnapshot snapshot, String iconUrl) {
        WeatherData weather = snapshot.current();

        cityTitleLabel.setText(snapshot.city().toString());
        descriptionLabel.setText(capitalize(weather.getDescription()));
        tempLabel.setText(formatTemperature(weather.getTemperature()));
        feelsLikeLabel.setText("Ощущается как " + formatTemperature(weather.getFeelsLike()));
        minMaxLabel.setText("Мин.: " + formatTemperature(weather.getTempMin())
                + "   Макс.: " + formatTemperature(weather.getTempMax()));
        humidityPressureLabel.setText("Влажность: " + weather.getHumidity() + "%"
                + "   Давление: " + weather.getPressure() + " гПа");
        windLabel.setText("Ветер: " + String.format(Locale.forLanguageTag("ru-RU"), "%.1f м/с", weather.getWindSpeed())
                + " (" + windDirection(weather.getWindDirectionDeg()) + ")");
        cloudsPrecipLabel.setText("Облачность: " + weather.getCloudsPercent() + "%"
                + "   Осадки: " + String.format(Locale.forLanguageTag("ru-RU"), "%.1f мм", weather.getPrecipitationMm()));

        if (iconUrl != null && !iconUrl.isBlank()) {
            weatherIconView.setImage(new Image(iconUrl, true));
        } else {
            weatherIconView.setImage(null);
        }
    }

    private String formatTemperature(double value) {
        return String.format(Locale.forLanguageTag("ru-RU"), "%.1f °C", value);
    }

    private String capitalize(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return value.substring(0, 1).toUpperCase(Locale.forLanguageTag("ru-RU"))
                + value.substring(1);
    }

    private String windDirection(int degrees) {
        String[] directions = {"С", "ССВ", "СВ", "ВСВ", "В", "ВЮВ", "ЮВ", "ЮЮВ",
                "Ю", "ЮЮЗ", "ЮЗ", "ЗЮЗ", "З", "ЗСЗ", "СЗ", "ССЗ"};
        int index = (int) Math.round((degrees % 360) / 22.5) % 16;
        return directions[index];
    }
}
