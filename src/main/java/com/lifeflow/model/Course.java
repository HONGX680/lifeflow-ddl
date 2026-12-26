package com.lifeflow.model;

import java.time.LocalDateTime;

public final class Course extends AbstractEntity {
    private String name;
    private String code;
    private boolean active;
    private LocalDateTime createdAt;

    public Course() {
    }

    public Course(String name, String code) {
        this.name = name;
        this.code = code;
        this.active = true;
        this.createdAt = LocalDateTime.now();
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
