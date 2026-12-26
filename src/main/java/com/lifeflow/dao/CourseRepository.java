package com.lifeflow.dao;

import com.lifeflow.model.Course;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface CourseRepository {
    long insert(Connection connection, Course course) throws SQLException;

    void update(Connection connection, Course course) throws SQLException;

    Optional<Course> findById(Connection connection, long id) throws SQLException;

    List<Course> findAll(Connection connection, boolean includeInactive) throws SQLException;
}
