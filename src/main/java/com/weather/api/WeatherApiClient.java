package com.weather.api;

import com.weather.exceptions.CityNotFoundException;
import com.weather.exceptions.WeatherApiException;
import com.weather.model.City;
import com.weather.model.DailyForecast;
import com.weather.model.WeatherData;

import java.util.List;

public interface WeatherApiClient {
    List<City> searchCities(String query) throws WeatherApiException;
    WeatherData getCurrentWeather(City city) throws WeatherApiException, CityNotFoundException;
    List<DailyForecast> getForecast(City city) throws WeatherApiException, CityNotFoundException;
    String getIconUrl(String iconCode);
}