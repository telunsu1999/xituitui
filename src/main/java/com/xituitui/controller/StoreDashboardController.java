package com.xituitui.controller;

import com.xituitui.dto.DashboardStatsDTO;
import com.xituitui.service.StoreDashboardService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 门店经营数据大盘控制器
 * <p>
 * 提供今日营收、订单量、技师在线数、好评率等核心指标
 * </p>
 */
@RestController
@RequestMapping("/api/store")
public class StoreDashboardController {

    private static final Logger log = LoggerFactory.getLogger(StoreDashboardController.class);

    /** 开发阶段默认门店ID（喜推推东城店） */
    private static final Long MOCK_STORE_ID = 1L;

    private final StoreDashboardService storeDashboardService;

    public StoreDashboardController(StoreDashboardService storeDashboardService) {
        this.storeDashboardService = storeDashboardService;
    }

    /**
     * 门店经营仪表盘数据
     * <p>
     * 返回今日总营收、有效订单数、在线技师数、好评率、各状态订单统计
     * </p>
     */
    @GetMapping("/dashboard/stats")
    public ResponseEntity<Map<String, Object>> getDashboardStats() {
        log.info("门店查询经营仪表盘数据");

        DashboardStatsDTO stats = storeDashboardService.getDashboardStats(MOCK_STORE_ID);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "查询成功");
        result.put("data", stats);
        return ResponseEntity.ok(result);
    }
}
