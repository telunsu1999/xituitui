package com.xituitui.controller;

import com.xituitui.entity.SosAlert;
import com.xituitui.repository.SosAlertRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class SosController {

    private static final Logger log = LoggerFactory.getLogger(SosController.class);

    private final SosAlertRepository sosAlertRepository;

    public SosController(SosAlertRepository sosAlertRepository) {
        this.sosAlertRepository = sosAlertRepository;
    }

    /**
     * 用户发起 SOS 紧急求助
     */
    @PostMapping("/user/sos")
    public ResponseEntity<Map<String, Object>> triggerSos(@RequestBody Map<String, Object> body) {
        Long userId = body.get("userId") != null ? Long.valueOf(body.get("userId").toString()) : 1L;
        BigDecimal lat = body.get("latitude") != null ? new BigDecimal(body.get("latitude").toString()) : null;
        BigDecimal lng = body.get("longitude") != null ? new BigDecimal(body.get("longitude").toString()) : null;

        SosAlert alert = SosAlert.builder()
                .userId(userId)
                .latitude(lat)
                .longitude(lng)
                .status("PENDING")
                .build();
        sosAlertRepository.save(alert);

        log.warn("🚨 SOS 紧急求助: userId={}, lat={}, lng={}, alertId={}", userId, lat, lng, alert.getId());

        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "SOS 告警已发送，门店管理员将立即处理");
        result.put("data", Map.of("alertId", alert.getId(), "status", "PENDING"));
        return ResponseEntity.ok(result);
    }

    /**
     * 查询全部 SOS 告警（门店端用）
     */
    @GetMapping("/store/sos/list")
    public ResponseEntity<Map<String, Object>> listSos() {
        List<SosAlert> list = sosAlertRepository.findAllByOrderByCreatedAtDesc();
        List<Map<String, Object>> data = list.stream().map(a -> {
            Map<String, Object> m = new HashMap<>();
            m.put("alertId", a.getId());
            m.put("userId", a.getUserId());
            m.put("latitude", a.getLatitude());
            m.put("longitude", a.getLongitude());
            m.put("status", a.getStatus());
            m.put("createdAt", a.getCreatedAt());
            return m;
        }).toList();

        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "查询成功");
        result.put("data", data);
        return ResponseEntity.ok(result);
    }

    /**
     * 门店处理 SOS 告警
     */
    @PostMapping("/store/sos/resolve/{alertId}")
    public ResponseEntity<Map<String, Object>> resolveSos(
            @PathVariable Long alertId,
            @RequestBody(required = false) Map<String, String> body) {
        SosAlert alert = sosAlertRepository.findById(alertId)
                .orElseThrow(() -> new IllegalArgumentException("告警不存在"));
        alert.setStatus("RESOLVED");
        if (body != null && body.containsKey("remark")) {
            alert.setRemark(body.get("remark"));
        }
        sosAlertRepository.save(alert);

        log.info("SOS 告警已处理: alertId={}", alertId);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("message", "SOS 告警已处理");
        return ResponseEntity.ok(result);
    }
}
