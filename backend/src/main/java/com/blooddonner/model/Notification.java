package com.blooddonner.model;

import java.time.LocalDateTime;
import java.util.UUID;

public class Notification implements HasId {
    private String id = UUID.randomUUID().toString();
    private String userId, message;
    private LocalDateTime createdAt = LocalDateTime.now();
    private boolean read;

    public Notification() {}
    public Notification(String userId, String message) { this.userId = userId; this.message = message; }

    public String getId() { return id; }
    public void setId(String v) { id = v; }
    public String getUserId() { return userId; }
    public void setUserId(String v) { userId = v; }
    public String getMessage() { return message; }
    public void setMessage(String v) { message = v; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime v) { createdAt = v; }
    public boolean isRead() { return read; }
    public void setRead(boolean v) { read = v; }
}
