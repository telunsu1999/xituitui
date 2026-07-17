package com.xituitui.controller;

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
