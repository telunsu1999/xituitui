package com.xituitui.service;

import com.xituitui.dto.CreateOrderRequest;
import com.xituitui.dto.OrderResponse;
import com.xituitui.dto.OrderTrackingDTO;
import com.xituitui.entity.Order;
import com.xituitui.entity.Order.OrderStatus;
import com.xituitui.entity.ServiceItem;
import com.xituitui.entity.Technician;
import com.xituitui.entity.Technician.TechnicianStatus;
import com.xituitui.entity.User;
import com.xituitui.event.OrderPaidEvent;
import com.xituitui.repository.OrderRepository;
import com.xituitui.repository.ServiceItemRepository;
import com.xituitui.repository.StoreRepository;
import com.xituitui.repository.TechnicianRepository;
import com.xituitui.repository.UserRepository;
import com.xituitui.util.OrderNumberGenerator;
import com.xituitui.util.RedisLockUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 订单核心服务
 */
@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);
    private static final String LOCK_KEY_PREFIX = "lock:order:";

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final TechnicianRepository technicianRepository;
    private final ServiceItemRepository serviceItemRepository;
    private final StoreRepository storeRepository;
    private final OrderNumberGenerator orderNumberGenerator;
    private final RedisLockUtil redisLockUtil;
    private final ApplicationEventPublisher eventPublisher;

    public OrderService(OrderRepository orderRepository,
                        UserRepository userRepository,
                        TechnicianRepository technicianRepository,
                        ServiceItemRepository serviceItemRepository,
                        StoreRepository storeRepository,
                        OrderNumberGenerator orderNumberGenerator,
                        RedisLockUtil redisLockUtil,
                        ApplicationEventPublisher eventPublisher) {
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.technicianRepository = technicianRepository;
        this.serviceItemRepository = serviceItemRepository;
        this.storeRepository = storeRepository;
        this.orderNumberGenerator = orderNumberGenerator;
        this.redisLockUtil = redisLockUtil;
        this.eventPublisher = eventPublisher;
    }

    /**
     * 创建订单
     * <p>
     * 校验用户和技师是否存在，生成订单号，订单初始状态为 PENDING_PAYMENT
     * </p>
     */
    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {
        // 1. 校验用户是否存在
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new IllegalArgumentException("用户不存在: " + request.getUserId()));

        // 2. 校验技师是否存在且为空闲状态
        Technician technician = technicianRepository.findById(request.getTechnicianId())
                .orElseThrow(() -> new IllegalArgumentException("技师不存在: " + request.getTechnicianId()));

        if (technician.getStatus() != TechnicianStatus.ONLINE) {
            throw new IllegalStateException("技师当前不可接单，状态: " + technician.getStatus());
        }

        // 3. 校验服务项目
        ServiceItem serviceItem = serviceItemRepository.findById(request.getServiceItemId())
                .orElseThrow(() -> new IllegalArgumentException("服务项目不存在: " + request.getServiceItemId()));

        // 4. 生成唯一订单号
        String orderNo = orderNumberGenerator.nextOrderNo();

        // 5. 构建订单（默认分配第一家门店，后续可通过派单逻辑动态调整）
        var defaultStore = storeRepository.findAll().stream().findFirst().orElse(null);

        Order order = Order.builder()
                .orderNo(orderNo)
                .user(user)
                .technician(technician)
                .store(defaultStore)
                .serviceItem(serviceItem)
                .status(OrderStatus.PENDING_PAYMENT)
                .totalAmount(serviceItem.getPrice())
                .orderTime(LocalDateTime.now())
                .scheduledTime(request.getScheduledTime())
                .build();

        order = orderRepository.save(order);

        log.info("订单创建成功: orderId={}, orderNo={}, userId={}, amount={}",
                order.getId(), orderNo, user.getId(), serviceItem.getPrice());

        return OrderResponse.fromEntity(order);
    }

    /**
     * 模拟支付回调
     * <p>
     * 校验订单状态必须为 PENDING_PAYMENT，更新为 PAID，
     * 发布 OrderPaidEvent 事件触发后续 AI 派单埋点
     * </p>
     */
    @Transactional
    public OrderResponse payOrder(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("订单不存在: " + orderId));

        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw new IllegalStateException("订单状态不正确，当前状态: " + order.getStatus()
                    + "，需要: " + OrderStatus.PENDING_PAYMENT);
        }

        order.setStatus(OrderStatus.PAID);
        order = orderRepository.save(order);

        log.info("订单支付成功: orderId={}, orderNo={}", order.getId(), order.getOrderNo());

        // 发布支付成功事件 → 触发 AI 派单埋点
        eventPublisher.publishEvent(new OrderPaidEvent(this, order.getId(), order.getOrderNo()));

        return OrderResponse.fromEntity(order);
    }

    /**
     * 技师抢单
     * <p>
     * 使用 Redis 分布式锁保证同一时刻只有一个技师能抢到订单。
     * 抢单成功后：更新订单状态为 ACCEPTED，更新技师状态为 BUSY。
     * </p>
     *
     * @param orderId      订单ID
     * @param technicianId 抢单的技师ID
     */
    @Transactional
    public OrderResponse grabOrder(Long orderId, Long technicianId) {
        String lockKey = LOCK_KEY_PREFIX + orderId;
        String lockValue = redisLockUtil.tryLock(lockKey);

        if (lockValue == null) {
            throw new IllegalStateException("该订单正在被其他技师处理，请稍后再试");
        }

        try {
            // 1. 校验技师
            Technician technician = technicianRepository.findById(technicianId)
                    .orElseThrow(() -> new IllegalArgumentException("技师不存在: " + technicianId));

            if (technician.getStatus() != TechnicianStatus.ONLINE) {
                throw new IllegalStateException("技师当前不可接单，状态: " + technician.getStatus());
            }

            // 2. 校验订单状态（只有 PAID 状态的订单可以被抢）
            Order order = orderRepository.findById(orderId)
                    .orElseThrow(() -> new IllegalArgumentException("订单不存在: " + orderId));

            if (order.getStatus() != OrderStatus.PAID) {
                throw new IllegalStateException("订单状态不正确，当前状态: " + order.getStatus()
                        + "，需要: " + OrderStatus.PAID);
            }

            // 3. 更新订单状态为 ACCEPTED，绑定抢单技师
            order.setTechnician(technician);
            order.setStatus(OrderStatus.ACCEPTED);
            orderRepository.save(order);

            // 4. 更新技师状态为忙碌
            technician.setStatus(TechnicianStatus.BUSY);
            technicianRepository.save(technician);

            log.info("技师抢单成功: orderId={}, technicianId={}, technicianName={}",
                    orderId, technicianId, technician.getName());

            return OrderResponse.fromEntity(order);

        } finally {
            redisLockUtil.unlock(lockKey, lockValue);
        }
    }

    /**
     * 查询订单追踪详情（用户视角）
     * <p>
     * 返回完整订单状态、技师信息（如已接单）、服务项目、时间线等，
     * 供前端 Steps 进度条轮询使用
     * </p>
     */
    @Transactional(readOnly = true)
    public OrderTrackingDTO getOrderTracking(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("订单不存在: " + orderId));
        return OrderTrackingDTO.fromEntity(order);
    }

    /**
     * 查询用户历史订单列表（按状态过滤，时间倒序）
     *
     * @param userId 用户ID
     * @param status 可选状态过滤，null 表示全部
     */
    @Transactional(readOnly = true)
    public List<OrderTrackingDTO> getUserOrders(Long userId, String status) {
        List<Order> orders;

        if (status != null && !status.isBlank()) {
            try {
                Order.OrderStatus statusEnum = Order.OrderStatus.valueOf(status.toUpperCase());
                orders = orderRepository.findByUserId(userId)
                        .stream()
                        .filter(o -> o.getStatus() == statusEnum)
                        .toList();
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("无效的订单状态: " + status);
            }
        } else {
            orders = orderRepository.findByUserId(userId);
        }

        // 按创建时间倒序
        orders = orders.stream()
                .sorted((a, b) -> b.getOrderTime().compareTo(a.getOrderTime()))
                .toList();

        return orders.stream().map(OrderTrackingDTO::fromEntity).toList();
    }

    /**
     * 用户评价订单
     * <p>
     * 校验订单状态为 COMPLETED 且属于该技师后，按加权平均更新技师评分
     * </p>
     */
    @Transactional
    public Map<String, Object> rateOrder(Long orderId, int score, String comment) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("订单不存在: " + orderId));

        if (order.getStatus() != Order.OrderStatus.COMPLETED) {
            throw new IllegalStateException("只能评价已完成的订单");
        }

        Technician tech = order.getTechnician();
        if (tech == null) {
            throw new IllegalStateException("该订单无技师信息");
        }

        // 统计该技师已完成的订单数（用于计算加权平均）
        long ratedCount = orderRepository.findByTechnicianId(tech.getId())
                .stream()
                .filter(o -> o.getStatus() == Order.OrderStatus.COMPLETED)
                .count();

        // 加权平均：(旧评分 × (总数-1) + 新评分) / 总数
        BigDecimal oldRating = tech.getRating() != null ? tech.getRating() : new BigDecimal("4.0");
        BigDecimal oldTotal = oldRating.multiply(BigDecimal.valueOf(ratedCount - 1));
        BigDecimal newTotal = oldTotal.add(BigDecimal.valueOf(score));
        BigDecimal newRating = newTotal.divide(BigDecimal.valueOf(ratedCount), 1, java.math.RoundingMode.HALF_UP);

        tech.setRating(newRating);
        technicianRepository.save(tech);

        log.info("用户评价: orderId={}, techId={}, score={}, oldRating={}, newRating={}",
                orderId, tech.getId(), score, oldRating, newRating);

        Map<String, Object> m = new HashMap<>();
        m.put("orderId", orderId);
        m.put("technicianName", tech.getName());
        m.put("score", score);
        m.put("newRating", newRating);
        m.put("comment", comment);
        return m;
    }
}
