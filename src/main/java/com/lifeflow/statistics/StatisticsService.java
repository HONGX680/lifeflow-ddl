package com.lifeflow.statistics;

import com.lifeflow.common.ValidationException;
import com.lifeflow.dao.TaskRepository;
import com.lifeflow.database.Database;
import com.lifeflow.model.Task;
import com.lifeflow.model.TaskPriority;
import com.lifeflow.model.TaskStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * 读取全部任务并生成统计快照。
 */
public final class StatisticsService {

    private final Database database;
    private final TaskRepository taskRepository;

    public StatisticsService(Database database, TaskRepository taskRepository) {
        this.database = database;
        this.taskRepository = taskRepository;
    }

    public TaskStatistics snapshot() {
        return snapshot(LocalDateTime.now());
    }

    public TaskStatistics snapshot(LocalDateTime now) {
        if (now == null) {
            throw new ValidationException("统计时间不能为空");
        }
        List<Task> tasks = database.inTransaction(taskRepository::findAll);
        return calculate(tasks, now);
    }

    private static TaskStatistics calculate(List<Task> tasks, LocalDateTime now) {
        int total = tasks == null ? 0 : tasks.size();
        int pending = 0;
        int completed = 0;
        int overdue = 0;
        int dueToday = 0;
        int dueWithinSevenDays = 0;
        int withoutDueDate = 0;
        int withoutCourse = 0;

        Map<TaskPriority, Integer> priorityCounts = new EnumMap<TaskPriority, Integer>(
                TaskPriority.class);
        for (TaskPriority priority : TaskPriority.values()) {
            priorityCounts.put(priority, 0);
        }
        Map<Long, Integer> courseCounts = new TreeMap<Long, Integer>();
        Map<Long, Bucket> assigneeBuckets = new TreeMap<Long, Bucket>();
        Bucket unassignedBucket = new Bucket();

        LocalDate today = now.toLocalDate();
        LocalDateTime horizon = now.plusDays(7);
        if (tasks != null) {
            for (Task task : tasks) {
                boolean isCompleted = task.getStatus() == TaskStatus.COMPLETED;
                if (isCompleted) {
                    completed++;
                } else {
                    pending++;
                }
                if (task.getPriority() != null) {
                    priorityCounts.merge(task.getPriority(), 1, Integer::sum);
                }
                if (task.getCourseId() == null) {
                    withoutCourse++;
                } else {
                    courseCounts.merge(task.getCourseId(), 1, Integer::sum);
                }

                LocalDateTime dueAt = task.getDueAt();
                boolean isOverdue = !isCompleted && dueAt != null && dueAt.isBefore(now);
                if (task.getAssigneeId() == null) {
                    unassignedBucket.add(isCompleted, isOverdue);
                } else {
                    assigneeBuckets.computeIfAbsent(
                            task.getAssigneeId(), id -> new Bucket())
                            .add(isCompleted, isOverdue);
                }
                if (dueAt == null) {
                    withoutDueDate++;
                    continue;
                }
                if (isCompleted) {
                    continue;
                }
                if (isOverdue) {
                    overdue++;
                }
                if (dueAt.toLocalDate().equals(today)) {
                    dueToday++;
                }
                if (!dueAt.isBefore(now) && !dueAt.isAfter(horizon)) {
                    dueWithinSevenDays++;
                }
            }
        }

        Map<Long, Integer> assigneeCounts = new TreeMap<Long, Integer>();
        Map<Long, AssigneeStatistics> assigneeStatistics =
                new TreeMap<Long, AssigneeStatistics>();
        for (Map.Entry<Long, Bucket> entry : assigneeBuckets.entrySet()) {
            Bucket bucket = entry.getValue();
            assigneeCounts.put(entry.getKey(), bucket.total);
            assigneeStatistics.put(entry.getKey(), bucket.toStatistics(entry.getKey()));
        }
        int unassigned = unassignedBucket.total;
        double completionRate = AssigneeStatistics.completionRate(completed, total);
        return new TaskStatistics(
                total, pending, completed, overdue, dueToday, dueWithinSevenDays,
                withoutDueDate, completionRate, priorityCounts, courseCounts,
                assigneeCounts, withoutCourse, unassigned,
                assigneeStatistics, unassignedBucket.toStatistics(null));
    }

    private static final class Bucket {
        private int total;
        private int pending;
        private int completed;
        private int overdue;

        private void add(boolean isCompleted, boolean isOverdue) {
            total++;
            if (isCompleted) {
                completed++;
            } else {
                pending++;
            }
            if (isOverdue) {
                overdue++;
            }
        }

        private AssigneeStatistics toStatistics(Long assigneeId) {
            return new AssigneeStatistics(
                    assigneeId, total, pending, completed, overdue);
        }
    }
}
