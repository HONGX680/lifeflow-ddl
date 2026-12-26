package com.lifeflow.ui;

import com.lifeflow.model.Task;
import com.lifeflow.model.TaskPriority;
import com.lifeflow.model.TaskStatus;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UiSupportTest {
    @Test
    void parsesAndFormatsDeadlines() {
        assertEquals(LocalDateTime.of(2026, 12, 30, 17, 0),
                UiSupport.parseDeadline("2026-12-30 17:00"));
        assertNull(UiSupport.parseDeadline("   "));
        assertNull(UiSupport.parseDeadline(null));
        assertEquals("2026-12-30 17:00",
                UiSupport.formatDateTime(LocalDateTime.of(2026, 12, 30, 17, 0)));
        assertEquals("—", UiSupport.formatDateTime(null));
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> UiSupport.parseDeadline("2026/12/30"));
        assertTrue(error.getMessage().contains("yyyy-MM-dd HH:mm"));
    }

    @Test
    void formatsReminderStatusesPercentagesAndCsvExtensions() {
        assertEquals("待发送", UiSupport.reminderStatusLabel("pending"));
        assertEquals("已发送", UiSupport.reminderStatusLabel("sent"));
        assertEquals("已取消", UiSupport.reminderStatusLabel("cancelled"));
        assertEquals("other", UiSupport.reminderStatusLabel("other"));
        assertEquals("—", UiSupport.reminderStatusLabel(null));
        assertEquals("消息导入", UiSupport.sourceLabel("text_import"));
        assertEquals("12.5%", UiSupport.formatPercent(12.5));

        assertEquals(new File("tasks.csv"), UiSupport.withCsvExtension(new File("tasks")));
        assertEquals(new File("tasks.CSV"), UiSupport.withCsvExtension(new File("tasks.CSV")));
        assertEquals(new File("out/tasks.csv"),
                UiSupport.withCsvExtension(new File("out/tasks")));
        assertNull(UiSupport.withCsvExtension(null));
    }

    @Test
    void filtersByKeywordStatusCourseAndAssignee() {
        LocalDateTime due = LocalDateTime.of(2026, 12, 30, 17, 0);
        Task report = task(1, "提交实验报告", "包含测试和截图", 10L, due,
                TaskStatus.PENDING, 100L);
        Task otherCourse = task(2, "提交实验报告", "课程不同", 20L, due,
                TaskStatus.PENDING, 100L);
        Task completed = task(3, "报告已完成", "状态不同", 10L, due,
                TaskStatus.COMPLETED, 100L);
        Task otherAssignee = task(4, "报告待分配", "负责人不同", 10L, due,
                TaskStatus.PENDING, 200L);
        List<Task> tasks = List.of(report, otherCourse, completed, otherAssignee);

        assertEquals(List.of(report), UiSupport.filterTasks(
                tasks, "报告", TaskStatus.PENDING, 10L, 100L));
        assertEquals(List.of(report, otherCourse, completed, otherAssignee),
                UiSupport.filterTasks(tasks, "", null, null, null));
        assertEquals(List.of(report), UiSupport.filterTasks(
                tasks, "测试", null, null, null));
        assertEquals(List.of(otherAssignee), UiSupport.filterTasks(
                tasks, "", TaskStatus.PENDING, 10L, 200L));
        assertEquals(List.of(), UiSupport.filterTasks(
                tasks, "不存在的关键词", null, null, null));
        assertTrue(UiSupport.filterTasks(null, "", null, null, null).isEmpty());
    }

    @Test
    void detectsOverdueOnlyForPendingTasksWithPastDeadlines() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 26, 12, 0);
        Task pending = task(1, "待完成", "", null, now.minusMinutes(1),
                TaskStatus.PENDING, null);
        Task completed = task(2, "已完成", "", null, now.minusDays(1),
                TaskStatus.COMPLETED, null);
        Task withoutDeadline = task(3, "无截止时间", "", null, null,
                TaskStatus.PENDING, null);

        assertTrue(UiSupport.isOverdue(pending, now));
        assertFalse(UiSupport.isOverdue(completed, now));
        assertFalse(UiSupport.isOverdue(withoutDeadline, now));
        assertFalse(UiSupport.isOverdue(null, now));
    }

    @Test
    void tableModelResolvesCourseAndAssigneeNames() {
        Task pendingTask = task(1, "提交实验报告", "包含测试和截图", 10L,
                LocalDateTime.of(2026, 12, 30, 17, 0), TaskStatus.PENDING, 100L);
        Map<Long, String> courseNames = new HashMap<Long, String>();
        courseNames.put(10L, "JAVA-01 · Java 程序设计");
        Map<Long, String> userNames = new HashMap<Long, String>();
        userNames.put(100L, "演示成员");

        TaskTableModel model = new TaskTableModel();
        model.setTasks(List.of(pendingTask), courseNames, userNames);

        assertEquals(1, model.getRowCount());
        assertEquals(7, model.getColumnCount());
        assertEquals("待完成", model.getValueAt(0, 0));
        assertEquals("提交实验报告", model.getValueAt(0, 1));
        assertEquals("JAVA-01 · Java 程序设计", model.getValueAt(0, 2));
        assertEquals("2026-12-30 17:00", model.getValueAt(0, 3));
        assertEquals("中", model.getValueAt(0, 4));
        assertEquals("演示成员", model.getValueAt(0, 5));
        assertEquals("手动", model.getValueAt(0, 6));

        pendingTask.setStatus(TaskStatus.COMPLETED);
        pendingTask.setDueAt(null);
        pendingTask.setCourseId(null);
        pendingTask.setAssigneeId(null);
        model.setTasks(List.of(pendingTask), courseNames, userNames);
        assertEquals("已完成", model.getValueAt(0, 0));
        assertEquals("—", model.getValueAt(0, 2));
        assertEquals("—", model.getValueAt(0, 3));
        assertEquals("未分配", model.getValueAt(0, 5));
    }

    private static Task task(long id, String title, String description, Long courseId,
            LocalDateTime dueAt, TaskStatus status, Long assigneeId) {
        Task task = new Task(title, description, courseId, dueAt, TaskPriority.MEDIUM,
                assigneeId);
        task.setId(id);
        task.setStatus(status);
        return task;
    }
}
