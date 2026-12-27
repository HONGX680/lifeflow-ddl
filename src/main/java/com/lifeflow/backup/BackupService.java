package com.lifeflow.backup;

import com.lifeflow.common.BusinessException;
import com.lifeflow.common.ServiceResult;
import com.lifeflow.common.ValidationException;
import com.lifeflow.database.Database;
import org.sqlite.SQLiteConfig;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * SQLite 数据库的备份与恢复服务。
 *
 * <p>备份先通过 {@code VACUUM INTO} 生成独立、可校验的数据库文件，再用临时文件原子替换目标文件。
 * 恢复前必须传入 {@code confirmed = true} 表示用户已确认；备份文件会先复制到当前数据库同目录的
 * 临时文件并校验，校验及原子替换完成前不会修改当前数据库，因此失败不会破坏当前数据。</p>
 *
 * <p>恢复时应暂停其他写数据库的操作；如果当前数据库文件被其他进程占用，原子替换会失败并保留
 * 当前数据库，调用方可在停止占用后重试。</p>
 */
public final class BackupService {

    private static final Set<String> REQUIRED_TABLES = Set.of(
            "users", "courses", "tasks", "incoming_messages", "reminders");

    private static final String[] REQUIRED_COLUMN_QUERIES = {
            "SELECT id, username, password_hash, display_name, role, is_active, "
                    + "created_at FROM users LIMIT 0",
            "SELECT id, name, code, is_active, created_at FROM courses LIMIT 0",
            "SELECT id, title, description, course_id, due_at, priority, status, "
                    + "assignee_id, source_type, created_at, updated_at, completed_at "
                    + "FROM tasks LIMIT 0",
            "SELECT id, source, raw_text, content_hash, created_at "
                    + "FROM incoming_messages LIMIT 0",
            "SELECT id, task_id, remind_at, status, sent_at FROM reminders LIMIT 0"
    };

    private final Database database;

    public BackupService(Database database) {
        this.database = Objects.requireNonNull(database, "database");
    }

    /**
     * 将当前数据库备份到指定文件。
     *
     * <p>如果目标文件已存在，只会在新备份生成并校验成功后替换它；任何失败都会保留原目标文件。</p>
     */
    public synchronized ServiceResult<Path> backup(Path target) {
        Path temp = null;
        try {
            if (target == null) {
                throw new ValidationException("备份文件路径不能为空");
            }
            Path liveDatabase = database.getDatabasePath();
            Path absoluteTarget = target.toAbsolutePath().normalize();
            if (isSameFile(absoluteTarget, liveDatabase)) {
                throw new ValidationException("备份文件不能覆盖当前数据库");
            }
            if (Files.isDirectory(absoluteTarget)) {
                throw new ValidationException("备份文件路径不能是目录");
            }
            Path fileName = absoluteTarget.getFileName();
            if (fileName == null) {
                throw new ValidationException("备份文件路径无效");
            }
            Path parent = absoluteTarget.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }

            temp = absoluteTarget.resolveSibling("." + fileName
                    + ".backup-" + UUID.randomUUID() + ".tmp");
            Files.deleteIfExists(temp);
            createSqliteBackup(temp);
            validateDatabaseFile(temp);
            replaceFileAtomically(temp, absoluteTarget);
            return ServiceResult.success(absoluteTarget);
        } catch (IOException exception) {
            return ServiceResult.failure("创建数据库备份失败：" + exception.getMessage());
        } catch (RuntimeException exception) {
            return ServiceResult.failure(exception.getMessage());
        } finally {
            deleteQuietly(temp);
        }
    }

    /**
     * 从备份文件恢复数据库。
     *
     * @param backupFile 由本服务生成或其他有效的 LifeFlow SQLite 备份文件
     * @param confirmed  调用方是否已获用户确认；为 false 时不会读取或修改数据库
     */
    public synchronized ServiceResult<Void> restore(Path backupFile, boolean confirmed) {
        Path staging = null;
        try {
            if (!confirmed) {
                throw new ValidationException("恢复数据库前必须确认");
            }
            if (backupFile == null) {
                throw new ValidationException("备份文件路径不能为空");
            }
            Path liveDatabase = database.getDatabasePath();
            Path source = backupFile.toAbsolutePath().normalize();
            if (isSameFile(source, liveDatabase)) {
                throw new ValidationException("恢复文件不能是当前数据库");
            }
            if (!Files.isRegularFile(source)) {
                throw new ValidationException("备份文件不存在或不是文件");
            }
            ensureNoLiveSidecar(liveDatabase);

            Path fileName = liveDatabase.getFileName();
            if (fileName == null) {
                throw new ValidationException("当前数据库路径无效");
            }
            staging = liveDatabase.resolveSibling("." + fileName
                    + ".restore-" + UUID.randomUUID() + ".tmp");
            Files.copy(source, staging, StandardCopyOption.REPLACE_EXISTING);
            validateDatabaseFile(staging);
            ensureNoLiveSidecar(liveDatabase);
            replaceFileAtomically(staging, liveDatabase);
            return ServiceResult.success(null);
        } catch (IOException exception) {
            return ServiceResult.failure("恢复数据库失败：" + exception.getMessage());
        } catch (RuntimeException exception) {
            return ServiceResult.failure(exception.getMessage());
        } finally {
            deleteQuietly(staging);
        }
    }

    private void createSqliteBackup(Path destination) {
        try (Connection connection = database.openConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("VACUUM INTO " + sqlString(destination.toAbsolutePath().toString()));
        } catch (SQLException exception) {
            throw new BusinessException("创建数据库备份失败：" + exception.getMessage(), exception);
        }
    }

    private static void validateDatabaseFile(Path file) {
        SQLiteConfig config = new SQLiteConfig();
        config.setReadOnly(true);
        String url = "jdbc:sqlite:" + file.toAbsolutePath();
        try (Connection connection = DriverManager.getConnection(url, config.toProperties());
             Statement statement = connection.createStatement()) {
            try (ResultSet result = statement.executeQuery("PRAGMA integrity_check")) {
                if (!result.next() || !"ok".equalsIgnoreCase(result.getString(1))
                        || result.next()) {
                    throw new ValidationException("备份文件不是有效的 SQLite 数据库");
                }
            }
            Set<String> foundTables = new HashSet<String>();
            try (ResultSet result = statement.executeQuery(
                    "SELECT name FROM sqlite_master WHERE type = 'table'")) {
                while (result.next()) {
                    foundTables.add(result.getString("name"));
                }
            }
            if (!foundTables.containsAll(REQUIRED_TABLES)) {
                throw new ValidationException("备份文件不是有效的 LifeFlow 数据库");
            }
            for (String query : REQUIRED_COLUMN_QUERIES) {
                try (ResultSet ignored = statement.executeQuery(query)) {
                    // 只需要确认当前表结构与本项目一致。
                }
            }
        } catch (SQLException exception) {
            throw new ValidationException("备份文件校验失败：" + exception.getMessage());
        }
    }

    private static void replaceFileAtomically(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException exception) {
            throw new BusinessException("当前文件系统不支持原子替换，无法安全恢复数据库", exception);
        }
    }

    private static void ensureNoLiveSidecar(Path liveDatabase) {
        Path fileName = liveDatabase.getFileName();
        if (fileName == null) {
            return;
        }
        for (String suffix : new String[] {"-journal", "-wal", "-shm"}) {
            Path sidecar = liveDatabase.resolveSibling(fileName.toString() + suffix);
            if (Files.exists(sidecar)) {
                throw new ValidationException(
                        "当前数据库存在未完成的日志文件，请停止写入后重试");
            }
        }
    }

    private static boolean isSameFile(Path first, Path second) {
        Path normalizedFirst = first.toAbsolutePath().normalize();
        Path normalizedSecond = second.toAbsolutePath().normalize();
        if (normalizedFirst.equals(normalizedSecond)) {
            return true;
        }
        try {
            return Files.exists(normalizedFirst) && Files.exists(normalizedSecond)
                    && Files.isSameFile(normalizedFirst, normalizedSecond);
        } catch (IOException exception) {
            return false;
        }
    }

    private static String sqlString(String value) {
        return "'" + value.replace("'", "''") + "'";
    }

    private static void deleteQuietly(Path file) {
        if (file == null) {
            return;
        }
        try {
            Files.deleteIfExists(file);
        } catch (IOException ignored) {
            // 清理失败不应覆盖调用方看到的业务结果。
        }
    }
}
