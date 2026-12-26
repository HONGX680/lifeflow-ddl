package com.lifeflow.common;

public final class ServiceResult<T> {
    private final boolean ok;
    private final T value;
    private final String message;

    private ServiceResult(boolean ok, T value, String message) {
        this.ok = ok;
        this.value = value;
        this.message = message;
    }

    public static <T> ServiceResult<T> success(T value) {
        return new ServiceResult<T>(true, value, "");
    }

    public static <T> ServiceResult<T> failure(String message) {
        return new ServiceResult<T>(false, null, message);
    }

    public boolean isOk() {
        return ok;
    }

    public T getValue() {
        return value;
    }

    public String getMessage() {
        return message;
    }
}
