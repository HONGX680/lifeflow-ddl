package com.lifeflow.database;

import com.lifeflow.common.BusinessException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class Database {
    private final Path databasePath;

    public Database(Path databasePath) {
        this.databasePath = databasePath.toAbsolutePath().normalize();
    }

    public Path getDatabasePath() {
        return databasePath;
    }

    public Connection openConnection() throws SQLException {
        if (databasePath.getParent() != null) {
            try {
                Files.createDirectories(databasePath.getParent());
            } catch (Exception exception) {
                throw new SQLException("无法创建数据库目录：" + databasePath.getParent(), exception);
            }
        }
        Connection connection = DriverManager.getConnection("jdbc:sqlite:" + databasePath);
        try (var statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
        }
        return connection;
    }

    public void initialize() {
        SchemaInitializer.initialize(this);
    }

    public <T> T inTransaction(SqlWork<T> work) {
        try (Connection connection = openConnection()) {
            connection.setAutoCommit(false);
            try {
                T value = work.execute(connection);
                connection.commit();
                return value;
            } catch (Exception exception) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    exception.addSuppressed(rollbackException);
                }
                if (exception instanceof RuntimeException runtimeException) {
                    throw runtimeException;
                }
                throw new BusinessException("数据库事务执行失败", exception);
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException exception) {
            throw new BusinessException("无法打开数据库新连接", exception);
        }
    }
}
