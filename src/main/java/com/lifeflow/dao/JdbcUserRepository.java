package com.lifeflow.dao;

import com.lifeflow.model.User;
import com.lifeflow.model.UserRole;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class JdbcUserRepository implements UserRepository {
    private static final String SELECT_COLUMNS =
            "SELECT id, username, password_hash, display_name, role, is_active, created_at "
            + "FROM users ";

    @Override
    public long insert(Connection connection, User user) throws SQLException {
        String sql = "INSERT INTO users "
                + "(username, password_hash, display_name, role, is_active, created_at) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement =
                     connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, user.getUsername());
            statement.setString(2, user.getPasswordHash());
            statement.setString(3, user.getDisplayName());
            statement.setString(4, user.getRole().value());
            statement.setInt(5, user.isActive() ? 1 : 0);
            statement.setString(6, JdbcValues.format(user.getCreatedAt()));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    user.setId(keys.getLong(1));
                    return user.getId();
                }
            }
        }
        throw new SQLException("创建用户后没有返回主键");
    }

    @Override
    public void update(Connection connection, User user) throws SQLException {
        String sql = "UPDATE users SET username = ?, password_hash = ?, display_name = ?, "
                + "role = ?, is_active = ? WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, user.getUsername());
            statement.setString(2, user.getPasswordHash());
            statement.setString(3, user.getDisplayName());
            statement.setString(4, user.getRole().value());
            statement.setInt(5, user.isActive() ? 1 : 0);
            statement.setLong(6, user.getId());
            if (statement.executeUpdate() != 1) {
                throw new SQLException("用户不存在，无法更新");
            }
        }
    }

    @Override
    public Optional<User> findById(Connection connection, long id) throws SQLException {
        return queryOne(connection, SELECT_COLUMNS + "WHERE id = ?", id);
    }

    @Override
    public Optional<User> findByUsername(Connection connection, String username)
            throws SQLException {
        String sql = SELECT_COLUMNS + "WHERE username = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(map(resultSet)) : Optional.empty();
            }
        }
    }

    @Override
    public List<User> findAll(Connection connection) throws SQLException {
        List<User> users = new ArrayList<User>();
        try (PreparedStatement statement =
                     connection.prepareStatement(SELECT_COLUMNS + "ORDER BY id");
                ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                users.add(map(resultSet));
            }
        }
        return users;
    }

    private static Optional<User> queryOne(Connection connection, String sql, long id)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(map(resultSet)) : Optional.empty();
            }
        }
    }

    private static User map(ResultSet resultSet) throws SQLException {
        User user = new User();
        user.setId(resultSet.getLong("id"));
        user.setUsername(resultSet.getString("username"));
        user.setPasswordHash(resultSet.getString("password_hash"));
        user.setDisplayName(resultSet.getString("display_name"));
        user.setRole(UserRole.fromValue(resultSet.getString("role")));
        user.setActive(resultSet.getInt("is_active") == 1);
        user.setCreatedAt(JdbcValues.parseDateTime(resultSet, "created_at"));
        return user;
    }
}
