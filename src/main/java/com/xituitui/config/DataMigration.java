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
        seedExtraServiceItems();
        seedTechnicianServiceLinks();
        migrateServiceCategories();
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

    /** 补充服务项目（使首页分类丰富） */
    private void seedExtraServiceItems() {
        try {
            Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM service_items", Integer.class);
            if (count != null && count < 6) {
                jdbcTemplate.update("INSERT INTO service_items (name, price, duration, description, created_at, updated_at) VALUES " +
                        "('拔罐刮痧', 138.00, 40, '传统拔罐+刮痧，排毒祛湿', NOW(), NOW())," +
                        "('艾灸理疗', 188.00, 50, '艾灸温经通络，驱寒养生', NOW(), NOW())," +
                        "('经络疏通', 168.00, 45, '经络推拿疏通，缓解酸痛', NOW(), NOW())," +
                        "('小儿推拿', 128.00, 30, '专业小儿推拿，温和安全', NOW(), NOW())," +
                        "('正骨复位', 298.00, 60, '专业正骨复位，纠正体态', NOW(), NOW())" +
                        " ON DUPLICATE KEY UPDATE name=name");
                log.info("数据迁移: 补充 5 个服务项目");
            }
        } catch (Exception e) {
            log.warn("补充服务项目失败: {}", e.getMessage());
        }
    }

    /** 为现有技师补充服务绑定（让热门技师列表有数据） */
    private void seedTechnicianServiceLinks() {
        try {
            Integer linkCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM technician_service_links WHERE is_active = true", Integer.class);
            if (linkCount != null && linkCount >= 8) {
                return; // 已足够，跳过
            }
            // 为技师 1-5 绑定服务
            Object[][] bindings = {
                    {1L, 1L, 0.70}, {1L, 2L, 0.70}, {1L, 3L, 0.70},
                    {2L, 1L, 0.65}, {2L, 3L, 0.65},
                    {3L, 2L, 0.70}, {3L, 3L, 0.70},
                    {4L, 1L, 0.70}, {4L, 2L, 0.70},
                    {5L, 3L, 0.70}, {5L, 2L, 0.70},
            };
            for (Object[] b : bindings) {
                jdbcTemplate.update(
                        "INSERT INTO technician_service_links (technician_id, service_item_id, store_id, commission_rate, is_active, created_at, updated_at) " +
                        "SELECT ?, ?, 1, ?, true, NOW(), NOW() " +
                        "WHERE NOT EXISTS (SELECT 1 FROM technician_service_links WHERE technician_id=? AND service_item_id=?)",
                        b[0], b[1], b[2], b[0], b[1]);
            }
            log.info("数据迁移: 为技师创建了 {} 条服务绑定", bindings.length);
        } catch (Exception e) {
            log.warn("技师服务绑定失败: {}", e.getMessage());
        }
    }

    /** 为服务项目补充分类字段 */
    private void migrateServiceCategories() {
        try {
            Integer nullCat = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM service_items WHERE category IS NULL OR category = ''", Integer.class);
            if (nullCat == null || nullCat == 0) return;

            String[][] mapping = {
                    {"全身推拿", "推拿按摩"},
                    {"肩颈按摩", "推拿按摩"},
                    {"足疗保健", "足疗保健"},
                    {"拔罐刮痧", "传统理疗"},
                    {"艾灸理疗", "传统理疗"},
                    {"经络疏通", "传统理疗"},
                    {"小儿推拿", "专项服务"},
                    {"正骨复位", "专项服务"},
            };
            int updated = 0;
            for (String[] m : mapping) {
                updated += jdbcTemplate.update(
                        "UPDATE service_items SET category = ? WHERE name = ? AND (category IS NULL OR category = '')",
                        m[1], m[0]);
            }
            log.info("数据迁移: 补充了 {} 个服务项目的分类字段", updated);
        } catch (Exception e) {
            log.warn("服务分类迁移失败: {}", e.getMessage());
        }
    }
}
