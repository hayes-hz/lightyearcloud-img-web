package com.lightyearcloud.lycimg.dao;

import com.lightyearcloud.lycimg.entity.Image;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** images 表数据访问（含分类名联查）。 */
@Repository
public class ImageDao {

    private final JdbcTemplate jdbc;

    public ImageDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** 图片 + 所属分类名（前端列表需要 folder 字段）。 */
    public record ImageRow(Image image, String albumName, Long albumId) {}

    private static Image mapImage(ResultSet rs) throws SQLException {
        Image img = new Image();
        img.setId(rs.getLong("id"));
        long uid = rs.getLong("user_id");
        img.setUserId(rs.wasNull() ? null : uid);
        img.setFilename(rs.getString("filename"));
        img.setOriginalName(rs.getString("original_name"));
        img.setFileHash(rs.getString("file_hash"));
        img.setFileSize(rs.getLong("file_size"));
        img.setMimeType(rs.getString("mime_type"));
        int w = rs.getInt("width");
        img.setWidth(rs.wasNull() ? null : w);
        int h = rs.getInt("height");
        img.setHeight(rs.wasNull() ? null : h);
        img.setStoragePath(rs.getString("storage_path"));
        img.setUrl(rs.getString("url"));
        img.setIsPrivate(rs.getInt("is_private"));
        img.setIsCompressed(rs.getInt("is_compressed"));
        img.setViewCount(rs.getInt("view_count"));
        img.setUploadIp(rs.getString("upload_ip"));
        img.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        img.setDeletedAt(rs.getTimestamp("deleted_at") == null ? null : rs.getTimestamp("deleted_at").toLocalDateTime());
        return img;
    }

    private static final RowMapper<Image> IMAGE_MAPPER = (rs, i) -> mapImage(rs);

    private static final RowMapper<ImageRow> ROW_MAPPER = (rs, i) -> {
        Image img = mapImage(rs);
        String albumName = rs.getString("album_name");
        long albumId = rs.getLong("album_id");
        return new ImageRow(img, albumName, rs.wasNull() ? null : albumId);
    };

    /** 分类名与 ID 的关联子查询（单分类模型取最早加入的一条）。 */
    private static final String ALBUM_JOIN_SELECT =
            "SELECT i.*, "
            + "(SELECT a.name FROM image_albums ia JOIN albums a ON a.id = ia.album_id "
            + "  WHERE ia.image_id = i.id ORDER BY ia.added_at ASC LIMIT 1) AS album_name, "
            + "(SELECT ia.album_id FROM image_albums ia "
            + "  WHERE ia.image_id = i.id ORDER BY ia.added_at ASC LIMIT 1) AS album_id "
            + "FROM images i";

    public long insert(Image img) {
        KeyHolder holder = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO images (user_id, filename, original_name, file_hash, file_size, mime_type, "
                            + "width, height, storage_path, url, is_private, is_compressed, upload_ip) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, img.getUserId());
            ps.setString(2, img.getFilename());
            ps.setString(3, img.getOriginalName());
            ps.setString(4, img.getFileHash());
            ps.setLong(5, img.getFileSize());
            ps.setString(6, img.getMimeType());
            if (img.getWidth() == null) ps.setNull(7, java.sql.Types.INTEGER); else ps.setInt(7, img.getWidth());
            if (img.getHeight() == null) ps.setNull(8, java.sql.Types.INTEGER); else ps.setInt(8, img.getHeight());
            ps.setString(9, img.getStoragePath());
            ps.setString(10, img.getUrl());
            ps.setInt(11, img.getIsPrivate() == null ? 0 : img.getIsPrivate());
            ps.setInt(12, img.getIsCompressed() == null ? 0 : img.getIsCompressed());
            ps.setString(13, img.getUploadIp());
            return ps;
        }, holder);
        Number key = holder.getKey();
        if (key == null) {
            throw new IllegalStateException("保存图片失败：未获取到自增 ID");
        }
        return key.longValue();
    }

    /** 按文件哈希查重（uk_file_hash 唯一约束）。 */
    public Optional<Image> findByHash(String hash) {
        return jdbc.query("SELECT * FROM images WHERE file_hash = ? AND deleted_at IS NULL", IMAGE_MAPPER, hash)
                .stream().findFirst();
    }

    public Optional<ImageRow> findByIdAndUser(long id, long userId) {
        return jdbc.query(ALBUM_JOIN_SELECT + " WHERE i.id = ? AND i.user_id = ? AND i.deleted_at IS NULL",
                        ROW_MAPPER, id, userId)
                .stream().findFirst();
    }

    /** 分类 / 可见性 / 关键字筛选 + 排序 + 分页。 */
    public List<ImageRow> list(long userId, Long albumId, Boolean isPrivate, String search,
                               String orderBy, int page, int size) {
        List<Object> args = new ArrayList<>();
        String where = buildWhere(userId, albumId, isPrivate, search, args);
        args.add(size);
        args.add((page - 1) * size);
        return jdbc.query(ALBUM_JOIN_SELECT + where + " ORDER BY " + orderBy + " LIMIT ? OFFSET ?",
                ROW_MAPPER, args.toArray());
    }

    public long count(long userId, Long albumId, Boolean isPrivate, String search) {
        List<Object> args = new ArrayList<>();
        String where = buildWhere(userId, albumId, isPrivate, search, args);
        Long c = jdbc.queryForObject("SELECT COUNT(*) FROM images i" + where, Long.class, args.toArray());
        return c == null ? 0 : c;
    }

    private String buildWhere(long userId, Long albumId, Boolean isPrivate, String search, List<Object> args) {
        StringBuilder sb = new StringBuilder(" WHERE i.user_id = ? AND i.deleted_at IS NULL");
        args.add(userId);
        if (albumId != null) {
            sb.append(" AND EXISTS (SELECT 1 FROM image_albums ia2 WHERE ia2.image_id = i.id AND ia2.album_id = ?)");
            args.add(albumId);
        }
        if (isPrivate != null) {
            sb.append(" AND i.is_private = ?");
            args.add(isPrivate ? 1 : 0);
        }
        if (StringUtils.hasText(search)) {
            String like = "%" + search.trim() + "%";
            sb.append(" AND (i.original_name LIKE ? OR EXISTS ("
                    + "SELECT 1 FROM image_albums ia3 JOIN albums a3 ON a3.id = ia3.album_id "
                    + "WHERE ia3.image_id = i.id AND a3.name LIKE ?))");
            args.add(like);
            args.add(like);
        }
        return sb.toString();
    }

    public void updateMeta(long id, long userId, String name, int isPrivate) {
        jdbc.update("UPDATE images SET original_name = ?, is_private = ? WHERE id = ? AND user_id = ?",
                name, isPrivate, id, userId);
    }

    /** 软删除（deleted_at 置为当前时间），限本人图片。 */
    public int softDelete(List<Long> ids, long userId) {
        if (ids == null || ids.isEmpty()) return 0;
        String in = String.join(",", ids.stream().map(x -> "?").toList());
        List<Object> args = new ArrayList<>(ids);
        args.add(userId);
        return jdbc.update("UPDATE images SET deleted_at = NOW() WHERE id IN (" + in + ") AND user_id = ? AND deleted_at IS NULL",
                args.toArray());
    }

    public long sumSize(long userId) {
        Long v = jdbc.queryForObject(
                "SELECT COALESCE(SUM(file_size), 0) FROM images WHERE user_id = ? AND deleted_at IS NULL",
                Long.class, userId);
        return v == null ? 0 : v;
    }

    public void incrementView(long id) {
        jdbc.update("UPDATE images SET view_count = view_count + 1 WHERE id = ?", id);
    }
}