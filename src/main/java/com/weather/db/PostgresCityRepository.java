package com.weather.db;

import com.weather.exceptions.DatabaseException;
import com.weather.model.City;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;

/**
 * PostgreSQL-реализация {@link CityRepository}.
 *
 * <p>Хранит последний выбранный город в таблице {@code cities}
 * (в таблице всегда не более одной строки с {@code id = 1}).
 *
 * <p>SQL:
 * <ul>
 *   <li>save: {@code INSERT ... ON CONFLICT (id) DO UPDATE} — атомарный upsert</li>
 *   <li>get:  {@code SELECT ... WHERE id = 1}</li>
 * </ul>
 */
public class PostgresCityRepository implements CityRepository {

    private static final Logger log = LoggerFactory.getLogger(PostgresCityRepository.class);

    private static final String SQL_UPSERT =
            "INSERT INTO cities (id, name, country, lat, lon, updated_at) " +
                    "VALUES (1, ?, ?, ?, ?, CURRENT_TIMESTAMP) " +
                    "ON CONFLICT (id) DO UPDATE SET " +
                    "    name = EXCLUDED.name, " +
                    "    country = EXCLUDED.country, " +
                    "    lat = EXCLUDED.lat, " +
                    "    lon = EXCLUDED.lon, " +
                    "    updated_at = CURRENT_TIMESTAMP";

    private static final String SQL_SELECT =
            "SELECT name, country, lat, lon FROM cities WHERE id = 1";

    private final DatabaseManager dbManager;

    public PostgresCityRepository(DatabaseManager dbManager) {
        this.dbManager = Objects.requireNonNull(dbManager, "dbManager");
    }

    @Override
    public void saveSelectedCity(City city) throws DatabaseException {
        Objects.requireNonNull(city, "city");
        log.info("Сохранение выбранного города: {}", city);

        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_UPSERT)) {

            ps.setString(1, city.getName());
            ps.setString(2, city.getCountry());
            ps.setDouble(3, city.getLat());
            ps.setDouble(4, city.getLon());

            int affected = ps.executeUpdate();
            log.info("Город '{}' сохранён/обновлён (строк затронуто: {})", city, affected);

        } catch (SQLException e) {
            log.error("Ошибка сохранения города: {}", city, e);
            throw new DatabaseException(
                    "Не удалось сохранить город: " + city.getName(), e);
        }
    }

    @Override
    public Optional<City> getLastSelectedCity() throws DatabaseException {
        log.debug("Загрузка последнего выбранного города из PostgreSQL...");

        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_SELECT);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                City city = new City(
                        rs.getString("name"),
                        rs.getString("country"),
                        rs.getDouble("lat"),
                        rs.getDouble("lon")
                );
                log.info("Загружен последний выбранный город: {}", city);
                return Optional.of(city);
            }

            log.info("В БД нет сохранённого города (первый запуск)");
            return Optional.empty();

        } catch (SQLException e) {
            log.error("Ошибка загрузки последнего выбранного города", e);
            throw new DatabaseException(
                    "Не удалось загрузить последний выбранный город", e);
        }
    }
}