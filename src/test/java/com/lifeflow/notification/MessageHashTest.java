package com.lifeflow.notification;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MessageHashTest {

    @Test
    void sha256MatchesKnownValue() {
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                MessageHash.contentHash("abc"));
    }

    @Test
    void normalizationMakesWhitespaceAndLineEndingVariantsEqual() {
        String text = "请提交实验报告。\n截止时间为 12 月 30 日。";
        String variant = "  " + text.replace("\n", "\r\n") + "\r\n";

        assertEquals(MessageHash.normalize(text), MessageHash.normalize(variant));
        assertEquals(MessageHash.contentHash(text), MessageHash.contentHash(variant));
    }

    @Test
    void differentContentProducesDifferentHash() {
        assertTrue(!MessageHash.contentHash("请提交实验报告。")
                .equals(MessageHash.contentHash("请提交实验报告")));
    }
}
