package com.weather.model;

import java.time.LocalDate;

public class DailyForecast {
    private LocalDate date;
    private double temperature;
    private String description;
    private String iconCode;

    public DailyForecast() {}

    public DailyForecast(LocalDate date, double temperature, String description, String iconCode) {
        this.date = date;
        this.temperature = temperature;
        this.description = description;
        this.iconCode = iconCode;
    }

    public LocalDate getDate() { return date; }
    public double getTemperature() { return temperature; }
    public String getDescription() { return description; }
    public String getIconCode() { return iconCode; }
}
