package com.xituitui.ai;

/**
 * AI Agent 智能派单服务接口（占位）
 * <p>
 * 未来扩展接入 AI Agent 能力，实现例如：
 * - 基于用户画像与技师技能的智能匹配
 * - 基于地理位置的区域调度
 * - 基于历史订单数据的负载均衡
 * </p>
 */
public interface AgentDispatchService {

    /**
     * 触发 AI Agent 智能派单（占位，暂未实现）
     *
     * @param orderId 需要派单的订单 ID
     */
    void dispatchAgent(Long orderId);
}
