package com.xituitui.controller;

import com.xituitui.dto.TechnicianDTO;
import com.xituitui.service.TechnicianService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 技师控制器
 */
@RestController
@RequestMapping("/api/technician")
public class TechnicianController {

    private final TechnicianService technicianService;

    public TechnicianController(TechnicianService technicianService) {
        this.technicianService = technicianService;
    }

    /**
     * 技师列表
     */
    @GetMapping("/list")
    public ResponseEntity<Map<String, Object>> listTechnicians() {
        List<TechnicianDTO> list = technicianService.listAll();
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "查询成功");
        result.put("data", list);
        return ResponseEntity.ok(result);
    }

    /**
     * 用户端 - 技师详情
     */
    @GetMapping("/detail/{id}")
    public ResponseEntity<Map<String, Object>> getDetail(@PathVariable Long id) {
        TechnicianDTO dto = technicianService.getUserDetail(id);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "查询成功");
        result.put("data", dto);
        return ResponseEntity.ok(result);
    }

    /**
     * 重置所有技师为在线状态（开发测试专用）
     */
    @PostMapping("/reset")
    public ResponseEntity<Map<String, Object>> resetTechnicians() {
        int count = technicianService.resetAllToOnline();
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "已重置 " + count + " 位技师为在线状态");
        return ResponseEntity.ok(result);
    }
}
