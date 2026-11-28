package com.localrepair.dao;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Common read operations shared by the DAO classes.
 */
public interface GenericDAO<T> {

    Optional<T> findById(int id) throws SQLException;

    List<T> findAll() throws SQLException;
}
