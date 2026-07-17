package com.xituitui.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * 数据迁移组件（幂等）
 */
@Component
@Order(0)
public class DataMigration implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataMigration.class);

    private final JdbcTemplate jdbcTemplate;

    public DataMigration(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(String... args) {
        migrateTechnicianStatus();
        migrateTechnicianPhones();
        migrateCdnAvatars();
        migrateTechnicianProfiles();
        migrateStoreId();
        log.info("数据迁移检查完成（密码初始化请调用 POST /api/auth/init-passwords）");
    }

    private void migrateTechnicianStatus() {
        try {
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM technicians WHERE status = 'IDLE'", Integer.class);
            if (count != null && count > 0) {
                jdbcTemplate.update("UPDATE technicians SET status = 'ONLINE' WHERE status = 'IDLE'");
                log.info("数据迁移: IDLE → ONLINE ({} 条)", count);
            }
        } catch (Exception e) {
            log.error("技师状态迁移失败", e);
        }
    }

    private void migrateTechnicianPhones() {
        try {
            Integer nullPhone = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM technicians WHERE phone IS NULL OR phone = ''", Integer.class);
            if (nullPhone != null && nullPhone > 0) {
                jdbcTemplate.update(
                        "UPDATE technicians SET phone = CONCAT('1880000', LPAD(id, 4, '0')) WHERE phone IS NULL OR phone = ''");
                log.info("数据迁移: technicians {} 条手机号已补", nullPhone);
            }
        } catch (Exception e) {
            log.warn("手机号迁移失败: {}", e.getMessage());
        }
    }

    /**
     * 将 cdn.xituitui.com 的假域名图片替换为空，让前端 fallback 到 SVG 本地占位图。
     */
    private void migrateCdnAvatars() {
        try {
            int users = jdbcTemplate.update(
                    "UPDATE users SET avatar = '' WHERE avatar LIKE '%cdn.xituitui.com%'");
            int techs = jdbcTemplate.update(
                    "UPDATE technicians SET avatar = '' WHERE avatar LIKE '%cdn.xituitui.com%'");
            if (users + techs > 0) {
                log.info("数据迁移: 清除假域名头像 — users {} 条, technicians {} 条", users, techs);
            }
        } catch (Exception e) {
            log.warn("头像迁移失败: {}", e.getMessage());
        }
    }

    /** 为存量技师补充档案字段默认值 */
    private void migrateTechnicianProfiles() {
        try {
            int updated = jdbcTemplate.update(
                "UPDATE technicians SET description = CASE id " +
                "WHEN 1 THEN '8年从业经验，擅长深层肌肉放松与经络疏通。手法精准到位，深受客户好评。' " +
                "WHEN 2 THEN '5年从业经验，专注肩颈按摩与运动康复。手法温柔，擅长女性客户。' " +
                "WHEN 3 THEN '10年从业经验，足底穴位按摩一绝。力道精准，改善睡眠效果显著。' " +
                "ELSE '专业技师，服务周到。' END, " +
                "years_of_experience = CASE id WHEN 1 THEN 8 WHEN 2 THEN 5 WHEN 3 THEN 10 ELSE 3 END, " +
                "total_orders = CASE id WHEN 1 THEN 3260 WHEN 2 THEN 5180 WHEN 3 THEN 1890 ELSE 0 END, " +
                "satisfaction_rate = CASE id WHEN 1 THEN 98.5 WHEN 2 THEN 97.0 WHEN 3 THEN 94.0 ELSE 100.0 END, " +
                "tags = CASE id " +
                "WHEN 1 THEN '[\"#手法轻柔\",\"#准时\",\"#可加刮痧\"]' " +
                "WHEN 2 THEN '[\"#手法轻柔\",\"#女性首选\",\"#耐心\"]' " +
                "WHEN 3 THEN '[\"#力道大\",\"#足疗专家\",\"#改善睡眠\"]' " +
                "ELSE '[\"#专业\"]' END " +
                "WHERE description IS NULL OR description = ''");
            if (updated > 0) {
                log.info("数据迁移: {} 条技师档案已补充默认值", updated);
            }
        } catch (Exception e) {
            log.warn("技师档案迁移失败（字段可能尚未创建）: {}", e.getMessage());
        }
    }

    private void migrateStoreId() {
        try {
            int updated = jdbcTemplate.update(
                    "UPDATE technicians SET store_id = 1 WHERE store_id IS NULL");
            if (updated > 0) {
                log.info("数据迁移: {} 条技师已绑定门店 (store_id=1)", updated);
            }
        } catch (Exception e) {
            log.warn("门店绑定迁移失败: {}", e.getMessage());
        }
    }
}
