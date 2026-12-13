package com.lightyearcloud.lycimg.dto;

/**
 * 图片元信息更新（重命名 / 移动分类 / 私密切换）。
 * 字段为 null 表示不修改，支持只传部分字段。
 */
public record ImageUpdateRequest(
        String name,
        Long albumId,
        Boolean isPrivate
) {}