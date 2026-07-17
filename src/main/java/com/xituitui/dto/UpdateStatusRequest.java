package com.xituitui.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 技师修改状态请求
 */
@Data
public class UpdateStatusRequest {

    /**
     * 目标状态：ONLINE / BUSY / OFFLINE
     */
    @NotBlank(message = "状态不能为空")
    @Pattern(regexp = "^(ONLINE|BUSY|OFFLINE)$", message = "状态值必须为 ONLINE、BUSY 或 OFFLINE")
    private String status;
}
