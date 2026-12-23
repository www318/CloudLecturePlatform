package com.cloudlecture.platform.entity;

import java.time.LocalDateTime;

public class StorageRequest {
    private Long id;
    private Long userId;
    private Long currentCapacity;
    private Long targetCapacity;
    private String reason;
    private String status;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getCurrentCapacity() { return currentCapacity; }
    public void setCurrentCapacity(Long currentCapacity) { this.currentCapacity = currentCapacity; }
    public Long getTargetCapacity() { return targetCapacity; }
    public void setTargetCapacity(Long targetCapacity) { this.targetCapacity = targetCapacity; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
