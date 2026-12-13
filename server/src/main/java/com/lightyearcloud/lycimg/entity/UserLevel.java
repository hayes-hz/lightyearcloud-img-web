package com.lightyearcloud.lycimg.entity;

/** 对应 SQL 表 user_levels —— 段位等级（经验值区间）。 */
public class UserLevel {
    private Integer id;
    private String name;
    private Long minXp;
    private Long maxXp;
    private String badgeColor;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Long getMinXp() { return minXp; }
    public void setMinXp(Long minXp) { this.minXp = minXp; }
    public Long getMaxXp() { return maxXp; }
    public void setMaxXp(Long maxXp) { this.maxXp = maxXp; }
    public String getBadgeColor() { return badgeColor; }
    public void setBadgeColor(String badgeColor) { this.badgeColor = badgeColor; }
}