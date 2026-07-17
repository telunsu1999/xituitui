# 喜推推全链路冒烟测试指南

> **测试目标**：验证用户端 → 技师端 → 门店端三端串联的完整业务闭环。

---

## 0. 前置准备

### 0.1 启动后端服务

```bash
cd xituitui
mvn spring-boot:run
# 后端启动在 http://localhost:8080
# 首次启动自动执行 DataSeeder 写入种子数据
```

### 0.2 验证后端健康

```bash
curl http://localhost:8080/api/health
# 预期返回: {"code":0,"message":"服务运行正常","data":{"mysql":"ok","redis":"ok"}}
```

### 0.3 重置测试数据

```bash
# 重置所有技师为在线状态
curl -X POST http://localhost:8080/api/store/technicians/reset-all \
  -H "Authorization: Bearer mock-store-token"
# 预期返回: 已重置 N 位技师为在线状态

# 确认技师状态
curl http://localhost:8080/api/technician/list
# 预期: 王师傅(ID=1)、赵师傅(ID=2) 状态为 ONLINE
```

### 0.4 （可选）启动前端应用

```bash
# 终端1 — 用户端 (http://localhost:5173)
cd frontend && npm run dev

# 终端2 — 技师端 (http://localhost:5174)
cd technician-app && npm run dev

# 终端3 — 门店端 (http://localhost:5175)
cd store-app && npm run dev
```

---

## 步骤 1：门店端后台管理技师

### 1.1 打开门店端数据大盘

浏览器访问 `http://localhost:5175`

预期看到：
- 4 个 KPI 卡片（今日营收、有效订单、在线技师、好评率）
- 在线技师数应显示 2~3 人

### 1.2 查看技师列表

```bash
# API：查看全部技师状态
curl http://localhost:8080/api/store/technicians \
  -H "Authorization: Bearer mock-store-token"

# 返回示例:
# [{"technicianId":1,"name":"王师傅","status":"ONLINE","rating":4.8}, ...]
```

### 1.3 上架/下架技师

```bash
# 将王师傅(ID=1)切换为离线
curl -X POST http://localhost:8080/api/store/technician/toggle/1 \
  -H "Authorization: Bearer mock-store-token"

# 再切换回来（上线）
curl -X POST http://localhost:8080/api/store/technician/toggle/1 \
  -H "Authorization: Bearer mock-store-token"
```

### 1.4 刷新门店数据大盘

在门店管理后台点击下拉刷新，确认"在线技师"数字对应变化。

---

## 步骤 2：用户端浏览、下单并支付

### 2.1 浏览服务列表（UI 方式）

浏览器访问 `http://localhost:5173`

- 首页应展示轮播图、服务分类、技师列表
- 技师列表应显示"在线"标签（绿色）
- 点击任一服务分类进入服务详情页

### 2.2 确认订单页面

- 点击"立即预约"进入确认订单页
- 选择在线技师（列表中仅显示 ONLINE 状态的技师）
- 选择预约时间
- 查看费用明细

### 2.3 创建订单 + 支付（API 方式，推荐用于测试）

> **说明**：用户端 UI 的"立即支付"按钮会一次性完成「创建 → 支付 → 抢单」三步。
> 为了验证技师端手动接单流程，建议使用以下 API 分步操作：

```bash
# Step 2a: 创建订单（仅创建，状态为 PENDING_PAYMENT）
curl -X POST http://localhost:8080/api/order/create \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer mock-token" \
  -d '{
    "userId": 1,
    "serviceItemId": 1,
    "technicianId": 1,
    "scheduledTime": "2026-07-17 15:00:00"
  }'

# 返回示例:
# {"code":0,"message":"下单成功","data":{"orderId":1,"orderNo":"20260717000001",...}}

# Step 2b: 模拟支付（状态变更为 PAID，待接单）
curl -X POST http://localhost:8080/api/order/pay/success/1 \
  -H "Authorization: Bearer mock-token"

# 返回示例:
# {"code":0,"message":"支付成功","data":{"orderId":1,"status":"PAID",...}}
```

> **注意**：请将上面的 `orderId` 替换为 Step 2a 返回的实际值。

### 2.4（可选）使用 UI 快速下单

> 如果使用 UI 下单，OrderConfirm 页面的"立即支付"会自动完成创建+支付+抢单，
> 订单将直接变为 ACCEPTED 状态。这种情况下跳过步骤 3.1（技师已自动接单）。

---

## 步骤 3：技师端接单、到店打卡、服务完成

### 3.1 技师查看待接单列表

```bash
# 技师端查看待接单列表（状态为 PAID 的订单）
curl http://localhost:8080/api/tech/order/pending \
  -H "Authorization: Bearer mock-tech-token"

# 应返回刚才创建的订单
```

或者浏览器访问 `http://localhost:5174` 打开技师工作台：

- 确认顶部显示"在线接单中"（绿色开关）
- "待接单" Tab 应显示刚才支付的订单卡片
- 卡片包含：客户名、服务项目、价格、门店信息

### 3.2 技师接单

**API 方式**：

```bash
curl -X POST http://localhost:8080/api/tech/order/accept/1 \
  -H "Authorization: Bearer mock-tech-token"

# 返回: {"code":0,"message":"接单成功","data":{"status":"ACCEPTED",...}}
```

**UI 方式**：在技师工作台点击"立即接单"按钮 → 确认弹窗 → 接单成功。

> 接单后：
> - 订单状态：PAID → ACCEPTED
> - 技师状态：ONLINE → BUSY
> - 订单卡片从"待接单"移至"进行中" Tab

### 3.3 技师到店打卡

点击"进行中" Tab 中的订单卡片，进入订单操作页。

**API 方式**：

```bash
curl -X POST http://localhost:8080/api/tech/order/arrive/1 \
  -H "Authorization: Bearer mock-tech-token"

# 返回: {"code":0,"message":"打卡成功","data":{"status":"IN_SERVICE",...}}
```

**UI 方式**：在订单操作页点击"📍 打卡到店"按钮 → 确认 → 打卡成功。

> 打卡后：
> - 订单状态：ACCEPTED → IN_SERVICE
> - 页面横幅变为绿色"服务进行中"
> - 显示"✅ 完成服务"按钮

### 3.4 技师完成服务

**API 方式**：

```bash
curl -X POST http://localhost:8080/api/tech/order/complete/1 \
  -H "Authorization: Bearer mock-tech-token"

# 返回: {"code":0,"message":"服务已完成","data":{"status":"COMPLETED",...}}
```

**UI 方式**：在订单操作页点击"✅ 完成服务"按钮 → 确认 → 完成。

> 完成后：
> - 订单状态：IN_SERVICE → COMPLETED
> - 技师状态：BUSY → ONLINE（自动恢复，可以继续接单）
> - 页面显示"订单已完成" + "返回工作台"按钮

---

## 步骤 4：门店端后台验证数据

### 4.1 刷新数据大盘

浏览器访问 `http://localhost:5175`，下拉刷新。

**预期变化**：

| 指标 | 预期值 |
|------|--------|
| 今日营收 | ¥198.00（或对应服务金额） |
| 有效订单 | 1 |
| 在线技师 | 2~3 人（技师已恢复在线） |
| 好评率 | 100%（初始状态） |
| 待派单 | 0 |
| 服务中 | 0 |
| 已完成 | 1 |

### 4.2 验证订单管理列表

切换到"订单管理" Tab 或访问 `http://localhost:5175/#/orders`。

- 订单列表应显示刚才完成的那条订单
- 状态显示"已完成"（紫色标签）
- 技师列显示"王师傅"

### 4.3 API 验证

```bash
# 验证仪表盘数据
curl http://localhost:8080/api/store/dashboard/stats \
  -H "Authorization: Bearer mock-store-token"

# 验证订单列表
curl "http://localhost:8080/api/store/orders?page=1&size=20&status=COMPLETED" \
  -H "Authorization: Bearer mock-store-token"
```

---

## 全链路状态流转总结

```
┌─────────────┐     ┌─────────────┐     ┌──────────────┐     ┌──────────────┐
│  用户下单    │     │  模拟支付    │     │  技师接单     │     │  技师打卡     │
│  (C端H5)    │ ──▶ │  (API/UI)   │ ──▶ │  (技师端H5)  │ ──▶ │  (技师端H5)  │
│             │     │             │     │              │     │              │
│ PENDING_    │     │    PAID     │     │  ACCEPTED    │     │  IN_SERVICE  │
│ PAYMENT     │     │             │     │              │     │              │
└─────────────┘     └─────────────┘     └──────────────┘     └──────────────┘
                                                                      │
                                                                      ▼
┌─────────────┐     ┌──────────────────────────────────────────────────┐
│  门店验证    │     │              技师完成服务                         │
│  (门店端H5) │ ◀── │            (技师端H5)                             │
│             │     │                                                  │
│ 营收 +1     │     │             COMPLETED                             │
│ 已完成 +1   │     │             技师 → ONLINE                         │
└─────────────┘     └──────────────────────────────────────────────────┘
```

---

## 常见问题排查

| 问题 | 可能原因 | 解决方案 |
|------|----------|----------|
| 技师列表为空 | 所有技师都是 BUSY/OFFLINE | 执行 `POST /api/store/technicians/reset-all` |
| 无法接单 | 技师状态不是 ONLINE | 检查技师工作台开关，或执行 reset-all |
| 订单状态不正确 | 订单已被其他人处理 | 重新执行步骤 2a–2b 创建新订单 |
| 待接单列表为空 | 没有 PAID 状态的订单 | 确认步骤 2b 支付成功后订单状态为 PAID |
| 门店仪表盘无数据 | 门店 ID 不匹配 | 检查 DataSeeder 中门店 ID，默认使用 ID=1 |
| CORS 报错 | 前端直接访问 localhost:8080 | 使用 vite proxy 或 Nginx 代理 |

---

## 开发环境一键重置脚本

```bash
#!/bin/bash
# 保存为 reset-test-data.sh

BASE="http://localhost:8080"

echo "=== 重置所有技师为在线 ==="
curl -s -X POST $BASE/api/store/technicians/reset-all \
  -H "Authorization: Bearer mock-store-token" | jq .

echo ""
echo "=== 确认技师状态 ==="
curl -s $BASE/api/technician/list | jq '.data[] | {id: .id, name: .name, status: .status}'

echo ""
echo "重置完成！可以开始测试。"
```

```bash
chmod +x reset-test-data.sh
./reset-test-data.sh
```
