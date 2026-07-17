package com.xituitui.dto;

import com.xituitui.entity.ServiceItem;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 服务项目 DTO
 */
@Data
@Builder
public class ServiceItemDTO {

    private Long id;
    private String name;
    private BigDecimal price;
    private Integer duration;
    private String description;
    private String image;
    private List<String> images;
    private List<String> tags;
    private Integer salesCount;

    public static ServiceItemDTO fromEntity(ServiceItem item) {
        String imgUrl = "https://picsum.photos/seed/service" + item.getId() + "/750/400";

        return ServiceItemDTO.builder()
                .id(item.getId())
                .name(item.getName())
                .price(item.getPrice())
                .duration(item.getDuration())
                .description(item.getDescription())
                .image(imgUrl)
                .images(List.of(
                        imgUrl + "?v=1",
                        imgUrl + "?v=2",
                        imgUrl + "?v=3"
                ))
                .tags(List.of("热门", "平台推荐"))
                .salesCount(0) // TODO: 后续从订单统计表查询
                .build();
    }
}
