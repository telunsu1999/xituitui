package com.xituitui.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户端浏览控制器
 * <p>
 * 提供分类服务列表、技师主页等浏览型接口。
 * </p>
 */
@RestController
@RequestMapping("/api/user")
public class UserBrowseController {

    private static final Logger log = LoggerFactory.getLogger(UserBrowseController.class);

    private final JdbcTemplate jdbcTemplate;

    public UserBrowseController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * 按分类查询服务列表
     * <p>
     * 参数 category 为分类名称（如"推拿按摩"）。
     * 若 category 为空，返回所有服务。
     * </p>
     */
    @GetMapping("/service/list-by-category")
    public ResponseEntity<Map<String, Object>> listByCategory(
            @RequestParam(required = false) String category) {
        log.info("用户查询分类服务列表: category={}", category);

        List<Map<String, Object>> list;
        if (category != null && !category.isBlank()) {
            list = jdbcTemplate.queryForList(
                    "SELECT id AS serviceItemId, name, price, duration, description, category " +
                    "FROM service_items WHERE category = ? ORDER BY id", category);
        } else {
            list = jdbcTemplate.queryForList(
                    "SELECT id AS serviceItemId, name, price, duration, description, category " +
                    "FROM service_items ORDER BY id");
        }

        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "查询成功");
        result.put("data", list);
        return ResponseEntity.ok(result);
    }

    /**
     * 技师主页（档案 + 可预约服务列表）
     * <p>
     * 返回两部分：
     * - profile: 技师基本档案
     * - services: 该技师已开通的有效服务项目
     * </p>
     */
    @GetMapping("/technician/profile-page/{technicianId}")
    public ResponseEntity<Map<String, Object>> getTechnicianProfilePage(
            @PathVariable Long technicianId) {
        log.info("用户查看技师主页: techId={}", technicianId);

        // 1. 技师档案
        Map<String, Object> tech = jdbcTemplate.queryForMap(
                "SELECT id, name, avatar, rating, COALESCE(total_orders,0) AS totalOrders, " +
                "years_of_experience AS yearsOfExperience, description, tags, status " +
                "FROM technicians WHERE id = ?", technicianId);

        // tags 是 JSON 字符串，前端自行解析即可

        // 2. 技师可预约服务列表
        List<Map<String, Object>> services = jdbcTemplate.queryForList(
                "SELECT si.id AS serviceItemId, si.name, si.price, si.duration, si.description " +
                "FROM technician_service_links l " +
                "INNER JOIN service_items si ON si.id = l.service_item_id " +
                "WHERE l.technician_id = ? AND l.is_active = true " +
                "ORDER BY si.id", technicianId);

        // 组装返回
        Map<String, Object> data = new HashMap<>();
        data.put("profile", tech);
        data.put("services", services);

        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "查询成功");
        result.put("data", data);
        return ResponseEntity.ok(result);
    }

    /**
     * 全部分类列表（含每分类的服务数量）
     */
    @GetMapping("/service/categories-all")
    public ResponseEntity<Map<String, Object>> getAllCategories() {
        log.info("用户查询全部分类列表");

        List<Map<String, Object>> list = jdbcTemplate.queryForList(
                "SELECT category AS name, COUNT(*) AS count " +
                "FROM service_items WHERE category IS NOT NULL AND category != '' " +
                "GROUP BY category ORDER BY category");

        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "查询成功");
        result.put("data", list);
        return ResponseEntity.ok(result);
    }

    /**
     * 全部在职技师列表（含服务名称）
     */
    @GetMapping("/technician/all")
    public ResponseEntity<Map<String, Object>> getAllTechnicians() {
        log.info("用户查询全部技师列表");

        String techSql = """
                SELECT DISTINCT t.id, t.name, t.avatar, t.rating,
                       COALESCE(t.total_orders, 0) AS totalOrders,
                       t.tags, t.status, t.years_of_experience AS experience, t.description
                FROM technicians t
                INNER JOIN technician_service_links l ON l.technician_id = t.id AND l.is_active = true
                WHERE t.status IN ('ONLINE', 'BUSY')
                ORDER BY COALESCE(t.total_orders, 0) DESC
                """;

        List<Map<String, Object>> techs = jdbcTemplate.queryForList(techSql);

        if (techs.isEmpty()) {
            return ResponseEntity.ok(Map.of("code", 0, "message", "查询成功", "data", List.of()));
        }

        List<Long> ids = techs.stream().map(t -> ((Number) t.get("id")).longValue()).toList();
        String ph = ids.stream().map(id -> "?").reduce((a, b) -> a + "," + b).orElse("0");
        List<Map<String, Object>> svcRows = jdbcTemplate.queryForList(
                "SELECT l.technician_id, si.name FROM technician_service_links l " +
                "INNER JOIN service_items si ON si.id = l.service_item_id " +
                "WHERE l.technician_id IN (" + ph + ") AND l.is_active = true",
                ids.toArray());

        Map<Long, List<String>> svcMap = new HashMap<>();
        for (Map<String, Object> row : svcRows) {
            Long tid = ((Number) row.get("technician_id")).longValue();
            svcMap.computeIfAbsent(tid, k -> new ArrayList<>()).add((String) row.get("name"));
        }

        List<Map<String, Object>> data = new ArrayList<>();
        for (Map<String, Object> t : techs) {
            Long tid = ((Number) t.get("id")).longValue();
            Map<String, Object> item = new HashMap<>();
            item.put("id", tid);
            item.put("name", t.get("name"));
            item.put("avatar", t.getOrDefault("avatar", ""));
            item.put("rating", t.get("rating"));
            item.put("totalOrders", t.get("totalOrders"));
            item.put("tags", t.get("tags"));
            item.put("status", t.get("status"));
            item.put("experience", t.get("experience"));
            item.put("description", t.get("description"));
            item.put("serviceNames", svcMap.getOrDefault(tid, List.of()));
            data.add(item);
        }

        return ResponseEntity.ok(Map.of("code", 0, "message", "查询成功", "data", data));
    }
}
