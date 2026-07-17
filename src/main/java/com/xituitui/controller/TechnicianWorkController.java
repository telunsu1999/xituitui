package com.xituitui.controller;

import com.xituitui.dto.PendingOrderDTO;
import com.xituitui.dto.TechnicianDTO;
import com.xituitui.dto.TechnicianProfileDTO;
import com.xituitui.dto.UpdateStatusRequest;
import com.xituitui.service.TechnicianService;
import com.xituitui.service.TechnicianWorkService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 技师工作台控制器
 * <p>
 * 提供技师端 H5 所需的全部 API：待接单列表、接单、到店打卡、完成服务、个人资料、状态切换
 * </p>
 */
@RestController
@RequestMapping("/api/tech")
public class TechnicianWorkController {

    private static final Logger log = LoggerFactory.getLogger(TechnicianWorkController.class);

    /**
     * 开发阶段模拟的默认技师ID
     * <p>
     * 后续接入真实认证后，从 JWT 中解析即可
     * </p>
     */
    private static final Long MOCK_TECH_ID = 1L;

    private final TechnicianWorkService technicianWorkService;
    private final TechnicianService technicianService;

    public TechnicianWorkController(TechnicianWorkService technicianWorkService,
                                     TechnicianService technicianService) {
        this.technicianWorkService = technicianWorkService;
        this.technicianService = technicianService;
    }

    // ==================== 订单相关 ====================

    /**
     * 查询单个订单详情（技师视角）
     */
    @GetMapping("/order/{orderId}")
    public ResponseEntity<Map<String, Object>> getOrderDetail(
            @PathVariable Long orderId,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        Long techId = resolveTechnicianId(authHeader);
        log.info("技师 {} 查询订单详情: orderId={}", techId, orderId);

        PendingOrderDTO order = technicianWorkService.getOrderDetail(orderId);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "查询成功");
        result.put("data", order);
        return ResponseEntity.ok(result);
    }

    /**
     * 查询当前技师的进行中订单（ACCEPTED + IN_SERVICE）
     */
    @GetMapping("/order/my")
    public ResponseEntity<Map<String, Object>> getMyOrders(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        Long techId = resolveTechnicianId(authHeader);
        log.info("技师 {} 查询我的订单", techId);

        List<PendingOrderDTO> list = technicianWorkService.getMyOrders(techId);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "查询成功");
        result.put("data", list);
        return ResponseEntity.ok(result);
    }

    /**
     * 查询待接单列表
     * <p>
     * 返回所有状态为 PAID（已支付待接单）的订单，按时间倒序
     * </p>
     */
    @GetMapping("/order/pending")
    public ResponseEntity<Map<String, Object>> getPendingOrders(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        Long techId = resolveTechnicianId(authHeader);
        log.info("技师 {} 查询待接单列表", techId);

        List<PendingOrderDTO> list = technicianWorkService.getPendingOrders(techId);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "查询成功");
        result.put("data", list);
        return ResponseEntity.ok(result);
    }

    /**
     * 技师接单
     * <p>
     * 基于 Redis 分布式锁，将 PAID 状态的订单指派给当前技师
     * </p>
     */
    @PostMapping("/order/accept/{orderId}")
    public ResponseEntity<Map<String, Object>> acceptOrder(
            @PathVariable Long orderId,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        Long techId = resolveTechnicianId(authHeader);
        log.info("技师 {} 接单: orderId={}", techId, orderId);

        PendingOrderDTO order = technicianWorkService.acceptOrder(orderId, techId);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "接单成功");
        result.put("data", order);
        return ResponseEntity.ok(result);
    }

    /**
     * 技师到店打卡（Haversine 防作弊）
     * <p>
     * 前端提交 GPS 经纬度，后端校验距离 ≤ 200m 方可打卡
     * </p>
     */
    @PostMapping("/order/arrive/{orderId}")
    public ResponseEntity<Map<String, Object>> arriveAtStore(
            @PathVariable Long orderId,
            @RequestBody(required = false) Map<String, Object> body,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        Long techId = resolveTechnicianId(authHeader);
        Double techLat = body != null ? toDouble(body.get("latitude")) : null;
        Double techLng = body != null ? toDouble(body.get("longitude")) : null;
        log.info("技师 {} 到店打卡: orderId={}, lat={}, lng={}", techId, orderId, techLat, techLng);

        PendingOrderDTO order = technicianWorkService.arriveAtStore(orderId, techId, techLat, techLng);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "打卡成功");
        result.put("data", order);
        return ResponseEntity.ok(result);
    }

    private static Double toDouble(Object v) {
        if (v == null) return null;
        if (v instanceof Number n) return n.doubleValue();
        try { return Double.parseDouble(v.toString()); } catch (Exception e) { return null; }
    }

    /**
     * 服务完成
     * <p>
     * 将订单状态从 IN_SERVICE 更新为 COMPLETED，技师自动恢复为在线状态
     * </p>
     */
    @PostMapping("/order/complete/{orderId}")
    public ResponseEntity<Map<String, Object>> completeOrder(
            @PathVariable Long orderId,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        Long techId = resolveTechnicianId(authHeader);
        log.info("技师 {} 完成服务: orderId={}", techId, orderId);

        PendingOrderDTO order = technicianWorkService.completeOrder(orderId, techId);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "服务已完成");
        result.put("data", order);
        return ResponseEntity.ok(result);
    }

    // ==================== 个人资料 ====================

    /**
     * 获取技师个人工作台资料
     * <p>
     * 返回今日接单数、累计收益、当前状态等信息
     * </p>
     */
    @GetMapping("/profile")
    public ResponseEntity<Map<String, Object>> getProfile(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        Long techId = resolveTechnicianId(authHeader);
        log.info("技师 {} 查询个人资料", techId);

        TechnicianProfileDTO profile = technicianWorkService.getProfile(techId);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "查询成功");
        result.put("data", profile);
        return ResponseEntity.ok(result);
    }

    /**
     * 修改技师状态
     * <p>
     * 支持 ONLINE（在线）、BUSY（忙碌）、OFFLINE（离线）
     * </p>
     */
    @PostMapping("/profile/status")
    public ResponseEntity<Map<String, Object>> updateStatus(
            @Valid @RequestBody UpdateStatusRequest request,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        Long techId = resolveTechnicianId(authHeader);
        log.info("技师 {} 修改状态: {}", techId, request.getStatus());

        TechnicianProfileDTO profile = technicianWorkService.updateStatus(techId, request.getStatus());
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "状态更新成功");
        result.put("data", profile);
        return ResponseEntity.ok(result);
    }

    // ==================== 个人档案 ====================

    /** 技师查看自己的详细档案 */
    @GetMapping("/profile/detail")
    public ResponseEntity<Map<String, Object>> profileDetail(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        Long techId = resolveTechnicianId(authHeader);
        TechnicianDTO dto = technicianService.getTechSelfProfile(techId);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "查询成功");
        result.put("data", dto);
        return ResponseEntity.ok(result);
    }

    /** 技师修改个人简介/头像 */
    @PostMapping("/profile/update")
    public ResponseEntity<Map<String, Object>> profileUpdate(
            @RequestBody Map<String, Object> body,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        Long techId = resolveTechnicianId(authHeader);
        String description = (String) body.get("description");
        String avatar = (String) body.get("avatar");
        TechnicianDTO dto = technicianService.updateTechSelfProfile(techId, description, avatar);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "资料更新成功");
        result.put("data", dto);
        return ResponseEntity.ok(result);
    }

    // ==================== 收益钱包 ====================

    @GetMapping("/wallet/balance")
    public ResponseEntity<Map<String, Object>> walletBalance(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        Long techId = resolveTechnicianId(authHeader);
        Map<String, Object> data = technicianWorkService.getWalletBalance(techId);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "查询成功");
        result.put("data", data);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/wallet/transactions")
    public ResponseEntity<Map<String, Object>> walletTransactions(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        Long techId = resolveTechnicianId(authHeader);
        List<Map<String, Object>> list = technicianWorkService.getWalletTransactions(techId);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "查询成功");
        result.put("data", list);
        return ResponseEntity.ok(result);
    }

    // ==================== 申诉 ====================

    @PostMapping("/appeal/submit")
    public ResponseEntity<Map<String, Object>> submitAppeal(
            @RequestBody Map<String, Object> body,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        Long techId = resolveTechnicianId(authHeader);
        Map<String, Object> data = technicianWorkService.submitAppeal(techId, body);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "申诉已提交，等待审核");
        result.put("data", data);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/appeal/list")
    public ResponseEntity<Map<String, Object>> listAppeals(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        Long techId = resolveTechnicianId(authHeader);
        List<Map<String, Object>> list = technicianWorkService.getMyAppeals(techId);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "查询成功");
        result.put("data", list);
        return ResponseEntity.ok(result);
    }

    // ==================== 内部工具 ====================

    /**
     * 从请求头解析当前技师 ID
     * <p>
     * 当前为 Mock 实现：所有请求统一返回默认技师（ID=1，王师傅）。
     * 后续接入 JWT 后，从此处解析真实技师身份。
     * </p>
     */
    private Long resolveTechnicianId(String authHeader) {
        // TODO: 接入真实 JWT 解析
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            log.debug("解析 Mock Token: {}", token);
            // 后续可根据不同 token 映射不同技师
        }
        return MOCK_TECH_ID;
    }
}
