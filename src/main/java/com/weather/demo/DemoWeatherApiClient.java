package com.weather.demo;

import com.weather.api.WeatherApiClient;
import com.weather.exceptions.CityNotFoundException;
import com.weather.exceptions.WeatherApiException;
import com.weather.model.City;
import com.weather.model.DailyForecast;
import com.weather.model.WeatherData;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/** Локальный API-эмулятор для проверки JavaFX без интернета и API-ключа. */
public class DemoWeatherApiClient implements WeatherApiClient {
    private final List<City> cities = List.of(
            new City("Рига", "LV", 56.9496, 24.1052),
            new City("Москва", "RU", 55.7558, 37.6173),
            new City("Санкт-Петербург", "RU", 59.9343, 30.3351),
            new City("Лондон", "GB", 51.5072, -0.1276),
            new City("Берлин", "DE", 52.5200, 13.4050),
            new City("Токио", "JP", 35.6762, 139.6503),
            new City("Нью-Йорк", "US", 40.7128, -74.0060)
    );

    @Override
    public List<City> searchCities(String query) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        String normalized = query.trim().toLowerCase(Locale.ROOT);
        return cities.stream()
                .filter(city -> city.toString().toLowerCase(Locale.ROOT).contains(normalized))
                .limit(5)
                .toList();
    }

    @Override
    public WeatherData getCurrentWeather(City city)
            throws WeatherApiException, CityNotFoundException {
        if (city == null) {
            throw new CityNotFoundException("Город не выбран");
        }
        WeatherData data = new WeatherData();
        data.setTemperature(8.0);
        data.setFeelsLike(5.5);
        data.setTempMin(4.0);
        data.setTempMax(10.0);
        data.setHumidity(68);
        data.setPressure(1015);
        data.setWindSpeed(3.6);
        data.setWindDirectionDeg(245);
        data.setCloudsPercent(40);
        data.setPrecipitationMm(0.0);
        data.setIconCode("02d");
        data.setDescription("переменная облачность (демо)");
        return data;
    }

    @Override
    public List<DailyForecast> getForecast(City city)
            throws WeatherApiException, CityNotFoundException {
        if (city == null) {
            throw new CityNotFoundException("Город не выбран");
        }
        LocalDate today = LocalDate.now();
        return List.of(
                new DailyForecast(today.plusDays(1), 9.0, "Небольшая облачность", "02d"),
                new DailyForecast(today.plusDays(2), 7.0, "Небольшой дождь", "10d"),
                new DailyForecast(today.plusDays(3), 11.0, "Ясно", "01d"),
                new DailyForecast(today.plusDays(4), 6.0, "Облачно", "03d")
        );
    }

    @Override
    public String getIconUrl(String iconCode) {
        if (iconCode == null || iconCode.isBlank()) {
            return "";
        }
        return "https://openweathermap.org/img/wn/" + iconCode + "@2x.png";
    }
}
