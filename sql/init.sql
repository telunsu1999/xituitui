-- ============================================================
-- 喜推推 AaaS 本地生活服务平台 - 数据库初始化 DDL
-- 数据库: MySQL 8.0
-- 引擎: InnoDB
-- 字符集: utf8mb4
-- 排序规则: utf8mb4_unicode_ci
-- ============================================================

-- 创建数据库
CREATE DATABASE IF NOT EXISTS xituitui
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE xituitui;

-- ============================================================
-- 1. 用户表 (users)
-- ============================================================
CREATE TABLE IF NOT EXISTS users (
    id          BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '用户ID',
    nickname    VARCHAR(64)     NOT NULL                 COMMENT '昵称',
    phone       VARCHAR(20)     NOT NULL                 COMMENT '手机号',
    avatar      VARCHAR(512)    DEFAULT NULL             COMMENT '头像URL',
    member_level TINYINT        NOT NULL DEFAULT 0       COMMENT '会员等级: 0=普通用户, 1=银卡会员, 2=金卡会员, 3=钻石会员',
    created_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_phone (phone),
    INDEX idx_member_level (member_level)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

-- ============================================================
-- 2. 门店表 (stores)
-- ============================================================
CREATE TABLE IF NOT EXISTS stores (
    id              BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '门店ID',
    name            VARCHAR(128)    NOT NULL                 COMMENT '门店名称',
    address         VARCHAR(256)    NOT NULL                 COMMENT '门店地址',
    longitude       DECIMAL(10,7)   DEFAULT NULL             COMMENT '经度',
    latitude        DECIMAL(10,7)   DEFAULT NULL             COMMENT '纬度',
    contact_phone   VARCHAR(20)     DEFAULT NULL             COMMENT '联系电话',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    INDEX idx_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='门店表';

-- ============================================================
-- 3. 技师表 (technicians)
-- ============================================================
CREATE TABLE IF NOT EXISTS technicians (
    id          BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '技师ID',
    name        VARCHAR(64)     NOT NULL                 COMMENT '技师姓名',
    avatar      VARCHAR(512)    DEFAULT NULL             COMMENT '头像URL',
    skill_ids   JSON            DEFAULT NULL             COMMENT '擅长项目ID列表, JSON数组格式, 例如: [1, 2, 3]',
    status      VARCHAR(20)     NOT NULL DEFAULT 'OFFLINE' COMMENT '状态: ONLINE=在线, BUSY=忙碌, OFFLINE=离线',
    rating      DECIMAL(2,1)    NOT NULL DEFAULT 0.0     COMMENT '评分, 范围 0.0 ~ 5.0',
    created_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='技师表';

-- ============================================================
-- 4. 服务项目表 (service_items)
-- ============================================================
CREATE TABLE IF NOT EXISTS service_items (
    id          BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '服务项目ID',
    name        VARCHAR(128)    NOT NULL                 COMMENT '项目名称',
    price       DECIMAL(10,2)   NOT NULL                 COMMENT '价格(元)',
    duration    INT             NOT NULL                 COMMENT '服务时长(分钟)',
    description TEXT            DEFAULT NULL             COMMENT '服务描述',
    created_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='服务项目表';

-- ============================================================
-- 5. 订单表 (orders)
-- ============================================================
CREATE TABLE IF NOT EXISTS orders (
    id              BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '订单ID',
    order_no        VARCHAR(32)     NOT NULL                 COMMENT '订单编号',
    user_id         BIGINT          NOT NULL                 COMMENT '用户ID',
    technician_id   BIGINT          NOT NULL                 COMMENT '技师ID',
    store_id        BIGINT          DEFAULT NULL             COMMENT '门店ID（下单时可选）',
    service_item_id BIGINT          NOT NULL                 COMMENT '服务项目ID',
    status          VARCHAR(20)     NOT NULL DEFAULT 'PENDING_PAYMENT' COMMENT '订单状态: PENDING_PAYMENT=待支付, PAID=已支付, ACCEPTED=已接单, IN_SERVICE=服务中, COMPLETED=已完成, CANCELLED=已取消, REFUNDING=退款中, REFUNDED=已退款',
    total_amount    DECIMAL(10,2)   NOT NULL                 COMMENT '订单总金额(元)',
    order_time      DATETIME        NOT NULL                 COMMENT '下单时间',
    scheduled_time  DATETIME        DEFAULT NULL             COMMENT '预约服务时间',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_no (order_no),
    INDEX idx_user_id (user_id),
    INDEX idx_technician_id (technician_id),
    INDEX idx_store_id (store_id),
    INDEX idx_status (status),
    INDEX idx_order_time (order_time),
    CONSTRAINT fk_orders_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_orders_technician FOREIGN KEY (technician_id) REFERENCES technicians(id),
    CONSTRAINT fk_orders_store FOREIGN KEY (store_id) REFERENCES stores(id),
    CONSTRAINT fk_orders_service_item FOREIGN KEY (service_item_id) REFERENCES service_items(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单表';

-- ============================================================
-- 6. 支付流水表 (payments)
-- ============================================================
CREATE TABLE IF NOT EXISTS payments (
    id          BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '支付流水ID',
    order_id    BIGINT          NOT NULL                 COMMENT '关联订单ID',
    payment_no  VARCHAR(64)     NOT NULL                 COMMENT '支付单号(第三方/内部)',
    amount      DECIMAL(10,2)   NOT NULL                 COMMENT '支付金额(元)',
    status      VARCHAR(20)     NOT NULL DEFAULT 'PENDING' COMMENT '支付状态: PENDING=待支付, SUCCESS=支付成功, FAILED=支付失败, REFUND=已退款',
    created_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_payment_no (payment_no),
    INDEX idx_order_id (order_id),
    INDEX idx_status (status),
    CONSTRAINT fk_payments_order FOREIGN KEY (order_id) REFERENCES orders(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='支付流水表';

-- ============================================================
-- 初始化测试数据（可选）
-- ============================================================
-- INSERT INTO users (nickname, phone, avatar, member_level) VALUES
-- ('测试用户', '13800138000', 'https://cdn.xituitui.com/avatar/default.png', 0);
