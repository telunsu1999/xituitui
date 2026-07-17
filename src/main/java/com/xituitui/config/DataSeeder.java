package com.xituitui.config;

import com.xituitui.entity.Order;
import com.xituitui.entity.ServiceItem;
import com.xituitui.entity.Store;
import com.xituitui.entity.Technician;
import com.xituitui.entity.Technician.TechnicianStatus;
import com.xituitui.entity.User;
import com.xituitui.repository.ServiceItemRepository;
import com.xituitui.repository.StoreRepository;
import com.xituitui.repository.TechnicianRepository;
import com.xituitui.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * 开发环境种子数据
 * <p>
 * 仅在数据表为空时插入测试数据
 * </p>
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;
    private final StoreRepository storeRepository;
    private final TechnicianRepository technicianRepository;
    private final ServiceItemRepository serviceItemRepository;

    public DataSeeder(UserRepository userRepository,
                      StoreRepository storeRepository,
                      TechnicianRepository technicianRepository,
                      ServiceItemRepository serviceItemRepository) {
        this.userRepository = userRepository;
        this.storeRepository = storeRepository;
        this.technicianRepository = technicianRepository;
        this.serviceItemRepository = serviceItemRepository;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            log.info("数据库中已有数据，跳过种子数据初始化");
            return;
        }

        log.info("开始初始化种子数据...");

        // 1. 用户
        User user1 = userRepository.save(User.builder()
                .nickname("张三")
                .phone("13800138000")
                .avatar(avatarSvg("张", "#3498db"))
                .memberLevel(1)
                .build());
        User user2 = userRepository.save(User.builder()
                .nickname("李四")
                .phone("13800138001")
                .avatar(avatarSvg("李", "#27ae60"))
                .memberLevel(0)
                .build());
        log.info("种子用户创建完成: {} 人", 2);

        // 2. 门店
        Store store1 = storeRepository.save(Store.builder()
                .name("喜推推东城店")
                .address("北京市东城区长安街100号")
                .longitude(new BigDecimal("116.4040000"))
                .latitude(new BigDecimal("39.9150000"))
                .contactPhone("010-88888888")
                .build());
        Store store2 = storeRepository.save(Store.builder()
                .name("喜推推西城店")
                .address("北京市西城区金融街200号")
                .longitude(new BigDecimal("116.3650000"))
                .latitude(new BigDecimal("39.9120000"))
                .contactPhone("010-66666666")
                .build());
        log.info("种子门店创建完成: {} 家", 2);

        // 3. 技师
        Technician tech1 = technicianRepository.save(Technician.builder()
                .name("王师傅")
                .phone("13800001111")
                .storeId(1L)
                .avatar(avatarSvg("王", "#e74c3c"))
                .skillIds(List.of(1L, 2L))
                .status(TechnicianStatus.ONLINE)
                .rating(new BigDecimal("4.8"))
                .description("8年从业经验，擅长深层肌肉放松与经络疏通。手法精准到位，深受客户好评。")
                .yearsOfExperience(8)
                .tags("[\"#手法轻柔\",\"#准时\",\"#可加刮痧\"]")
                .totalOrders(3260)
                .satisfactionRate(new BigDecimal("98.5"))
                .build());
        Technician tech2 = technicianRepository.save(Technician.builder()
                .name("赵师傅")
                .phone("13800002222")
                .storeId(1L)
                .avatar(avatarSvg("赵", "#f39c12"))
                .skillIds(List.of(1L, 3L))
                .status(TechnicianStatus.ONLINE)
                .rating(new BigDecimal("4.5"))
                .description("5年从业经验，专注肩颈按摩与运动康复。手法温柔，擅长女性客户。")
                .yearsOfExperience(5)
                .tags("[\"#手法轻柔\",\"#女性首选\",\"#耐心\"]")
                .totalOrders(5180)
                .satisfactionRate(new BigDecimal("97.0"))
                .build());
        Technician tech3 = technicianRepository.save(Technician.builder()
                .name("刘师傅")
                .phone("13800003333")
                .storeId(1L)
                .avatar(avatarSvg("刘", "#9b59b6"))
                .skillIds(List.of(2L, 3L))
                .status(TechnicianStatus.BUSY)
                .rating(new BigDecimal("4.2"))
                .description("10年从业经验，足底穴位按摩一绝。力道精准，改善睡眠效果显著。")
                .yearsOfExperience(10)
                .tags("[\"#力道大\",\"#足疗专家\",\"#改善睡眠\"]")
                .totalOrders(1890)
                .satisfactionRate(new BigDecimal("94.0"))
                .build());
        log.info("种子技师创建完成: {} 人", 3);

        // 4. 服务项目
        ServiceItem item1 = serviceItemRepository.save(ServiceItem.builder()
                .name("全身推拿")
                .price(new BigDecimal("198.00"))
                .duration(60)
                .description("60分钟经典全身推拿，缓解疲劳")
                .build());
        ServiceItem item2 = serviceItemRepository.save(ServiceItem.builder()
                .name("肩颈按摩")
                .price(new BigDecimal("128.00"))
                .duration(30)
                .description("30分钟专注肩颈放松")
                .build());
        ServiceItem item3 = serviceItemRepository.save(ServiceItem.builder()
                .name("足疗保健")
                .price(new BigDecimal("168.00"))
                .duration(45)
                .description("45分钟足部穴位按摩")
                .build());
        log.info("种子服务项目创建完成: {} 项", 3);

        log.info("✅ 种子数据初始化完成");
    }

    /** 本地 SVG 头像（首字 + 彩色背景） */
    static String avatarSvg(String initial, String bg) {
        return "data:image/svg+xml," + java.net.URLEncoder.encode(
            "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"200\" height=\"200\">" +
            "<rect width=\"200\" height=\"200\" fill=\"" + bg + "\"/>" +
            "<text x=\"100\" y=\"115\" text-anchor=\"middle\" fill=\"#fff\" font-size=\"90\" " +
            "font-family=\"sans-serif\" font-weight=\"bold\">" + initial + "</text></svg>",
            java.nio.charset.StandardCharsets.UTF_8);
    }
}
