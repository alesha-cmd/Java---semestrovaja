package com.weather.api;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import com.weather.config.AppConfig;
import com.weather.exceptions.CityNotFoundException;
import com.weather.exceptions.WeatherApiException;
import com.weather.model.*;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.*;

public class OpenWeatherApiClient implements WeatherApiClient {
    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final Gson gson = new Gson();
    private final AppConfig config;

    public OpenWeatherApiClient(AppConfig config) {
        this.config = config;
    }

    private String getBody(String url) throws WeatherApiException {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                throw new WeatherApiException("Сервер погоды вернул код: " + response.statusCode());
            }
            return response.body();
        } catch (IOException | InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new WeatherApiException("Ошибка сети при обращении к API погоды", e);
        }
    }

    @Override
    public List<City> searchCities(String query) throws WeatherApiException {
        String url = WeatherUrlBuilder.geocodingUrl(query, config.getApiKey());
        String body = getBody(url);

        try {
            GeocodingResponse[] arr = gson.fromJson(body, GeocodingResponse[].class);
            List<City> cities = new ArrayList<>();
            if (arr != null) {
                for (GeocodingResponse r : arr) {
                    cities.add(new City(r.name, r.country, r.lat, r.lon));
                }
            }
            return cities;
        } catch (JsonSyntaxException e) {
            throw new WeatherApiException("Не удалось разобрать ответ Geocoding API", e);
        }
    }

    @Override
    public WeatherData getCurrentWeather(City city) throws WeatherApiException, CityNotFoundException {
        String url = WeatherUrlBuilder.currentWeatherUrl(city, config.getApiKey());
        String body = getBody(url);

        if (body.contains("\"cod\":\"404\"") || body.contains("\"cod\":404")) {
            throw new CityNotFoundException("Город не найден: " + city.getName());
        }

        try {
            CurrentWeatherResponse resp = gson.fromJson(body, CurrentWeatherResponse.class);
            WeatherData data = new WeatherData();

            data.setTemperature(resp.main.temp);
            data.setFeelsLike(resp.main.feelsLike);
            data.setTempMin(resp.main.tempMin);
            data.setTempMax(resp.main.tempMax);
            data.setHumidity(resp.main.humidity);
            data.setPressure(resp.main.pressure);

            if (resp.wind != null) {
                data.setWindSpeed(resp.wind.speed);
                data.setWindDirectionDeg(resp.wind.deg);
            }
            if (resp.clouds != null) {
                data.setCloudsPercent(resp.clouds.all);
            }

            double precip = 0.0;
            if (resp.rain != null) {
                precip += resp.rain.oneHour != null ? resp.rain.oneHour : (resp.rain.threeHours != null ? resp.rain.threeHours : 0);
            }
            if (resp.snow != null) {
                precip += resp.snow.oneHour != null ? resp.snow.oneHour : (resp.snow.threeHours != null ? resp.snow.threeHours : 0);
            }
            data.setPrecipitationMm(precip);

            if (resp.weather != null && !resp.weather.isEmpty()) {
                data.setIconCode(resp.weather.get(0).icon);
                data.setDescription(resp.weather.get(0).description);
            }

            return data;
        } catch (Exception e) {
            throw new WeatherApiException("Ошибка разбора текущей погоды", e);
        }
    }

    @Override
    public List<DailyForecast> getForecast(City city) throws WeatherApiException, CityNotFoundException {
        String url = WeatherUrlBuilder.forecastUrl(city, config.getApiKey());
        String body = getBody(url);

        try {
            ForecastResponse resp = gson.fromJson(body, ForecastResponse.class);
            LocalDate today = LocalDate.now();
            Map<LocalDate, ForecastResponse.Item> byDay = new LinkedHashMap<>();

            if (resp != null && resp.list != null) {
                for (ForecastResponse.Item item : resp.list) {
                    LocalDate date = LocalDate.parse(item.dtTxt.substring(0, 10));
                    if (date.isAfter(today)) {
                        // берём первый попавшийся замер на каждый будущий день
                        byDay.putIfAbsent(date, item);
                    }
                }
            }

            List<DailyForecast> result = new ArrayList<>();
            for (Map.Entry<LocalDate, ForecastResponse.Item> e : byDay.entrySet()) {
                ForecastResponse.Item item = e.getValue();
                String desc = "";
                String icon = "";
                if (item.weather != null && !item.weather.isEmpty()) {
                    desc = item.weather.get(0).description;
                    icon = item.weather.get(0).icon;
                }
                result.add(new DailyForecast(e.getKey(), item.main.temp, desc, icon));
                if (result.size() == 4) break;
            }
            return result;
        } catch (Exception e) {
            throw new WeatherApiException("Ошибка разбора прогноза", e);
        }
    }

    @Override
    public String getIconUrl(String iconCode) {
        return WeatherUrlBuilder.iconUrl(iconCode);
    }
}
