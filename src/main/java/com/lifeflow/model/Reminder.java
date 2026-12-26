package com.lifeflow.model;

import java.time.LocalDateTime;

public final class Reminder extends AbstractEntity {
    private long taskId;
    private LocalDateTime remindAt;
    private String status;
    private LocalDateTime sentAt;

    public Reminder() {
    }

    public Reminder(long taskId, LocalDateTime remindAt) {
        this.taskId = taskId;
        this.remindAt = remindAt;
        this.status = "pending";
    }

    public long getTaskId() {
        return taskId;
    }

    public void setTaskId(long taskId) {
        this.taskId = taskId;
    }

    public LocalDateTime getRemindAt() {
        return remindAt;
    }

    public void setRemindAt(LocalDateTime remindAt) {
        this.remindAt = remindAt;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getSentAt() {
        return sentAt;
    }

    public void setSentAt(LocalDateTime sentAt) {
        this.sentAt = sentAt;
    }
}
