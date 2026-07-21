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
import org.springframework.transaction.annotation.Transactional;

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
    private final SmsService smsService;
    private String adminPasswordHash;

    public AuthService(UserRepository userRepository, TechnicianRepository technicianRepository,
                        JwtUtil jwtUtil, PasswordEncoder passwordEncoder, SmsService smsService) {
        this.userRepository = userRepository;
        this.technicianRepository = technicianRepository;
        this.jwtUtil = jwtUtil;
        this.passwordEncoder = passwordEncoder;
        this.smsService = smsService;
    }

    @PostConstruct
    void init() { this.adminPasswordHash = passwordEncoder.encode("123456"); }

    /**
     * 发送短信验证码
     */
    public void sendSms(String phone) { smsService.sendCode(phone); }

    /**
     * 手机号+验证码 登录/注册（二合一）
     */
    @Transactional
    public Map<String, Object> loginBySms(String phone, String code, String role) {
        if (!smsService.verifyCode(phone, code)) {
            throw new IllegalArgumentException("验证码错误或已过期");
        }
        return doLogin(phone, "", role, true);
    }

    /**
     * 密码登录
     */
    public Map<String, Object> loginByPassword(String phone, String password, String role) {
        return doLogin(phone, password, role, false);
    }

    /**
     * 统一密码登录
     */
    public Map<String, Object> login(String account, String password, String role) {
        return doLogin(account, password, role, false);
    }

    private Map<String, Object> doLogin(String phone, String credential, String role, boolean isSms) {
        String actualRole = role.toUpperCase();
        Long userId;
        String userName;
        Map<String, Object> extra = new HashMap<>();

        switch (actualRole) {
            case "USER" -> {
                User user = userRepository.findByPhone(phone).orElse(null);
                if (user == null) {
                    // 自动注册
                    user = User.builder()
                            .nickname("用户" + phone.substring(phone.length() - 4))
                            .phone(phone)
                            .password(passwordEncoder.encode("123456"))
                            .memberLevel(0)
                            .build();
                    user = userRepository.save(user);
                    log.info("新用户自动注册: phone={}, userId={}", phone, user.getId());
                } else if (!isSms && !passwordEncoder.matches(credential, user.getPassword())) {
                    throw new IllegalArgumentException("密码错误");
                }
                userId = user.getId();
                userName = user.getNickname();
            }
            case "TECHNICIAN" -> {
                // 支持手机号或姓名登录
                final String fPhone = phone;
                Technician tech = technicianRepository.findByPhone(phone)
                        .or(() -> technicianRepository.findAll().stream()
                                .filter(t -> t.getName().equals(fPhone)).findFirst())
                        .orElse(null);

                if (tech == null) {
                    throw new IllegalArgumentException(
                        "您的手机号未绑定技师账号，请联系门店管理员开通。\n手机号: " + phone);
                }

                if (!isSms && (tech.getPassword() == null || tech.getPassword().isEmpty()
                        || !passwordEncoder.matches(credential, tech.getPassword()))) {
                    throw new IllegalArgumentException("密码错误");
                }

                if (tech.getStoreId() == null) {
                    throw new IllegalArgumentException("您的账号未绑定门店，请联系管理员开通");
                }

                // 登录自动上线
                if (tech.getStatus() == TechnicianStatus.OFFLINE || tech.getStatus() == TechnicianStatus.OFF_DUTY) {
                    tech.setStatus(TechnicianStatus.ONLINE);
                    technicianRepository.save(tech);
                }

                userId = tech.getId();
                userName = tech.getName();
                extra.put("storeId", tech.getStoreId());
            }
            case "STORE_ADMIN" -> {
                if (!"admin".equals(phone) || !passwordEncoder.matches(credential, adminPasswordHash)) {
                    throw new IllegalArgumentException("账号或密码错误");
                }
                userId = 1L;
                userName = "门店管理员";
                extra.put("storeId", 1L);
            }
            default -> throw new IllegalArgumentException("无效的角色: " + role);
        }

        String token = jwtUtil.generate(userId, actualRole);
        log.info("登录成功: role={}, phone={}, userId={}", actualRole, phone, userId);

        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("userId", userId);
        result.put("userName", userName);
        result.put("role", actualRole);
        result.putAll(extra);
        return result;
    }

    // === 门店管理员邀请技师 ===

    @Transactional
    public Map<String, Object> inviteTechnician(String phone, String realName, Long storeId) {
        // 1. 检查技师是否已存在
        Technician existing = technicianRepository.findByPhone(phone).orElse(null);
        if (existing != null) {
            existing.setStoreId(storeId);
            existing.setName(realName != null && !realName.isBlank() ? realName : existing.getName());
            existing.setStatus(TechnicianStatus.OFFLINE);
            existing.setPassword(passwordEncoder.encode("123456"));
            technicianRepository.save(existing);
            log.info("技师已存在，已绑定门店: techId={}, storeId={}", existing.getId(), storeId);

            Map<String, Object> result = new HashMap<>();
            result.put("technicianId", existing.getId());
            result.put("name", existing.getName());
            result.put("phone", phone);
            result.put("storeId", storeId);
            result.put("newAccount", false);
            return result;
        }

        // 2. 新技师
        Technician tech = Technician.builder()
                .name(realName != null && !realName.isBlank() ? realName : "技师" + phone.substring(phone.length() - 4))
                .phone(phone)
                .password(passwordEncoder.encode("123456"))
                .storeId(storeId)
                .status(TechnicianStatus.OFFLINE)
                .build();
        tech = technicianRepository.save(tech);
        log.info("新技师已创建并绑定门店: techId={}, storeId={}", tech.getId(), storeId);

        Map<String, Object> result = new HashMap<>();
        result.put("technicianId", tech.getId());
        result.put("name", tech.getName());
        result.put("phone", phone);
        result.put("storeId", storeId);
        result.put("newAccount", true);
        return result;
    }

    public String getPasswordHash() { return passwordEncoder.encode("123456"); }

    /**
     * 修改密码（三端统一）
     */
    @Transactional
    public void changePassword(Long userId, String role, String oldPassword, String newPassword) {
        switch (role) {
            case "USER" -> {
                User user = userRepository.findById(userId)
                        .orElseThrow(() -> new IllegalArgumentException("用户不存在"));
                if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
                    throw new IllegalArgumentException("旧密码输入错误");
                }
                user.setPassword(passwordEncoder.encode(newPassword));
                userRepository.save(user);
                log.info("用户 {} 密码已修改", userId);
            }
            case "TECHNICIAN" -> {
                Technician tech = technicianRepository.findById(userId)
                        .orElseThrow(() -> new IllegalArgumentException("技师不存在"));
                if (!passwordEncoder.matches(oldPassword, tech.getPassword())) {
                    throw new IllegalArgumentException("旧密码输入错误");
                }
                tech.setPassword(passwordEncoder.encode(newPassword));
                technicianRepository.save(tech);
                log.info("技师 {} 密码已修改", userId);
            }
            case "STORE_ADMIN" -> {
                if (!passwordEncoder.matches(oldPassword, adminPasswordHash)) {
                    throw new IllegalArgumentException("旧密码输入错误");
                }
                this.adminPasswordHash = passwordEncoder.encode(newPassword);
                log.info("门店管理员密码已修改");
            }
            default -> throw new IllegalArgumentException("不支持的账户类型");
        }
    }
}
