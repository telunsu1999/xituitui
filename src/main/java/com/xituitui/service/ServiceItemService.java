package com.xituitui.service;

import com.xituitui.dto.ServiceItemDTO;
import com.xituitui.repository.ServiceItemRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 服务项目服务
 */
@Service
public class ServiceItemService {

    private final ServiceItemRepository serviceItemRepository;

    public ServiceItemService(ServiceItemRepository serviceItemRepository) {
        this.serviceItemRepository = serviceItemRepository;
    }

    /**
     * 查询全部服务项目
     */
    public List<ServiceItemDTO> listAll() {
        return serviceItemRepository.findAll().stream()
                .map(ServiceItemDTO::fromEntity)
                .toList();
    }

    /**
     * 根据 ID 查询服务项目详情
     */
    public ServiceItemDTO getById(Long id) {
        return serviceItemRepository.findById(id)
                .map(ServiceItemDTO::fromEntity)
                .orElseThrow(() -> new IllegalArgumentException("服务项目不存在: " + id));
    }
}
