package com.hostelhub.repository;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Generic repository contract for reusable persistence operations across entity types.
 *
 * @param <T>  entity type
 * @param <ID> primary key type
 */
public interface Repository<T, ID> {

    T save(T entity) throws SQLException;

    Optional<T> findById(ID id) throws SQLException;

    List<T> findAll() throws SQLException;

    boolean deleteById(ID id) throws SQLException;
}
