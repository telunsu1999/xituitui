package com.xituitui.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 技师申诉实体
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "tech_appeals")
public class TechAppeal extends BaseEntity {

    /** 技师ID */
    @Column(name = "technician_id", nullable = false)
    private Long technicianId;

    /** 关联订单ID（可选） */
    @Column(name = "order_id")
    private Long orderId;

    /** 订单编号（冗余，方便展示） */
    @Column(name = "order_no", length = 32)
    private String orderNo;

    /** 申诉原因 */
    @Column(name = "reason_type", nullable = false, length = 64)
    private String reasonType;

    /** 申诉详细说明 */
    @Column(name = "detail", length = 1024)
    private String detail;

    /** 举证图片URL列表（JSON数组） */
    @Column(name = "evidence_images", length = 2048)
    private String evidenceImages;

    /** 状态: PENDING / APPROVED / REJECTED */
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private String status = "PENDING";

    /** 申诉方: TECHNICIAN / USER */
    @Column(name = "appeal_type", length = 20)
    private String appealType;

    /** 仲裁结果: AGREE / REJECT */
    @Column(name = "arbitration_result", length = 20)
    private String arbitrationResult;

    /** 门店仲裁备注 */
    @Column(name = "arbitration_note", length = 1024)
    private String arbitrationNote;
}
