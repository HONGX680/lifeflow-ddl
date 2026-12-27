package com.lifeflow.export;

import com.lifeflow.common.BusinessException;
import com.lifeflow.common.ServiceResult;
import com.lifeflow.common.ValidationException;
import com.lifeflow.model.Course;
import com.lifeflow.model.Task;
import com.lifeflow.model.TaskPriority;
import com.lifeflow.model.TaskStatus;
import com.lifeflow.model.User;
import com.lifeflow.service.AuthService;
import com.lifeflow.service.CourseService;
import com.lifeflow.statistics.StatisticsService;
import com.lifeflow.statistics.TaskStatistics;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 任务列表与统计快照的 CSV 导出服务。
 *
 * <p>CSV 使用 UTF-8 编码并写入 BOM，方便 Excel 直接打开中文内容。
 * 字段中的逗号、引号和换行会按 CSV 规则转义；以 =、+、-、@ 开头的文本会加单引号前缀，
 * 避免被电子表格识别为公式。</p>
 */
public final class ExportService {

    private static final String BOM = "\uFEFF";
    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final CourseService courseService;
    private final AuthService authService;
    private final StatisticsService statisticsService;

    public ExportService(CourseService courseService, AuthService authService,
            StatisticsService statisticsService) {
        this.courseService = courseService;
        this.authService = authService;
        this.statisticsService = statisticsService;
    }

    public ServiceResult<Path> exportTasks(Path target, List<Task> tasks) {
        try {
            if (target == null) {
                throw new ValidationException("导出文件路径不能为空");
            }
            if (tasks == null) {
                throw new ValidationException("导出任务列表不能为空");
            }
            writeCsv(target, renderTasksCsv(tasks));
            return ServiceResult.success(target);
        } catch (RuntimeException exception) {
            return ServiceResult.failure(exception.getMessage());
        }
    }

    public ServiceResult<Path> exportStatistics(Path target) {
        try {
            if (target == null) {
                throw new ValidationException("导出文件路径不能为空");
            }
            writeCsv(target, renderStatisticsCsv(statisticsService.snapshot()));
            return ServiceResult.success(target);
        } catch (RuntimeException exception) {
            return ServiceResult.failure(exception.getMessage());
        }
    }

    public ServiceResult<Path> exportStatistics(Path target, TaskStatistics statistics) {
        try {
            if (target == null) {
                throw new ValidationException("导出文件路径不能为空");
            }
            if (statistics == null) {
                throw new ValidationException("统计快照不能为空");
            }
            writeCsv(target, renderStatisticsCsv(statistics));
            return ServiceResult.success(target);
        } catch (RuntimeException exception) {
            return ServiceResult.failure(exception.getMessage());
        }
    }

    public String renderTasksCsv(List<Task> tasks) {
        Map<Long, String> courseNames = new HashMap<Long, String>();
        for (Course course : courseService.listCourses(true)) {
            courseNames.put(course.getId(), course.getCode() + " · " + course.getName());
        }
        Map<Long, String> userNames = new HashMap<Long, String>();
        for (User user : authService.listUsers()) {
            userNames.put(user.getId(), user.getDisplayName());
        }

        StringBuilder csv = new StringBuilder(BOM);
        appendRow(csv, "任务ID", "标题", "描述", "课程", "负责人", "截止时间",
                "优先级", "状态", "来源", "创建时间", "完成时间");
        if (tasks != null) {
            for (Task task : tasks) {
                appendRow(csv,
                        String.valueOf(task.getId()),
                        task.getTitle(),
                        task.getDescription(),
                        task.getCourseId() == null
                                ? ""
                                : courseNames.getOrDefault(task.getCourseId(), "未知课程"),
                        task.getAssigneeId() == null
                                ? ""
                                : userNames.getOrDefault(task.getAssigneeId(), "未知成员"),
                        formatDateTime(task.getDueAt()),
                        priorityLabel(task.getPriority()),
                        statusLabel(task.getStatus()),
                        sourceLabel(task.getSourceType()),
                        formatDateTime(task.getCreatedAt()),
                        formatDateTime(task.getCompletedAt()));
            }
        }
        return csv.toString();
    }

    public String renderStatisticsCsv(TaskStatistics statistics) {
        if (statistics == null) {
            throw new ValidationException("统计快照不能为空");
        }
        Map<Long, String> courseNames = new HashMap<Long, String>();
        List<Course> courses = courseService.listCourses(true);
        for (Course course : courses) {
            courseNames.put(course.getId(), course.getCode() + " · " + course.getName());
        }
        Map<Long, String> userNames = new HashMap<Long, String>();
        List<User> users = authService.listUsers();
        for (User user : users) {
            userNames.put(user.getId(), user.getDisplayName());
        }

        StringBuilder csv = new StringBuilder(BOM);
        appendRow(csv, "维度", "项目", "数值");
        appendRow(csv, "概览", "全部任务", String.valueOf(statistics.getTotal()));
        appendRow(csv, "概览", "待完成", String.valueOf(statistics.getPending()));
        appendRow(csv, "概览", "已完成", String.valueOf(statistics.getCompleted()));
        appendRow(csv, "概览", "已逾期", String.valueOf(statistics.getOverdue()));
        appendRow(csv, "概览", "今日到期", String.valueOf(statistics.getDueToday()));
        appendRow(csv, "概览", "7天内到期",
                String.valueOf(statistics.getDueWithinSevenDays()));
        appendRow(csv, "概览", "完成率",
                String.format(Locale.ROOT, "%.1f%%", statistics.getCompletionRate()));
        appendRow(csv, "概览", "未设置截止时间",
                String.valueOf(statistics.getWithoutDueDate()));
        appendRow(csv, "概览", "未关联课程", String.valueOf(statistics.getWithoutCourse()));
        appendRow(csv, "概览", "未分配负责人", String.valueOf(statistics.getUnassigned()));

        appendRow(csv, "状态", "待完成", String.valueOf(statistics.getPending()));
        appendRow(csv, "状态", "已完成", String.valueOf(statistics.getCompleted()));
        for (TaskPriority priority : TaskPriority.values()) {
            appendRow(csv, "优先级", priorityLabel(priority),
                    String.valueOf(statistics.getPriorityCounts().getOrDefault(priority, 0)));
        }
        for (Course course : courses) {
            appendRow(csv, "课程", courseNames.get(course.getId()),
                    String.valueOf(statistics.getCourseCounts()
                            .getOrDefault(course.getId(), 0)));
        }
        for (Map.Entry<Long, Integer> entry : statistics.getCourseCounts().entrySet()) {
            if (!courseNames.containsKey(entry.getKey())) {
                appendRow(csv, "课程", "未知课程（" + entry.getKey() + "）",
                        String.valueOf(entry.getValue()));
            }
        }
        if (statistics.getWithoutCourse() > 0) {
            appendRow(csv, "课程", "未关联课程",
                    String.valueOf(statistics.getWithoutCourse()));
        }
        for (User user : users) {
            appendRow(csv, "负责人", userNames.get(user.getId()),
                    String.valueOf(statistics.getAssigneeCounts()
                            .getOrDefault(user.getId(), 0)));
        }
        for (Map.Entry<Long, Integer> entry : statistics.getAssigneeCounts().entrySet()) {
            if (!userNames.containsKey(entry.getKey())) {
                appendRow(csv, "负责人", "未知成员（" + entry.getKey() + "）",
                        String.valueOf(entry.getValue()));
            }
        }
        if (statistics.getUnassigned() > 0) {
            appendRow(csv, "负责人", "未分配",
                    String.valueOf(statistics.getUnassigned()));
        }
        return csv.toString();
    }

    private static void appendRow(StringBuilder csv, String... fields) {
        for (int index = 0; index < fields.length; index++) {
            if (index > 0) {
                csv.append(',');
            }
            csv.append(escapeCsv(fields[index]));
        }
        csv.append("\r\n");
    }

    private static String escapeCsv(String value) {
        String text = value == null ? "" : value;
        if (startsWithFormulaCharacter(text)) {
            text = "'" + text;
        }
        boolean needsQuotes = text.indexOf(',') >= 0
                || text.indexOf('"') >= 0
                || text.indexOf('\n') >= 0
                || text.indexOf('\r') >= 0;
        if (!needsQuotes) {
            return text;
        }
        return '"' + text.replace("\"", "\"\"") + '"';
    }

    private static boolean startsWithFormulaCharacter(String text) {
        if (text.isEmpty()) {
            return false;
        }
        char first = text.charAt(0);
        return first == '=' || first == '+' || first == '-' || first == '@';
    }

    private static void writeCsv(Path target, String content) {
        try {
            Path absolute = target.toAbsolutePath();
            Path parent = absolute.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(absolute, content, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new BusinessException("写入导出文件失败：" + exception.getMessage(), exception);
        }
    }

    private static String formatDateTime(LocalDateTime value) {
        return value == null ? "" : DATE_TIME_FORMAT.format(value);
    }

    private static String priorityLabel(TaskPriority priority) {
        if (priority == null) {
            return "";
        }
        return switch (priority) {
            case HIGH -> "高";
            case MEDIUM -> "中";
            case LOW -> "低";
        };
    }

    private static String statusLabel(TaskStatus status) {
        if (status == null) {
            return "";
        }
        return status == TaskStatus.COMPLETED ? "已完成" : "待完成";
    }

    private static String sourceLabel(String sourceType) {
        if (sourceType == null || sourceType.isBlank()) {
            return "";
        }
        return switch (sourceType) {
            case "manual" -> "手动";
            case "demo" -> "演示";
            case "message", "text_import" -> "消息导入";
            case "http" -> "HTTP";
            default -> sourceType;
        };
    }
}
