package com.lightyearcloud.lycimg.dto;

import com.lightyearcloud.lycimg.entity.Image;

/**
 * 图片视图：与前端字段约定对齐（id/name/url/size/type/folder/private），
 * 同时保留数据库原始字段语义，便于跨端（Web / 桌面 / 小程序）复用同一份接口。
 */
public record ImageVO(
        String id,
        String name,
        String url,
        long size,
        String type,
        Integer width,
        Integer height,
        String folder,
        String albumId,
        boolean isPrivate,
        boolean compressed,
        int viewCount,
        String createdAt
) {
    public static ImageVO of(Image img, String albumName, String albumId) {
        return new ImageVO(
                String.valueOf(img.getId()),
                img.getOriginalName(),
                img.getUrl(),
                img.getFileSize() == null ? 0 : img.getFileSize(),
                img.getMimeType(),
                img.getWidth(),
                img.getHeight(),
                albumName == null ? "默认" : albumName,
                albumId,
                img.getIsPrivate() != null && img.getIsPrivate() == 1,
                img.getIsCompressed() != null && img.getIsCompressed() == 1,
                img.getViewCount() == null ? 0 : img.getViewCount(),
                img.getCreatedAt() == null ? null : img.getCreatedAt().toString()
        );
    }
}