package com.xituitui.controller;

import com.xituitui.service.StoreOrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 门店端 - 异常订单管控控制器
 */
@RestController
@RequestMapping("/api/store")
public class StoreAbnormalController {

    private static final Logger log = LoggerFactory.getLogger(StoreAbnormalController.class);

    private final StoreOrderService storeOrderService;

    public StoreAbnormalController(StoreOrderService storeOrderService) {
        this.storeOrderService = storeOrderService;
    }

    /**
     * 门店手动取消订单
     */
    @PostMapping("/order/cancel/{orderId}")
    public ResponseEntity<Map<String, Object>> cancelOrder(
            @PathVariable Long orderId,
            @RequestBody Map<String, String> body) {
        String reason = body.getOrDefault("reason", "门店管理员手动取消");
        log.info("门店手动取消订单: orderId={}, reason={}", orderId, reason);

        Map<String, Object> data = storeOrderService.cancelOrder(orderId, reason);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "订单已取消");
        result.put("data", data);
        return ResponseEntity.ok(result);
    }
}
