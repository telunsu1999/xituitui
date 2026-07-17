package com.xituitui.service;

import com.xituitui.dto.StoreOrderDTO;
import com.xituitui.dto.StoreOrderQueryRequest;
import com.xituitui.entity.Order;
import com.xituitui.entity.Order.OrderStatus;
import com.xituitui.entity.Technician;
import com.xituitui.entity.Technician.TechnicianStatus;
import com.xituitui.repository.OrderRepository;
import com.xituitui.repository.TechnicianRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 门店端 - 订单管理服务
 * <p>
 * 提供订单分页查询、人工派单等功能
 * </p>
 */
@Service
public class StoreOrderService {

    private static final Logger log = LoggerFactory.getLogger(StoreOrderService.class);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final OrderRepository orderRepository;
    private final TechnicianRepository technicianRepository;

    public StoreOrderService(OrderRepository orderRepository,
                              TechnicianRepository technicianRepository) {
        this.orderRepository = orderRepository;
        this.technicianRepository = technicianRepository;
    }

    /**
     * 分页查询门店订单列表
     * <p>
     * 支持按状态、时间范围筛选
     * </p>
     */
    @Transactional(readOnly = true)
    public Map<String, Object> getOrders(Long storeId, StoreOrderQueryRequest query) {
        int page = Math.max(query.getPage() - 1, 0);  // Spring Data 页码从0开始
        int size = Math.min(query.getSize(), 100);    // 最大每页100条
        Pageable pageable = PageRequest.of(page, size);

        // 解析筛选条件
        OrderStatus statusFilter = null;
        if (query.getStatus() != null && !query.getStatus().isBlank()) {
            try {
                statusFilter = OrderStatus.valueOf(query.getStatus().toUpperCase());
            } catch (IllegalArgumentException e) {
                log.warn("无效的订单状态筛选值: {}", query.getStatus());
            }
        }

        LocalDateTime dateFrom = null;
        LocalDateTime dateTo = null;
        if (query.getDateFrom() != null && !query.getDateFrom().isBlank()) {
            dateFrom = LocalDate.parse(query.getDateFrom(), DATE_FMT).atStartOfDay();
        }
        if (query.getDateTo() != null && !query.getDateTo().isBlank()) {
            dateTo = LocalDate.parse(query.getDateTo(), DATE_FMT).atTime(LocalTime.MAX);
        }

        // 根据筛选条件选择查询方法
        Page<Order> orderPage;
        if (statusFilter != null && dateFrom != null && dateTo != null) {
            orderPage = orderRepository.findByStoreIdAndStatusAndOrderTimeBetweenOrderByOrderTimeDesc(
                    storeId, statusFilter, dateFrom, dateTo, pageable);
        } else if (statusFilter != null) {
            orderPage = orderRepository.findByStoreIdAndStatusOrderByOrderTimeDesc(
                    storeId, statusFilter, pageable);
        } else if (dateFrom != null && dateTo != null) {
            orderPage = orderRepository.findByStoreIdAndOrderTimeBetweenOrderByOrderTimeDesc(
                    storeId, dateFrom, dateTo, pageable);
        } else {
            orderPage = orderRepository.findByStoreIdOrderByOrderTimeDesc(storeId, pageable);
        }

        List<StoreOrderDTO> list = orderPage.getContent().stream()
                .map(StoreOrderDTO::fromEntity)
                .toList();

        Map<String, Object> result = new HashMap<>();
        result.put("list", list);
        result.put("total", orderPage.getTotalElements());
        result.put("page", query.getPage());
        result.put("size", size);
        result.put("totalPages", orderPage.getTotalPages());
        return result;
    }

    /**
     * 商家后台人工派单
     * <p>
     * 将指定订单手动指派给指定技师（兜底功能，用于前期智能派单未接入时的应急方案）
     * </p>
     *
     * @param orderId      订单ID
     * @param technicianId 目标技师ID
     */
    @Transactional
    public StoreOrderDTO dispatchOrder(Long orderId, Long technicianId) {
        // 1. 校验技师存在且为在线状态
        Technician technician = technicianRepository.findById(technicianId)
                .orElseThrow(() -> new IllegalArgumentException("技师不存在: " + technicianId));

        if (technician.getStatus() != TechnicianStatus.ONLINE) {
            throw new IllegalStateException("技师「" + technician.getName()
                    + "」当前状态为 " + technician.getStatus() + "，无法派单。请选择在线技师");
        }

        // 2. 校验订单存在且状态为 PAID
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("订单不存在: " + orderId));

        if (order.getStatus() != OrderStatus.PAID) {
            throw new IllegalStateException("只能对「待接单」状态的订单进行派单，当前状态: " + order.getStatus());
        }

        // 3. 执行指派：绑定技师 + 更新订单状态为 ACCEPTED
        order.setTechnician(technician);
        order.setStatus(OrderStatus.ACCEPTED);
        order = orderRepository.save(order);

        // 4. 更新技师状态为忙碌
        technician.setStatus(TechnicianStatus.BUSY);
        technicianRepository.save(technician);

        log.info("门店人工派单成功: orderId={}, orderNo={}, techId={}, techName={}",
                orderId, order.getOrderNo(), technicianId, technician.getName());

        return StoreOrderDTO.fromEntity(order);
    }

    /**
     * 获取在线技师列表（供派单弹窗选择使用）
     */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> getOnlineTechnicians() {
        return technicianRepository.findByStatus(TechnicianStatus.ONLINE)
                .stream()
                .map(t -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("technicianId", t.getId());
                    m.put("name", t.getName());
                    m.put("avatar", t.getAvatar());
                    m.put("rating", t.getRating());
                    return m;
                })
                .toList();
    }

    /**
     * 获取全部技师列表（含状态，供门店管理）
     */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> getAllTechnicians() {
        return technicianRepository.findAll()
                .stream()
                .map(t -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("technicianId", t.getId());
                    m.put("name", t.getName());
                    m.put("avatar", t.getAvatar());
                    m.put("rating", t.getRating());
                    m.put("status", t.getStatus().name());
                    m.put("skillIds", t.getSkillIds());
                    return m;
                })
                .toList();
    }

    /**
     * 门店后台切换技师上线/离线状态
     */
    @Transactional
    public Map<String, Object> toggleTechnicianStatus(Long technicianId) {
        Technician technician = technicianRepository.findById(technicianId)
                .orElseThrow(() -> new IllegalArgumentException("技师不存在: " + technicianId));

        if (technician.getStatus() == TechnicianStatus.BUSY) {
            throw new IllegalStateException("技师正在服务中，无法强制切换状态");
        }

        TechnicianStatus newStatus = (technician.getStatus() == TechnicianStatus.ONLINE)
                ? TechnicianStatus.OFFLINE : TechnicianStatus.ONLINE;
        technician.setStatus(newStatus);
        technicianRepository.save(technician);

        log.info("门店切换技师状态: techId={}, name={}, {} → {}",
                technicianId, technician.getName(), technician.getStatus(), newStatus);

        Map<String, Object> m = new HashMap<>();
        m.put("technicianId", technician.getId());
        m.put("name", technician.getName());
        m.put("status", newStatus.name());
        return m;
    }

    /**
     * 一键重置所有技师为在线状态
     */
    @Transactional
    public int resetAllTechniciansToOnline() {
        List<Technician> all = technicianRepository.findAll();
        int count = 0;
        for (Technician t : all) {
            if (t.getStatus() == TechnicianStatus.BUSY) continue;
            if (t.getStatus() != TechnicianStatus.ONLINE) {
                t.setStatus(TechnicianStatus.ONLINE);
                technicianRepository.save(t);
                count++;
            }
        }
        log.info("门店重置技师: {} 位技师已更新为在线", count);
        return count;
    }

    // ==================== 技师管理增强 ====================

    /**
     * 获取技师列表（含今日接单数）
     */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> getTechniciansWithStats(Long storeId) {
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime todayEnd = LocalDate.now().atTime(LocalTime.MAX);

        return technicianRepository.findAll().stream().map(t -> {
            long todayOrders = orderRepository.findAll().stream()
                    .filter(o -> o.getTechnician() != null && o.getTechnician().getId().equals(t.getId()))
                    .filter(o -> o.getOrderTime() != null && !o.getOrderTime().isBefore(todayStart) && !o.getOrderTime().isAfter(todayEnd))
                    .count();
            Map<String, Object> m = new HashMap<>();
            m.put("technicianId", t.getId());
            m.put("name", t.getName());
            m.put("avatar", t.getAvatar());
            m.put("rating", t.getRating());
            m.put("status", t.getStatus().name());
            m.put("todayOrderCount", (int) todayOrders);
            return m;
        }).toList();
    }

    /**
     * 门店强制设定技师状态（可强制忙碌技师下线）
     */
    @Transactional
    public Map<String, Object> forceTechnicianStatus(Long technicianId, String targetStatus) {
        Technician technician = technicianRepository.findById(technicianId)
                .orElseThrow(() -> new IllegalArgumentException("技师不存在: " + technicianId));
        TechnicianStatus newStatus = TechnicianStatus.valueOf(targetStatus.toUpperCase());
        TechnicianStatus oldStatus = technician.getStatus();
        technician.setStatus(newStatus);
        technicianRepository.save(technician);

        log.info("门店强制变更技师状态: techId={}, {} → {}", technicianId, oldStatus, newStatus);
        Map<String, Object> m = new HashMap<>();
        m.put("technicianId", technician.getId());
        m.put("name", technician.getName());
        m.put("oldStatus", oldStatus.name());
        m.put("status", newStatus.name());
        return m;
    }

    // ==================== 结算 ====================

    /**
     * 资金总览
     */
    @Transactional(readOnly = true)
    public Map<String, Object> getSettlementOverview(Long storeId) {
        List<Order> all = orderRepository.findAll().stream()
                .filter(o -> o.getStore() != null && o.getStore().getId().equals(storeId))
                .toList();

        // 总流水 = 所有非取消/退款的订单金额
        BigDecimal totalRevenue = all.stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED
                        && o.getStatus() != OrderStatus.REFUNDING
                        && o.getStatus() != OrderStatus.REFUNDED)
                .map(o -> o.getTotalAmount() != null ? o.getTotalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 已完成 = 可以做结算的订单
        BigDecimal completedRevenue = all.stream()
                .filter(o -> o.getStatus() == OrderStatus.COMPLETED)
                .map(o -> o.getTotalAmount() != null ? o.getTotalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 平台抽佣 (30%)
        BigDecimal platformShare = completedRevenue.multiply(new BigDecimal("0.3")).setScale(2, RoundingMode.HALF_UP);
        // 技师所得 (70%)
        BigDecimal technicianShare = completedRevenue.multiply(new BigDecimal("0.7")).setScale(2, RoundingMode.HALF_UP);

        Map<String, Object> result = new HashMap<>();
        result.put("totalRevenue", totalRevenue);
        result.put("completedRevenue", completedRevenue);
        result.put("pendingSettlement", BigDecimal.ZERO);  // 后续接入真实结算系统
        result.put("withdrawnAmount", BigDecimal.ZERO);
        result.put("platformShare", platformShare);
        result.put("technicianShare", technicianShare);
        return result;
    }

    /**
     * 结算明细：每笔完成订单的 70/30 分账
     */
    @Transactional(readOnly = true)
    public Map<String, Object> getSettlementDetail(Long storeId, int page, int size) {
        List<Order> completedOrders = orderRepository.findAll().stream()
                .filter(o -> o.getStore() != null && o.getStore().getId().equals(storeId))
                .filter(o -> o.getStatus() == OrderStatus.COMPLETED)
                .sorted((a, b) -> b.getOrderTime().compareTo(a.getOrderTime()))
                .toList();

        int total = completedOrders.size();
        int from = Math.min(page - 1, total / size) * size;
        int to = Math.min(from + size, total);
        List<Order> pageOrders = completedOrders.subList(from, to);

        List<Map<String, Object>> list = new ArrayList<>();
        for (Order o : pageOrders) {
            BigDecimal amount = o.getTotalAmount() != null ? o.getTotalAmount() : BigDecimal.ZERO;
            BigDecimal platform = amount.multiply(new BigDecimal("0.3")).setScale(2, RoundingMode.HALF_UP);
            BigDecimal tech = amount.multiply(new BigDecimal("0.7")).setScale(2, RoundingMode.HALF_UP);

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("orderId", o.getId());
            item.put("orderNo", o.getOrderNo());
            item.put("userNickname", o.getUser() != null ? o.getUser().getNickname() : "—");
            item.put("serviceItemName", o.getServiceItem() != null ? o.getServiceItem().getName() : "—");
            item.put("technicianName", o.getTechnician() != null ? o.getTechnician().getName() : "—");
            item.put("totalAmount", amount);
            item.put("technicianShare", tech);
            item.put("platformShare", platform);
            item.put("orderTime", o.getOrderTime() != null ? o.getOrderTime().toString() : "");
            list.add(item);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("list", list);
        result.put("total", total);
        result.put("page", page);
        result.put("size", size);
        result.put("totalPages", Math.max(1, (int) Math.ceil((double) total / size)));
        return result;
    }

    // ==================== 异常订单管控 ====================

    /**
     * 门店手动取消订单
     */
    @Transactional
    public Map<String, Object> cancelOrder(Long orderId, String reason) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("订单不存在: " + orderId));

        if (order.getStatus() == OrderStatus.COMPLETED) {
            throw new IllegalStateException("已完成的订单不可取消");
        }
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new IllegalStateException("该订单已取消");
        }

        // 技师恢复在线
        if (order.getTechnician() != null) {
            Technician tech = order.getTechnician();
            if (tech.getStatus() == TechnicianStatus.BUSY) {
                tech.setStatus(TechnicianStatus.ONLINE);
                technicianRepository.save(tech);
                log.info("取消订单后恢复技师状态: techId={}, name={} → ONLINE", tech.getId(), tech.getName());
            }
        }

        order.setStatus(OrderStatus.CANCELLED);
        orderRepository.save(order);

        log.info("门店手动取消订单: orderId={}, orderNo={}, reason={}", orderId, order.getOrderNo(), reason);

        Map<String, Object> m = new HashMap<>();
        m.put("orderId", order.getId());
        m.put("orderNo", order.getOrderNo());
        m.put("status", OrderStatus.CANCELLED.name());
        m.put("cancelReason", reason);
        return m;
    }
}
