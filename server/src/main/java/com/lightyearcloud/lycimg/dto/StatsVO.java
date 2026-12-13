package com.lightyearcloud.lycimg.dto;

/** 用户用量统计（个人中心展示）。 */
public record StatsVO(
        long totalImages,
        long totalSize,
        long usedToday,
        long quota,
        String quotaPeriod
) {}