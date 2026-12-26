package com.lifeflow.notification;

import com.lifeflow.model.MessageSource;
import com.lifeflow.model.TaskPriority;

/**
 * 消息导入时使用的默认设置。
 *
 * <p>一条通知可能拆出多条任务，这些任务共享同一来源、课程、负责人和默认优先级。
 * 课程、负责人可以留空；来源默认是文本导入，优先级默认中等。</p>
 */
public final class ImportOptions {

    private final MessageSource source;
    private final Long courseId;
    private final Long assigneeId;
    private final TaskPriority priority;

    public ImportOptions() {
        this(MessageSource.TEXT_IMPORT, null, null, TaskPriority.MEDIUM);
    }

    public ImportOptions(MessageSource source, Long courseId, Long assigneeId,
            TaskPriority priority) {
        this.source = source == null ? MessageSource.TEXT_IMPORT : source;
        this.courseId = courseId;
        this.assigneeId = assigneeId;
        this.priority = priority == null ? TaskPriority.MEDIUM : priority;
    }

    public static ImportOptions defaults() {
        return new ImportOptions();
    }

    public MessageSource getSource() {
        return source;
    }

    public Long getCourseId() {
        return courseId;
    }

    public Long getAssigneeId() {
        return assigneeId;
    }

    public TaskPriority getPriority() {
        return priority;
    }

    public ImportOptions withSource(MessageSource value) {
        return new ImportOptions(value, courseId, assigneeId, priority);
    }

    public ImportOptions withCourseId(Long value) {
        return new ImportOptions(source, value, assigneeId, priority);
    }

    public ImportOptions withAssigneeId(Long value) {
        return new ImportOptions(source, courseId, value, priority);
    }

    public ImportOptions withPriority(TaskPriority value) {
        return new ImportOptions(source, courseId, assigneeId, value);
    }
}
