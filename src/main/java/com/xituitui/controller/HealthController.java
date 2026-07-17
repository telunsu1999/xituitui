package com.xituitui.controller;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 健康检查控制器
 * 用于检测 MySQL 和 Redis 连接状态
 */
@RestController
@RequestMapping("/api")
public class HealthController {

    @PersistenceContext
    private EntityManager entityManager;

    @Autowired(required = false)
    private RedisConnectionFactory redisConnectionFactory;

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> result = new HashMap<>();
        result.put("status", "ok");

        // 检测 MySQL 连接
        Map<String, Object> mysql = new HashMap<>();
        try {
            entityManager.createNativeQuery("SELECT 1").getSingleResult();
            mysql.put("status", "connected");
        } catch (Exception e) {
            mysql.put("status", "disconnected");
            mysql.put("error", e.getMessage());
            result.put("status", "degraded");
        }
        result.put("mysql", mysql);

        // 检测 Redis 连接
        Map<String, Object> redis = new HashMap<>();
        try {
            if (redisConnectionFactory != null) {
                var connection = redisConnectionFactory.getConnection();
                connection.ping();
                connection.close();
                redis.put("status", "connected");
            } else {
                redis.put("status", "not_configured");
            }
        } catch (Exception e) {
            redis.put("status", "disconnected");
            redis.put("error", e.getMessage());
            result.put("status", "degraded");
        }
        result.put("redis", redis);

        return ResponseEntity.ok(result);
    }
}
