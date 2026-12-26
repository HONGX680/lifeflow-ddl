package com.lifeflow.database;

import com.lifeflow.common.BusinessException;

import java.sql.Connection;
import java.sql.SQLException;

public final class SchemaInitializer {
    private SchemaInitializer() {
    }

    public static void initialize(Database database) {
        try (Connection connection = database.openConnection()) {
            connection.setAutoCommit(false);
            try {
                SqlScriptRunner.executeResource(connection, "/schema.sql");
                connection.commit();
            } catch (RuntimeException | SQLException exception) {
                rollback(connection, exception);
                if (exception instanceof BusinessException businessException) {
                    throw businessException;
                }
                throw new BusinessException("初始化数据库失败", exception);
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException exception) {
            throw new BusinessException("无法打开数据库新连接", exception);
        }
    }

    private static void rollback(Connection connection, Exception original) {
        try {
            connection.rollback();
        } catch (SQLException rollbackException) {
            original.addSuppressed(rollbackException);
        }
    }
}
