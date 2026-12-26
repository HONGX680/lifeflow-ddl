package com.lifeflow.dao;

import com.lifeflow.model.User;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface UserRepository {
    long insert(Connection connection, User user) throws SQLException;

    void update(Connection connection, User user) throws SQLException;

    Optional<User> findById(Connection connection, long id) throws SQLException;

    Optional<User> findByUsername(Connection connection, String username) throws SQLException;

    List<User> findAll(Connection connection) throws SQLException;
}
