package com.xituitui.service;

import com.xituitui.entity.Order;
import com.xituitui.entity.TechAppeal;
import com.xituitui.entity.Technician;
import com.xituitui.repository.OrderRepository;
import com.xituitui.repository.TechAppealRepository;
import com.xituitui.repository.TechnicianRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 门店端 - 申诉仲裁服务
 */
@Service
public class StoreAppealService {

    private static final Logger log = LoggerFactory.getLogger(StoreAppealService.class);

    private final TechAppealRepository appealRepository;
    private final OrderRepository orderRepository;
    private final TechnicianRepository technicianRepository;

    public StoreAppealService(TechAppealRepository appealRepository,
                               OrderRepository orderRepository,
                               TechnicianRepository technicianRepository) {
        this.appealRepository = appealRepository;
        this.orderRepository = orderRepository;
        this.technicianRepository = technicianRepository;
    }

    /**
     * 分页查询申诉列表（按状态筛选）
     */
    @Transactional(readOnly = true)
    public Map<String, Object> getAppealList(String statusFilter, int page, int size) {
        Page<TechAppeal> appealPage;
        if (statusFilter != null && !statusFilter.isBlank()) {
            appealPage = appealRepository.findByStatusOrderByCreatedAtDesc(statusFilter, PageRequest.of(page - 1, size));
        } else {
            appealPage = appealRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(page - 1, size));
        }

        List<Map<String, Object>> list = appealPage.getContent().stream().map(a -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("appealId", a.getId());
            m.put("orderId", a.getOrderId());
            m.put("orderNo", a.getOrderNo());
            m.put("appealType", a.getAppealType() != null ? a.getAppealType() : "TECHNICIAN");
            m.put("reasonType", a.getReasonType());
            m.put("detail", a.getDetail());
            m.put("status", a.getStatus());
            m.put("arbitrationResult", a.getArbitrationResult());
            m.put("arbitrationNote", a.getArbitrationNote());
            m.put("createdAt", a.getCreatedAt());
            return m;
        }).toList();

        Map<String, Object> result = new HashMap<>();
        result.put("list", list);
        result.put("total", appealPage.getTotalElements());
        result.put("page", page);
        result.put("size", size);
        result.put("totalPages", appealPage.getTotalPages());

        // 统计各状态数量
        result.put("pendingCount", appealRepository.countByStatus("PENDING"));
        result.put("approvedCount", appealRepository.countByStatus("APPROVED"));
        result.put("rejectedCount", appealRepository.countByStatus("REJECTED"));

        return result;
    }

    /**
     * 门店仲裁申诉
     *
     * @param appealId 申诉ID
     * @param result   AGREE / REJECT
     * @param note     门店备注
     */
    @Transactional
    public Map<String, Object> arbitrateAppeal(Long appealId, String result, String note) {
        TechAppeal appeal = appealRepository.findById(appealId)
                .orElseThrow(() -> new IllegalArgumentException("申诉不存在: " + appealId));

        if (!"PENDING".equals(appeal.getStatus())) {
            throw new IllegalStateException("该申诉已处理，不可重复仲裁");
        }

        String newStatus = "AGREE".equals(result) ? "APPROVED" : "REJECTED";
        appeal.setStatus(newStatus);
        appeal.setArbitrationResult(result);
        appeal.setArbitrationNote(note);

        // AGREE 时修改订单关联技师的评分
        if ("AGREE".equals(result) && appeal.getOrderId() != null) {
            try {
                Order order = orderRepository.findById(appeal.getOrderId()).orElse(null);
                if (order != null && order.getTechnician() != null) {
                    Technician tech = order.getTechnician();
                    long completedCount = orderRepository.findByTechnicianId(tech.getId()).stream()
                            .filter(o -> o.getStatus() == Order.OrderStatus.COMPLETED).count();
                    BigDecimal oldRating = tech.getRating() != null ? tech.getRating() : new BigDecimal("4.0");
                    BigDecimal totalOld = oldRating.multiply(BigDecimal.valueOf(Math.max(completedCount, 1)));
                    BigDecimal totalNew = totalOld.add(new BigDecimal("5"));
                    BigDecimal newRating = totalNew.divide(BigDecimal.valueOf(completedCount + 1), 1, RoundingMode.HALF_UP);
                    tech.setRating(newRating);
                    technicianRepository.save(tech);
                    log.info("申诉同意 → 更新技师评分: techId={}, {}→{}", tech.getId(), oldRating, newRating);
                }
            } catch (Exception e) {
                log.warn("申诉仲裁时更新评分失败: appealId={}", appealId, e);
            }
        }

        appealRepository.save(appeal);
        log.info("申诉仲裁完成: appealId={}, result={}", appealId, result);

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("appealId", appealId);
        m.put("status", newStatus);
        m.put("arbitrationResult", result);
        m.put("arbitrationNote", note);
        return m;
    }
}
