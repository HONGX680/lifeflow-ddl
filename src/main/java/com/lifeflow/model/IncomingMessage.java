package com.lifeflow.model;

import java.time.LocalDateTime;

public final class IncomingMessage extends AbstractEntity {
    private String source;
    private String rawText;
    private String contentHash;
    private LocalDateTime createdAt;

    public IncomingMessage() {
    }

    public IncomingMessage(String source, String rawText, String contentHash) {
        this.source = source;
        this.rawText = rawText;
        this.contentHash = contentHash;
        this.createdAt = LocalDateTime.now();
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getRawText() {
        return rawText;
    }

    public void setRawText(String rawText) {
        this.rawText = rawText;
    }

    public String getContentHash() {
        return contentHash;
    }

    public void setContentHash(String contentHash) {
        this.contentHash = contentHash;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
