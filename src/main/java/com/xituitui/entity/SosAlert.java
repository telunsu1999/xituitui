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
 * SOS 紧急求助告警记录
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "sos_alerts")
public class SosAlert extends BaseEntity {

    /** 告警发起用户ID */
    @Column(name = "user_id")
    private Long userId;

    /** 用户经纬度 */
    @Column(precision = 10, scale = 7)
    private BigDecimal latitude;

    @Column(precision = 10, scale = 7)
    private BigDecimal longitude;

    /** 告警状态: PENDING / DISPATCHED / RESOLVED */
    @Column(nullable = false, length = 20)
    @Builder.Default
    private String status = "PENDING";

    /** 处理备注 */
    @Column(length = 1024)
    private String remark;
}
