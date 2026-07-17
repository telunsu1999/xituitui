package com.xituitui.event;

import org.springframework.context.ApplicationEvent;

/**
 * 订单支付成功事件
 * <p>
 * 当订单状态变为 PAID 时发布此事件，
 * 触发后续的 AI 智能派单埋点
 * </p>
 */
public class OrderPaidEvent extends ApplicationEvent {

    private final Long orderId;
    private final String orderNo;

    public OrderPaidEvent(Object source, Long orderId, String orderNo) {
        super(source);
        this.orderId = orderId;
        this.orderNo = orderNo;
    }

    public Long getOrderId() {
        return orderId;
    }

    public String getOrderNo() {
        return orderNo;
    }
}
