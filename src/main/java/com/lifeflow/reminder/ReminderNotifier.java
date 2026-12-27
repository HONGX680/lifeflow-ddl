package com.lifeflow.reminder;

import java.util.List;

/**
 * 提醒被认领后的通知出口。
 *
 * <p>调度器会在后台线程调用该方法；如果实现需要更新 Swing 界面，应自行切换到
 * 事件分发线程。</p>
 */
@FunctionalInterface
public interface ReminderNotifier {

    void notifyDue(List<DueReminder> reminders);
}
