package com.xituitui.controller;

import com.xituitui.security.SecurityConfig;
import com.xituitui.service.AuthService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final AuthService authService;
    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;

    public AuthController(AuthService authService, JdbcTemplate jdbcTemplate,
                           PasswordEncoder passwordEncoder) {
        this.authService = authService;
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
    }

    /** 发送短信验证码（打印到控制台） */
    @PostMapping("/send-sms")
    public ResponseEntity<Map<String, Object>> sendSms(@RequestBody Map<String, String> body) {
        String phone = body.get("phone");
        if (phone == null || phone.isBlank()) {
            throw new IllegalArgumentException("手机号不能为空");
        }
        authService.sendSms(phone);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "验证码已发送（开发模式：请查看控制台日志）");
        return ResponseEntity.ok(result);
    }

    /** 手机号+验证码 登录/注册（二合一） */
    @PostMapping("/login-by-sms")
    public ResponseEntity<Map<String, Object>> loginBySms(@RequestBody Map<String, String> body) {
        String phone = body.get("phone");
        String code = body.get("code");
        String role = body.getOrDefault("role", "USER");

        Map<String, Object> data = authService.loginBySms(phone, code, role);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "登录成功");
        result.put("data", data);
        return ResponseEntity.ok(result);
    }

    /** 密码登录 */
    @PostMapping("/login-by-password")
    public ResponseEntity<Map<String, Object>> loginByPassword(@RequestBody Map<String, String> body) {
        String phone = body.get("phone");
        String password = body.getOrDefault("password", "123456");
        String role = body.getOrDefault("role", "USER");

        Map<String, Object> data = authService.loginByPassword(phone, password, role);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "登录成功");
        result.put("data", data);
        return ResponseEntity.ok(result);
    }

    /** 统一登录（兼容旧接口） */
    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody Map<String, Object> body) {
        String account = (String) body.get("account");
        String password = (String) body.getOrDefault("password", "123456");
        String role = (String) body.getOrDefault("role", "USER");

        Map<String, Object> data = authService.login(account, password, role);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "登录成功");
        result.put("data", data);
        return ResponseEntity.ok(result);
    }

    /** 退出登录（前端调用，预埋黑名单架构） */
    @PostMapping("/logout")
    public ResponseEntity<Map<String, Object>> logout(
            @org.springframework.web.bind.annotation.RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            log.info("用户登出: token={}...", token.length() > 20 ? token.substring(0, 20) : token);
            // 预埋：后续可在此将 token 写入 Redis 黑名单
            // redisTemplate.opsForValue().set("blacklist:token:" + token, "1", 7, TimeUnit.DAYS);
        }
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "退出成功");
        return ResponseEntity.ok(result);
    }

    /** 修改密码（三端统一） */
    @PostMapping("/change-password")
    public ResponseEntity<Map<String, Object>> changePassword(@RequestBody Map<String, String> body) {
        Long userId = SecurityConfig.currentUserId();
        String role = SecurityConfig.currentRole();

        if (userId == null || role == null) {
            return ResponseEntity.status(401).body(Map.of("code", 401, "message", "请先登录"));
        }

        String oldPassword = body.get("oldPassword");
        String newPassword = body.get("newPassword");
        String confirmPassword = body.get("confirmPassword");

        if (oldPassword == null || oldPassword.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("code", 400, "message", "请输入旧密码"));
        }
        if (newPassword == null || newPassword.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("code", 400, "message", "请输入新密码"));
        }
        if (newPassword.length() < 6) {
            return ResponseEntity.badRequest().body(Map.of("code", 400, "message", "新密码至少6位"));
        }
        if (!newPassword.equals(confirmPassword)) {
            return ResponseEntity.badRequest().body(Map.of("code", 400, "message", "两次输入的新密码不一致"));
        }

        try {
            authService.changePassword(userId, role, oldPassword, newPassword);
            log.info("{} (id={}) 密码修改成功", role, userId);
            Map<String, Object> result = new HashMap<>();
            result.put("code", 0);
            result.put("message", "密码修改成功，请重新登录");
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("code", 400, "message", e.getMessage()));
        }
    }

    /** 一键初始化密码 (开发用) */
    @PostMapping("/init-passwords")
    public ResponseEntity<Map<String, Object>> initPasswords() {
        String hash = passwordEncoder.encode("123456");
        int users = jdbcTemplate.update("UPDATE users SET password = ?", hash);
        int techs = jdbcTemplate.update("UPDATE technicians SET password = ?", hash);
        log.info("密码初始化: users={}人, technicians={}人", users, techs);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "密码重置完成（默认 123456）：用户 " + users + " 人，技师 " + techs + " 人");
        return ResponseEntity.ok(result);
    }
}
