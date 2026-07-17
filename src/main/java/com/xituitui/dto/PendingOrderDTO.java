package com.xituitui.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.xituitui.entity.Order;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 技师端 - 订单列表卡片 DTO（待接单 & 进行中）
 */
@Data
@Builder
public class PendingOrderDTO {

    private Long orderId;
    private String orderNo;
    /** 客户昵称 */
    private String customerName;
    /** 服务项目名称 */
    private String serviceName;
    /** 服务价格 */
    private BigDecimal price;
    /** 服务时长（分钟） */
    private Integer duration;
    /** 门店名称 */
    private String storeName;
    /** 门店地址 */
    private String storeAddress;
    /** 订单状态 */
    private String status;
    /** 下单时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime orderTime;
    /** 预约时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime scheduledTime;

    public static PendingOrderDTO fromEntity(Order order) {
        return PendingOrderDTO.builder()
                .orderId(order.getId())
                .orderNo(order.getOrderNo())
                .customerName(order.getUser() != null ? order.getUser().getNickname() : "未知用户")
                .serviceName(order.getServiceItem() != null ? order.getServiceItem().getName() : "未知服务")
                .price(order.getTotalAmount())
                .duration(order.getServiceItem() != null ? order.getServiceItem().getDuration() : 0)
                .storeName(order.getStore() != null ? order.getStore().getName() : "待分配")
                .storeAddress(order.getStore() != null ? order.getStore().getAddress() : "")
                .status(order.getStatus().name())
                .orderTime(order.getOrderTime())
                .scheduledTime(order.getScheduledTime())
                .build();
    }
}
