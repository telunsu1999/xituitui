package com.xituitui.ai;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Mock AI Agent 派单服务实现
 * <p>
 * 占位实现：仅打印日志，未来接入真实 AI Agent 时替换
 * </p>
 */
@Service
public class MockAgentDispatchServiceImpl implements AgentDispatchService {

    private static final Logger log = LoggerFactory.getLogger(MockAgentDispatchServiceImpl.class);

    @Override
    public void dispatchAgent(Long orderId) {
        String message = "【Mock】智能派单 Agent 接收到订单：" + orderId;
        System.out.println(message);
        log.info(message);
    }
}
