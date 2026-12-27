package com.lifeflow.ui;

import com.lifeflow.model.Reminder;
import com.lifeflow.model.Task;
import com.lifeflow.model.TaskPriority;
import com.lifeflow.reminder.DueReminder;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class SwingReminderNotifierTest {

    @Test
    void formatsDueReminderMessageWithTaskTitleAndDeadline() {
        Task task = new Task(
                "提交实验报告",
                "",
                null,
                LocalDateTime.of(2026, 12, 30, 17, 0),
                TaskPriority.HIGH,
                null);
        Reminder reminder = new Reminder(1L, LocalDateTime.of(2026, 12, 30, 16, 0));

        String message = SwingReminderNotifier.formatMessage(
                List.of(new DueReminder(reminder, task)));

        assertTrue(message.startsWith("以下任务到了提醒时间"));
        assertTrue(message.contains("提交实验报告"));
        assertTrue(message.contains("2026-12-30 17:00"));
    }
}
