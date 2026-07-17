package com.xituitui.service;

import com.xituitui.dto.DashboardStatsDTO;
import com.xituitui.entity.Order.OrderStatus;
import com.xituitui.entity.Technician.TechnicianStatus;
import com.xituitui.repository.OrderRepository;
import com.xituitui.repository.TechnicianRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * 门店经营数据大盘服务
 * <p>
 * 提供今日营收、订单量、技师在线数、好评率等核心指标
 * </p>
 */
@Service
public class StoreDashboardService {

    private static final Logger log = LoggerFactory.getLogger(StoreDashboardService.class);

    private final OrderRepository orderRepository;
    private final TechnicianRepository technicianRepository;

    public StoreDashboardService(OrderRepository orderRepository,
                                  TechnicianRepository technicianRepository) {
        this.orderRepository = orderRepository;
        this.technicianRepository = technicianRepository;
    }

    /**
     * 获取门店经营仪表盘数据
     * <p>
     * 默认取第一家门店（开发阶段简化处理，后续扩展门店管理后可指定门店ID）
     * </p>
     */
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public DashboardStatsDTO getDashboardStats(Long storeId) {
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime todayEnd = LocalDate.now().atTime(LocalTime.MAX);

        // 1. 今日总营收（已完成订单的总金额）
        BigDecimal todayRevenue = orderRepository.findAll().stream()
                .filter(o -> o.getStore() != null && o.getStore().getId().equals(storeId))
                .filter(o -> o.getStatus() == OrderStatus.COMPLETED)
                .filter(o -> o.getOrderTime() != null
                        && !o.getOrderTime().isBefore(todayStart)
                        && !o.getOrderTime().isAfter(todayEnd))
                .map(o -> o.getTotalAmount() != null ? o.getTotalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 2. 今日有效订单数（非取消/退款的订单）
        long todayOrderCount = orderRepository.findAll().stream()
                .filter(o -> o.getStore() != null && o.getStore().getId().equals(storeId))
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED
                        && o.getStatus() != OrderStatus.REFUNDING
                        && o.getStatus() != OrderStatus.REFUNDED
                        && o.getStatus() != OrderStatus.PENDING_PAYMENT)
                .filter(o -> o.getOrderTime() != null
                        && !o.getOrderTime().isBefore(todayStart)
                        && !o.getOrderTime().isAfter(todayEnd))
                .count();

        // 3. 当前在线技师数
        long onlineCount = technicianRepository.findByStatus(TechnicianStatus.ONLINE).size();

        // 4. 好评率（所有已完成订单中技师评分 >= 4.0 的占比）
        String goodRatingRate = calcGoodRatingRate(storeId);

        // 5. 待派单数
        long pendingDispatchCount = orderRepository.findAll().stream()
                .filter(o -> o.getStore() != null && o.getStore().getId().equals(storeId))
                .filter(o -> o.getStatus() == OrderStatus.PAID)
                .count();

        // 6. 服务中订单数
        long inServiceCount = orderRepository.findAll().stream()
                .filter(o -> o.getStore() != null && o.getStore().getId().equals(storeId))
                .filter(o -> o.getStatus() == OrderStatus.IN_SERVICE)
                .count();

        // 7. 今日已完成订单数
        long completedCount = orderRepository.findAll().stream()
                .filter(o -> o.getStore() != null && o.getStore().getId().equals(storeId))
                .filter(o -> o.getStatus() == OrderStatus.COMPLETED)
                .filter(o -> o.getOrderTime() != null
                        && !o.getOrderTime().isBefore(todayStart)
                        && !o.getOrderTime().isAfter(todayEnd))
                .count();

        return DashboardStatsDTO.builder()
                .todayRevenue(todayRevenue)
                .todayOrderCount((int) todayOrderCount)
                .onlineTechnicianCount((int) onlineCount)
                .goodRatingRate(goodRatingRate)
                .pendingDispatchCount((int) pendingDispatchCount)
                .inServiceCount((int) inServiceCount)
                .completedCount((int) completedCount)
                .build();
    }

    /**
     * 计算好评率
     * <p>
     * 取该门店所有已完成订单的技师，统计评分 >= 4.0 的占比
     * </p>
     */
    private String calcGoodRatingRate(Long storeId) {
        List<BigDecimal> ratings = orderRepository.findAll().stream()
                .filter(o -> o.getStore() != null && o.getStore().getId().equals(storeId))
                .filter(o -> o.getStatus() == OrderStatus.COMPLETED)
                .filter(o -> o.getTechnician() != null && o.getTechnician().getRating() != null)
                .map(o -> o.getTechnician().getRating())
                .distinct()  // 同一技师去重
                .toList();

        if (ratings.isEmpty()) {
            return "100%";
        }
        long goodCount = ratings.stream()
                .filter(r -> r.compareTo(new BigDecimal("4.0")) >= 0)
                .count();
        BigDecimal rate = new BigDecimal(goodCount)
                .multiply(new BigDecimal("100"))
                .divide(new BigDecimal(ratings.size()), 1, RoundingMode.HALF_UP);
        return rate.stripTrailingZeros().toPlainString() + "%";
    }
}
