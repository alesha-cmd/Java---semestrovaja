package com.weather.model;

import java.util.List;

/**
 * Снимок погодных данных для конкретного города:
 * текущая погода + прогноз на 4 дня.
 *
 * <p>Возвращается из {@code WeatherService.selectAndLoad} и
 * {@code restoreLastSession}, чтобы UI получил всё одним вызовом.
 */
public record WeatherSnapshot(
        City city,
        WeatherData current,
        List<DailyForecast> forecast
) {
}