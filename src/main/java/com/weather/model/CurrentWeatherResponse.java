package com.weather.model;
import com.google.gson.annotations.SerializedName;
import java.util.List;
import java.util.Map;

public class CurrentWeatherResponse {
    public Main main;
    public Wind wind;
    public Clouds clouds;
    public Rain rain;
    public Snow snow;
    public List<WeatherInfo> weather;

    public static class Main {
        public double temp;
        @SerializedName("feels_like")
        public double feelsLike;
        @SerializedName("temp_min")
        public double tempMin;
        @SerializedName("temp_max")
        public double tempMax;
        public int humidity;
        public int pressure;
    }

    public static class Wind {
        public double speed;
        public int deg;
    }

    public static class Clouds {
        public int all;
    }

    public static class Rain {
        @SerializedName("1h")
        public Double oneHour;
        @SerializedName("3h")
        public Double threeHours;
    }

    public static class Snow {
        @SerializedName("1h")
        public Double oneHour;
        @SerializedName("3h")
        public Double threeHours;
    }

    public static class WeatherInfo {
        public String description;
        public String icon;
    }
}
