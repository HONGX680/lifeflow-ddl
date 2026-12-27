package com.lifeflow.reminder;

import com.lifeflow.common.ServiceResult;
import com.lifeflow.common.ValidationException;
import com.lifeflow.dao.ReminderRepository;
import com.lifeflow.dao.TaskRepository;
import com.lifeflow.database.Database;
import com.lifeflow.model.Reminder;
import com.lifeflow.model.Task;
import com.lifeflow.model.TaskStatus;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 任务提醒服务：创建、查询、取消提醒，并认领已经到期的提醒。
 *
 * <p>认领操作在事务中完成：到期提醒先标记为已发送，再由界面通知用户。
 * 已完成或已不存在的任务对应的到期提醒会被标记为已取消，不会弹出通知。</p>
 */
public final class ReminderService {

    private final Database database;
    private final ReminderRepository reminderRepository;
    private final TaskRepository taskRepository;

    public ReminderService(Database database, ReminderRepository reminderRepository,
            TaskRepository taskRepository) {
        this.database = database;
        this.reminderRepository = reminderRepository;
        this.taskRepository = taskRepository;
    }

    /**
     * 为待完成任务创建提醒。
     *
     * <p>同一任务、同一时间只允许一条待发送或已发送的提醒；若该时间已有已取消的提醒，
     * 会复用并重新激活原记录。</p>
     */
    public ServiceResult<Reminder> createReminder(long taskId, LocalDateTime remindAt) {
        try {
            if (taskId <= 0) {
                throw new ValidationException("任务 ID 无效");
            }
            if (remindAt == null) {
                throw new ValidationException("提醒时间不能为空");
            }
            Reminder reminder = database.inTransaction(connection -> {
                Task task = taskRepository.findById(connection, taskId)
                        .orElseThrow(() -> new ValidationException("任务不存在"));
                if (task.getStatus() != TaskStatus.PENDING) {
                    throw new ValidationException("任务已完成，不能设置提醒");
                }
                Reminder cancelled = null;
                for (Reminder existing : reminderRepository.findByTask(connection, taskId)) {
                    if (!remindAt.equals(existing.getRemindAt())) {
                        continue;
                    }
                    if ("cancelled".equals(existing.getStatus())) {
                        cancelled = existing;
                        continue;
                    }
                    throw new ValidationException("该任务在此时间已有提醒");
                }
                if (cancelled != null) {
                    if (!reminderRepository.reactivate(connection, cancelled.getId())) {
                        throw new ValidationException("该任务的提醒状态已发生变化，请重试");
                    }
                    cancelled.setStatus("pending");
                    cancelled.setSentAt(null);
                    return cancelled;
                }
                Reminder created = new Reminder(taskId, remindAt);
                created.setId(reminderRepository.insert(connection, created));
                return created;
            });
            return ServiceResult.success(reminder);
        } catch (RuntimeException exception) {
            return ServiceResult.failure(exception.getMessage());
        }
    }

    public ServiceResult<Void> cancelReminder(long reminderId) {
        try {
            if (reminderId <= 0) {
                throw new ValidationException("提醒 ID 无效");
            }
            boolean cancelled = database.inTransaction(
                    connection -> reminderRepository.markCancelled(connection, reminderId));
            if (!cancelled) {
                throw new ValidationException("提醒不存在或已发送，无法取消");
            }
            return ServiceResult.success(null);
        } catch (RuntimeException exception) {
            return ServiceResult.failure(exception.getMessage());
        }
    }

    public List<Reminder> listReminders(long taskId) {
        if (taskId <= 0) {
            throw new ValidationException("任务 ID 无效");
        }
        return database.inTransaction(
                connection -> reminderRepository.findByTask(connection, taskId));
    }

    /**
     * 认领所有已到期且任务仍未完成的提醒。
     *
     * <p>同一提醒只会被成功认领一次；界面随后根据返回结果弹出通知。</p>
     */
    public List<DueReminder> claimDue(LocalDateTime now) {
        if (now == null) {
            throw new ValidationException("提醒检查时间不能为空");
        }
        return database.inTransaction(connection -> {
            List<Reminder> dueReminders = reminderRepository.findDue(connection, now);
            List<DueReminder> claimed = new ArrayList<DueReminder>();
            for (Reminder reminder : dueReminders) {
                Optional<Task> task = taskRepository.findById(connection, reminder.getTaskId());
                if (task.isEmpty() || task.get().getStatus() != TaskStatus.PENDING) {
                    reminderRepository.markCancelled(connection, reminder.getId());
                    continue;
                }
                if (reminderRepository.markSent(connection, reminder.getId(), now)) {
                    reminder.setStatus("sent");
                    reminder.setSentAt(now);
                    claimed.add(new DueReminder(reminder, task.get()));
                }
            }
            return claimed;
        });
    }
}
