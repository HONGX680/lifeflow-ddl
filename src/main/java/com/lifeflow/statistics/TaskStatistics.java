package com.lifeflow.statistics;

import com.lifeflow.model.TaskPriority;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 一次任务统计快照，供界面和导出模块使用。
 */
public final class TaskStatistics {

    private final int total;
    private final int pending;
    private final int completed;
    private final int overdue;
    private final int dueToday;
    private final int dueWithinSevenDays;
    private final int withoutDueDate;
    private final double completionRate;
    private final Map<TaskPriority, Integer> priorityCounts;
    private final Map<Long, Integer> courseCounts;
    private final Map<Long, Integer> assigneeCounts;
    private final int withoutCourse;
    private final int unassigned;
    private final Map<Long, AssigneeStatistics> assigneeStatistics;
    private final AssigneeStatistics unassignedStatistics;

    public TaskStatistics(int total, int pending, int completed, int overdue,
            int dueToday, int dueWithinSevenDays, int withoutDueDate,
            double completionRate, Map<TaskPriority, Integer> priorityCounts,
            Map<Long, Integer> courseCounts, Map<Long, Integer> assigneeCounts,
            int withoutCourse, int unassigned) {
        this(total, pending, completed, overdue, dueToday, dueWithinSevenDays,
                withoutDueDate, completionRate, priorityCounts, courseCounts,
                assigneeCounts, withoutCourse, unassigned,
                Collections.emptyMap(), new AssigneeStatistics(null, 0, 0, 0, 0));
    }

    public TaskStatistics(int total, int pending, int completed, int overdue,
            int dueToday, int dueWithinSevenDays, int withoutDueDate,
            double completionRate, Map<TaskPriority, Integer> priorityCounts,
            Map<Long, Integer> courseCounts, Map<Long, Integer> assigneeCounts,
            int withoutCourse, int unassigned,
            Map<Long, AssigneeStatistics> assigneeStatistics,
            AssigneeStatistics unassignedStatistics) {
        this.total = total;
        this.pending = pending;
        this.completed = completed;
        this.overdue = overdue;
        this.dueToday = dueToday;
        this.dueWithinSevenDays = dueWithinSevenDays;
        this.withoutDueDate = withoutDueDate;
        this.completionRate = completionRate;
        this.priorityCounts = priorityCounts == null
                ? Collections.emptyMap()
                : Collections.unmodifiableMap(
                        new EnumMap<TaskPriority, Integer>(priorityCounts));
        this.courseCounts = courseCounts == null
                ? Collections.emptyMap()
                : Collections.unmodifiableMap(
                        new LinkedHashMap<Long, Integer>(courseCounts));
        this.assigneeCounts = assigneeCounts == null
                ? Collections.emptyMap()
                : Collections.unmodifiableMap(
                        new LinkedHashMap<Long, Integer>(assigneeCounts));
        this.withoutCourse = withoutCourse;
        this.unassigned = unassigned;
        this.assigneeStatistics = assigneeStatistics == null
                ? Collections.emptyMap()
                : Collections.unmodifiableMap(
                        new LinkedHashMap<Long, AssigneeStatistics>(assigneeStatistics));
        this.unassignedStatistics = unassignedStatistics == null
                ? new AssigneeStatistics(null, 0, 0, 0, 0)
                : unassignedStatistics;
    }

    public int getTotal() {
        return total;
    }

    public int getPending() {
        return pending;
    }

    public int getCompleted() {
        return completed;
    }

    public int getOverdue() {
        return overdue;
    }

    public int getDueToday() {
        return dueToday;
    }

    public int getDueWithinSevenDays() {
        return dueWithinSevenDays;
    }

    public int getWithoutDueDate() {
        return withoutDueDate;
    }

    /** 完成率，范围 0.0 到 100.0，保留一位小数。 */
    public double getCompletionRate() {
        return completionRate;
    }

    public Map<TaskPriority, Integer> getPriorityCounts() {
        return priorityCounts;
    }

    public Map<Long, Integer> getCourseCounts() {
        return courseCounts;
    }

    public Map<Long, Integer> getAssigneeCounts() {
        return assigneeCounts;
    }

    public int getWithoutCourse() {
        return withoutCourse;
    }

    public int getUnassigned() {
        return unassigned;
    }

    /** 按负责人 ID 索引的负责人进度，未包含名下没有任务的负责人。 */
    public Map<Long, AssigneeStatistics> getAssigneeStatistics() {
        return assigneeStatistics;
    }

    /** 未分配负责人的任务进度。 */
    public AssigneeStatistics getUnassignedStatistics() {
        return unassignedStatistics;
    }
}
