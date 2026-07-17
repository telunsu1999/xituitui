package com.xituitui.scheduler;

import com.xituitui.entity.Order;
import com.xituitui.entity.Order.OrderStatus;
import com.xituitui.entity.Technician;
import com.xituitui.entity.Technician.TechnicianStatus;
import com.xituitui.repository.OrderRepository;
import com.xituitui.repository.TechnicianRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 订单超时自动取消定时任务
 * <p>
 * 每 60 秒扫描一次，将超过 15 分钟未支付的订单自动取消
 * </p>
 */
@Component
public class OrderTimeoutScheduler {

    private static final Logger log = LoggerFactory.getLogger(OrderTimeoutScheduler.class);

    /** 超时阈值：15 分钟 */
    private static final int TIMEOUT_MINUTES = 15;

    private final OrderRepository orderRepository;
    private final TechnicianRepository technicianRepository;

    public OrderTimeoutScheduler(OrderRepository orderRepository,
                                  TechnicianRepository technicianRepository) {
        this.orderRepository = orderRepository;
        this.technicianRepository = technicianRepository;
    }

    @Scheduled(fixedRate = 60_000) // 每 60 秒执行
    @Transactional
    public void cancelTimeoutOrders() {
        LocalDateTime threshold = LocalDateTime.now().minusMinutes(TIMEOUT_MINUTES);

        List<Order> pendingOrders = orderRepository.findByStatus(OrderStatus.PENDING_PAYMENT);

        int count = 0;
        for (Order order : pendingOrders) {
            if (order.getOrderTime() != null && order.getOrderTime().isBefore(threshold)) {
                order.setStatus(OrderStatus.CANCELLED);
                orderRepository.save(order);

                // 恢复技师状态
                if (order.getTechnician() != null
                        && order.getTechnician().getStatus() == TechnicianStatus.BUSY) {
                    Technician tech = order.getTechnician();
                    tech.setStatus(TechnicianStatus.ONLINE);
                    technicianRepository.save(tech);
                }
                count++;
            }
        }

        if (count > 0) {
            log.info("定时任务：取消 {} 单超时订单（超过{}分钟未支付）", count, TIMEOUT_MINUTES);
        }
    }
}
