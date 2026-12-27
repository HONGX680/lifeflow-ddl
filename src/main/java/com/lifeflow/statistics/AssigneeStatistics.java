package com.lifeflow.statistics;

/**
 * 单个负责人名下的任务进度快照。
 *
 * <p>{@code assigneeId} 为 null 时表示未分配负责人的任务。</p>
 */
public final class AssigneeStatistics {

    private final Long assigneeId;
    private final int total;
    private final int pending;
    private final int completed;
    private final int overdue;
    private final double completionRate;

    public AssigneeStatistics(Long assigneeId, int total, int pending, int completed,
            int overdue) {
        this.assigneeId = assigneeId;
        this.total = total;
        this.pending = pending;
        this.completed = completed;
        this.overdue = overdue;
        this.completionRate = completionRate(completed, total);
    }

    static double completionRate(int completed, int total) {
        return total == 0
                ? 0.0
                : Math.round(completed * 1000.0 / total) / 10.0;
    }

    public Long getAssigneeId() {
        return assigneeId;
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

    /** 完成率，范围 0.0 到 100.0，保留一位小数。 */
    public double getCompletionRate() {
        return completionRate;
    }
}
