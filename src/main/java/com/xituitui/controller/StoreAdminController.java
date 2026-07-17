package com.xituitui.controller;

import com.xituitui.security.SecurityConfig;
import com.xituitui.service.AuthService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 门店管理员专用控制器（创建技师/管理员账号）
 */
@RestController
@RequestMapping("/api/store")
public class StoreAdminController {

    private static final Logger log = LoggerFactory.getLogger(StoreAdminController.class);

    private final AuthService authService;

    public StoreAdminController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * 门店管理员邀请技师（绑定门店关系）
     */
    @PostMapping("/technician/invite")
    public ResponseEntity<Map<String, Object>> inviteTechnician(@RequestBody Map<String, Object> body) {
        String phone = (String) body.get("phone");
        Object rn = body.getOrDefault("realName", "");
        String realName = rn != null ? rn.toString() : "";
        Object sid = body.get("storeId");
        Long storeId = sid != null ? Long.valueOf(sid.toString()) : 1L;

        log.info("门店 {} 邀请技师: phone={}, name={}", storeId, phone, realName);

        Map<String, Object> data = authService.inviteTechnician(phone, realName, storeId);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", data.get("newAccount").equals(true) ? "技师账号已创建并绑定门店" : "技师已绑定到此门店");
        result.put("data", data);
        return ResponseEntity.ok(result);
    }
}
