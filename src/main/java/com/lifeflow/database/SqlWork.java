package com.lifeflow.database;

import java.sql.Connection;

@FunctionalInterface
public interface SqlWork<T> {
    T execute(Connection connection) throws Exception;
}
