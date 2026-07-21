package com.xituitui.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户端首页控制器
 * <p>
 * 提供服务分类列表和热门技师推荐，数据全部来自数据库真实数据。
 * </p>
 */
@RestController
@RequestMapping("/api/user/home")
public class HomeController {

    private static final Logger log = LoggerFactory.getLogger(HomeController.class);

    private final JdbcTemplate jdbcTemplate;

    public HomeController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * 服务分类列表
     * <p>
     * 查询 service_items 表全量数据，按 ID 排序。
     * 前端使用 name 生成分类图标。
     * </p>
     */
    @GetMapping("/categories")
    public ResponseEntity<Map<String, Object>> getCategories() {
        log.info("用户端查询首页服务分类");

        // 返回去重后的分类列表（含每分类的代表服务名称用于生成图标）
        List<Map<String, Object>> list = jdbcTemplate.queryForList(
                "SELECT category AS name, MIN(id) AS id, COUNT(*) AS count " +
                "FROM service_items WHERE category IS NOT NULL AND category != '' " +
                "GROUP BY category ORDER BY MIN(id)");

        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "查询成功");
        result.put("data", list);
        return ResponseEntity.ok(result);
    }

    /**
     * 热门技师推荐
     * <p>
     * 查询条件：
     * - 技师状态为 ONLINE 或 BUSY（在职）
     * - 至少绑定了一个有效服务项目（technician_service_links.is_active = true）
     * - 按 total_orders 降序排列，取前 8 条
     * </p>
     * <p>
     * 返回字段：技师基本信息 + 关联服务名称列表
     * </p>
     */
    @GetMapping("/hot-technicians")
    public ResponseEntity<Map<String, Object>> getHotTechnicians() {
        log.info("用户端查询首页热门技师");

        // 第一步：查询符合条件的技师
        String techSql = """
                SELECT DISTINCT t.id, t.name, t.avatar, t.rating,
                       COALESCE(t.total_orders, 0) AS total_orders,
                       t.tags, t.status, t.years_of_experience, t.description,
                       t.satisfaction_rate, t.store_id, t.service_price
                FROM technicians t
                INNER JOIN technician_service_links l ON l.technician_id = t.id AND l.is_active = true
                WHERE t.status IN ('ONLINE', 'BUSY')
                ORDER BY COALESCE(t.total_orders, 0) DESC
                LIMIT 8
                """;

        List<Map<String, Object>> techs = jdbcTemplate.queryForList(techSql);

        // 第二步：根据技师 ID 批量查询关联服务名称
        if (techs.isEmpty()) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 0);
            result.put("message", "查询成功");
            result.put("data", List.of());
            return ResponseEntity.ok(result);
        }

        List<Long> techIds = techs.stream()
                .map(t -> ((Number) t.get("id")).longValue())
                .toList();

        // 构造 IN 子句占位符
        String placeholders = techIds.stream().map(id -> "?").reduce((a, b) -> a + "," + b).orElse("0");
        String svcSql = """
                SELECT DISTINCT l.technician_id, si.name
                FROM technician_service_links l
                INNER JOIN service_items si ON si.id = l.service_item_id
                WHERE l.technician_id IN (%s) AND l.is_active = true
                """.formatted(placeholders);

        List<Map<String, Object>> svcRows = jdbcTemplate.queryForList(svcSql, techIds.toArray());

        // 第三步：按 technician_id 分组拼接服务名称
        Map<Long, List<String>> svcMap = new HashMap<>();
        for (Map<String, Object> row : svcRows) {
            Long tid = ((Number) row.get("technician_id")).longValue();
            String svcName = (String) row.get("name");
            svcMap.computeIfAbsent(tid, k -> new ArrayList<>()).add(svcName);
        }

        // 第四步：组装返回结果
        List<Map<String, Object>> data = new ArrayList<>();
        for (Map<String, Object> tech : techs) {
            Long tid = ((Number) tech.get("id")).longValue();
            Map<String, Object> item = new HashMap<>();
            item.put("id", tid);
            item.put("name", tech.get("name"));
            item.put("avatar", tech.getOrDefault("avatar", ""));
            item.put("rating", tech.get("rating"));
            item.put("totalOrders", tech.get("total_orders"));
            item.put("tags", tech.get("tags"));
            item.put("status", tech.get("status"));
            item.put("experience", tech.get("years_of_experience"));
            item.put("description", tech.get("description"));
            item.put("satisfactionRate", tech.get("satisfaction_rate"));
            item.put("storeId", tech.get("store_id"));
            item.put("serviceNames", svcMap.getOrDefault(tid, List.of()));
            data.add(item);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "查询成功");
        result.put("data", data);
        return ResponseEntity.ok(result);
    }
}
