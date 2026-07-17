package com.xituitui.controller;

import com.xituitui.dto.CreateOrderRequest;
import com.xituitui.dto.OrderResponse;
import com.xituitui.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 订单控制器
 */
@RestController
@RequestMapping("/api/order")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    /**
     * 下单
     */
    @PostMapping("/create")
    public ResponseEntity<Map<String, Object>> createOrder(@Valid @RequestBody CreateOrderRequest request) {
        OrderResponse order = orderService.createOrder(request);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "下单成功");
        result.put("data", order);
        return ResponseEntity.ok(result);
    }

    /**
     * 模拟支付回调
     */
    @PostMapping("/pay/success/{orderId}")
    public ResponseEntity<Map<String, Object>> paySuccess(@PathVariable Long orderId) {
        OrderResponse order = orderService.payOrder(orderId);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "支付成功");
        result.put("data", order);
        return ResponseEntity.ok(result);
    }

    /**
     * 技师抢单
     */
    @PostMapping("/grab/{orderId}")
    public ResponseEntity<Map<String, Object>> grabOrder(
            @PathVariable Long orderId,
            @RequestParam Long technicianId) {
        OrderResponse order = orderService.grabOrder(orderId, technicianId);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "抢单成功");
        result.put("data", order);
        return ResponseEntity.ok(result);
    }
}
