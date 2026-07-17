package com.xituitui.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 门店经营数据大盘 DTO
 */
@Data
@Builder
public class DashboardStatsDTO {

    /** 今日总营收 */
    private BigDecimal todayRevenue;
    /** 今日有效订单数（非取消/退款的已完成+服务中+已接单） */
    private Integer todayOrderCount;
    /** 当前在线技师数 */
    private Integer onlineTechnicianCount;
    /** 好评率（百分比字符串，如 "96.5%"） */
    private String goodRatingRate;
    /** 待派单数（PAID 状态） */
    private Integer pendingDispatchCount;
    /** 服务中订单数 */
    private Integer inServiceCount;
    /** 今日已完成订单数 */
    private Integer completedCount;
}
