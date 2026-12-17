package com.weather.demo;

import com.weather.db.CityRepository;
import com.weather.exceptions.DatabaseException;
import com.weather.model.City;

import java.util.Optional;

/** Временное хранилище выбранного города в памяти для DEMO-режима. */
public class InMemoryCityRepository implements CityRepository {
    private City selectedCity;

    public InMemoryCityRepository(City initialCity) {
        this.selectedCity = initialCity;
    }

    @Override
    public synchronized void saveSelectedCity(City city) throws DatabaseException {
        if (city == null) {
            throw new DatabaseException("Нельзя сохранить пустой город");
        }
        selectedCity = city;
    }

    @Override
    public synchronized Optional<City> getLastSelectedCity() {
        return Optional.ofNullable(selectedCity);
    }
}
