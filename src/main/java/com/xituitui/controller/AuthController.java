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

    /**
     * 统一登录
     */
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

    /**
     * 一键初始化所有账号密码为 123456
     * 使用 PasswordEncoder 生成正确 hash，强制更新所有记录
     */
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
