package com.lightyearcloud.lycimg.dao;

import com.lightyearcloud.lycimg.entity.User;
import com.lightyearcloud.lycimg.entity.UserLevel;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.Optional;

/** users / user_levels 表数据访问。 */
@Repository
public class UserDao {

    private final JdbcTemplate jdbc;

    public UserDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final RowMapper<User> USER_MAPPER = (rs, i) -> {
        User u = new User();
        u.setId(rs.getLong("id"));
        u.setUsername(rs.getString("username"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setEmail(rs.getString("email"));
        u.setEmailVerified(rs.getInt("email_verified"));
        u.setPhone(rs.getString("phone"));
        u.setPhoneVerified(rs.getInt("phone_verified"));
        u.setAvatarUrl(rs.getString("avatar_url"));
        u.setStatus(rs.getInt("status"));
        u.setLevelId(rs.getInt("level_id"));
        u.setXp(rs.getLong("xp"));
        u.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        return u;
    };

    private static final RowMapper<UserLevel> LEVEL_MAPPER = (rs, i) -> {
        UserLevel lv = new UserLevel();
        lv.setId(rs.getInt("id"));
        lv.setName(rs.getString("name"));
        lv.setMinXp(rs.getLong("min_xp"));
        long max = rs.getLong("max_xp");
        lv.setMaxXp(rs.wasNull() ? null : max);
        lv.setBadgeColor(rs.getString("badge_color"));
        return lv;
    };

    public Optional<User> findByUsername(String username) {
        return jdbc.query("SELECT * FROM users WHERE username = ?", USER_MAPPER, username)
                .stream().findFirst();
    }

    public Optional<User> findById(long id) {
        return jdbc.query("SELECT * FROM users WHERE id = ?", USER_MAPPER, id)
                .stream().findFirst();
    }

    public boolean existsUsername(String username) {
        Integer c = jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE username = ?", Integer.class, username);
        return c != null && c > 0;
    }

    public long insert(User user) {
        KeyHolder holder = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO users (username, password_hash, email, level_id, xp, status) VALUES (?, ?, ?, 1, 0, 1)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getPasswordHash());
            ps.setString(3, user.getEmail());
            return ps;
        }, holder);
        Number key = holder.getKey();
        if (key == null) {
            throw new IllegalStateException("创建用户失败：未获取到自增 ID");
        }
        return key.longValue();
    }

    public void updateLastLogin(long userId) {
        jdbc.update("UPDATE users SET last_login_at = NOW() WHERE id = ?", userId);
    }

    /** 上传成功后累加经验值（对齐 xp = 上传图片数 的设计）。 */
    public void addXp(long userId, int delta) {
        jdbc.update("UPDATE users SET xp = xp + ? WHERE id = ?", delta, userId);
    }

    public Optional<UserLevel> findLevelById(int levelId) {
        return jdbc.query("SELECT * FROM user_levels WHERE id = ?", LEVEL_MAPPER, levelId)
                .stream().findFirst();
    }

    /** 按经验值查当前段位（min_xp <= xp 且（max_xp 为空或 xp < max_xp））。 */
    public Optional<UserLevel> findLevelByXp(long xp) {
        return jdbc.query("SELECT * FROM user_levels WHERE min_xp <= ? AND (max_xp IS NULL OR ? < max_xp) ORDER BY id DESC LIMIT 1",
                        LEVEL_MAPPER, xp, xp)
                .stream().findFirst();
    }
}