package com.xituitui.dto;

import lombok.Data;

/**
 * 门店端 - 订单列表查询请求（分页 + 筛选）
 */
@Data
public class StoreOrderQueryRequest {

    /** 页码（从1开始），默认1 */
    private Integer page = 1;
    /** 每页条数，默认20 */
    private Integer size = 20;
    /** 按订单状态筛选（可选，如 PAID / ACCEPTED / IN_SERVICE / COMPLETED） */
    private String status;
    /** 按日期筛选：开始日期（可选，格式 yyyy-MM-dd） */
    private String dateFrom;
    /** 按日期筛选：结束日期（可选，格式 yyyy-MM-dd） */
    private String dateTo;
}
