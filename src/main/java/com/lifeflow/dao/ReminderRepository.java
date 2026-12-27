package com.lifeflow.dao;

import com.lifeflow.model.Reminder;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

public interface ReminderRepository {
    long insert(Connection connection, Reminder reminder) throws SQLException;

    List<Reminder> findDue(Connection connection, LocalDateTime now) throws SQLException;

    List<Reminder> findByTask(Connection connection, long taskId) throws SQLException;

    boolean markSent(Connection connection, long id, LocalDateTime sentAt) throws SQLException;

    boolean markCancelled(Connection connection, long id) throws SQLException;

    boolean reactivate(Connection connection, long id) throws SQLException;
}
