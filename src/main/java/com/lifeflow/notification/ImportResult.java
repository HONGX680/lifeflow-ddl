package com.lifeflow.notification;

import com.lifeflow.model.IncomingMessage;
import com.lifeflow.model.Task;

import java.util.List;

/**
 * 一次消息导入成功后的结果。
 *
 * <p>{@code createdTasks} 是本次新写入的任务；{@code warnings} 记录被跳过的重复任务等提示。
 * 即使存在重复任务，只要至少有一条新任务写入成功，来源通知也会被记录到
 * {@code incoming_messages} 中，用于内容去重。</p>
 */
public final class ImportResult {

    private final IncomingMessage incomingMessage;
    private final List<Task> createdTasks;
    private final List<String> warnings;

    public ImportResult(IncomingMessage incomingMessage, List<Task> createdTasks,
            List<String> warnings) {
        this.incomingMessage = incomingMessage;
        this.createdTasks = List.copyOf(createdTasks);
        this.warnings = List.copyOf(warnings);
    }

    public IncomingMessage getIncomingMessage() {
        return incomingMessage;
    }

    public List<Task> getCreatedTasks() {
        return createdTasks;
    }

    public List<String> getWarnings() {
        return warnings;
    }
}
