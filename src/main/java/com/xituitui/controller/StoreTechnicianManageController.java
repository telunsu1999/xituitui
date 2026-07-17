package com.xituitui.controller;

import com.xituitui.dto.TechnicianDTO;
import com.xituitui.service.StoreOrderService;
import com.xituitui.service.StoreTechnicianManageService;
import com.xituitui.service.TechnicianService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 门店端 - 技师管理控制器（技师列表/状态调整/薪资结算/在线查询/重置）
 */
@RestController
@RequestMapping("/api/store")
public class StoreTechnicianManageController {

    private static final Logger log = LoggerFactory.getLogger(StoreTechnicianManageController.class);

    private final StoreTechnicianManageService manageService;
    private final StoreOrderService storeOrderService;
    private final TechnicianService technicianService;

    public StoreTechnicianManageController(StoreTechnicianManageService manageService,
                                            StoreOrderService storeOrderService,
                                            TechnicianService technicianService) {
        this.manageService = manageService;
        this.storeOrderService = storeOrderService;
        this.technicianService = technicianService;
    }

    // ========== 技师详情列表 ==========

    /**
     * 技师详细列表（含手机号脱敏、本月数据）
     */
    @GetMapping("/technician/list")
    public ResponseEntity<Map<String, Object>> getTechnicianList(
            @RequestParam(required = false) String keyword) {
        log.info("门店查询技师详细列表: keyword={}", keyword);
        List<Map<String, Object>> list = manageService.getTechnicianDetailList(keyword);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "查询成功");
        result.put("data", list);
        return ResponseEntity.ok(result);
    }

    /**
     * 管理员手动调整技师状态
     */
    @PostMapping("/technician/status")
    public ResponseEntity<Map<String, Object>> adjustStatus(@RequestBody Map<String, Object> body) {
        Long techId = Long.valueOf(body.get("technicianId").toString());
        String status = (String) body.get("status");
        log.info("门店调整技师状态: techId={}, status={}", techId, status);

        Map<String, Object> data = manageService.adjustTechnicianStatus(techId, status);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "状态调整成功");
        result.put("data", data);
        return ResponseEntity.ok(result);
    }

    /**
     * 月度薪资结算
     */
    @PostMapping("/technician/salary/settle")
    public ResponseEntity<Map<String, Object>> settleSalary(@RequestBody Map<String, Object> body) {
        Long techId = Long.valueOf(body.get("technicianId").toString());
        log.info("门店薪资结算: techId={}", techId);

        Map<String, Object> data = manageService.settleSalary(techId);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", data.get("message").toString());
        result.put("data", data);
        return ResponseEntity.ok(result);
    }

    // ========== 保留旧端点（兼容前端已有调用） ==========

    @GetMapping("/technicians")
    public ResponseEntity<Map<String, Object>> techListSimple() {
        List<Map<String, Object>> list = manageService.getTechnicianDetailList(null);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "查询成功");
        result.put("data", list);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/technician/status/{techId}")
    public ResponseEntity<Map<String, Object>> forceStatusPath(@PathVariable Long techId,
            @RequestBody Map<String, String> body) {
        String targetStatus = body.getOrDefault("status", "OFFLINE");
        log.info("门店强制设定: techId={}, target={}", techId, targetStatus);

        Map<String, Object> data = manageService.adjustTechnicianStatus(techId, targetStatus);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "状态变更成功");
        result.put("data", data);
        return ResponseEntity.ok(result);
    }

    // ==================== 技师档案（门店端） ====================

    @GetMapping("/technician/profile/{techId}")
    public ResponseEntity<Map<String, Object>> getProfile(@PathVariable Long techId) {
        TechnicianDTO dto = technicianService.getStoreProfile(techId);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "查询成功");
        result.put("data", dto);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/technician/update-profile")
    public ResponseEntity<Map<String, Object>> updateProfile(@RequestBody Map<String, String> body) {
        Long techId = Long.valueOf(body.get("technicianId"));
        String desc = body.get("description");
        String tags = body.get("tags");
        TechnicianDTO dto = technicianService.updateStoreProfile(techId, desc, tags);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "技师档案已更新");
        result.put("data", dto);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/technicians/online")
    public ResponseEntity<Map<String, Object>> online() {
        List<Map<String, Object>> list = storeOrderService.getOnlineTechnicians();
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "查询成功");
        result.put("data", list);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/technicians/reset-all")
    public ResponseEntity<Map<String, Object>> resetAll() {
        int count = storeOrderService.resetAllTechniciansToOnline();
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "已重置 " + count + " 位技师为在线状态");
        return ResponseEntity.ok(result);
    }
}
