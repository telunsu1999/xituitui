package com.xituitui.service;

import com.xituitui.entity.Technician;
import com.xituitui.entity.Technician.TechnicianStatus;
import com.xituitui.entity.User;
import com.xituitui.repository.TechnicianRepository;
import com.xituitui.repository.UserRepository;
import com.xituitui.security.JwtUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.util.HashMap;
import java.util.Map;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final TechnicianRepository technicianRepository;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder;

    // 门店管理员密码（运行时生成正确 hash）
    private String adminPasswordHash;

    public AuthService(UserRepository userRepository,
                        TechnicianRepository technicianRepository,
                        JwtUtil jwtUtil,
                        PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.technicianRepository = technicianRepository;
        this.jwtUtil = jwtUtil;
        this.passwordEncoder = passwordEncoder;
    }

    @PostConstruct
    void init() {
        this.adminPasswordHash = passwordEncoder.encode("123456");
    }

    public String getPasswordHash() {
        return passwordEncoder.encode("123456");
    }

    /**
     * 统一登录接口
     */
    public Map<String, Object> login(String account, String password, String role) {
        Long userId;
        String userName;

        switch (role.toUpperCase()) {
            case "USER" -> {
                User user = userRepository.findByPhone(account)
                        .orElseThrow(() -> new IllegalArgumentException("用户不存在: " + account));
                if (user.getPassword() == null || user.getPassword().isEmpty()
                        || !passwordEncoder.matches(password, user.getPassword())) {
                    throw new IllegalArgumentException("密码错误");
                }
                userId = user.getId();
                userName = user.getNickname();
            }
            case "TECHNICIAN" -> {
                Technician tech = technicianRepository.findByPhone(account)
                        .or(() -> technicianRepository.findAll().stream()
                                .filter(t -> t.getName().equals(account))
                                .findFirst())
                        .orElseThrow(() -> new IllegalArgumentException("技师不存在: " + account));
                if (tech.getPassword() == null || tech.getPassword().isEmpty()
                        || !passwordEncoder.matches(password, tech.getPassword())) {
                    throw new IllegalArgumentException("密码错误");
                }
                if (tech.getStatus() == TechnicianStatus.OFFLINE || tech.getStatus() == TechnicianStatus.OFF_DUTY) {
                    tech.setStatus(TechnicianStatus.ONLINE);
                    technicianRepository.save(tech);
                }
                userId = tech.getId();
                userName = tech.getName();
            }
            case "STORE_ADMIN" -> {
                if (!"admin".equals(account) || !passwordEncoder.matches(password, adminPasswordHash)) {
                    throw new IllegalArgumentException("账号或密码错误");
                }
                userId = 1L;
                userName = "门店管理员";
            }
            default -> throw new IllegalArgumentException("无效的角色: " + role);
        }

        String token = jwtUtil.generate(userId, role.toUpperCase());
        log.info("登录成功: role={}, account={}, userId={}", role, account, userId);

        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("userId", userId);
        result.put("userName", userName);
        result.put("role", role.toUpperCase());
        return result;
    }
}
