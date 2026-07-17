package com.xituitui.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

/**
 * Redis 分布式锁工具类
 * <p>
 * 基于 SET NX EX 加锁 + Lua 脚本原子解锁
 * </p>
 */
@Component
public class RedisLockUtil {

    private static final Logger log = LoggerFactory.getLogger(RedisLockUtil.class);

    /** 锁的默认超时时间：30 秒 */
    private static final Duration DEFAULT_LOCK_TIMEOUT = Duration.ofSeconds(30);

    /** Lua 脚本：仅当 value 匹配时才删除 Key，保证解的是自己加的锁 */
    private static final String UNLOCK_LUA_SCRIPT =
            "if redis.call('get', KEYS[1]) == ARGV[1] then " +
            "    return redis.call('del', KEYS[1]) " +
            "else " +
            "    return 0 " +
            "end";

    private final StringRedisTemplate stringRedisTemplate;
    private final DefaultRedisScript<Long> unlockScript;

    public RedisLockUtil(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.unlockScript = new DefaultRedisScript<>(UNLOCK_LUA_SCRIPT, Long.class);
    }

    /**
     * 尝试获取分布式锁
     *
     * @param lockKey 锁的 Key
     * @return 锁的唯一标识（用于释放），null 表示获取失败
     */
    public String tryLock(String lockKey) {
        return tryLock(lockKey, DEFAULT_LOCK_TIMEOUT);
    }

    /**
     * 尝试获取分布式锁
     *
     * @param lockKey 锁的 Key
     * @param timeout 锁超时时间
     * @return 锁的唯一标识（用于释放），null 表示获取失败
     */
    public String tryLock(String lockKey, Duration timeout) {
        String lockValue = UUID.randomUUID().toString();
        Boolean success = stringRedisTemplate.opsForValue()
                .setIfAbsent(lockKey, lockValue, timeout);

        if (Boolean.TRUE.equals(success)) {
            log.debug("获取分布式锁成功: key={}, value={}", lockKey, lockValue);
            return lockValue;
        }
        log.debug("获取分布式锁失败: key={}", lockKey);
        return null;
    }

    /**
     * 释放分布式锁
     *
     * @param lockKey   锁的 Key
     * @param lockValue 加锁时返回的唯一标识
     * @return true 释放成功，false 锁已被其他持有者持有或已过期
     */
    public boolean unlock(String lockKey, String lockValue) {
        Long result = stringRedisTemplate.execute(
                unlockScript,
                List.of(lockKey),
                lockValue
        );
        boolean released = result != null && result == 1;
        if (released) {
            log.debug("释放分布式锁成功: key={}", lockKey);
        } else {
            log.debug("释放分布式锁失败（锁可能已过期或被其他持有者持有）: key={}", lockKey);
        }
        return released;
    }
}
