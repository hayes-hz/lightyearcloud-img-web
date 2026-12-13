package com.lightyearcloud.lycimg.entity;

import java.math.BigDecimal;

/** 对应 SQL 表 plans —— 套餐配置（按量 / 按时间订阅）。 */
public class Plan {
    private Integer id;
    private String name;
    private String type;
    private BigDecimal price;
    private Integer quota;
    private String quotaPeriod;
    private Long maxFileSize;
    private Integer maxBatchSize;
    private String features;
    private Integer sortOrder;
    private Integer isActive;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public Integer getQuota() { return quota; }
    public void setQuota(Integer quota) { this.quota = quota; }
    public String getQuotaPeriod() { return quotaPeriod; }
    public void setQuotaPeriod(String quotaPeriod) { this.quotaPeriod = quotaPeriod; }
    public Long getMaxFileSize() { return maxFileSize; }
    public void setMaxFileSize(Long maxFileSize) { this.maxFileSize = maxFileSize; }
    public Integer getMaxBatchSize() { return maxBatchSize; }
    public void setMaxBatchSize(Integer maxBatchSize) { this.maxBatchSize = maxBatchSize; }
    public String getFeatures() { return features; }
    public void setFeatures(String features) { this.features = features; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public Integer getIsActive() { return isActive; }
    public void setIsActive(Integer isActive) { this.isActive = isActive; }
}