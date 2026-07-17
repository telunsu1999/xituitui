package com.xituitui.event;

import com.xituitui.ai.AgentDispatchService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * 订单支付成功事件监听器
 * <p>
 * 异步监听 OrderPaidEvent，调用 AI Agent 派单接口（占位）
 * </p>
 */
@Component
public class OrderPaidEventListener {

    private static final Logger log = LoggerFactory.getLogger(OrderPaidEventListener.class);

    private final AgentDispatchService agentDispatchService;

    public OrderPaidEventListener(AgentDispatchService agentDispatchService) {
        this.agentDispatchService = agentDispatchService;
    }

    @Async
    @EventListener
    public void onOrderPaid(OrderPaidEvent event) {
        log.info("收到订单支付成功事件: orderId={}, orderNo={}", event.getOrderId(), event.getOrderNo());
        agentDispatchService.dispatchAgent(event.getOrderId());
    }
}
