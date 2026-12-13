package com.lightyearcloud.lycimg.dao;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** usage_logs 表数据访问（用量与额度统计）。 */
@Repository
public class UsageLogDao {

    private final JdbcTemplate jdbc;

    public UsageLogDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void log(Long userId, Long imageId, String action, int quota, String ip) {
        jdbc.update("INSERT INTO usage_logs (user_id, image_id, action, quota_consumed, ip_address) VALUES (?, ?, ?, ?, ?)",
                userId, imageId, action, quota, ip);
    }

    /** 今日已消耗额度（按 quota_consumed 求和）。 */
    public long countToday(long userId, String action) {
        Long v = jdbc.queryForObject(
                "SELECT COALESCE(SUM(quota_consumed), 0) FROM usage_logs "
                        + "WHERE user_id = ? AND action = ? AND created_at >= CURDATE()",
                Long.class, userId, action);
        return v == null ? 0 : v;
    }
}