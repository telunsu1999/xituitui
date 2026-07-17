package com.xituitui.dto;

import com.xituitui.entity.Technician;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 技师工作台 - 个人信息 DTO
 */
@Data
@Builder
public class TechnicianProfileDTO {

    private Long technicianId;
    private String name;
    private String avatar;
    private BigDecimal rating;
    /** 当前状态：ONLINE / BUSY / OFFLINE */
    private String status;
    /** 今日接单数 */
    private Integer todayOrderCount;
    /** 累计收益 */
    private BigDecimal totalEarnings;

    public static TechnicianProfileDTO fromEntity(Technician tech, int todayOrderCount, BigDecimal totalEarnings) {
        return TechnicianProfileDTO.builder()
                .technicianId(tech.getId())
                .name(tech.getName())
                .avatar(tech.getAvatar())
                .rating(tech.getRating())
                .status(tech.getStatus().name())
                .todayOrderCount(todayOrderCount)
                .totalEarnings(totalEarnings)
                .build();
    }
}
