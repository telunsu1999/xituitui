package com.xituitui.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.xituitui.entity.Order;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单响应
 */
@Data
@Builder
public class OrderResponse {

    private Long orderId;
    private String orderNo;
    private Long userId;
    private String userNickname;
    private Long technicianId;
    private String technicianName;
    private Long storeId;
    private String storeName;
    private Long serviceItemId;
    private String serviceItemName;
    private BigDecimal totalAmount;
    private String status;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime orderTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime scheduledTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    public static OrderResponse fromEntity(Order order) {
        return OrderResponse.builder()
                .orderId(order.getId())
                .orderNo(order.getOrderNo())
                .userId(order.getUser() != null ? order.getUser().getId() : null)
                .userNickname(order.getUser() != null ? order.getUser().getNickname() : null)
                .technicianId(order.getTechnician() != null ? order.getTechnician().getId() : null)
                .technicianName(order.getTechnician() != null ? order.getTechnician().getName() : null)
                .storeId(order.getStore() != null ? order.getStore().getId() : null)
                .storeName(order.getStore() != null ? order.getStore().getName() : null)
                .serviceItemId(order.getServiceItem() != null ? order.getServiceItem().getId() : null)
                .serviceItemName(order.getServiceItem() != null ? order.getServiceItem().getName() : null)
                .totalAmount(order.getTotalAmount())
                .status(order.getStatus().name())
                .orderTime(order.getOrderTime())
                .scheduledTime(order.getScheduledTime())
                .createdAt(order.getCreatedAt())
                .build();
    }
}
