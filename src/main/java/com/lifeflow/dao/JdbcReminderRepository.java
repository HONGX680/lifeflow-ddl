package com.lifeflow.dao;

import com.lifeflow.model.Reminder;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public final class JdbcReminderRepository implements ReminderRepository {
    private static final String SELECT_COLUMNS =
            "SELECT id, task_id, remind_at, status, sent_at FROM reminders ";

    @Override
    public long insert(Connection connection, Reminder reminder) throws SQLException {
        String sql = "INSERT INTO reminders (task_id, remind_at, status, sent_at) "
                + "VALUES (?, ?, ?, ?)";
        try (PreparedStatement statement =
                     connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, reminder.getTaskId());
            statement.setString(2, JdbcValues.format(reminder.getRemindAt()));
            statement.setString(3, reminder.getStatus());
            statement.setString(4, JdbcValues.format(reminder.getSentAt()));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    reminder.setId(keys.getLong(1));
                    return reminder.getId();
                }
            }
        }
        throw new SQLException("创建提醒后没有返回主键");
    }

    @Override
    public List<Reminder> findDue(Connection connection, LocalDateTime now)
            throws SQLException {
        List<Reminder> reminders = new ArrayList<Reminder>();
        String sql = SELECT_COLUMNS
                + "WHERE status = 'pending' AND remind_at <= ? ORDER BY remind_at, id";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, JdbcValues.format(now));
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    reminders.add(map(resultSet));
                }
            }
        }
        return reminders;
    }

    @Override
    public List<Reminder> findByTask(Connection connection, long taskId)
            throws SQLException {
        List<Reminder> reminders = new ArrayList<Reminder>();
        String sql = SELECT_COLUMNS + "WHERE task_id = ? ORDER BY remind_at, id";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, taskId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    reminders.add(map(resultSet));
                }
            }
        }
        return reminders;
    }

    @Override
    public boolean markSent(Connection connection, long id, LocalDateTime sentAt)
            throws SQLException {
        String sql = "UPDATE reminders SET status = 'sent', sent_at = ? "
                + "WHERE id = ? AND status = 'pending'";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, JdbcValues.format(sentAt));
            statement.setLong(2, id);
            return statement.executeUpdate() == 1;
        }
    }

    @Override
    public boolean markCancelled(Connection connection, long id) throws SQLException {
        String sql = "UPDATE reminders SET status = 'cancelled' "
                + "WHERE id = ? AND status = 'pending'";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            return statement.executeUpdate() == 1;
        }
    }

    @Override
    public boolean reactivate(Connection connection, long id) throws SQLException {
        String sql = "UPDATE reminders SET status = 'pending', sent_at = NULL "
                + "WHERE id = ? AND status = 'cancelled'";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            return statement.executeUpdate() == 1;
        }
    }

    private static Reminder map(ResultSet resultSet) throws SQLException {
        Reminder reminder = new Reminder();
        reminder.setId(resultSet.getLong("id"));
        reminder.setTaskId(resultSet.getLong("task_id"));
        reminder.setRemindAt(JdbcValues.parseDateTime(resultSet, "remind_at"));
        reminder.setStatus(resultSet.getString("status"));
        reminder.setSentAt(JdbcValues.parseDateTime(resultSet, "sent_at"));
        return reminder;
    }
}
