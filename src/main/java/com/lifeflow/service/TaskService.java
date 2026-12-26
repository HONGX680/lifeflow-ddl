package com.lifeflow.service;

import com.lifeflow.common.DuplicateTaskException;
import com.lifeflow.common.ServiceResult;
import com.lifeflow.common.ValidationException;
import com.lifeflow.dao.CourseRepository;
import com.lifeflow.dao.TaskRepository;
import com.lifeflow.dao.UserRepository;
import com.lifeflow.database.Database;
import com.lifeflow.model.Task;
import com.lifeflow.model.TaskPriority;
import com.lifeflow.model.TaskStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public final class TaskService {
    private final Database database;
    private final TaskRepository taskRepository;
    private final CourseRepository courseRepository;
    private final UserRepository userRepository;

    public TaskService(Database database, TaskRepository taskRepository,
            CourseRepository courseRepository, UserRepository userRepository) {
        this.database = database;
        this.taskRepository = taskRepository;
        this.courseRepository = courseRepository;
        this.userRepository = userRepository;
    }

    public ServiceResult<Task> createTask(Task task) {
        try {
            validateTask(task);
            long id = database.inTransaction(connection -> {
                validateReferences(connection, task);
                if (taskRepository.existsOpenDuplicate(
                        connection, task.getTitle(), task.getCourseId(),
                        task.getDueAt() == null ? null : task.getDueAt().toString())) {
                    throw new DuplicateTaskException("已存在标题、课程和截止时间相同的未完成任务");
                }
                return taskRepository.insert(connection, task);
            });
            task.setId(id);
            return ServiceResult.success(task);
        } catch (RuntimeException exception) {
            return ServiceResult.failure(exception.getMessage());
        }
    }

    public ServiceResult<Task> updateTask(Task task) {
        try {
            if (task.getId() <= 0) {
                throw new ValidationException("任务 ID 无效");
            }
            validateTask(task);
            task.setUpdatedAt(LocalDateTime.now());
            database.inTransaction(connection -> {
                taskRepository.findById(connection, task.getId())
                        .orElseThrow(() -> new ValidationException("任务不存在"));
                validateReferences(connection, task);
                taskRepository.update(connection, task);
                return null;
            });
            return ServiceResult.success(task);
        } catch (RuntimeException exception) {
            return ServiceResult.failure(exception.getMessage());
        }
    }

    public ServiceResult<Task> completeTask(long taskId) {
        return changeStatus(taskId, TaskStatus.COMPLETED);
    }

    public ServiceResult<Task> reopenTask(long taskId) {
        return changeStatus(taskId, TaskStatus.PENDING);
    }

    public ServiceResult<Void> deleteTask(long taskId) {
        try {
            boolean deleted = database.inTransaction(
                    connection -> taskRepository.delete(connection, taskId));
            return deleted
                    ? ServiceResult.success(null)
                    : ServiceResult.failure("任务不存在");
        } catch (RuntimeException exception) {
            return ServiceResult.failure(exception.getMessage());
        }
    }

    public Optional<Task> findById(long id) {
        return database.inTransaction(connection -> taskRepository.findById(connection, id));
    }

    public List<Task> listTasks() {
        return database.inTransaction(taskRepository::findAll);
    }

    public List<Task> listTasks(TaskStatus status) {
        return database.inTransaction(
                connection -> taskRepository.findByStatus(connection, status));
    }

    public List<Task> listTasksByAssignee(long assigneeId) {
        return database.inTransaction(
                connection -> taskRepository.findByAssignee(connection, assigneeId));
    }

    private ServiceResult<Task> changeStatus(long taskId, TaskStatus target) {
        try {
            Task task = database.inTransaction(connection -> {
                Task found = taskRepository.findById(connection, taskId)
                        .orElseThrow(() -> new ValidationException("任务不存在"));
                found.setStatus(target);
                found.setUpdatedAt(LocalDateTime.now());
                found.setCompletedAt(target == TaskStatus.COMPLETED
                        ? LocalDateTime.now()
                        : null);
                taskRepository.update(connection, found);
                return found;
            });
            return ServiceResult.success(task);
        } catch (RuntimeException exception) {
            return ServiceResult.failure(exception.getMessage());
        }
    }

    private static void validateTask(Task task) {
        if (task == null || task.getTitle() == null || task.getTitle().isBlank()) {
            throw new ValidationException("任务标题不能为空");
        }
        if (task.getTitle().length() > 120) {
            throw new ValidationException("任务标题不能超过 120 个字符");
        }
        if (task.getPriority() == null) {
            task.setPriority(TaskPriority.MEDIUM);
        }
        if (task.getStatus() == null) {
            task.setStatus(TaskStatus.PENDING);
        }
        if (task.getDescription() == null) {
            task.setDescription("");
        }
        if (task.getSourceType() == null || task.getSourceType().isBlank()) {
            task.setSourceType("manual");
        }
        if (task.getCreatedAt() == null) {
            task.setCreatedAt(LocalDateTime.now());
        }
        if (task.getUpdatedAt() == null) {
            task.setUpdatedAt(LocalDateTime.now());
        }
    }

    private void validateReferences(java.sql.Connection connection, Task task)
            throws java.sql.SQLException {
        if (task.getCourseId() != null
                && courseRepository.findById(connection, task.getCourseId()).isEmpty()) {
            throw new ValidationException("任务关联的课程不存在");
        }
        if (task.getAssigneeId() != null
                && userRepository.findById(connection, task.getAssigneeId()).isEmpty()) {
            throw new ValidationException("任务负责人不存在");
        }
    }
}
