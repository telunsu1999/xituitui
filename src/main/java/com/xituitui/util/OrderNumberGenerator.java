package com.xituitui.util;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/**
 * 订单号生成器
 * <p>
 * 格式: YYYYMMDD + 6位自增序列（通过 Redis INCR 保证分布式场景下的唯一性与线程安全）
 * 每日序列从 1 开始，Key 在当天结束时自动过期
 * </p>
 */
@Component
public class OrderNumberGenerator {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final String SEQUENCE_KEY_PREFIX = "order:seq:";

    private final StringRedisTemplate stringRedisTemplate;

    public OrderNumberGenerator(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    /**
     * 生成唯一订单号
     * <p>
     * Redis Key: order:seq:20260716 → INCR 获取自增序列
     * 每天凌晨 Key 自动过期，第二天从 1 重新开始
     * </p>
     *
     * @return 格式为 YYYYMMDD + 6位序列号的订单号，例如 20260716000001
     */
    public String nextOrderNo() {
        String today = DATE_FORMAT.format(LocalDate.now());
        String key = SEQUENCE_KEY_PREFIX + today;

        Long seq = stringRedisTemplate.opsForValue().increment(key);

        // 首次创建 Key 时设置过期时间：到当天 23:59:59 的剩余秒数
        if (seq != null && seq == 1) {
            long secondsUntilMidnight = ChronoUnit.SECONDS.between(
                    LocalDateTime.now(),
                    LocalDate.now().plusDays(1).atStartOfDay()
            );
            stringRedisTemplate.expire(key, java.time.Duration.ofSeconds(secondsUntilMidnight));
        }

        // YYYYMMDD + 6位序列号，不足6位左侧补零
        return today + String.format("%06d", seq != null ? seq : 1);
    }
}
