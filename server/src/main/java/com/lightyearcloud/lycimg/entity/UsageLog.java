package com.lightyearcloud.lycimg.entity;

import java.time.LocalDateTime;

/** 对应 SQL 表 usage_logs —— 用量日志（upload/view/delete/api_call）。 */
public class UsageLog {
    private Long id;
    private Long userId;
    private Long imageId;
    private String action;
    private Integer quotaConsumed;
    private String ipAddress;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getImageId() { return imageId; }
    public void setImageId(Long imageId) { this.imageId = imageId; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public Integer getQuotaConsumed() { return quotaConsumed; }
    public void setQuotaConsumed(Integer quotaConsumed) { this.quotaConsumed = quotaConsumed; }
    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}