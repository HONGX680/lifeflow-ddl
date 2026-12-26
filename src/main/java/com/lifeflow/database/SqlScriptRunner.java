package com.lifeflow.database;

import com.lifeflow.common.BusinessException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

final class SqlScriptRunner {
    private SqlScriptRunner() {
    }

    static void executeResource(Connection connection, String resourceName) {
        String script = readResource(resourceName);
        try (Statement statement = connection.createStatement()) {
            for (String sql : splitStatements(script)) {
                if (!sql.isBlank()) {
                    statement.execute(sql);
                }
            }
        } catch (SQLException exception) {
            throw new BusinessException("执行数据库脚本失败：" + resourceName, exception);
        }
    }

    private static String readResource(String resourceName) {
        String path = resourceName.startsWith("/") ? resourceName : "/" + resourceName;
        try (InputStream input = SqlScriptRunner.class.getResourceAsStream(path)) {
            if (input == null) {
                throw new BusinessException("找不到数据库脚本：" + resourceName);
            }
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new BusinessException("读取数据库脚本失败：" + resourceName, exception);
        }
    }

    private static List<String> splitStatements(String script) {
        StringBuilder cleaned = new StringBuilder();
        for (String line : script.split("\\R")) {
            if (!line.trim().startsWith("--")) {
                cleaned.append(line).append('\n');
            }
        }
        List<String> statements = new ArrayList<String>();
        for (String part : cleaned.toString().split(";")) {
            String statement = part.trim();
            if (!statement.isEmpty()) {
                statements.add(statement);
            }
        }
        return statements;
    }
}
