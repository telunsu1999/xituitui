package com.xituitui.controller;

import com.xituitui.service.StoreTechnicianServiceConfigService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 门店端 - 技师服务配置控制器
 */
@RestController
@RequestMapping("/api/store")
public class StoreTechnicianServiceController {

    private static final Logger log = LoggerFactory.getLogger(StoreTechnicianServiceController.class);

    private final StoreTechnicianServiceConfigService configService;

    public StoreTechnicianServiceController(StoreTechnicianServiceConfigService configService) {
        this.configService = configService;
    }

    /**
     * 获取技师已开通的服务列表
     */
    @GetMapping("/technician/services/{techId}")
    public ResponseEntity<Map<String, Object>> getTechnicianServices(@PathVariable Long techId) {
        log.info("查询技师服务列表: techId={}", techId);
        List<Map<String, Object>> list = configService.getTechnicianServices(techId);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "查询成功");
        result.put("data", list);
        return ResponseEntity.ok(result);
    }

    /**
     * 获取所有服务项目
     */
    @GetMapping("/service-items")
    public ResponseEntity<Map<String, Object>> getServiceItems() {
        List<Map<String, Object>> list = configService.getAllServiceItems();
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "查询成功");
        result.put("data", list);
        return ResponseEntity.ok(result);
    }

    /**
     * 开通/更新技师服务绑定
     */
    @PostMapping("/technician/service/bind")
    public ResponseEntity<Map<String, Object>> bindService(@RequestBody Map<String, Object> body) {
        Long technicianId = Long.valueOf(body.get("technicianId").toString());
        Long serviceItemId = Long.valueOf(body.get("serviceItemId").toString());
        BigDecimal commissionRate = new BigDecimal(body.getOrDefault("commissionRate", "0.70").toString());

        log.info("门店绑定技师服务: techId={}, svcId={}, rate={}", technicianId, serviceItemId, commissionRate);

        Map<String, Object> data = configService.bindService(technicianId, serviceItemId, commissionRate);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "服务绑定成功，技师可接此类型订单");
        result.put("data", data);
        return ResponseEntity.ok(result);
    }

    /**
     * 关闭技师服务绑定
     */
    @PostMapping("/technician/service/unbind")
    public ResponseEntity<Map<String, Object>> unbindService(@RequestBody Map<String, Object> body) {
        Long technicianId = Long.valueOf(body.get("technicianId").toString());
        Long serviceItemId = Long.valueOf(body.get("serviceItemId").toString());

        log.info("门店关闭技师服务: techId={}, svcId={}", technicianId, serviceItemId);

        Map<String, Object> data = configService.unbindService(technicianId, serviceItemId);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "服务已关闭，技师将无法接此类订单");
        result.put("data", data);
        return ResponseEntity.ok(result);
    }
}
