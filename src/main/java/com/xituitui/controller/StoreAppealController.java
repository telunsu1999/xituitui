package com.xituitui.controller;

import com.xituitui.service.StoreAppealService;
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
import java.util.Map;

/**
 * 门店端 - 申诉仲裁控制器
 */
@RestController
@RequestMapping("/api/store")
public class StoreAppealController {

    private static final Logger log = LoggerFactory.getLogger(StoreAppealController.class);

    private final StoreAppealService appealService;

    public StoreAppealController(StoreAppealService appealService) {
        this.appealService = appealService;
    }

    /**
     * 分页查询申诉列表
     */
    @GetMapping("/appeal/list")
    public ResponseEntity<Map<String, Object>> getAppealList(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        log.info("门店查询申诉列表: status={}, page={}", status, page);
        Map<String, Object> data = appealService.getAppealList(status, page, size);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "查询成功");
        result.put("data", data);
        return ResponseEntity.ok(result);
    }

    /**
     * 门店仲裁申诉
     */
    @PostMapping("/appeal/arbitrate/{appealId}")
    public ResponseEntity<Map<String, Object>> arbitrate(
            @PathVariable Long appealId,
            @RequestBody Map<String, Object> body) {
        String arbResult = (String) body.get("result");   // AGREE / REJECT
        String note = (String) body.getOrDefault("adminNote", "");
        log.info("门店仲裁申诉: appealId={}, result={}", appealId, arbResult);

        Map<String, Object> data = appealService.arbitrateAppeal(appealId, arbResult, note);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "仲裁完成");
        result.put("data", data);
        return ResponseEntity.ok(result);
    }
}
