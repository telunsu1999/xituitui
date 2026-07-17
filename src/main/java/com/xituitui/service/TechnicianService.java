package com.xituitui.service;

import com.xituitui.dto.TechnicianDTO;
import com.xituitui.entity.Order;
import com.xituitui.entity.Technician;
import com.xituitui.repository.OrderRepository;
import com.xituitui.repository.TechnicianRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class TechnicianService {

    private final TechnicianRepository technicianRepository;
    private final OrderRepository orderRepository;

    public TechnicianService(TechnicianRepository technicianRepository,
                              OrderRepository orderRepository) {
        this.technicianRepository = technicianRepository;
        this.orderRepository = orderRepository;
    }

    public List<TechnicianDTO> listAll() {
        return technicianRepository.findAll().stream()
                .map(t -> TechnicianDTO.fromEntity(t, countOrders(t.getId())))
                .toList();
    }

    /** 用户端技师详情 */
    @Transactional(readOnly = true)
    public TechnicianDTO getUserDetail(Long techId) {
        Technician tech = technicianRepository.findById(techId)
                .orElseThrow(() -> new IllegalArgumentException("技师不存在: " + techId));
        int orderCount = countOrders(techId);
        return TechnicianDTO.fromEntity(tech, orderCount);
    }

    /** 门店端技师档案 */
    @Transactional(readOnly = true)
    public TechnicianDTO getStoreProfile(Long techId) {
        return getUserDetail(techId);
    }

    /** 门店端更新技师档案 */
    @Transactional
    public TechnicianDTO updateStoreProfile(Long techId, String description, String tags) {
        Technician tech = technicianRepository.findById(techId)
                .orElseThrow(() -> new IllegalArgumentException("技师不存在: " + techId));
        if (description != null) tech.setDescription(description);
        if (tags != null) tech.setTags(tags);
        technicianRepository.save(tech);
        return TechnicianDTO.fromEntity(tech, countOrders(techId));
    }

    /** 技师端查看自己资料 */
    @Transactional(readOnly = true)
    public TechnicianDTO getTechSelfProfile(Long techId) {
        return getUserDetail(techId);
    }

    /** 技师端更新自己资料 */
    @Transactional
    public TechnicianDTO updateTechSelfProfile(Long techId, String description, String avatar) {
        Technician tech = technicianRepository.findById(techId)
                .orElseThrow(() -> new IllegalArgumentException("技师不存在: " + techId));
        if (description != null) tech.setDescription(description);
        if (avatar != null && !avatar.isBlank()) tech.setAvatar(avatar);
        technicianRepository.save(tech);
        return TechnicianDTO.fromEntity(tech, countOrders(techId));
    }

    @Transactional
    public int resetAllToOnline() {
        List<Technician> list = technicianRepository.findAll();
        int count = 0;
        for (Technician t : list) {
            if (t.getStatus() != Technician.TechnicianStatus.ONLINE) {
                t.setStatus(Technician.TechnicianStatus.ONLINE);
                technicianRepository.save(t);
                count++;
            }
        }
        return count;
    }

    private int countOrders(Long techId) {
        return (int) orderRepository.findByTechnicianId(techId).stream()
                .filter(o -> o.getStatus() == Order.OrderStatus.COMPLETED)
                .count();
    }
}
