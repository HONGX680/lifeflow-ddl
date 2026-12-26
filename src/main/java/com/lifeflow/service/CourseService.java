package com.lifeflow.service;

import com.lifeflow.common.ServiceResult;
import com.lifeflow.common.ValidationException;
import com.lifeflow.dao.CourseRepository;
import com.lifeflow.database.Database;
import com.lifeflow.model.Course;

import java.util.List;

public final class CourseService {
    private final Database database;
    private final CourseRepository courseRepository;

    public CourseService(Database database, CourseRepository courseRepository) {
        this.database = database;
        this.courseRepository = courseRepository;
    }

    public ServiceResult<Course> createCourse(String name, String code) {
        try {
            if (name == null || name.isBlank()) {
                throw new ValidationException("课程名称不能为空");
            }
            if (code == null || code.isBlank()) {
                throw new ValidationException("课程代码不能为空");
            }
            Course course = new Course(name.trim(), code.trim().toUpperCase());
            long id = database.inTransaction(
                    connection -> courseRepository.insert(connection, course));
            course.setId(id);
            return ServiceResult.success(course);
        } catch (RuntimeException exception) {
            return ServiceResult.failure(exception.getMessage());
        }
    }

    public List<Course> listCourses(boolean includeInactive) {
        return database.inTransaction(
                connection -> courseRepository.findAll(connection, includeInactive));
    }

    public ServiceResult<Void> setActive(long courseId, boolean active) {
        try {
            database.inTransaction(connection -> {
                Course course = courseRepository.findById(connection, courseId)
                        .orElseThrow(() -> new ValidationException("课程不存在"));
                course.setActive(active);
                courseRepository.update(connection, course);
                return null;
            });
            return ServiceResult.success(null);
        } catch (RuntimeException exception) {
            return ServiceResult.failure(exception.getMessage());
        }
    }
}
