package com.xituitui.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 技师服务授权关联表
 * <p>
 * 门店管理员为技师开通某个服务项目的接单权限，并设定抽佣比例。
 * 只有绑定且 is_active=true 的服务，技师才能接对应的订单。
 * </p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "technician_service_links")
public class TechnicianServiceLink extends BaseEntity {

    /** 技师ID */
    @Column(name = "technician_id", nullable = false)
    private Long technicianId;

    /** 服务项目ID */
    @Column(name = "service_item_id", nullable = false)
    private Long serviceItemId;

    /** 门店ID（冗余，加速查询） */
    @Column(name = "store_id")
    private Long storeId;

    /** 技师抽佣比例（如 0.70 = 70%） */
    @Column(name = "commission_rate", nullable = false, precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal commissionRate = new BigDecimal("0.70");

    /** 是否启用 */
    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;
}
