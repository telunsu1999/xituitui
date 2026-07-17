package com.xituitui.controller;

import com.xituitui.service.StoreOrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 门店端 - 资金结算控制器
 */
@RestController
@RequestMapping("/api/store")
public class StoreSettlementController {

    private static final Logger log = LoggerFactory.getLogger(StoreSettlementController.class);
    private static final Long MOCK_STORE_ID = 1L;

    private final StoreOrderService storeOrderService;

    public StoreSettlementController(StoreOrderService storeOrderService) {
        this.storeOrderService = storeOrderService;
    }

    /**
     * 资金总览
     */
    @GetMapping("/settlement/overview")
    public ResponseEntity<Map<String, Object>> overview() {
        log.info("门店查询资金总览");
        Map<String, Object> data = storeOrderService.getSettlementOverview(MOCK_STORE_ID);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "查询成功");
        result.put("data", data);
        return ResponseEntity.ok(result);
    }

    /**
     * 结算明细（分页）
     */
    @GetMapping("/settlement/detail")
    public ResponseEntity<Map<String, Object>> detail(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        log.info("门店查询结算明细: page={}, size={}", page, size);
        Map<String, Object> data = storeOrderService.getSettlementDetail(MOCK_STORE_ID, page, size);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "查询成功");
        result.put("data", data);
        return ResponseEntity.ok(result);
    }
}
