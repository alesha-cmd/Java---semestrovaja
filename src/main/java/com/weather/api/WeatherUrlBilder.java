package main.java.com.weather.api;

import com.weather.model.City;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class WeatherUrlBuilder {
    private static final String BASE_URL = "https://api.openweathermap.org";

    public static String geocodingUrl(String query, String apiKey) {
        String encoded = URLEncoder.encode(query, StandardCharsets.UTF_8);
        return BASE_URL + "/geo/1.0/direct?q=" + encoded
                + "&limit=5&appid=" + apiKey;
    }

    public static String currentWeatherUrl(City city, String apiKey) {
        return BASE_URL + "/data/2.5/weather?lat=" + city.getLat()
                + "&lon=" + city.getLon()
                + "&units=metric&lang=ru&appid=" + apiKey;
    }

    public static String forecastUrl(City city, String apiKey) {
        return BASE_URL + "/data/2.5/forecast?lat=" + city.getLat()
                + "&lon=" + city.getLon()
                + "&units=metric&lang=ru&appid=" + apiKey;
    }

    public static String iconUrl(String iconCode) {
        return "https://openweathermap.org/img/wn/" + iconCode + "@2x.png";
    }
}
