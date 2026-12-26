package com.lifeflow.ui;

import com.lifeflow.model.Task;
import com.lifeflow.model.TaskPriority;
import com.lifeflow.model.TaskStatus;

import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 与 Swing 无关的界面辅助逻辑，便于单元测试。
 */
public final class UiSupport {
    public static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private UiSupport() {
    }

    public static String formatDateTime(LocalDateTime value) {
        return value == null ? "—" : DATE_TIME_FORMAT.format(value);
    }

    /**
     * 将输入框中的文本解析为截止时间；空白表示不设置截止时间。
     */
    public static LocalDateTime parseDeadline(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(text.trim(), DATE_TIME_FORMAT);
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException(
                    "截止时间格式应为 yyyy-MM-dd HH:mm，例如 2026-12-30 17:00");
        }
    }

    public static String statusLabel(TaskStatus status) {
        if (status == null) {
            return "—";
        }
        return status == TaskStatus.COMPLETED ? "已完成" : "待完成";
    }

    public static String priorityLabel(TaskPriority priority) {
        if (priority == null) {
            return "—";
        }
        return switch (priority) {
            case HIGH -> "高";
            case MEDIUM -> "中";
            case LOW -> "低";
        };
    }

    public static String sourceLabel(String sourceType) {
        if (sourceType == null || sourceType.isBlank()) {
            return "—";
        }
        return switch (sourceType) {
            case "manual" -> "手动";
            case "demo" -> "演示";
            case "message", "text_import" -> "消息导入";
            default -> sourceType;
        };
    }

    public static String reminderStatusLabel(String status) {
        if (status == null || status.isBlank()) {
            return "—";
        }
        return switch (status) {
            case "pending" -> "待发送";
            case "sent" -> "已发送";
            case "cancelled" -> "已取消";
            default -> status;
        };
    }

    public static String formatPercent(double value) {
        return String.format(Locale.ROOT, "%.1f%%", value);
    }

    /**
     * 保存对话框里用户可能没有写扩展名，统一补成 .csv。
     */
    public static File withCsvExtension(File file) {
        if (file == null) {
            return null;
        }
        String name = file.getName();
        if (name.toLowerCase(Locale.ROOT).endsWith(".csv")) {
            return file;
        }
        return new File(file.getParentFile(), name + ".csv");
    }

    public static boolean isOverdue(Task task, LocalDateTime now) {
        return task != null
                && task.getStatus() == TaskStatus.PENDING
                && task.getDueAt() != null
                && task.getDueAt().isBefore(now);
    }

    /**
     * 按关键词、状态、课程和负责人筛选任务。null 表示该条件不限制。
     */
    public static List<Task> filterTasks(List<Task> tasks, String keyword, TaskStatus status,
            Long courseId, Long assigneeId) {
        List<Task> result = new ArrayList<Task>();
        if (tasks == null) {
            return result;
        }
        String normalizedKeyword = keyword == null
                ? ""
                : keyword.trim().toLowerCase(Locale.ROOT);
        for (Task task : tasks) {
            if (status != null && task.getStatus() != status) {
                continue;
            }
            if (courseId != null && !courseId.equals(task.getCourseId())) {
                continue;
            }
            if (assigneeId != null && !assigneeId.equals(task.getAssigneeId())) {
                continue;
            }
            if (!normalizedKeyword.isEmpty() && !matchesKeyword(task, normalizedKeyword)) {
                continue;
            }
            result.add(task);
        }
        return result;
    }

    private static boolean matchesKeyword(Task task, String keyword) {
        return contains(task.getTitle(), keyword)
                || contains(task.getDescription(), keyword)
                || contains(task.getSourceType(), keyword);
    }

    private static boolean contains(String text, String keyword) {
        return text != null && text.toLowerCase(Locale.ROOT).contains(keyword);
    }
}
