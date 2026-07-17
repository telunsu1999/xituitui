package com.xituitui.service;

import com.xituitui.entity.Order;
import com.xituitui.entity.Order.OrderStatus;
import com.xituitui.entity.SalarySettlement;
import com.xituitui.entity.Technician;
import com.xituitui.entity.Technician.TechnicianStatus;
import com.xituitui.repository.OrderRepository;
import com.xituitui.repository.SalarySettlementRepository;
import com.xituitui.repository.TechnicianRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 门店端 - 技师管理服务
 */
@Service
public class StoreTechnicianManageService {

    private static final Logger log = LoggerFactory.getLogger(StoreTechnicianManageService.class);
    private static final Long STORE_ID = 1L;

    private final TechnicianRepository technicianRepository;
    private final OrderRepository orderRepository;
    private final SalarySettlementRepository settlementRepository;

    public StoreTechnicianManageService(TechnicianRepository technicianRepository,
                                         OrderRepository orderRepository,
                                         SalarySettlementRepository settlementRepository) {
        this.technicianRepository = technicianRepository;
        this.orderRepository = orderRepository;
        this.settlementRepository = settlementRepository;
    }

    /**
     * 技师详细列表（脱敏手机号、入店时间、本月接单数、本月累计收入）
     */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> getTechnicianDetailList(String keyword) {
        List<Technician> all = technicianRepository.findAll();

        if (keyword != null && !keyword.isBlank()) {
            all = all.stream()
                    .filter(t -> t.getName() != null && t.getName().contains(keyword))
                    .toList();
        }

        LocalDate now = LocalDate.now();
        YearMonth thisMonth = YearMonth.from(now);

        return all.stream()
                .sorted(Comparator.comparing(Technician::getId))
                .map(t -> {
                    // 本月订单
                    List<Order> techOrders = orderRepository.findByTechnicianId(t.getId()).stream()
                            .filter(o -> o.getOrderTime() != null)
                            .filter(o -> YearMonth.from(o.getOrderTime()).equals(thisMonth))
                            .toList();

                    int monthlyOrderCount = (int) techOrders.stream()
                            .filter(o -> o.getStatus() != OrderStatus.CANCELLED)
                            .count();

                    BigDecimal monthlyIncome = techOrders.stream()
                            .filter(o -> o.getStatus() == OrderStatus.COMPLETED)
                            .map(o -> o.getTotalAmount() != null ? o.getTotalAmount() : BigDecimal.ZERO)
                            .reduce(BigDecimal.ZERO, BigDecimal::add)
                            .multiply(new BigDecimal("0.7")).setScale(2, RoundingMode.HALF_UP);

                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("technicianId", t.getId());
                    m.put("name", t.getName());
                    m.put("phone", maskPhone(t.getPhone()));
                    m.put("avatar", t.getAvatar());
                    m.put("rating", t.getRating());
                    m.put("status", t.getStatus().name());
                    m.put("joinDate", t.getCreatedAt() != null ? t.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) : "—");
                    m.put("monthlyOrderCount", monthlyOrderCount);
                    m.put("monthlyIncome", monthlyIncome);
                    return m;
                })
                .toList();
    }

    private String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) return "—";
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }

    /**
     * 管理员手动调整技师状态
     */
    @Transactional
    public Map<String, Object> adjustTechnicianStatus(Long techId, String targetStatus) {
        Technician t = technicianRepository.findById(techId)
                .orElseThrow(() -> new IllegalArgumentException("技师不存在: " + techId));

        TechnicianStatus newStatus;
        try {
            newStatus = TechnicianStatus.valueOf(targetStatus.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("无效的状态值: " + targetStatus + "，可选: ONLINE, OFFLINE, OFF_DUTY, RESIGNED");
        }

        if (t.getStatus() == TechnicianStatus.BUSY && newStatus != TechnicianStatus.BUSY) {
            throw new IllegalStateException("技师正在服务中，无法强制切换为 " + newStatus);
        }

        TechnicianStatus old = t.getStatus();
        t.setStatus(newStatus);
        technicianRepository.save(t);

        log.info("门店调整技师状态: techId={}, {}→{}", techId, old, newStatus);

        Map<String, Object> m = new HashMap<>();
        m.put("technicianId", t.getId());
        m.put("name", t.getName());
        m.put("oldStatus", old.name());
        m.put("status", newStatus.name());
        return m;
    }

    /**
     * 月度薪资结算（生成结算记录 + 清空当月可结算余额）
     */
    @Transactional
    public Map<String, Object> settleSalary(Long technicianId) {
        Technician t = technicianRepository.findById(technicianId)
                .orElseThrow(() -> new IllegalArgumentException("技师不存在: " + technicianId));

        YearMonth thisMonth = YearMonth.now();
        String settleMonth = thisMonth.format(DateTimeFormatter.ofPattern("yyyy-MM"));

        // 本月已完成订单
        List<Order> completedOrders = orderRepository.findByTechnicianId(technicianId).stream()
                .filter(o -> o.getStatus() == OrderStatus.COMPLETED)
                .filter(o -> o.getOrderTime() != null)
                .filter(o -> YearMonth.from(o.getOrderTime()).equals(thisMonth))
                .toList();

        BigDecimal totalAmount = completedOrders.stream()
                .map(o -> o.getTotalAmount() != null ? o.getTotalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal settleAmount = totalAmount.multiply(new BigDecimal("0.7")).setScale(2, RoundingMode.HALF_UP);

        // 生成结算记录
        SalarySettlement settlement = SalarySettlement.builder()
                .technicianId(technicianId)
                .technicianName(t.getName())
                .amount(settleAmount)
                .settleMonth(settleMonth)
                .orderCount(completedOrders.size())
                .status("SETTLED")
                .build();
        settlementRepository.save(settlement);

        log.info("薪资结算完成: techId={}, month={}, amount={}", technicianId, settleMonth, settleAmount);

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("settlementId", settlement.getId());
        m.put("technicianId", technicianId);
        m.put("technicianName", t.getName());
        m.put("settleMonth", settleMonth);
        m.put("amount", settleAmount);
        m.put("orderCount", completedOrders.size());
        m.put("message", "薪资已结算（" + settleAmount + " 元），等待财务打款");
        return m;
    }
}
