# 喜推推 (XiTuiTui) — 项目操作手册

> **版本**: 1.0.0-SNAPSHOT  
> **更新日期**: 2026-07-17  
> **目标读者**: 开发人员、运维人员、测试人员  

---

## 目录

1. [系统概述](#1-系统概述)
2. [技术架构](#2-技术架构)
3. [项目结构](#3-项目结构)
4. [数据库设计](#4-数据库设计)
5. [后端 API 参考](#5-后端-api-参考)
6. [前端应用](#6-前端应用)
7. [业务状态机](#7-业务状态机)
8. [环境部署](#8-环境部署)
9. [Nginx 配置](#9-nginx-配置)
10. [启动与停止](#10-启动与停止)
11. [全链路冒烟测试](#11-全链路冒烟测试)
12. [常见问题排查](#12-常见问题排查)
13. [Redis 锁机制](#13-redis-锁机制)
14. [Mock 认证机制](#14-mock-认证机制)

---

## 1. 系统概述

喜推推是一个本地生活服务 O2O 平台（品牌名"喜推推 AaaS"），提供推拿按摩等上门/到店服务的在线预约、技师接单、门店管理三大业务板块。三端架构：

```
┌─────────────────────────────────────────────────┐
│              喜推推 AaaS 平台                     │
├─────────────┬───────────────┬───────────────────┤
│  用户端 C 端  │  技师端 B 端    │  门店端 Admin 端    │
│  (H5 移动端)  │  (H5 工具端)    │  (后台管理端)       │
│              │               │                   │
│  浏览/下单    │  接单/打卡     │  数据大盘/派单      │
│  m.xitui...  │  tech.xitui...│  admin.xitui...   │
└─────────────┴───────────────┴───────────────────┘
                          │
               ┌──────────┴──────────┐
               │   Spring Boot 3.2   │
               │   JPA + Redis       │
               │   MySQL 8.0         │
               └─────────────────────┘
```

---

## 2. 技术架构

| 层级 | 技术 | 版本 |
|------|------|------|
| **后端框架** | Spring Boot | 3.2.0 |
| **Java** | JDK | 17+ |
| **数据库** | MySQL | 8.0 |
| **缓存/锁** | Redis (Lettuce) | — |
| **ORM** | Spring Data JPA / Hibernate | 6.3.1 |
| **前端框架** | Vue 3 + Vite | 3.4 / 5.4 |
| **UI 组件库** | Vant | 4.8 |
| **HTTP 客户端** | Axios | 1.6 |
| **构建工具** | Maven | — |
| **反向代理** | Nginx | — |

### 依赖项

```
spring-boot-starter-web         # REST API
spring-boot-starter-validation  # 参数校验
spring-boot-starter-data-jpa    # ORM
spring-boot-starter-data-redis  # Redis
springdoc-openapi-starter       # Swagger UI
mysql-connector-j               # MySQL 驱动
hutool                          # 工具库
lombok                          # 代码简化
```

---

## 3. 项目结构

```
xituitui/
├── pom.xml                                # Maven 构建
├── nginx.conf                             # Nginx 完整配置
├── proxy_params                           # 反向代理参数
├── SMOKE_TEST.md                          # 冒烟测试指南
├── reset-test-data.sh                     # 一键重置脚本
│
├── sql/
│   └── init.sql                           # MySQL DDL + 种子数据
│
├── src/main/java/com/xituitui/
│   ├── XituituiApplication.java           # 启动入口
│   ├── entity/                            # 实体层（6 表）
│   │   ├── BaseEntity.java                #   基类 (id, createdAt, updatedAt)
│   │   ├── User.java                      #   用户
│   │   ├── Store.java                     #   门店
│   │   ├── Technician.java                #   技师 (含 JsonListConverter)
│   │   ├── ServiceItem.java               #   服务项目
│   │   ├── Order.java                     #   订单 (含完整状态机枚举)
│   │   ├── Payment.java                   #   支付流水
│   │   └── JsonLongListConverter.java     #   JSON ↔ List<Long> 转换器
│   ├── repository/                        # 数据访问层（6 个 JPA Repository）
│   │   ├── OrderRepository.java           #   订单（分页、统计、多条件查询）
│   │   ├── UserRepository.java
│   │   ├── StoreRepository.java
│   │   ├── TechnicianRepository.java      #   按状态/状态列表查询
│   │   ├── ServiceItemRepository.java
│   │   └── PaymentRepository.java
│   ├── dto/                               # 数据传输对象（9 个）
│   │   ├── CreateOrderRequest.java        #   下单请求
│   │   ├── OrderResponse.java             #   订单响应
│   │   ├── TechnicianDTO.java             #   技师列表
│   │   ├── TechnicianProfileDTO.java      #   技师工作台资料
│   │   ├── PendingOrderDTO.java           #   技师端订单卡片
│   │   ├── UpdateStatusRequest.java       #   技师状态修改
│   │   ├── DashboardStatsDTO.java         #   门店仪表盘
│   │   ├── StoreOrderDTO.java             #   门店订单列表
│   │   ├── StoreOrderQueryRequest.java    #   门店订单查询
│   │   └── ServiceItemDTO.java
│   ├── service/                           # 业务服务层（6 个）
│   │   ├── OrderService.java              #   下单/支付/抢单
│   │   ├── TechnicianService.java         #   技师列表/重置
│   │   ├── TechnicianWorkService.java     #   接单/打卡/完成/资料
│   │   ├── StoreDashboardService.java     #   门店仪表盘统计
│   │   ├── StoreOrderService.java         #   门店订单/派单/技师管理
│   │   └── ServiceItemService.java
│   ├── controller/                        # 控制器层（6 个）
│   │   ├── HealthController.java          #   /api/health
│   │   ├── OrderController.java           #   /api/order/...
│   │   ├── TechnicianController.java      #   /api/technician/...
│   │   ├── TechnicianWorkController.java  #   /api/tech/...
│   │   ├── StoreDashboardController.java  #   /api/store/dashboard/...
│   │   ├── StoreOrderController.java      #   /api/store/orders/...
│   │   ├── ServiceController.java         #   /api/service/...
│   │   └── GlobalExceptionHandler.java    #   统一异常处理
│   ├── config/                            # 配置类
│   │   ├── RedisConfig.java               #   RedisTemplate
│   │   ├── CorsConfig.java                #   CORS 跨域
│   │   ├── DataSeeder.java                #   开发环境种子数据
│   │   └── DataMigration.java             #   数据兼容性迁移（IDLE→ONLINE）
│   ├── util/                              # 工具类
│   │   ├── RedisLockUtil.java             #   Redis 分布式锁（SET NX EX + Lua 解锁）
│   │   └── OrderNumberGenerator.java      #   订单号生成（Redis INCR）
│   ├── event/                             # 事件
│   │   ├── OrderPaidEvent.java            #   支付成功事件
│   │   └── OrderPaidEventListener.java    #   异步 AI 派单埋点
│   └── ai/                                # AI 派单（占位）
│       ├── AgentService.java
│       ├── AgentDispatchService.java
│       └── MockAgentDispatchServiceImpl.java
│
├── frontend/                              # 🟢 用户端 H5 (m.xituitui.com)
│   ├── vite.config.js                     #   端口 5173, proxy /api → 8080
│   └── src/
│       ├── views/Home.vue                 #   首页（搜索/轮播/技师列表）
│       ├── views/ServiceDetail.vue        #   服务详情
│       ├── views/OrderConfirm.vue          #   确认订单（选技师/预约/支付）
│       ├── utils/request.js               #   Axios, baseURL='', mock-token
│       └── mock/home.js, order.js         #   API 降级 Mock
│
├── technician-app/                        # 🔧 技师端 H5 (tech.xituitui.com)
│   ├── vite.config.js                     #   端口 5174, proxy /api/tech → 8080
│   └── src/
│       ├── views/Home.vue                 #   工作台（统计/开关/订单列表）
│       ├── views/OrderAction.vue           #   订单操作（打卡/完成）
│       └── utils/request.js               #   baseURL=/api/tech, mock-tech-token
│
└── store-app/                             # 🏪 门店端 H5 (admin.xituitui.com)
    ├── vite.config.js                     #   端口 5175, proxy /api/store → 8080
    └── src/
        ├── views/Dashboard.vue            #   数据大盘（KPI/图表埋点/状态分布）
        ├── views/OrderList.vue            #   订单管理（分页/筛选/派单弹窗）
        ├── utils/request.js               #   baseURL=/api/store, mock-store-token
        └── App.vue                        #   底部 Tabbar 导航
```

---

## 4. 数据库设计

### 4.1 数据库配置

```yaml
# application.yml
spring.datasource.url:     jdbc:mysql://[HOST]:3306/xituitui
spring.datasource.username: xituitui_rw
spring.jpa.hibernate.ddl-auto: update    # 开发: update  生产: validate
spring.jpa.open-in-view:   false        # 懒加载需 @Transactional
```

### 4.2 数据表（6 张）

| 表名 | 用途 | 关键列 | 索引 |
|------|------|------|------|
| `users` | 用户 | `id`, `nickname`, `phone`, `member_level` | `uk_phone`, `idx_member_level` |
| `stores` | 门店 | `id`, `name`, `address`, `longitude`, `latitude` | `idx_name` |
| `technicians` | 技师 | `id`, `name`, `skill_ids`(JSON), `status`, `rating` | `idx_status` |
| `service_items` | 服务项目 | `id`, `name`, `price`, `duration` | — |
| `orders` | 订单 | `id`, `order_no`, `user_id`, `technician_id`, `store_id`, `service_item_id`, `status`, `total_amount` | `uk_order_no`, `idx_user_id`, `idx_technician_id`, `idx_store_id`, `idx_status`, `idx_order_time` |
| `payments` | 支付流水 | `id`, `order_id`, `payment_no`, `amount`, `status` | `uk_payment_no`, `idx_order_id`, `idx_status` |

### 4.3 枚举值

**技师状态** (`technicians.status`):

| 值 | 含义 | 说明 |
|------|------|------|
| `ONLINE` | 在线 | 可接收新订单 |
| `BUSY` | 忙碌 | 服务中，不可接新单 |
| `OFFLINE` | 离线 | 未登录或主动下线 |

**订单状态** (`orders.status`):

| 值 | 含义 | 可执行操作 |
|------|------|------|
| `PENDING_PAYMENT` | 待支付 | 用户支付 |
| `PAID` | 已支付（待接单） | 技师接单 / 门店派单 / 取消 |
| `ACCEPTED` | 已接单 | 技师到店打卡 |
| `IN_SERVICE` | 服务中 | 技师完成服务 |
| `COMPLETED` | 已完成 | — |
| `CANCELLED` | 已取消 | — |
| `REFUNDING` | 退款中 | — |
| `REFUNDED` | 已退款 | — |

---

## 5. 后端 API 参考

> **统一响应格式**: `{"code": 0, "message": "xxx", "data": {...}}`  
> **错误码**: `0`=成功, `400`=参数错误, `409`=业务冲突, `500`=系统异常  
> **Swagger UI**: `http://localhost:8080/swagger-ui/index.html`

### 5.1 系统健康检查

| 方法 | 路径 | 说明 |
|------|------|------|
| `GET` | `/api/health` | MySQL + Redis 连通性检测 |

```bash
curl http://localhost:8080/api/health
# → {"mysql":{"status":"connected"},"redis":{"status":"connected"},"status":"ok"}
```

---

### 5.2 用户端 API (`/api/*`)

| 方法 | 路径 | 说明 | 关键参数 |
|------|------|------|------|
| `GET` | `/api/service/list` | 服务项目列表 | — |
| `GET` | `/api/service/{id}` | 服务项目详情 | `id` 路径参数 |
| `GET` | `/api/technician/list` | 技师列表 | — |
| `POST` | `/api/technician/reset` | 重置所有技师为在线 | — |
| `POST` | `/api/order/create` | 创建订单 | JSON: `userId`, `serviceItemId`, `technicianId`, `scheduledTime` |
| `POST` | `/api/order/pay/success/{id}` | 模拟支付成功 | `id` 路径参数 |
| `POST` | `/api/order/grab/{id}` | 技师抢单 | `id` 路径, `technicianId` query |

```bash
# 下单示例
curl -X POST http://localhost:8080/api/order/create \
  -H "Content-Type: application/json" \
  -d '{"userId":1,"serviceItemId":1,"technicianId":1,"scheduledTime":"2026-07-17 15:00:00"}'

# 支付示例
curl -X POST http://localhost:8080/api/order/pay/success/1
```

---

### 5.3 技师端 API (`/api/tech/*`)

> **认证**: `Authorization: Bearer mock-tech-token`  
> **默认技师**: ID=1（王师傅）

| 方法 | 路径 | 说明 | 备注 |
|------|------|------|------|
| `GET` | `/api/tech/profile` | 技师工作台资料 | 今日接单数、累计收益、状态 |
| `POST` | `/api/tech/profile/status` | 修改状态 | JSON: `{"status": "ONLINE/BUSY/OFFLINE"}` |
| `GET` | `/api/tech/order/pending` | 待接单列表 | 所有 PAID 订单 |
| `GET` | `/api/tech/order/my` | 我的订单 | ACCEPTED + IN_SERVICE |
| `GET` | `/api/tech/order/{id}` | 订单详情 | — |
| `POST` | `/api/tech/order/accept/{id}` | 接单 | Redis 分布式锁 |
| `POST` | `/api/tech/order/arrive/{id}` | 到店打卡 | ACCEPTED → IN_SERVICE |
| `POST` | `/api/tech/order/complete/{id}` | 完成服务 | IN_SERVICE → COMPLETED, 技师 → ONLINE |

```bash
# 技师全链路
curl http://localhost:8080/api/tech/order/pending -H "Authorization: Bearer mock-tech-token"
curl -X POST http://localhost:8080/api/tech/order/accept/1    -H "Authorization: Bearer mock-tech-token"
curl -X POST http://localhost:8080/api/tech/order/arrive/1    -H "Authorization: Bearer mock-tech-token"
curl -X POST http://localhost:8080/api/tech/order/complete/1  -H "Authorization: Bearer mock-tech-token"
```

---

### 5.4 门店端 API (`/api/store/*`)

> **认证**: `Authorization: Bearer mock-store-token`  
> **默认门店**: ID=1（喜推推东城店）

| 方法 | 路径 | 说明 | 备注 |
|------|------|------|------|
| `GET` | `/api/store/dashboard/stats` | 经营仪表盘 | 营收/订单/技师/好评率 |
| `GET` | `/api/store/orders` | 订单列表 | 分页, 支持 `status`, `dateFrom`, `dateTo` 筛选 |
| `POST` | `/api/store/order/dispatch/{id}/{techId}` | 人工派单 | PAID → ACCEPTED |
| `GET` | `/api/store/technicians` | 全部技师列表 | 含状态 |
| `GET` | `/api/store/technicians/online` | 在线技师 | 供派单弹窗用 |
| `POST` | `/api/store/technician/toggle/{id}` | 切换技师状态 | ONLINE ↔ OFFLINE, BUSY 不可切换 |
| `POST` | `/api/store/technicians/reset-all` | 一键重置 | BUSY 不动, 其余 → ONLINE |

```bash
# 仪表盘
curl http://localhost:8080/api/store/dashboard/stats -H "Authorization: Bearer mock-store-token"

# 订单列表（按状态筛选）
curl "http://localhost:8080/api/store/orders?status=PAID&page=1&size=20" \
  -H "Authorization: Bearer mock-store-token"

# 人工派单
curl -X POST http://localhost:8080/api/store/order/dispatch/5/2 \
  -H "Authorization: Bearer mock-store-token"
```

---

## 6. 前端应用

### 6.1 三端概览

| 端 | 目录 | 端口 | 域名 | 用户群体 |
|------|------|------|------|------|
| 用户端 | `frontend/` | 5173 | `m.xituitui.com` | C 端消费者 |
| 技师端 | `technician-app/` | 5174 | `tech.xituitui.com` | 技师 |
| 门店端 | `store-app/` | 5175 | `admin.xituitui.com` | 门店管理员 |

### 6.2 开发环境启动

```bash
# 用户端
cd frontend && npm run dev          # http://localhost:5173
# Vite proxy: /api → http://localhost:8080

# 技师端
cd technician-app && npm run dev    # http://localhost:5174
# Vite proxy: /api/tech → http://localhost:8080

# 门店端
cd store-app && npm run dev         # http://localhost:5175
# Vite proxy: /api/store → http://localhost:8080
```

### 6.3 生产构建

```bash
cd frontend         && npx vite build   # → frontend/dist/
cd technician-app   && npx vite build   # → technician-app/dist/
cd store-app        && npx vite build   # → store-app/dist/

# 部署
cp -r frontend/dist/        /opt/xituitui/user-app/dist/
cp -r technician-app/dist/  /opt/xituitui/technician-app/dist/
cp -r store-app/dist/       /opt/xituitui/store-app/dist/
```

### 6.4 前端页面清单

**用户端 (3 页)**:
- `Home.vue` — 首页（搜索/轮播/分类/技师列表）
- `ServiceDetail.vue` — 服务详情
- `OrderConfirm.vue` — 确认订单（选技师/预约/支付）

**技师端 (2 页)**:
- `Home.vue` — 工作台（统计/在线开关/待接单+进行中双Tab）
- `OrderAction.vue` — 订单操作（打卡到店/完成服务）

**门店端 (2 页)**:
- `Dashboard.vue` — 数据大盘（4-KPI/7天趋势/状态分布）
- `OrderList.vue` — 订单管理（分页/筛选/派单 ActionSheet）

---

## 7. 业务状态机

### 7.1 订单生命周期

```
                    ┌────────── 用户取消 ──────────┐
                    ▼                               │
PENDING_PAYMENT ──▶ PAID ──▶ ACCEPTED ──▶ IN_SERVICE ──▶ COMPLETED
    │                │         │            │
    └── 超时取消 ────┘         └── 取消 ────┘
                                          
│                    │          │           │            │
用户操作             系统        技师/门店   技师        技师
```

### 7.2 技师状态生命周期

```
   OFFLINE ──[上线]──▶ ONLINE ──[接单]──▶ BUSY ──[完成]──▶ ONLINE
     ▲                    │                   │
     └──[手动下线]────────┘                   │
     └──[门店切换下线]─── ONLINE ◀─────────────┘
```

### 7.3 完整业务流

```
用户端                后端               技师端                门店端
────────────────────────────────────────────────────────────────────
浏览服务              GET /api/service/list
选择服务+技师         GET /api/technician/list
确认下单              POST /api/order/create
                      状态: PENDING_PAYMENT
模拟支付              POST /api/order/pay/success/:id
                      状态: PAID
                      发布 OrderPaidEvent
                                         GET /api/tech/order/pending
                                         POST /api/tech/order/accept/:id
                                             Redis 锁 + 状态校验
                                         状态: ACCEPTED 技师: BUSY
                                         POST /api/tech/order/arrive/:id
                                         状态: IN_SERVICE
                                         POST /api/tech/order/complete/:id
                                         状态: COMPLETED 技师: ONLINE
                                                                  GET /api/store/dashboard/stats
                                                                  营收+1, 已完成+1
```

---

## 8. 环境部署

### 8.1 前置依赖

| 组件 | 最低版本 | 安装命令 (Ubuntu) |
|------|------|------|
| JDK | 17 | `apt install openjdk-17-jdk` |
| Maven | 3.8+ | `apt install maven` |
| MySQL | 8.0 | `apt install mysql-server-8.0` |
| Redis | 6.0+ | `apt install redis-server` |
| Nginx | 1.18+ | `apt install nginx` |
| Node.js | 18+ | `curl -fsSL https://deb.nodesource.com/setup_18.x \| bash` |

### 8.2 数据库初始化

```bash
# 1. 创建数据库
mysql -u root -p < sql/init.sql

# 2. 验证
mysql -u root -p xituitui -e "SHOW TABLES;"
# → users, stores, technicians, service_items, orders, payments
```

### 8.3 部署步骤

```bash
# Step 1: 构建后端
cd xituitui
mvn clean package -DskipTests -q
# → target/xituitui-server-1.0.0-SNAPSHOT.jar

# Step 2: 构建前端
cd frontend        && npm install && npx vite build
cd technician-app  && npm install && npx vite build
cd store-app       && npm install && npx vite build

# Step 3: 部署静态文件
mkdir -p /opt/xituitui/{user-app,technician-app,store-app}/dist
cp -r frontend/dist/*        /opt/xituitui/user-app/dist/
cp -r technician-app/dist/*  /opt/xituitui/technician-app/dist/
cp -r store-app/dist/*       /opt/xituitui/store-app/dist/

# Step 4: 配置 Nginx
cp nginx.conf /etc/nginx/nginx.conf
cp proxy_params /etc/nginx/proxy_params
nginx -t && nginx -s reload

# Step 5: 启动后端
nohup java -jar target/xituitui-server-1.0.0-SNAPSHOT.jar > app.log 2>&1 &
```

### 8.4 生产环境配置检查清单

- [ ] `application.yml` 中 `spring.jpa.hibernate.ddl-auto` 改为 `validate` 或 `none`
- [ ] 数据库密码使用环境变量或配置中心，不要硬编码
- [ ] `DataSeeder.java` 的 `@Component` 注解移除或加 `@Profile("dev")` 限制
- [ ] Nginx upstream 指向正确的生产端口（8081/8082/8083）
- [ ] SSL 证书配置（生产环境建议 HTTPS）
- [ ] Redis 配置认证密码 (`spring.data.redis.password`)
- [ ] 关闭 Swagger UI: `springdoc.swagger-ui.enabled: false`

---

## 9. Nginx 配置

> 完整配置文件: `nginx.conf`

### 9.1 架构

```
                         Nginx :80
                            │
        ┌───────────────────┼───────────────────┐
        ▼                   ▼                   ▼
 m.xituitui.com       tech.xituitui.com    admin.xituitui.com
 (用户端 H5)           (技师端 H5)          (门店端 H5)
 frontend/dist/       tech-app/dist/       store-app/dist/
        │                   │                   │
   /api/* → user_api   /api/tech/*→tech_api  /api/store/*→store_api
   (8081)               (8082)               (8083)
```

### 9.2 开发环境简化

```nginx
# 开发阶段三个 upstream 统一指向 8080
upstream user_api  { server 127.0.0.1:8080; }
upstream tech_api  { server 127.0.0.1:8080; }
upstream store_api { server 127.0.0.1:8080; }
```

### 9.3 本地 hosts 配置（开发用）

```
127.0.0.1  m.xituitui.com
127.0.0.1  tech.xituitui.com
127.0.0.1  admin.xituitui.com
```

### 9.4 缓存策略

| 资源类型 | 缓存时间 | 说明 |
|------|------|------|
| `/assets/*.js`, `*.css` | 30 天 | 带 hash 的生产构建产物，永久缓存 |
| `/favicon.svg` | 7 天 | 图标 |
| `index.html` | 不缓存 | SPA 入口，必须即时获取 |
| API 响应 | 不缓存 | 动态数据 |

---

## 10. 启动与停止

### 10.1 开发环境一键启动

```bash
# 终端 1: 后端
cd xituitui && mvn spring-boot:run

# 终端 2: 用户端
cd frontend && npm run dev

# 终端 3: 技师端
cd technician-app && npm run dev

# 终端 4: 门店端
cd store-app && npm run dev
```

### 10.2 生产环境

```bash
# 启动后端
nohup java -jar xituitui-server-1.0.0-SNAPSHOT.jar \
  --spring.profiles.active=prod \
  > /var/log/xituitui/app.log 2>&1 &

# 启动 Nginx (已含前端静态文件)
nginx

# 停止
kill $(cat /var/run/xituitui.pid)
nginx -s stop
```

### 10.3 健康检查

```bash
# 后端
curl http://localhost:8080/api/health

# Nginx
curl -I http://m.xituitui.com
curl -I http://tech.xituitui.com
curl -I http://admin.xituitui.com
```

---

## 11. 全链路冒烟测试

> 详细步骤见 `SMOKE_TEST.md`。以下为快速一键测试。

### 11.1 重置测试数据

```bash
./reset-test-data.sh
# 或手动:
curl -X POST http://localhost:8080/api/technician/reset
```

### 11.2 一键冒烟测试

```bash
BASE="http://localhost:8080"

# Step 1: 确认技师在线
curl -s $BASE/api/technician/list

# Step 2: 下单 + 支付
OID=$(curl -s -X POST $BASE/api/order/create \
  -H "Content-Type: application/json" \
  -d '{"userId":1,"serviceItemId":1,"technicianId":1,"scheduledTime":"2026-07-17 15:00:00"}' \
  | python3 -c "import json,sys;print(json.load(sys.stdin)['data']['orderId'])")
curl -s -X POST $BASE/api/order/pay/success/$OID

# Step 3: 技师全流程
curl -s -X POST $BASE/api/tech/order/accept/$OID   -H "Authorization: Bearer mock-tech-token"
curl -s -X POST $BASE/api/tech/order/arrive/$OID   -H "Authorization: Bearer mock-tech-token"
curl -s -X POST $BASE/api/tech/order/complete/$OID -H "Authorization: Bearer mock-tech-token"

# Step 4: 门店验证
curl -s $BASE/api/store/dashboard/stats -H "Authorization: Bearer mock-store-token"
```

### 11.3 预期结果

| 指标 | 预期值 |
|------|------|
| 技师状态 | 🟢 全部 ONLINE |
| 订单状态 | COMPLETED |
| 门店营收 | ¥198.0 × 完成订单数 |
| 在线技师 | 3 |
| 已完成数 | ≥ 1 |

---

## 12. 常见问题排查

### 12.1 后端启动失败

| 现象 | 原因 | 解决 |
|------|------|------|
| 端口占用 | 上一个实例未关闭 | `netstat -ano \| grep 8080` → `taskkill //PID xxx //F` |
| MySQL 连接失败 | 远程 IP 不可达/密码错误 | 检查 `application.yml` 中 `datasource.url` |
| Redis 连接失败 | Redis 未启动 | `redis-server --daemonize yes` |
| 种子数据初始化失败 | 数据库已有旧数据 | 手动 `TRUNCATE` 后重启 |

### 12.2 接口返回 500

| 现象 | 原因 | 解决 |
|------|------|------|
| `No enum constant ... IDLE` | DB 存有旧枚举值 | 重启后端自动执行 `DataMigration` |
| `LazyInitializationException: no Session` | `open-in-view=false` + 方法无 `@Transactional` | 确保 Service 方法有 `@Transactional(readOnly=true)` |
| `could not initialize proxy` | 同上 | 同上 |

### 12.3 前端问题

| 现象 | 原因 | 解决 |
|------|------|------|
| 空白页 | Vite 未安装依赖 | `npm install` |
| API 404 | proxy 未配置 | 检查 `vite.config.js` 中 `server.proxy` |
| CORS 错误 | 前端直接访问 `localhost:8080` | 使用 Vite proxy 或 Nginx 代理 |
| 组件未注册 | Vant 未全局注册 | 在 `main.js` 中添加 `app.use(组件名)` |

### 12.4 订单状态异常

| 现象 | 原因 | 解决 |
|------|------|------|
| 技师无法接单 | 技师状态不是 ONLINE | `POST /api/technician/reset` |
| 接单返回 409 | 订单已被其他人抢走 | 重新下单 |
| 门店无订单 | 门店 ID 不匹配 | 确认 `MOCK_STORE_ID` 与数据库一致 |

### 12.5 Redis 锁问题

| 现象 | 原因 | 解决 |
|------|------|------|
| 接单超时 | 锁未释放 | 锁默认 30 秒过期自动释放 |
| 并发抢单 | 多个技师同时请求 | 分布式锁保证原子性，只有一个成功 |

---

## 13. Redis 锁机制

### 13.1 实现原理

```java
// RedisLockUtil.java
setIfAbsent(key, uuid, Duration.ofSeconds(30))  // SET NX EX 30
// Lua 脚本原子解锁:
//   if redis.call('get', KEYS[1]) == ARGV[1] then
//       return redis.call('del', KEYS[1])
//   else return 0 end
```

### 13.2 使用场景

| 接口 | 锁 Key | 锁时间 |
|------|------|------|
| `POST /api/tech/order/accept/{id}` | `lock:tech:order:{orderId}` | 30s |
| `POST /api/order/grab/{id}` | `lock:order:{orderId}` | 30s |

### 13.3 订单号生成

```java
// OrderNumberGenerator.java
// Key: order:seq:YYYYMMDD
// 格式: 20260717000001
// 日切时自动重置计数器，过期时间为当天结束
```

---

## 14. Mock 认证机制

> **当前阶段**: 所有接口不校验真实身份，使用 Mock Token 模拟。

| 端 | Token | 解析结果 |
|------|------|------|
| 用户端 | `Bearer mock-token` | 不解析用户（由请求体传入 userId） |
| 技师端 | `Bearer mock-tech-token` | `TechnicianWorkController` → 技师 ID=1 |
| 门店端 | `Bearer mock-store-token` | `StoreDashboardController` / `StoreOrderController` → 门店 ID=1 |

### 14.1 前端注入方式

```javascript
// request.js — 请求拦截器
request.interceptors.request.use((config) => {
  config.headers['Authorization'] = 'Bearer mock-tech-token'  // 按端替换
  return config
})
```

### 14.2 后端解析

```java
// TechnicianWorkController.java
private Long resolveTechnicianId(String authHeader) {
    // TODO: 后续接入 JWT 解析
    return MOCK_TECH_ID;  // = 1L
}
```

### 14.3 升级路径

1. 引入 Spring Security + JWT
2. 替换各 Controller 的 `resolveXxxId()` 方法为真实 JWT 解析
3. 去掉 Mock Token 硬编码
4. 在各 `@PostMapping` 方法上添加 `@PreAuthorize` 权限注解

---

## 附录 A: 常用命令速查

```bash
# 后端
mvn spring-boot:run                                      # 启动
mvn clean package -DskipTests                            # 打包
curl http://localhost:8080/api/health                    # 健康检查

# 数据库
mysql -u root -p xituitui -e "SELECT id,name,status FROM technicians;"
mysql -u root -p xituitui -e "SELECT id,order_no,status FROM orders ORDER BY id DESC LIMIT 5;"

# Redis
redis-cli KEYS "lock:*"                                  # 查看锁
redis-cli GET "order:seq:20260717"                       # 查看当日订单序号
redis-cli FLUSHDB                                        # 清空（谨慎）

# 前端
npx vite build                                           # 构建
npx vite build --watch                                   # 监听构建

# Nginx
nginx -t                                                 # 配置校验
nginx -s reload                                          # 热重载
tail -f /var/log/nginx/xituitui_access.log               # 访问日志
```

## 附录 B: 文件清单

| 文件 | 说明 | 行数（约） |
|------|------|------|
| `nginx.conf` | Nginx 完整配置（三域名三后端） | ~270 |
| `SMOKE_TEST.md` | 冒烟测试指南 | ~280 |
| `reset-test-data.sh` | 一键重置脚本 | ~50 |
| `sql/init.sql` | DDL + 注释 | ~130 |
| `pom.xml` | Maven 依赖 | ~80 |
| `application.yml` | Spring Boot 配置 | ~80 |
| 后端 Java 源文件 | 49 个 (.java) | ~5000 |
| 前端 Vue 源文件 | 3× 应用 | ~3000 |
