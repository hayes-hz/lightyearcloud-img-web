package com.lightyearcloud.lycimg.dao;

import com.lightyearcloud.lycimg.entity.Plan;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/** plans 表数据访问。 */
@Repository
public class PlanDao {

    private final JdbcTemplate jdbc;

    public PlanDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final RowMapper<Plan> MAPPER = (rs, i) -> {
        Plan p = new Plan();
        p.setId(rs.getInt("id"));
        p.setName(rs.getString("name"));
        p.setType(rs.getString("type"));
        p.setPrice(rs.getBigDecimal("price"));
        p.setQuota(rs.getInt("quota"));
        p.setQuotaPeriod(rs.getString("quota_period"));
        p.setMaxFileSize(rs.getLong("max_file_size"));
        p.setMaxBatchSize(rs.getInt("max_batch_size"));
        p.setFeatures(rs.getString("features"));
        p.setSortOrder(rs.getInt("sort_order"));
        p.setIsActive(rs.getInt("is_active"));
        return p;
    };

    public List<Plan> listActive() {
        return jdbc.query("SELECT * FROM plans WHERE is_active = 1 ORDER BY sort_order ASC, id ASC", MAPPER);
    }

    public Optional<Plan> findById(int id) {
        return jdbc.query("SELECT * FROM plans WHERE id = ?", MAPPER, id)
                .stream().findFirst();
    }
}