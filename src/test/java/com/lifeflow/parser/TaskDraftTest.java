package com.lifeflow.parser;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TaskDraftTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 30);

    @Test
    void dateOnlyDraftUsesEndOfDayAsDueTime() {
        TaskDraft draft = new TaskDraft("提交实验报告", DAY, null);

        assertEquals(LocalDateTime.of(2026, 12, 30, 23, 59), draft.getDueAt());
        assertTrue(draft.hasDueDate());
        assertTrue(draft.isReady());
    }

    @Test
    void explicitTimeIsUsedAsDueTime() {
        TaskDraft draft = new TaskDraft("提交实验报告", DAY, LocalTime.of(17, 30));

        assertEquals(LocalDateTime.of(2026, 12, 30, 17, 30), draft.getDueAt());
    }

    @Test
    void draftWithoutDateHasNoDueAt() {
        TaskDraft draft = new TaskDraft("整理桌面", null, null);

        assertNull(draft.getDueAt());
        assertFalse(draft.hasDueDate());
        assertTrue(draft.isReady());
    }

    @Test
    void warningPreventsDraftFromBeingReadyAndTimeWithoutDateIsRejected() {
        TaskDraft warning = new TaskDraft("提交报告 明天下午5点后", null, null,
                "无法识别截止时间");
        assertTrue(warning.needsReview());
        assertFalse(warning.isReady());

        TaskDraft inconsistent = new TaskDraft("提交报告", null, LocalTime.of(17, 0));
        assertFalse(inconsistent.hasConsistentDeadline());
        assertFalse(inconsistent.isReady());
        assertNull(inconsistent.getDueAt());

        TaskDraft blankTitle = new TaskDraft("   ", DAY, null);
        assertFalse(blankTitle.isReady());
    }
}
