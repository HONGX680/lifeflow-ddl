package com.lifeflow.reminder;

import com.lifeflow.DataLayer;
import com.lifeflow.common.ServiceResult;
import com.lifeflow.model.Task;
import com.lifeflow.model.TaskPriority;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.SwingUtilities;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReminderSchedulerTest {

    @TempDir
    Path tempDirectory;

    @Test
    void schedulerRunsInBackgroundNotifiesOnceAndStopsThread() throws Exception {
        DataLayer layer = DataLayer.open(tempDirectory.resolve("scheduler.db"));
        Task task = success(layer.taskService().createTask(new Task(
                "后台提醒任务", "", null, LocalDateTime.now().plusMinutes(5),
                TaskPriority.MEDIUM, null)));
        success(layer.reminderService().createReminder(
                task.getId(), LocalDateTime.now().minusMinutes(1)));
        RecordingNotifier notifier = new RecordingNotifier();
        ReminderScheduler scheduler = new ReminderScheduler(
                layer.reminderService(), notifier, 20, 50);
        Thread worker = null;
        try {
            scheduler.start();
            assertTrue(notifier.latch.await(5, TimeUnit.SECONDS),
                    "调度器应认领并通知到期提醒");
            assertEquals(1, notifier.calls.get());
            assertEquals(1, notifier.last.size());
            assertEquals(task.getId(), notifier.last.get(0).getTask().getId());
            assertFalse(notifier.eventDispatchThread,
                    "提醒认领不应在 Swing 事件线程执行");
            assertEquals(ReminderScheduler.THREAD_NAME, notifier.thread.getName());
            worker = notifier.thread;

            Thread.sleep(250);
            assertEquals(1, notifier.calls.get(), "同一提醒不应重复通知");
            assertEquals("sent",
                    layer.reminderService().listReminders(task.getId()).get(0).getStatus());
        } finally {
            scheduler.close();
        }
        assertFalse(scheduler.isRunning());
        assertNotNull(worker);
        assertFalse(worker.isAlive(), "关闭调度器后后台线程应退出");
    }

    @Test
    void startAndCloseAreIdempotentAndRestartable() {
        DataLayer layer = DataLayer.open(tempDirectory.resolve("scheduler-idempotent.db"));
        ReminderScheduler scheduler = new ReminderScheduler(
                layer.reminderService(), reminders -> { }, 60_000, 60_000);

        scheduler.start();
        scheduler.start();
        assertTrue(scheduler.isRunning());

        scheduler.close();
        scheduler.close();
        assertFalse(scheduler.isRunning());

        scheduler.start();
        assertTrue(scheduler.isRunning());
        scheduler.close();
        assertFalse(scheduler.isRunning());
    }

    private static final class RecordingNotifier implements ReminderNotifier {
        private final CountDownLatch latch = new CountDownLatch(1);
        private final AtomicInteger calls = new AtomicInteger();
        private volatile List<DueReminder> last = List.of();
        private volatile Thread thread;
        private volatile boolean eventDispatchThread;

        @Override
        public void notifyDue(List<DueReminder> reminders) {
            eventDispatchThread = SwingUtilities.isEventDispatchThread();
            thread = Thread.currentThread();
            last = reminders;
            calls.incrementAndGet();
            latch.countDown();
        }
    }

    private static <T> T success(ServiceResult<T> result) {
        assertTrue(result.isOk(), result.getMessage());
        return result.getValue();
    }
}
