package com.lightyearcloud.lycimg.dao;

import com.lightyearcloud.lycimg.entity.Album;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;

/** albums / image_albums 表数据访问（对应前端「分类 / 文件夹」）。 */
@Repository
public class AlbumDao {

    private final JdbcTemplate jdbc;

    public AlbumDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final RowMapper<Album> MAPPER = (rs, i) -> {
        Album a = new Album();
        a.setId(rs.getLong("id"));
        a.setUserId(rs.getLong("user_id"));
        a.setName(rs.getString("name"));
        a.setDescription(rs.getString("description"));
        long cover = rs.getLong("cover_image_id");
        a.setCoverImageId(rs.wasNull() ? null : cover);
        a.setSortOrder(rs.getInt("sort_order"));
        a.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        return a;
    };

    public List<Album> listByUser(long userId) {
        return jdbc.query("SELECT * FROM albums WHERE user_id = ? ORDER BY sort_order ASC, id ASC", MAPPER, userId);
    }

    public Optional<Album> findById(long id) {
        return jdbc.query("SELECT * FROM albums WHERE id = ?", MAPPER, id)
                .stream().findFirst();
    }

    public Optional<Album> findByUserAndName(long userId, String name) {
        return jdbc.query("SELECT * FROM albums WHERE user_id = ? AND name = ?", MAPPER, userId, name)
                .stream().findFirst();
    }

    public long insert(long userId, String name, String description) {
        KeyHolder holder = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO albums (user_id, name, description, sort_order) VALUES (?, ?, ?, 0)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, userId);
            ps.setString(2, name);
            ps.setString(3, description);
            return ps;
        }, holder);
        Number key = holder.getKey();
        if (key == null) {
            throw new IllegalStateException("创建分类失败：未获取到自增 ID");
        }
        return key.longValue();
    }

    public void deleteById(long id) {
        jdbc.update("DELETE FROM albums WHERE id = ?", id);
    }

    /** 统计某分类下的有效图片数。 */
    public int countImages(long albumId) {
        Integer c = jdbc.queryForObject(
                "SELECT COUNT(*) FROM image_albums ia JOIN images i ON i.id = ia.image_id "
                        + "WHERE ia.album_id = ? AND i.deleted_at IS NULL", Integer.class, albumId);
        return c == null ? 0 : c;
    }

    /** 把图片挂到指定分类（单分类模型：先清空旧关联再插入）。 */
    public void moveImage(long imageId, Long albumId) {
        jdbc.update("DELETE FROM image_albums WHERE image_id = ?", imageId);
        if (albumId != null) {
            jdbc.update("INSERT INTO image_albums (image_id, album_id) VALUES (?, ?)", imageId, albumId);
        }
    }

    /** 批量移动（供批量操作复用，减少 SQL 次数）。 */
    public void moveImages(List<Long> imageIds, Long albumId) {
        for (Long id : imageIds) {
            moveImage(id, albumId);
        }
    }
}