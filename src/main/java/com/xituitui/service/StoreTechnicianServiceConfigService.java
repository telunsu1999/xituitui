package com.xituitui.service;

import com.xituitui.entity.ServiceItem;
import com.xituitui.entity.Technician;
import com.xituitui.entity.TechnicianServiceLink;
import com.xituitui.repository.ServiceItemRepository;
import com.xituitui.repository.TechnicianRepository;
import com.xituitui.repository.TechnicianServiceLinkRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 门店端 - 技师服务配置服务
 */
@Service
public class StoreTechnicianServiceConfigService {

    private static final Logger log = LoggerFactory.getLogger(StoreTechnicianServiceConfigService.class);

    private final TechnicianServiceLinkRepository linkRepository;
    private final TechnicianRepository technicianRepository;
    private final ServiceItemRepository serviceItemRepository;

    public StoreTechnicianServiceConfigService(TechnicianServiceLinkRepository linkRepository,
                                                TechnicianRepository technicianRepository,
                                                ServiceItemRepository serviceItemRepository) {
        this.linkRepository = linkRepository;
        this.technicianRepository = technicianRepository;
        this.serviceItemRepository = serviceItemRepository;
    }

    /**
     * 获取技师已开通的服务列表
     */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> getTechnicianServices(Long techId) {
        var links = linkRepository.findByTechnicianId(techId);
        return links.stream().map(link -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("linkId", link.getId());
            m.put("technicianId", link.getTechnicianId());
            m.put("serviceItemId", link.getServiceItemId());
            m.put("commissionRate", link.getCommissionRate());
            m.put("isActive", link.getIsActive());

            // 补充服务项目名称/价格
            serviceItemRepository.findById(link.getServiceItemId()).ifPresent(si -> {
                m.put("serviceName", si.getName());
                m.put("servicePrice", si.getPrice());
            });
            return m;
        }).toList();
    }

    /**
     * 获取所有服务项目（供下拉或列表选择）
     */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> getAllServiceItems() {
        return serviceItemRepository.findAll().stream().map(si -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", si.getId());
            m.put("name", si.getName());
            m.put("price", si.getPrice());
            m.put("duration", si.getDuration());
            return m;
        }).toList();
    }

    /**
     * 绑定/开通技师服务
     */
    @Transactional
    public Map<String, Object> bindService(Long technicianId, Long serviceItemId, BigDecimal commissionRate) {
        // 校验技师存在
        Technician tech = technicianRepository.findById(technicianId)
                .orElseThrow(() -> new IllegalArgumentException("技师不存在: " + technicianId));

        // 查看是否已有记录
        var existing = linkRepository.findByTechnicianIdAndServiceItemId(technicianId, serviceItemId);
        TechnicianServiceLink link;
        if (existing.isPresent()) {
            link = existing.get();
            link.setIsActive(true);
            link.setCommissionRate(commissionRate);
            log.info("更新技师服务配置: techId={}, serviceId={}, rate={}", technicianId, serviceItemId, commissionRate);
        } else {
            link = TechnicianServiceLink.builder()
                    .technicianId(technicianId)
                    .serviceItemId(serviceItemId)
                    .storeId(tech.getStoreId())
                    .commissionRate(commissionRate)
                    .isActive(true)
                    .build();
            log.info("新建技师服务配置: techId={}, serviceId={}, rate={}", technicianId, serviceItemId, commissionRate);
        }
        linkRepository.save(link);

        Map<String, Object> result = new HashMap<>();
        result.put("linkId", link.getId());
        result.put("technicianId", technicianId);
        result.put("serviceItemId", serviceItemId);
        result.put("commissionRate", commissionRate);
        result.put("isActive", true);
        return result;
    }

    /**
     * 关闭技师服务（is_active = false）
     */
    @Transactional
    public Map<String, Object> unbindService(Long technicianId, Long serviceItemId) {
        var existing = linkRepository.findByTechnicianIdAndServiceItemId(technicianId, serviceItemId);
        if (existing.isPresent()) {
            var link = existing.get();
            link.setIsActive(false);
            linkRepository.save(link);
            log.info("关闭技师服务: techId={}, serviceId={}", technicianId, serviceItemId);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("technicianId", technicianId);
        result.put("serviceItemId", serviceItemId);
        result.put("isActive", false);
        return result;
    }
}
