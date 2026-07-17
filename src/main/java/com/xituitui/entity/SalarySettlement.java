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
 * 薪资结算记录
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "salary_settlements")
public class SalarySettlement extends BaseEntity {

    @Column(name = "technician_id", nullable = false)
    private Long technicianId;

    @Column(name = "technician_name", length = 64)
    private String technicianName;

    /** 结算金额（已扣除平台抽佣） */
    @Column(name = "amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    /** 结算月份，格式 YYYY-MM */
    @Column(name = "settle_month", length = 7)
    private String settleMonth;

    /** 关联的已完成订单数 */
    @Column(name = "order_count")
    private Integer orderCount;

    /** 状态: SETTLED */
    @Column(name = "status", length = 20)
    private String status;
}
