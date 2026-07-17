package com.xituitui.dto;

import com.xituitui.entity.Technician;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * 技师列表 / 详情 DTO
 */
@Data
@Builder
public class TechnicianDTO {

    private Long id;
    private String name;
    private String phone;
    private String avatar;
    private BigDecimal rating;
    private Integer serviceCount;
    private String skillNames;
    private Integer experience;
    private String storeName;
    private String intro;
    private String status;

    // ===== 档案扩展 =====
    private String description;
    private Integer yearsOfExperience;
    private String tags;
    private Integer totalOrders;
    private BigDecimal satisfactionRate;
    private BigDecimal servicePrice;

    public static TechnicianDTO fromEntity(Technician tech) {
        return fromEntity(tech, 0);
    }

    public static TechnicianDTO fromEntity(Technician tech, int orderCount) {
        return TechnicianDTO.builder()
                .id(tech.getId())
                .name(tech.getName())
                .phone(tech.getPhone())
                .avatar(tech.getAvatar())
                .rating(tech.getRating())
                .serviceCount(orderCount)
                .skillNames(tech.getSkillIds() != null
                        ? String.join(" · ", tech.getSkillIds().stream().map(String::valueOf).toArray(String[]::new))
                        : "暂无")
                .experience(tech.getYearsOfExperience() != null ? tech.getYearsOfExperience() : 0)
                .storeName(null)
                .intro(tech.getDescription() != null ? tech.getDescription() : "专业技师，服务周到")
                .status(tech.getStatus().name())
                .description(tech.getDescription())
                .yearsOfExperience(tech.getYearsOfExperience())
                .tags(tech.getTags())
                .totalOrders(tech.getTotalOrders())
                .satisfactionRate(tech.getSatisfactionRate() != null ? tech.getSatisfactionRate() : calcSatisfaction(tech))
                .servicePrice(tech.getServicePrice())
                .build();
    }

    private static BigDecimal calcSatisfaction(Technician tech) {
        if (tech.getRating() == null) return BigDecimal.valueOf(100.0);
        return tech.getRating().multiply(BigDecimal.valueOf(20)).setScale(1, RoundingMode.HALF_UP);
    }
}
