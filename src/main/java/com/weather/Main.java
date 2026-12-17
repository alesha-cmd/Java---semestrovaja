package com.weather;

import javafx.application.Application;

/** Точка входа в JavaFX-приложение. */
public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        Application.launch(WeatherApplication.class, args);
    }
}
