package com.xituitui.controller;

import com.xituitui.dto.OrderTrackingDTO;
import com.xituitui.service.OrderService;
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
 * 用户端 - 订单追踪控制器
 * <p>
 * 提供订单详情轮询、历史订单列表等用户侧查询接口
 * </p>
 */
@RestController
@RequestMapping("/api/user")
public class UserOrderController {

    private static final Logger log = LoggerFactory.getLogger(UserOrderController.class);

    private final OrderService orderService;

    public UserOrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    /**
     * 订单追踪详情（供前端 5s 轮询）
     * <p>
     * 返回订单状态流转信息 + 技师信息（接单后可见）+ Steps 布尔标识
     * </p>
     */
    @GetMapping("/order/detail/{orderId}")
    public ResponseEntity<Map<String, Object>> getOrderDetail(@PathVariable Long orderId) {
        log.info("用户查询订单追踪详情: orderId={}", orderId);

        OrderTrackingDTO dto = orderService.getOrderTracking(orderId);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "查询成功");
        result.put("data", dto);
        return ResponseEntity.ok(result);
    }

    /**
     * 用户历史订单列表
     * <p>
     * 支持按状态过滤：?status=COMPLETED
     * 不传 status 返回全部
     * </p>
     */
    @GetMapping("/order/list")
    public ResponseEntity<Map<String, Object>> getUserOrders(
            @RequestParam(required = false) String status) {
        // 开发阶段，用户 ID 模拟为 1
        Long mockUserId = 1L;
        log.info("用户 {} 查询订单列表: status={}", mockUserId, status);

        List<OrderTrackingDTO> list = orderService.getUserOrders(mockUserId, status);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "查询成功");
        result.put("data", list);
        return ResponseEntity.ok(result);
    }

    /**
     * 用户评价订单
     */
    @PostMapping("/order/rate/{orderId}")
    public ResponseEntity<Map<String, Object>> rateOrder(
            @PathVariable Long orderId,
            @RequestBody Map<String, Object> body) {
        int score = body.get("score") != null ? ((Number) body.get("score")).intValue() : 5;
        String comment = (String) body.getOrDefault("comment", "");
        log.info("用户评价订单: orderId={}, score={}", orderId, score);

        Map<String, Object> data = orderService.rateOrder(orderId, score, comment);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "评价成功，感谢您的反馈！");
        result.put("data", data);
        return ResponseEntity.ok(result);
    }
}
