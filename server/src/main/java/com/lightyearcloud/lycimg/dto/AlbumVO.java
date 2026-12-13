package com.lightyearcloud.lycimg.dto;

/** 分类（相册）视图：附图片数量，供前端侧边/筛选下拉展示。 */
public record AlbumVO(String id, String name, String description, int count, String createdAt) {}