package com.lifeflow.model;

public enum TaskPriority {
    HIGH("high"),
    MEDIUM("medium"),
    LOW("low");

    private final String value;

    TaskPriority(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static TaskPriority fromValue(String value) {
        for (TaskPriority priority : values()) {
            if (priority.value.equalsIgnoreCase(value)) {
                return priority;
            }
        }
        throw new IllegalArgumentException("未知任务优先级：" + value);
    }
}
