package com.xituitui.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

/**
 * 技师表实体
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "technicians")
public class Technician extends BaseEntity {

    @Column(nullable = false, length = 64)
    private String name;

    @Column(length = 20)
    private String phone;

    @Column(length = 256)
    @Builder.Default
    private String password = "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy"; // "123456"

    @Column(length = 512)
    private String avatar;

    @Column(name = "skill_ids", columnDefinition = "JSON")
    @Convert(converter = JsonLongListConverter.class)
    private List<Long> skillIds;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, columnDefinition = "VARCHAR(20) DEFAULT 'OFFLINE'")
    private TechnicianStatus status;

    @Builder.Default
    @Column(nullable = false, precision = 2, scale = 1, columnDefinition = "DECIMAL(2,1) DEFAULT 0.0")
    private BigDecimal rating = BigDecimal.ZERO;

    // ==================== 技师档案扩展字段 ====================

    /** 个人简介 */
    @Column(name = "description", length = 1024)
    private String description;

    /** 从业年限 */
    @Column(name = "years_of_experience")
    private Integer yearsOfExperience;

    /** 服务标签，JSON 数组字符串 ["#手法轻柔","#准时"] */
    @Column(name = "tags", length = 512)
    private String tags;

    /** 历史服务总单数 */
    @Column(name = "total_orders")
    @Builder.Default
    private Integer totalOrders = 0;

    /** 好评率（百分比，如 98.5） */
    @Column(name = "satisfaction_rate", precision = 4, scale = 1)
    private BigDecimal satisfactionRate;

    /** 技师自定义服务价格（null 则从服务项目表取） */
    @Column(name = "service_price", precision = 10, scale = 2)
    private BigDecimal servicePrice;

    /** 所属门店ID（关键字段：技师→门店从属关系） */
    @Column(name = "store_id")
    private Long storeId;

    /**
     * 技师状态枚举
     */
    public enum TechnicianStatus {
        /** 在线（可接单） */
        ONLINE,
        /** 忙碌（服务中） */
        BUSY,
        /** 离线 */
        OFFLINE,
        /** 休息（排班休息） */
        OFF_DUTY,
        /** 离职 */
        RESIGNED
    }
}
