package com.weather.config;

import com.weather.exceptions.ConfigurationException;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Загружает конфигурацию приложения из {@code application.properties}
 * (файл лежит в classpath, т.е. в {@code src/main/resources}).
 *
 * <p>Обязательные параметры:
 * <ul>
 *   <li>{@code weather.api.key} — API-ключ OpenWeatherMap</li>
 *   <li>{@code db.url} — JDBC URL базы H2</li>
 * </ul>
 *
 * <p>Необязательные (имеют значения по умолчанию):
 * <ul>
 *   <li>{@code db.user} — по умолчанию {@code "sa"}</li>
 *   <li>{@code db.password} — по умолчанию пустая строка</li>
 * </ul>
 *
 * <p>Секреты (реальные ключи/пароли) в репозиторий не коммитятся —
 * в git лежит только {@code application.properties.example}.
 */
public class AppConfig {

    private static final String CONFIG_FILE = "application.properties";

    private static final String KEY_API_KEY = "weather.api.key";
    private static final String KEY_DB_URL = "db.url";
    private static final String KEY_DB_USER = "db.user";
    private static final String KEY_DB_PASSWORD = "db.password";

    private static final String DEFAULT_DB_USER = "sa";
    private static final String DEFAULT_DB_PASSWORD = "";

    private final String apiKey;
    private final String dbUrl;
    private final String dbUser;
    private final String dbPassword;

    // ------------------------------------------------------------------
    // Конструкторы
    // ------------------------------------------------------------------

    /**
     * Продакшн-конструктор: читает {@code application.properties} из classpath.
     *
     * @throws ConfigurationException если файл не найден, не читается
     *                                или в нём отсутствуют обязательные параметры
     */
    public AppConfig() throws ConfigurationException {
        this(loadFromClasspath());
    }

    /**
     * Конструктор для тестов: позволяет передать {@link Properties} напрямую,
     * не трогая файловую систему и classpath.
     */
    public AppConfig(Properties props) throws ConfigurationException {
        if (props == null) {
            throw new ConfigurationException("Properties не могут быть null", null);
        }
        this.apiKey = require(props, KEY_API_KEY);
        this.dbUrl = require(props, KEY_DB_URL);
        this.dbUser = optional(props, KEY_DB_USER, DEFAULT_DB_USER);
        this.dbPassword = optional(props, KEY_DB_PASSWORD, DEFAULT_DB_PASSWORD);
    }

    // ------------------------------------------------------------------
    // Публичные геттеры
    // ------------------------------------------------------------------

    public String getApiKey() {
        return apiKey;
    }

    public String getDbUrl() {
        return dbUrl;
    }

    public String getDbUser() {
        return dbUser;
    }

    public String getDbPassword() {
        return dbPassword;
    }

    // ------------------------------------------------------------------
    // Внутренние помощники
    // ------------------------------------------------------------------

    private static Properties loadFromClasspath() throws ConfigurationException {
        Properties props = new Properties();
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        if (cl == null) {
            cl = AppConfig.class.getClassLoader();
        }
        try (InputStream is = cl.getResourceAsStream(CONFIG_FILE)) {
            if (is == null) {
                throw new ConfigurationException(
                        "Файл конфигурации '" + CONFIG_FILE + "' не найден в classpath. " +
                                "Скопируйте application.properties.example в application.properties " +
                                "и заполните значения.", null);
            }
            props.load(is);
        } catch (IOException e) {
            throw new ConfigurationException(
                    "Не удалось прочитать '" + CONFIG_FILE + "'", e);
        }
        return props;
    }

    private static String require(Properties props, String key)
            throws ConfigurationException {
        String value = props.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new ConfigurationException(
                    "Не задан обязательный параметр конфигурации: '" + key + "'", null);
        }
        return value.trim();
    }

    private static String optional(Properties props, String key, String defaultValue) {
        String value = props.getProperty(key);
        return (value == null || value.isBlank()) ? defaultValue : value.trim();
    }

    // ------------------------------------------------------------------
    // toString — без секретов, чтобы случайно не залогировать ключ
    // ------------------------------------------------------------------

    @Override
    public String toString() {
        return "AppConfig{" +
                "apiKey='***'" +
                ", dbUrl='" + dbUrl + '\'' +
                ", dbUser='" + dbUser + '\'' +
                ", dbPassword='***'" +
                '}';
    }
}