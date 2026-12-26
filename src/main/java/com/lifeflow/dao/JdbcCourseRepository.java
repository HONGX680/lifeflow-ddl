package com.lifeflow.dao;

import com.lifeflow.model.Course;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class JdbcCourseRepository implements CourseRepository {
    @Override
    public long insert(Connection connection, Course course) throws SQLException {
        String sql = "INSERT INTO courses (name, code, is_active, created_at) "
                + "VALUES (?, ?, ?, ?)";
        try (PreparedStatement statement =
                     connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, course.getName());
            statement.setString(2, course.getCode());
            statement.setInt(3, course.isActive() ? 1 : 0);
            statement.setString(4, JdbcValues.format(course.getCreatedAt()));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    course.setId(keys.getLong(1));
                    return course.getId();
                }
            }
        }
        throw new SQLException("创建课程后没有返回主键");
    }

    @Override
    public void update(Connection connection, Course course) throws SQLException {
        String sql = "UPDATE courses SET name = ?, code = ?, is_active = ? WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, course.getName());
            statement.setString(2, course.getCode());
            statement.setInt(3, course.isActive() ? 1 : 0);
            statement.setLong(4, course.getId());
            if (statement.executeUpdate() != 1) {
                throw new SQLException("课程不存在，无法更新");
            }
        }
    }

    @Override
    public Optional<Course> findById(Connection connection, long id) throws SQLException {
        String sql = "SELECT id, name, code, is_active, created_at FROM courses WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(map(resultSet)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Course> findAll(Connection connection, boolean includeInactive)
            throws SQLException {
        String sql = "SELECT id, name, code, is_active, created_at FROM courses "
                + (includeInactive ? "" : "WHERE is_active = 1 ")
                + "ORDER BY name";
        List<Course> courses = new ArrayList<Course>();
        try (PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                courses.add(map(resultSet));
            }
        }
        return courses;
    }

    private static Course map(ResultSet resultSet) throws SQLException {
        Course course = new Course();
        course.setId(resultSet.getLong("id"));
        course.setName(resultSet.getString("name"));
        course.setCode(resultSet.getString("code"));
        course.setActive(resultSet.getInt("is_active") == 1);
        course.setCreatedAt(JdbcValues.parseDateTime(resultSet, "created_at"));
        return course;
    }
}
