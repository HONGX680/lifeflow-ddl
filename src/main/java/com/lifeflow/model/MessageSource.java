package com.lifeflow.model;

public enum MessageSource {
    MANUAL("manual"),
    TEXT_IMPORT("text_import"),
    HTTP("http");

    private final String value;

    MessageSource(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static MessageSource fromValue(String value) {
        for (MessageSource source : values()) {
            if (source.value.equalsIgnoreCase(value)) {
                return source;
            }
        }
        throw new IllegalArgumentException("未知消息来源：" + value);
    }
}
