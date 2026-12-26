package com.lifeflow.model;

public enum UserRole {
    ADMIN("admin"),
    MEMBER("member");

    private final String value;

    UserRole(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static UserRole fromValue(String value) {
        for (UserRole role : values()) {
            if (role.value.equalsIgnoreCase(value)) {
                return role;
            }
        }
        throw new IllegalArgumentException("未知用户角色：" + value);
    }
}
