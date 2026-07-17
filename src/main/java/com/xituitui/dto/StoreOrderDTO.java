package com.xituitui.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.xituitui.entity.Order;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 门店端 - 订单列表 DTO（含技师分配信息）
 */
@Data
@Builder
public class StoreOrderDTO {

    private Long orderId;
    private String orderNo;
    /** 服务项目名称 */
    private String serviceItemName;
    /** 用户昵称 */
    private String userNickname;
    /** 订单金额 */
    private BigDecimal totalAmount;
    /** 订单状态 */
    private String status;
    /** 下单时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime orderTime;
    /** 预约时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime scheduledTime;
    /** 已指派的技师ID（可能为空） */
    private Long technicianId;
    /** 已指派的技师姓名（可能为空） */
    private String technicianName;
    /** 技师头像 */
    private String technicianAvatar;

    public static StoreOrderDTO fromEntity(Order order) {
        return StoreOrderDTO.builder()
                .orderId(order.getId())
                .orderNo(order.getOrderNo())
                .serviceItemName(order.getServiceItem() != null ? order.getServiceItem().getName() : "未知服务")
                .userNickname(order.getUser() != null ? order.getUser().getNickname() : "未知用户")
                .totalAmount(order.getTotalAmount())
                .status(order.getStatus().name())
                .orderTime(order.getOrderTime())
                .scheduledTime(order.getScheduledTime())
                .technicianId(order.getTechnician() != null ? order.getTechnician().getId() : null)
                .technicianName(order.getTechnician() != null ? order.getTechnician().getName() : null)
                .technicianAvatar(order.getTechnician() != null ? order.getTechnician().getAvatar() : null)
                .build();
    }
}
