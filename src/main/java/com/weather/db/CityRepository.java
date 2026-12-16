package com.weather.db;

import com.weather.exceptions.DatabaseException;
import com.weather.model.City;

import java.util.Optional;

public interface CityRepository {
    void saveSelectedCity(City city) throws DatabaseException;
    Optional<City> getLastSelectedCity() throws DatabaseException;
}
