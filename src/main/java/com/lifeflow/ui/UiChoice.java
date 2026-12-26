package com.lifeflow.ui;

/**
 * 下拉框中使用的“值 + 显示文本”选项，允许 value 为 null。
 */
public final class UiChoice<T> {
    private final T value;
    private final String label;

    public UiChoice(T value, String label) {
        this.value = value;
        this.label = label;
    }

    public T value() {
        return value;
    }

    public String label() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
