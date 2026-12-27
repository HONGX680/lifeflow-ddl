package com.lifeflow.backup;

import com.lifeflow.DataLayer;
import com.lifeflow.common.ServiceResult;
import com.lifeflow.model.Course;
import com.lifeflow.model.Task;
import com.lifeflow.model.TaskPriority;
import com.lifeflow.model.User;
import com.lifeflow.model.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BackupServiceTest {

    @TempDir
    Path tempDirectory;

    @Test
    void backupContainsSnapshotAndConfirmedRestoreRestoresIt() throws Exception {
        DataLayer layer = DataLayer.open(tempDirectory.resolve("live.db"));
        User user = success(layer.authService().createUser(
                "backup04", "secret123", "备份成员", UserRole.MEMBER));
        Course course = success(
                layer.courseService().createCourse("数据库课程", "DB-04"));
        success(layer.taskService().createTask(new Task(
                "原始任务", "备份前内容", course.getId(),
                LocalDateTime.of(2026, 12, 30, 17, 0), TaskPriority.HIGH,
                user.getId())));

        BackupService backupService = new BackupService(layer.database());
        Path backup = tempDirectory.resolve("backups/manual.db");
        ServiceResult<Path> backupResult = backupService.backup(backup);
        assertTrue(backupResult.isOk(), backupResult.getMessage());
        assertEquals(backup.toAbsolutePath().normalize(), backupResult.getValue());
        assertTrue(Files.isRegularFile(backup));

        DataLayer backupLayer = DataLayer.open(backup);
        assertEquals(1, backupLayer.taskService().listTasks().size());
        assertEquals("原始任务", backupLayer.taskService().listTasks().get(0).getTitle());

        success(layer.taskService().createTask(new Task(
                "备份后新增", "", null, null, TaskPriority.LOW, null)));
        assertEquals(2, layer.taskService().listTasks().size());

        ServiceResult<Void> unconfirmed = backupService.restore(backup, false);
        assertFalse(unconfirmed.isOk());
        assertTrue(unconfirmed.getMessage().contains("确认"));
        assertEquals(2, layer.taskService().listTasks().size());

        ServiceResult<Void> restored = backupService.restore(backup, true);
        assertTrue(restored.isOk(), restored.getMessage());
        List<Task> tasks = layer.taskService().listTasks();
        assertEquals(1, tasks.size());
        assertEquals("原始任务", tasks.get(0).getTitle());
        assertEquals("备份前内容", tasks.get(0).getDescription());
    }

    @Test
    void invalidBackupAndSelfTargetLeaveCurrentDatabaseIntact() throws Exception {
        Path livePath = tempDirectory.resolve("live-intact.db");
        DataLayer layer = DataLayer.open(livePath);
        success(layer.taskService().createTask(new Task(
                "保留任务", "", null, null, TaskPriority.MEDIUM, null)));
        BackupService backupService = new BackupService(layer.database());

        Path junk = tempDirectory.resolve("junk.db");
        Files.writeString(junk, "not a sqlite database");
        ServiceResult<Void> junkRestore = backupService.restore(junk, true);
        assertFalse(junkRestore.isOk());
        assertEquals(1, layer.taskService().listTasks().size());

        Path wrongSchema = tempDirectory.resolve("wrong-schema.db");
        try (Connection connection = DriverManager.getConnection(
                "jdbc:sqlite:" + wrongSchema.toAbsolutePath());
             Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE other (id INTEGER PRIMARY KEY)");
        }
        ServiceResult<Void> wrongSchemaRestore = backupService.restore(wrongSchema, true);
        assertFalse(wrongSchemaRestore.isOk());
        assertEquals(1, layer.taskService().listTasks().size());

        ServiceResult<Void> missingRestore = backupService.restore(
                tempDirectory.resolve("missing.db"), true);
        assertFalse(missingRestore.isOk());
        assertEquals(1, layer.taskService().listTasks().size());

        ServiceResult<Path> selfBackup = backupService.backup(livePath);
        assertFalse(selfBackup.isOk());
        assertEquals(1, layer.taskService().listTasks().size());
    }

    private static <T> T success(ServiceResult<T> result) {
        assertTrue(result.isOk(), result.getMessage());
        return result.getValue();
    }
}
