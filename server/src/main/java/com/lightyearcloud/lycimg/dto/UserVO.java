package com.lightyearcloud.lycimg.dto;

import java.time.LocalDateTime;

/** 用户视图（不含密码哈希，可直接返回给前端）。 */
public record UserVO(
        String id,
        String username,
        String email,
        Long xp,
        Integer levelId,
        String levelName,
        String badgeColor,
        LocalDateTime createdAt
) {}