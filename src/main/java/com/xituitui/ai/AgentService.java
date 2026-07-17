package com.xituitui.ai;

/**
 * AI Agent 服务接口（占位）
 * <p>
 * 未来扩展接入 AI Agent 能力，例如：
 * - 智能客服问答
 * - 订单智能调度
 * - 技师推荐引擎
 * - 用户画像分析
 * </p>
 */
public interface AgentService {

    /**
     * 发送消息给 AI Agent 并获取回复（占位，暂未实现）
     *
     * @param message 用户输入消息
     * @return AI Agent 回复内容
     */
    default String chat(String message) {
        throw new UnsupportedOperationException("AI Agent 尚未接入，敬请期待");
    }

    /**
     * AI Agent 是否可用
     *
     * @return 当前始终返回 false
     */
    default boolean isAvailable() {
        return false;
    }
}
