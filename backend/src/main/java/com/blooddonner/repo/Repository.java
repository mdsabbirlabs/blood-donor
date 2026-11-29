package com.blooddonner.repo;

import java.util.List;
import java.util.Optional;

/** ABSTRACTION: services only know this interface. Later a MySQL class can replace the JSON one. */
public interface Repository<T> {
    T save(T item);
    Optional<T> findById(String id);
    List<T> findAll();
    void delete(String id);
}
