package com.lifeflow.reminder;

import com.lifeflow.model.Reminder;
import com.lifeflow.model.Task;

/**
 * 已成功认领、等待界面展示的到期提醒。
 */
public final class DueReminder {

    private final Reminder reminder;
    private final Task task;

    public DueReminder(Reminder reminder, Task task) {
        this.reminder = reminder;
        this.task = task;
    }

    public Reminder getReminder() {
        return reminder;
    }

    public Task getTask() {
        return task;
    }
}
