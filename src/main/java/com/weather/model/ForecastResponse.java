package com.weather.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class ForecastResponse {
    public List<Item> list;

    public static class Item {
        @SerializedName("dt_txt")
        public String dtTxt; // формат "2026-12-16 12:00:00"
        public Main main;
        public List<CurrentWeatherResponse.WeatherInfo> weather;
    }

    public static class Main {
        public double temp;
    }
}