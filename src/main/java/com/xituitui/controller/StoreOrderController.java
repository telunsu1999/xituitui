package com.xituitui.controller;

import com.xituitui.dto.StoreOrderDTO;
import com.xituitui.dto.StoreOrderQueryRequest;
import com.xituitui.service.StoreOrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
 * 门店端 - 订单管理控制器
 * <p>
 * 提供订单列表查询（分页+筛选）、人工派单、在线技师查询
 * </p>
 */
@RestController
@RequestMapping("/api/store")
public class StoreOrderController {

    private static final Logger log = LoggerFactory.getLogger(StoreOrderController.class);

    /** 开发阶段默认门店ID */
    private static final Long MOCK_STORE_ID = 1L;

    private final StoreOrderService storeOrderService;

    public StoreOrderController(StoreOrderService storeOrderService) {
        this.storeOrderService = storeOrderService;
    }

    /**
     * 分页查询门店订单列表
     * <p>
     * 支持按状态（status）和时间范围（dateFrom / dateTo）筛选
     * 示例：GET /api/store/orders?page=1&size=20&status=PAID&dateFrom=2026-07-01&dateTo=2026-07-17
     * </p>
     */
    @GetMapping("/orders")
    public ResponseEntity<Map<String, Object>> getOrders(StoreOrderQueryRequest query) {
        log.info("门店查询订单列表: page={}, size={}, status={}, dateFrom={}, dateTo={}",
                query.getPage(), query.getSize(), query.getStatus(), query.getDateFrom(), query.getDateTo());

        Map<String, Object> pageResult = storeOrderService.getOrders(MOCK_STORE_ID, query);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "查询成功");
        result.put("data", pageResult);
        return ResponseEntity.ok(result);
    }

    /**
     * 商家后台人工派单
     * <p>
     * 将指定订单手动指派给指定技师，用于人工智能派单未接入时的兜底方案
     * </p>
     */
    @PostMapping("/order/dispatch/{orderId}/{techId}")
    public ResponseEntity<Map<String, Object>> dispatchOrder(
            @PathVariable Long orderId,
            @PathVariable Long techId) {
        log.info("门店人工派单: orderId={}, techId={}", orderId, techId);

        StoreOrderDTO order = storeOrderService.dispatchOrder(orderId, techId);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "派单成功");
        result.put("data", order);
        return ResponseEntity.ok(result);
    }

}
