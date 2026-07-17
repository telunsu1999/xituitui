package com.xituitui.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 短信验证码服务（开发阶段：打印到控制台）
 */
@Service
public class SmsService {

    private static final Logger log = LoggerFactory.getLogger(SmsService.class);
    private final Map<String, CodeEntry> codeStore = new ConcurrentHashMap<>();
    private final Random random = new Random();

    /** 发送验证码（打印到控制台） */
    public void sendCode(String phone) {
        String code = String.format("%06d", random.nextInt(1_000_000));
        codeStore.put(phone, new CodeEntry(code, System.currentTimeMillis()));
        log.info("");
        log.info("╔══════════════════════════════════════╗");
        log.info("║  📱 短信验证码 (开发模式)             ║");
        log.info("║  手机号: {}                  ║", padRight(phone, 13));
        log.info("║  验证码: {}                      ║", padRight(code, 13));
        log.info("║  有效期: 5 分钟                      ║");
        log.info("╚══════════════════════════════════════╝");
        log.info("");
    }

    /** 校验验证码 */
    public boolean verifyCode(String phone, String code) {
        CodeEntry entry = codeStore.get(phone);
        if (entry == null) return false;
        // 5 分钟过期
        if (System.currentTimeMillis() - entry.timestamp > 5 * 60 * 1000) {
            codeStore.remove(phone);
            return false;
        }
        if (entry.code.equals(code)) {
            codeStore.remove(phone); // 一次性使用
            return true;
        }
        return false;
    }

    private String padRight(String s, int len) {
        StringBuilder sb = new StringBuilder(s);
        while (sb.length() < len) sb.append(' ');
        return sb.toString();
    }

    private record CodeEntry(String code, long timestamp) {}
}
