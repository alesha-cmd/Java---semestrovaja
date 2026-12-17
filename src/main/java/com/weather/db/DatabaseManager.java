package com.weather.db;

import com.weather.config.AppConfig;
import com.weather.exceptions.DatabaseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Управляет подключением к базе данных PostgreSQL.
 *
 * <p>Соединения выдаются по требованию через {@link #getConnection()};
 * вызывающий код обязан закрывать их (try-with-resources).
 *
 * <p>Параметры подключения берутся из {@link AppConfig}, который читает
 * {@code application.properties}.
 */
public class DatabaseManager {

    private static final Logger log = LoggerFactory.getLogger(DatabaseManager.class);
    private static final String SCHEMA_RESOURCE = "sql/schema.sql";
    private static final String PG_DRIVER = "org.postgresql.Driver";

    private final String url;
    private final String user;
    private final String password;

    public DatabaseManager(AppConfig config) throws DatabaseException {
        Objects.requireNonNull(config, "config");
        this.url = config.getDbUrl();
        this.user = config.getDbUser();
        this.password = config.getDbPassword();

        // Явная загрузка драйвера: гарантирует раннее падение с понятным сообщением,
        // если зависимость не подключена в pom.xml.
        try {
            Class.forName(PG_DRIVER);
        } catch (ClassNotFoundException e) {
            log.error("Драйвер PostgreSQL ({}) не найден в classpath", PG_DRIVER, e);
            throw new DatabaseException(
                    "Не найден драйвер PostgreSQL. Добавьте зависимость " +
                            "org.postgresql:postgresql в pom.xml", e);
        }

        log.info("DatabaseManager инициализирован (PostgreSQL), URL: {}", url);
    }

    /**
     * Открывает новое соединение с БД.
     *
     * @throws DatabaseException если соединение не установлено
     */
    public Connection getConnection() throws DatabaseException {
        try {
            Connection conn = DriverManager.getConnection(url, user, password);
            log.debug("Соединение с PostgreSQL открыто");
            return conn;
        } catch (SQLException e) {
            log.error("Не удалось подключиться к БД: {}", url, e);
            throw new DatabaseException("Не удалось подключиться к БД: " + url, e);
        }
    }

    /**
     * Создаёт схему БД, если её ещё нет. Идемпотентно — можно вызывать
     * при каждом запуске приложения.
     *
     * <p>Читает {@code sql/schema.sql} из classpath, убирает строчные
     * комментарии ({@code -- ...}) и выполняет операторы по одному.
     *
     * @throws DatabaseException если файл не найден, не читается или SQL не выполнился
     */
    public void initSchemaIfNeeded() throws DatabaseException {
        log.info("Проверка/инициализация схемы БД (PostgreSQL)...");

        String script = readSchemaScript();

        try (Connection conn = getConnection();
             Statement st = conn.createStatement()) {

            int executed = 0;
            for (String sql : splitStatements(script)) {
                if (!sql.isEmpty()) {
                    st.execute(sql);
                    executed++;
                }
            }
            log.info("Схема БД инициализирована (выполнено операторов: {})", executed);

        } catch (SQLException e) {
            log.error("Ошибка выполнения schema.sql", e);
            throw new DatabaseException("Не удалось инициализировать схему БД", e);
        }
    }

    // ------------------------------------------------------------------
    // Внутренние помощники
    // ------------------------------------------------------------------

    private String readSchemaScript() throws DatabaseException {
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        if (cl == null) {
            cl = DatabaseManager.class.getClassLoader();
        }
        try (InputStream is = cl.getResourceAsStream(SCHEMA_RESOURCE)) {
            if (is == null) {
                throw new DatabaseException(
                        "Ресурс '" + SCHEMA_RESOURCE + "' не найден в classpath. " +
                                "Проверьте, что файл лежит в src/main/resources/sql/schema.sql", null);
            }
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new DatabaseException(
                    "Не удалось прочитать " + SCHEMA_RESOURCE, e);
        }
    }

    /**
     * Простой парсер SQL-скрипта: убирает строчные комментарии ({@code -- ...})
     * и разбивает на отдельные операторы по {@code ';'}.
     *
     * <p>Подходит для наших простых DDL-скриптов (без строковых литералов
     * с {@code ';'} внутри). Если в будущем появятся функции/триггеры
     * с {@code $$}-блоками — понадобится более серьёзный парсер.
     */
    private static List<String> splitStatements(String script) {
        StringBuilder cleaned = new StringBuilder();
        for (String line : script.split("\n")) {
            int idx = line.indexOf("--");
            if (idx >= 0) {
                line = line.substring(0, idx);
            }
            cleaned.append(line).append('\n');
        }

        List<String> result = new ArrayList<>();
        for (String part : cleaned.toString().split(";")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                result.add(trimmed);
            }
        }
        return result;
    }
}