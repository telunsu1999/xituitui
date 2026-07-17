package com.xituitui.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.xituitui.entity.Order;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 用户端 - 订单追踪详情 DTO
 * <p>
 * 包含订单状态流、技师信息（接单后可见）、服务项目、时间线
 * </p>
 */
@Data
@Builder
public class OrderTrackingDTO {

    // ===== 基本信息 =====
    private Long orderId;
    private String orderNo;
    private String status;

    // ===== 服务项目 =====
    private String serviceItemName;
    private BigDecimal price;
    private Integer duration;

    // ===== 门店 =====
    private String storeName;
    private String storeAddress;

    // ===== 技师信息（未接单时为 null） =====
    private Long technicianId;
    private String technicianName;
    private String technicianAvatar;
    private BigDecimal technicianRating;
    /** 模拟距离文本，如 "约 1.2km" */
    private String distance;

    // ===== 时间线 =====
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime orderTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime scheduledTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime paidTime;        // 支付时间（用 updatedAt 近似）

    // ===== 金额 =====
    private BigDecimal totalAmount;

    // ===== 状态流转标识（前端 Steps 用） =====
    /** 是否已支付 */
    private boolean paid;
    /** 是否已接单 */
    private boolean accepted;
    /** 是否正在服务 */
    private boolean inService;
    /** 是否已完成 */
    private boolean completed;

    public static OrderTrackingDTO fromEntity(Order order) {
        // 技师信息
        Long techId = null;
        String techName = null;
        String techAvatar = null;
        BigDecimal techRating = null;
        String distance = null;
        if (order.getTechnician() != null
                && order.getStatus() != Order.OrderStatus.PAID
                && order.getStatus() != Order.OrderStatus.PENDING_PAYMENT) {
            techId = order.getTechnician().getId();
            techName = order.getTechnician().getName();
            techAvatar = order.getTechnician().getAvatar();
            techRating = order.getTechnician().getRating();
            distance = "约 " + String.format("%.1f", 0.5 + Math.random() * 3.0) + "km";
        }

        Order.OrderStatus s = order.getStatus();

        return OrderTrackingDTO.builder()
                .orderId(order.getId())
                .orderNo(order.getOrderNo())
                .status(s.name())
                .serviceItemName(order.getServiceItem() != null ? order.getServiceItem().getName() : "未知服务")
                .price(order.getServiceItem() != null ? order.getServiceItem().getPrice() : BigDecimal.ZERO)
                .duration(order.getServiceItem() != null ? order.getServiceItem().getDuration() : 0)
                .storeName(order.getStore() != null ? order.getStore().getName() : "待分配")
                .storeAddress(order.getStore() != null ? order.getStore().getAddress() : "")
                .technicianId(techId)
                .technicianName(techName)
                .technicianAvatar(techAvatar)
                .technicianRating(techRating)
                .distance(distance)
                .orderTime(order.getOrderTime())
                .scheduledTime(order.getScheduledTime())
                .paidTime(s.ordinal() >= Order.OrderStatus.PAID.ordinal() ? order.getUpdatedAt() : null)
                .totalAmount(order.getTotalAmount())
                // 状态流转布尔标识 — 前端 Steps 根据这些字段决定高亮
                .paid(s == Order.OrderStatus.PAID || s == Order.OrderStatus.ACCEPTED || s == Order.OrderStatus.IN_SERVICE || s == Order.OrderStatus.COMPLETED)
                .accepted(s == Order.OrderStatus.ACCEPTED || s == Order.OrderStatus.IN_SERVICE || s == Order.OrderStatus.COMPLETED)
                .inService(s == Order.OrderStatus.IN_SERVICE || s == Order.OrderStatus.COMPLETED)
                .completed(s == Order.OrderStatus.COMPLETED)
                .build();
    }
}
