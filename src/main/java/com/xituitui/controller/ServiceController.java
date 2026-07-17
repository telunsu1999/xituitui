package com.xituitui.controller;

import com.xituitui.dto.ServiceItemDTO;
import com.xituitui.service.ServiceItemService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 服务项目控制器
 */
@RestController
@RequestMapping("/api/service")
public class ServiceController {

    private final ServiceItemService serviceItemService;

    public ServiceController(ServiceItemService serviceItemService) {
        this.serviceItemService = serviceItemService;
    }

    /**
     * 服务项目列表
     */
    @GetMapping("/list")
    public ResponseEntity<Map<String, Object>> listServices() {
        List<ServiceItemDTO> list = serviceItemService.listAll();
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "查询成功");
        result.put("data", list);
        return ResponseEntity.ok(result);
    }

    /**
     * 服务项目详情
     */
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getService(@PathVariable Long id) {
        ServiceItemDTO detail = serviceItemService.getById(id);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "查询成功");
        result.put("data", detail);
        return ResponseEntity.ok(result);
    }
}
