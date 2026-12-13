package com.lightyearcloud.lycimg.dto;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;

/** 批量操作请求（批量删除 / 批量移动分类）。 */
public record BatchIdsRequest(
        @NotEmpty(message = "请至少选择一张图片") List<Long> ids,
        Long albumId
) {}