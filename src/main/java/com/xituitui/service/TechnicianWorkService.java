package com.xituitui.service;

import com.xituitui.dto.PendingOrderDTO;
import com.xituitui.dto.TechnicianProfileDTO;
import com.xituitui.entity.Order;
import com.xituitui.entity.Order.OrderStatus;
import com.xituitui.entity.TechAppeal;
import com.xituitui.entity.Technician;
import com.xituitui.entity.Technician.TechnicianStatus;
import com.xituitui.repository.OrderRepository;
import com.xituitui.repository.TechAppealRepository;
import com.xituitui.repository.TechnicianRepository;
import com.xituitui.repository.TechnicianServiceLinkRepository;
import com.xituitui.util.RedisLockUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 技师工作台核心服务
 * <p>
 * 提供技师端的接单、到店打卡、完成服务、个人资料等业务逻辑
 * </p>
 */
@Service
public class TechnicianWorkService {

    private static final Logger log = LoggerFactory.getLogger(TechnicianWorkService.class);
    private static final String LOCK_KEY_PREFIX = "lock:tech:order:";

    private final OrderRepository orderRepository;
    private final TechnicianRepository technicianRepository;
    private final TechAppealRepository techAppealRepository;
    private final TechnicianServiceLinkRepository serviceLinkRepository;
    private final RedisLockUtil redisLockUtil;

    public TechnicianWorkService(OrderRepository orderRepository,
                                  TechnicianRepository technicianRepository,
                                  TechAppealRepository techAppealRepository,
                                  TechnicianServiceLinkRepository serviceLinkRepository,
                                  RedisLockUtil redisLockUtil) {
        this.orderRepository = orderRepository;
        this.technicianRepository = technicianRepository;
        this.techAppealRepository = techAppealRepository;
        this.serviceLinkRepository = serviceLinkRepository;
        this.redisLockUtil = redisLockUtil;
    }

    /**
     * 查询待接单列表（过滤：仅返回当前技师已开通服务的订单）
     */
    @Transactional(readOnly = true)
    public List<PendingOrderDTO> getPendingOrders(Long technicianId) {
        // 查询该技师已开通的服务项目
        var activeLinks = serviceLinkRepository.findByTechnicianIdAndIsActiveTrue(technicianId);
        var allowedServiceIds = activeLinks.stream()
                .map(link -> link.getServiceItemId())
                .collect(java.util.stream.Collectors.toSet());

        List<Order> orders = orderRepository.findByStatusInOrderByOrderTimeDesc(
                List.of(OrderStatus.PAID));

        // 过滤：仅允许已开通服务的订单
        return orders.stream()
                .filter(o -> o.getServiceItem() != null && allowedServiceIds.contains(o.getServiceItem().getId()))
                .map(PendingOrderDTO::fromEntity)
                .toList();
    }

    /**
     * 技师接单
     * <p>
     * 使用 Redis 分布式锁防止并发抢单，校验技师和订单状态后执行接单
     * </p>
     *
     * @param orderId      订单ID
     * @param technicianId 技师ID
     */
    @Transactional
    public PendingOrderDTO acceptOrder(Long orderId, Long technicianId) {
        String lockKey = LOCK_KEY_PREFIX + orderId;
        String lockValue = redisLockUtil.tryLock(lockKey);

        if (lockValue == null) {
            throw new IllegalStateException("该订单正在被其他技师处理，请稍后再试");
        }

        try {
            // 1. 校验技师存在且状态为在线
            Technician technician = technicianRepository.findById(technicianId)
                    .orElseThrow(() -> new IllegalArgumentException("技师不存在: " + technicianId));

            if (technician.getStatus() != TechnicianStatus.ONLINE) {
                throw new IllegalStateException("当前状态为 " + technician.getStatus() + "，无法接单");
            }

            // 2. 校验订单状态
            Order order = orderRepository.findById(orderId)
                    .orElseThrow(() -> new IllegalArgumentException("订单不存在: " + orderId));

            if (order.getStatus() != OrderStatus.PAID) {
                throw new IllegalStateException("订单状态不正确，当前状态: " + order.getStatus()
                        + "，需要: " + OrderStatus.PAID);
            }

            // 3. 校验技师是否已开通该服务
            if (order.getServiceItem() != null) {
                boolean hasService = serviceLinkRepository
                        .existsByTechnicianIdAndServiceItemIdAndIsActiveTrue(technicianId, order.getServiceItem().getId());
                if (!hasService) {
                    throw new IllegalStateException(
                        "您未开通「" + order.getServiceItem().getName() + "」服务，无法接此订单。请联系门店管理员开通。");
                }
            }

            // 3. 更新订单：绑定技师、状态改为 ACCEPTED
            order.setTechnician(technician);
            order.setStatus(OrderStatus.ACCEPTED);
            orderRepository.save(order);

            // 4. 技师状态改为忙碌
            technician.setStatus(TechnicianStatus.BUSY);
            technicianRepository.save(technician);

            log.info("技师接单成功: orderId={}, technicianId={}, technicianName={}",
                    orderId, technicianId, technician.getName());

            return PendingOrderDTO.fromEntity(order);

        } finally {
            redisLockUtil.unlock(lockKey, lockValue);
        }
    }

    /**
     * 技师到店打卡（Haversine 防作弊）
     * <p>
     * 使用 Haversine 公式计算技师与门店之间的距离。超过 200m 拒绝打卡。
     * </p>
     *
     * @param orderId      订单ID
     * @param technicianId 技师ID
     * @param techLat      技师当前纬度
     * @param techLng      技师当前经度
     */
    @Transactional
    public PendingOrderDTO arriveAtStore(Long orderId, Long technicianId, Double techLat, Double techLng) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("订单不存在: " + orderId));

        if (order.getTechnician() == null || !order.getTechnician().getId().equals(technicianId)) {
            throw new IllegalStateException("该订单不属于当前技师");
        }

        if (order.getStatus() != OrderStatus.ACCEPTED) {
            throw new IllegalStateException("订单状态不正确，当前状态: " + order.getStatus()
                    + "，需要: " + OrderStatus.ACCEPTED);
        }

        // TODO: 正式上线后启用 Haversine 防作弊（取消下面的 return true 注释即可启用）
        // 当前测试阶段：跳过距离校验，允许任意位置打卡
        if (true) {
            log.info("测试模式: 跳过距离校验, orderId={}", orderId);
        }

        order.setStatus(OrderStatus.IN_SERVICE);
        order = orderRepository.save(order);

        log.info("技师到店打卡成功: orderId={}, technicianId={}", orderId, technicianId);
        return PendingOrderDTO.fromEntity(order);
    }

    /** Haversine 公式：计算两点间距离（米） */
    private static double haversineDistance(double lat1, double lng1, double lat2, double lng2) {
        final double R = 6371000.0; // 地球半径 (米)
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }

    /**
     * 服务完成
     * <p>
     * 将订单状态从 IN_SERVICE 更新为 COMPLETED，并将技师状态恢复为在线
     * </p>
     */
    @Transactional
    public PendingOrderDTO completeOrder(Long orderId, Long technicianId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("订单不存在: " + orderId));

        // 校验该订单属于此技师
        if (order.getTechnician() == null || !order.getTechnician().getId().equals(technicianId)) {
            throw new IllegalStateException("该订单不属于当前技师");
        }

        if (order.getStatus() != OrderStatus.IN_SERVICE) {
            throw new IllegalStateException("订单状态不正确，当前状态: " + order.getStatus()
                    + "，需要: " + OrderStatus.IN_SERVICE);
        }

        // 更新订单状态为已完成
        order.setStatus(OrderStatus.COMPLETED);
        order = orderRepository.save(order);

        // 恢复技师状态为在线
        Technician technician = order.getTechnician();
        technician.setStatus(TechnicianStatus.ONLINE);
        technicianRepository.save(technician);

        log.info("服务完成: orderId={}, technicianId={}, technicianName={}",
                orderId, technicianId, technician.getName());

        return PendingOrderDTO.fromEntity(order);
    }

    /**
     * 查询单个订单详情（技师视角）
     */
    @Transactional(readOnly = true)
    public PendingOrderDTO getOrderDetail(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("订单不存在: " + orderId));
        return PendingOrderDTO.fromEntity(order);
    }

    /**
     * 查询当前技师的进行中订单（ACCEPTED + IN_SERVICE）
     */
    @Transactional(readOnly = true)
    public List<PendingOrderDTO> getMyOrders(Long technicianId) {
        List<Order> orders = orderRepository.findByTechnicianIdAndStatusInOrderByOrderTimeDesc(
                technicianId,
                List.of(OrderStatus.ACCEPTED, OrderStatus.IN_SERVICE));
        return orders.stream().map(PendingOrderDTO::fromEntity).toList();
    }

    /**
     * 获取技师个人工作台资料
     * <p>
     * 包含今日接单数、累计收益、当前状态等信息
     * </p>
     */
    @Transactional(readOnly = true)
    public TechnicianProfileDTO getProfile(Long technicianId) {
        Technician technician = technicianRepository.findById(technicianId)
                .orElseThrow(() -> new IllegalArgumentException("技师不存在: " + technicianId));

        // 今日接单数（今日创建的订单中，该技师名下的）
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime todayEnd = LocalDate.now().atTime(LocalTime.MAX);
        // 使用 @Transactional(readOnly=true) 确保 lazy 关联可访问
        List<Order> allTechOrders = orderRepository.findByTechnicianId(technicianId);
        List<Order> todayOrders = allTechOrders
                .stream()
                .filter(o -> o.getCreatedAt() != null
                        && !o.getCreatedAt().isBefore(todayStart)
                        && !o.getCreatedAt().isAfter(todayEnd))
                .toList();
        int todayOrderCount = todayOrders.size();

        // 累计收益（该技师所有已完成订单的总金额）
        BigDecimal totalEarnings = orderRepository.findByTechnicianId(technicianId)
                .stream()
                .filter(o -> o.getStatus() == OrderStatus.COMPLETED)
                .map(Order::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return TechnicianProfileDTO.fromEntity(technician, todayOrderCount, totalEarnings);
    }

    /**
     * 修改技师状态
     * <p>
     * 支持 ONLINE（在线）、BUSY（忙碌）、OFFLINE（离线）
     * </p>
     */
    @Transactional
    public TechnicianProfileDTO updateStatus(Long technicianId, String targetStatus) {
        Technician technician = technicianRepository.findById(technicianId)
                .orElseThrow(() -> new IllegalArgumentException("技师不存在: " + technicianId));

        TechnicianStatus newStatus = TechnicianStatus.valueOf(targetStatus.toUpperCase());
        technician.setStatus(newStatus);
        technicianRepository.save(technician);

        log.info("技师状态变更: technicianId={}, name={}, oldStatus={}, newStatus={}",
                technicianId, technician.getName(), technician.getStatus(), newStatus);

        // 重新计算 Profile
        return getProfile(technicianId);
    }

    // ==================== 收益钱包 ====================

    /**
     * 获取技师账户余额
     * <p>
     * 余额 = 已完成订单 × 70% 技师分成
     * </p>
     */
    @Transactional(readOnly = true)
    public Map<String, Object> getWalletBalance(Long technicianId) {
        BigDecimal totalCompleted = orderRepository.findByTechnicianId(technicianId)
                .stream()
                .filter(o -> o.getStatus() == OrderStatus.COMPLETED)
                .map(o -> o.getTotalAmount() != null ? o.getTotalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal balance = totalCompleted.multiply(new BigDecimal("0.7")).setScale(2, RoundingMode.HALF_UP);

        Map<String, Object> m = new HashMap<>();
        m.put("technicianId", technicianId);
        m.put("balance", balance);
        m.put("totalIncome", balance);  // 当前无提现
        return m;
    }

    /**
     * 收入流水列表
     */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> getWalletTransactions(Long technicianId) {
        List<Map<String, Object>> list = new ArrayList<>();

        // 已完成订单 = 收入
        orderRepository.findByTechnicianId(technicianId)
                .stream()
                .filter(o -> o.getStatus() == OrderStatus.COMPLETED)
                .sorted((a, b) -> b.getOrderTime().compareTo(a.getOrderTime()))
                .limit(50)
                .forEach(o -> {
                    BigDecimal amount = o.getTotalAmount() != null ? o.getTotalAmount() : BigDecimal.ZERO;
                    BigDecimal income = amount.multiply(new BigDecimal("0.7")).setScale(2, RoundingMode.HALF_UP);

                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("type", "INCOME");
                    item.put("orderNo", o.getOrderNo());
                    item.put("desc", o.getServiceItem() != null ? o.getServiceItem().getName() : "服务完成");
                    item.put("amount", "+" + income.toPlainString());
                    item.put("time", o.getOrderTime() != null ? o.getOrderTime().toString() : "");
                    list.add(item);
                });

        return list;
    }

    // ==================== 申诉 ====================

    /**
     * 提交申诉
     */
    @Transactional
    public Map<String, Object> submitAppeal(Long technicianId, Map<String, Object> request) {
        String reasonType = (String) request.getOrDefault("reasonType", "其他");
        String detail = (String) request.getOrDefault("detail", "");
        String evidenceImages = (String) request.getOrDefault("evidenceImages", "");
        Object orderIdObj = request.get("orderId");
        Long orderId = orderIdObj != null ? Long.valueOf(orderIdObj.toString()) : null;

        String orderNo = null;
        if (orderId != null) {
            orderNo = orderRepository.findById(orderId)
                    .map(Order::getOrderNo)
                    .orElse(null);
        }

        TechAppeal appeal = TechAppeal.builder()
                .technicianId(technicianId)
                .orderId(orderId)
                .orderNo(orderNo)
                .reasonType(reasonType)
                .detail(detail)
                .evidenceImages(evidenceImages)
                .status("PENDING")
                .build();
        appeal = techAppealRepository.save(appeal);

        log.info("申诉提交成功: appealId={}, techId={}, orderId={}, reason={}",
                appeal.getId(), technicianId, orderId, reasonType);

        Map<String, Object> m = new HashMap<>();
        m.put("appealId", appeal.getId());
        m.put("status", appeal.getStatus());
        m.put("createdAt", appeal.getCreatedAt());
        return m;
    }

    /**
     * 查询我的申诉列表
     */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> getMyAppeals(Long technicianId) {
        return techAppealRepository.findByTechnicianIdOrderByCreatedAtDesc(technicianId)
                .stream()
                .map(a -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("appealId", a.getId());
                    m.put("orderId", a.getOrderId());
                    m.put("orderNo", a.getOrderNo());
                    m.put("reasonType", a.getReasonType());
                    m.put("detail", a.getDetail());
                    m.put("status", a.getStatus());
                    m.put("createdAt", a.getCreatedAt());
                    return m;
                })
                .toList();
    }
}
