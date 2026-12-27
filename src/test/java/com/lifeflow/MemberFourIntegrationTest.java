package com.lifeflow;

import com.lifeflow.common.ServiceResult;
import com.lifeflow.model.Course;
import com.lifeflow.model.Reminder;
import com.lifeflow.model.Task;
import com.lifeflow.model.TaskPriority;
import com.lifeflow.model.User;
import com.lifeflow.model.UserRole;
import com.lifeflow.reminder.DueReminder;
import com.lifeflow.statistics.AssigneeStatistics;
import com.lifeflow.statistics.TaskStatistics;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MemberFourIntegrationTest {

    private static final LocalDateTime DUE = LocalDateTime.of(2026, 12, 30, 17, 0);

    @TempDir
    Path tempDirectory;

    @Test
    void reminderIsCreatedListedAndClaimedOnce() {
        DataLayer layer = DataLayer.open(tempDirectory.resolve("reminder-lifecycle.db"));
        Task task = success(layer.taskService().createTask(new Task(
                "提交提醒测试报告", "", null, DUE, TaskPriority.MEDIUM, null)));
        LocalDateTime remindAt = LocalDateTime.of(2026, 12, 30, 16, 0);

        Reminder reminder = success(
                layer.reminderService().createReminder(task.getId(), remindAt));
        assertTrue(reminder.getId() > 0);
        assertEquals("pending", reminder.getStatus());
        assertEquals(1, layer.reminderService().listReminders(task.getId()).size());

        assertTrue(layer.reminderService().claimDue(remindAt.minusMinutes(1)).isEmpty());

        List<DueReminder> claimed = layer.reminderService().claimDue(remindAt);
        assertEquals(1, claimed.size());
        assertEquals(task.getId(), claimed.get(0).getTask().getId());
        assertEquals(remindAt, claimed.get(0).getReminder().getRemindAt());
        assertEquals("sent", claimed.get(0).getReminder().getStatus());
        assertEquals(remindAt, claimed.get(0).getReminder().getSentAt());

        assertTrue(layer.reminderService().claimDue(remindAt.plusMinutes(1)).isEmpty());
        Reminder stored = layer.reminderService().listReminders(task.getId()).get(0);
        assertEquals("sent", stored.getStatus());
        assertEquals(remindAt, stored.getSentAt());
    }

    @Test
    void duplicateAndInvalidRemindersAreRejected() {
        DataLayer layer = DataLayer.open(tempDirectory.resolve("reminder-validation.db"));
        Task task = success(layer.taskService().createTask(new Task(
                "提交提醒校验报告", "", null, DUE, TaskPriority.MEDIUM, null)));
        LocalDateTime remindAt = DUE.minusHours(1);

        success(layer.reminderService().createReminder(task.getId(), remindAt));
        ServiceResult<Reminder> duplicate =
                layer.reminderService().createReminder(task.getId(), remindAt);
        assertFalse(duplicate.isOk());
        assertTrue(duplicate.getMessage().contains("已有提醒"));

        ServiceResult<Reminder> missing =
                layer.reminderService().createReminder(99_999L, remindAt);
        assertFalse(missing.isOk());
        assertTrue(missing.getMessage().contains("任务不存在"));

        ServiceResult<Reminder> nullTime =
                layer.reminderService().createReminder(task.getId(), null);
        assertFalse(nullTime.isOk());
        assertTrue(nullTime.getMessage().contains("提醒时间不能为空"));

        success(layer.taskService().completeTask(task.getId()));
        ServiceResult<Reminder> completed =
                layer.reminderService().createReminder(task.getId(), DUE.minusHours(2));
        assertFalse(completed.isOk());
        assertTrue(completed.getMessage().contains("任务已完成"));
    }

    @Test
    void cancelledReminderIsNotClaimedAndSentReminderCannotBeCancelled() {
        DataLayer layer = DataLayer.open(tempDirectory.resolve("reminder-cancel.db"));
        Task task = success(layer.taskService().createTask(new Task(
                "提交取消提醒测试报告", "", null, DUE, TaskPriority.MEDIUM, null)));
        LocalDateTime firstTime = LocalDateTime.of(2026, 12, 30, 16, 0);
        Reminder first =
                success(layer.reminderService().createReminder(task.getId(), firstTime));

        success(layer.reminderService().cancelReminder(first.getId()));
        assertEquals("cancelled", layer.reminderService().listReminders(task.getId())
                .get(0).getStatus());
        assertTrue(layer.reminderService().claimDue(firstTime).isEmpty());

        LocalDateTime secondTime = firstTime.plusMinutes(10);
        Reminder second =
                success(layer.reminderService().createReminder(task.getId(), secondTime));
        assertEquals(1, layer.reminderService().claimDue(secondTime).size());
        ServiceResult<Void> cancelSent =
                layer.reminderService().cancelReminder(second.getId());
        assertFalse(cancelSent.isOk());
        assertTrue(cancelSent.getMessage().contains("无法取消"));
    }

    @Test
    void cancelledReminderCanBeReactivatedAndOnlyPendingOrSentBlocks() {
        DataLayer layer = DataLayer.open(tempDirectory.resolve("reminder-reactivate.db"));
        Task task = success(layer.taskService().createTask(new Task(
                "重新设置提醒", "", null, DUE, TaskPriority.MEDIUM, null)));
        LocalDateTime remindAt = DUE.minusHours(1);

        Reminder original =
                success(layer.reminderService().createReminder(task.getId(), remindAt));
        success(layer.reminderService().cancelReminder(original.getId()));

        Reminder reactivated =
                success(layer.reminderService().createReminder(task.getId(), remindAt));
        assertEquals(original.getId(), reactivated.getId());
        assertEquals("pending", reactivated.getStatus());
        assertNull(reactivated.getSentAt());
        assertEquals(1, layer.reminderService().listReminders(task.getId()).size());

        ServiceResult<Reminder> duplicatePending =
                layer.reminderService().createReminder(task.getId(), remindAt);
        assertFalse(duplicatePending.isOk());
        assertTrue(duplicatePending.getMessage().contains("已有提醒"));

        assertEquals(1, layer.reminderService().claimDue(remindAt).size());
        ServiceResult<Reminder> duplicateSent =
                layer.reminderService().createReminder(task.getId(), remindAt);
        assertFalse(duplicateSent.isOk());
        assertTrue(duplicateSent.getMessage().contains("已有提醒"));
    }

    @Test
    void dueReminderForCompletedTaskIsCancelledInsteadOfNotified() {
        DataLayer layer = DataLayer.open(tempDirectory.resolve("reminder-completed.db"));
        Task task = success(layer.taskService().createTask(new Task(
                "已完成任务的提醒", "", null, DUE, TaskPriority.MEDIUM, null)));
        LocalDateTime remindAt = DUE.minusHours(1);
        success(layer.reminderService().createReminder(task.getId(), remindAt));
        success(layer.taskService().completeTask(task.getId()));

        assertTrue(layer.reminderService().claimDue(remindAt).isEmpty());
        Reminder stored = layer.reminderService().listReminders(task.getId()).get(0);
        assertEquals("cancelled", stored.getStatus());
    }

    @Test
    void statisticsSnapshotSummarizesTasks() {
        DataLayer layer = DataLayer.open(tempDirectory.resolve("statistics.db"));
        LocalDateTime now = LocalDateTime.of(2026, 12, 26, 12, 0);
        User alice = success(layer.authService().createUser(
                "alice04", "secret123", "成员甲", UserRole.MEMBER));
        User bob = success(layer.authService().createUser(
                "bob04", "secret123", "成员乙", UserRole.MEMBER));
        Course javaCourse = success(
                layer.courseService().createCourse("Java 程序设计", "JAVA-04"));
        Course practice = success(
                layer.courseService().createCourse("软件工程实训", "SE-04"));

        createTask(layer, "已逾期任务", javaCourse.getId(),
                now.minusDays(1), TaskPriority.HIGH, alice.getId());
        createTask(layer, "今日到期任务", practice.getId(),
                now.plusHours(5), TaskPriority.MEDIUM, bob.getId());
        createTask(layer, "三天后到期任务", javaCourse.getId(),
                now.plusDays(3), TaskPriority.LOW, alice.getId());
        createTask(layer, "无截止任务", null, null, TaskPriority.HIGH, null);
        Task completed = createTask(layer, "已完成任务", practice.getId(),
                now.plusDays(1), TaskPriority.HIGH, bob.getId());
        success(layer.taskService().completeTask(completed.getId()));

        TaskStatistics statistics = layer.statisticsService().snapshot(now);

        assertEquals(5, statistics.getTotal());
        assertEquals(4, statistics.getPending());
        assertEquals(1, statistics.getCompleted());
        assertEquals(1, statistics.getOverdue());
        assertEquals(1, statistics.getDueToday());
        assertEquals(2, statistics.getDueWithinSevenDays());
        assertEquals(1, statistics.getWithoutDueDate());
        assertEquals(20.0, statistics.getCompletionRate(), 0.001);
        assertEquals(3, statistics.getPriorityCounts().get(TaskPriority.HIGH));
        assertEquals(1, statistics.getPriorityCounts().get(TaskPriority.MEDIUM));
        assertEquals(1, statistics.getPriorityCounts().get(TaskPriority.LOW));
        assertEquals(2, statistics.getCourseCounts().get(javaCourse.getId()));
        assertEquals(2, statistics.getCourseCounts().get(practice.getId()));
        assertEquals(1, statistics.getWithoutCourse());
        assertEquals(2, statistics.getAssigneeCounts().get(alice.getId()));
        assertEquals(2, statistics.getAssigneeCounts().get(bob.getId()));
        assertEquals(1, statistics.getUnassigned());

        assertEquals(2, statistics.getAssigneeStatistics().size());
        AssigneeStatistics aliceStats =
                statistics.getAssigneeStatistics().get(alice.getId());
        assertNotNull(aliceStats);
        assertEquals(2, aliceStats.getTotal());
        assertEquals(2, aliceStats.getPending());
        assertEquals(0, aliceStats.getCompleted());
        assertEquals(1, aliceStats.getOverdue());
        assertEquals(0.0, aliceStats.getCompletionRate(), 0.001);

        AssigneeStatistics bobStats = statistics.getAssigneeStatistics().get(bob.getId());
        assertNotNull(bobStats);
        assertEquals(2, bobStats.getTotal());
        assertEquals(1, bobStats.getPending());
        assertEquals(1, bobStats.getCompleted());
        assertEquals(0, bobStats.getOverdue());
        assertEquals(50.0, bobStats.getCompletionRate(), 0.001);

        AssigneeStatistics unassignedStats = statistics.getUnassignedStatistics();
        assertNotNull(unassignedStats);
        assertNull(unassignedStats.getAssigneeId());
        assertEquals(1, unassignedStats.getTotal());
        assertEquals(1, unassignedStats.getPending());
        assertEquals(0, unassignedStats.getCompleted());
        assertEquals(0, unassignedStats.getOverdue());
        assertEquals(0.0, unassignedStats.getCompletionRate(), 0.001);
    }

    @Test
    void emptyStatisticsHaveZeroValues() {
        DataLayer layer = DataLayer.open(tempDirectory.resolve("statistics-empty.db"));
        TaskStatistics statistics =
                layer.statisticsService().snapshot(LocalDateTime.of(2026, 12, 26, 12, 0));

        assertEquals(0, statistics.getTotal());
        assertEquals(0, statistics.getPending());
        assertEquals(0, statistics.getCompleted());
        assertEquals(0, statistics.getOverdue());
        assertEquals(0, statistics.getDueToday());
        assertEquals(0, statistics.getDueWithinSevenDays());
        assertEquals(0, statistics.getWithoutDueDate());
        assertEquals(0.0, statistics.getCompletionRate(), 0.001);
        assertEquals(0, statistics.getPriorityCounts().get(TaskPriority.HIGH));
        assertEquals(0, statistics.getPriorityCounts().get(TaskPriority.MEDIUM));
        assertEquals(0, statistics.getPriorityCounts().get(TaskPriority.LOW));
        assertTrue(statistics.getCourseCounts().isEmpty());
        assertTrue(statistics.getAssigneeCounts().isEmpty());
        assertTrue(statistics.getAssigneeStatistics().isEmpty());
        assertEquals(0, statistics.getUnassignedStatistics().getTotal());
        assertEquals(0, statistics.getWithoutCourse());
        assertEquals(0, statistics.getUnassigned());
    }

    @Test
    void taskExportWritesBomEscapedCsvAndLabels() throws Exception {
        DataLayer layer = DataLayer.open(tempDirectory.resolve("export-tasks.db"));
        User user = success(layer.authService().createUser(
                "export04", "secret123", "导出成员", UserRole.MEMBER));
        Course course = success(
                layer.courseService().createCourse("Java 程序设计", "JAVA-01"));
        Task task = new Task(
                "导出任务",
                "第一行，含逗号, 引号\" 和换行\n第二行",
                course.getId(),
                DUE,
                TaskPriority.HIGH,
                user.getId());
        task.setSourceType("text_import");
        Task created = success(layer.taskService().createTask(task));

        Path target = tempDirectory.resolve("exports/tasks.csv");
        ServiceResult<Path> result =
                layer.exportService().exportTasks(target, List.of(created));
        assertTrue(result.isOk(), result.getMessage());
        assertEquals(target, result.getValue());
        assertTrue(Files.exists(target));

        String csv = Files.readString(target, StandardCharsets.UTF_8);
        assertTrue(csv.startsWith("\uFEFF"));
        assertTrue(csv.contains("任务ID,标题,描述,课程,负责人,截止时间,优先级,状态,来源,创建时间,完成时间\r\n"));
        assertTrue(csv.contains("\"第一行，含逗号, 引号\"\" 和换行\n第二行\""));
        assertTrue(csv.contains("JAVA-01 · Java 程序设计"));
        assertTrue(csv.contains("导出成员"));
        assertTrue(csv.contains("2026-12-30 17:00"));
        assertTrue(csv.contains(",高,待完成,消息导入,"));
    }

    @Test
    void statisticsExportIncludesSummaryAndBreakdowns() throws Exception {
        DataLayer layer = DataLayer.open(tempDirectory.resolve("export-statistics.db"));
        LocalDateTime now = LocalDateTime.of(2026, 12, 26, 12, 0);
        User user = success(layer.authService().createUser(
                "stats04", "secret123", "统计成员", UserRole.MEMBER));
        Course course = success(
                layer.courseService().createCourse("Java 程序设计", "JAVA-01"));
        createTask(layer, "统计待完成任务", course.getId(),
                now.plusDays(1), TaskPriority.HIGH, user.getId());
        Task completed = createTask(layer, "统计已完成任务", course.getId(),
                now.plusDays(2), TaskPriority.HIGH, user.getId());
        success(layer.taskService().completeTask(completed.getId()));
        TaskStatistics statistics = layer.statisticsService().snapshot(now);

        Path snapshotFile = tempDirectory.resolve("exports/statistics.csv");
        ServiceResult<Path> snapshotResult = layer.exportService()
                .exportStatistics(snapshotFile, statistics);
        assertTrue(snapshotResult.isOk(), snapshotResult.getMessage());
        String snapshotCsv = Files.readString(snapshotFile, StandardCharsets.UTF_8);
        assertTrue(snapshotCsv.startsWith("\uFEFF"));
        assertTrue(snapshotCsv.contains("维度,项目,数值\r\n"));
        assertTrue(snapshotCsv.contains("概览,全部任务,2\r\n"));
        assertTrue(snapshotCsv.contains("概览,完成率,50.0%\r\n"));
        assertTrue(snapshotCsv.contains("概览,未分配负责人,0\r\n"));
        assertTrue(snapshotCsv.contains("状态,待完成,1\r\n"));
        assertTrue(snapshotCsv.contains("优先级,高,2\r\n"));
        assertTrue(snapshotCsv.contains("课程,JAVA-01 · Java 程序设计,2\r\n"));
        assertTrue(snapshotCsv.contains("负责人,统计成员,2\r\n"));

        Path currentFile = tempDirectory.resolve("exports/statistics-current.csv");
        ServiceResult<Path> currentResult =
                layer.exportService().exportStatistics(currentFile);
        assertTrue(currentResult.isOk(), currentResult.getMessage());
        String currentCsv = Files.readString(currentFile, StandardCharsets.UTF_8);
        assertTrue(currentCsv.contains("概览,全部任务,2\r\n"));
    }

    @Test
    void taskExportProtectsFormulaCharactersAndKeepsCsvEscaping() throws Exception {
        DataLayer layer = DataLayer.open(tempDirectory.resolve("export-formula.db"));
        User user = success(layer.authService().createUser(
                "formula04", "secret123", "+公式成员", UserRole.MEMBER));
        Course course = success(
                layer.courseService().createCourse("公式课程", "=F01"));
        Task equal = success(layer.taskService().createTask(new Task(
                "=SUM(A1,B1)", "=1,2\n第二行", course.getId(), DUE,
                TaskPriority.MEDIUM, user.getId())));
        Task plus = success(layer.taskService().createTask(new Task(
                "+标题", "+内容", course.getId(), DUE, TaskPriority.MEDIUM,
                user.getId())));
        Task minus = success(layer.taskService().createTask(new Task(
                "-标题", "-内容", course.getId(), DUE, TaskPriority.MEDIUM,
                user.getId())));
        Task at = success(layer.taskService().createTask(new Task(
                "@标题", "@内容", course.getId(), DUE, TaskPriority.MEDIUM,
                user.getId())));

        Path target = tempDirectory.resolve("exports/formula.csv");
        ServiceResult<Path> result = layer.exportService()
                .exportTasks(target, List.of(equal, plus, minus, at));
        assertTrue(result.isOk(), result.getMessage());
        String csv = Files.readString(target, StandardCharsets.UTF_8);

        assertTrue(csv.startsWith("\uFEFF"));
        assertTrue(csv.contains("\"'=SUM(A1,B1)\""));
        assertTrue(csv.contains("\"'=1,2\n第二行\""));
        assertTrue(csv.contains("'+标题"));
        assertTrue(csv.contains("'+内容"));
        assertTrue(csv.contains("'-标题"));
        assertTrue(csv.contains("'-内容"));
        assertTrue(csv.contains("'@标题"));
        assertTrue(csv.contains("'@内容"));
        assertTrue(csv.contains("'=F01 · 公式课程"));
        assertTrue(csv.contains("'+公式成员"));
    }

    @Test
    void exportRejectsMissingArguments() {
        DataLayer layer = DataLayer.open(tempDirectory.resolve("export-validation.db"));

        assertFalse(layer.exportService().exportTasks(null, List.of()).isOk());
        assertFalse(layer.exportService().exportTasks(
                tempDirectory.resolve("none.csv"), null).isOk());
        assertFalse(layer.exportService().exportStatistics(null).isOk());
        assertFalse(layer.exportService().exportStatistics(
                tempDirectory.resolve("none.csv"), null).isOk());
    }

    private static Task createTask(DataLayer layer, String title, Long courseId,
            LocalDateTime dueAt, TaskPriority priority, Long assigneeId) {
        Task task = success(layer.taskService().createTask(new Task(
                title, "", courseId, dueAt, priority, assigneeId)));
        assertNotNull(task.getId());
        return task;
    }

    private static <T> T success(ServiceResult<T> result) {
        assertTrue(result.isOk(), result.getMessage());
        return result.getValue();
    }
}
