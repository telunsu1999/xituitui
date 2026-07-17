<template>
  <div class="page-container">
    <!-- 顶部导航 -->
    <van-nav-bar title="🎯 技师工作台" fixed placeholder>
      <template #right>
        <van-icon name="contact-o" size="20" @click="router.push({ name: 'MyProfile' })" style="margin-right:12px" />
        <van-icon name="balance-o" size="20" @click="router.push({ name: 'Wallet' })" style="margin-right:12px" />
        <van-icon name="notes-o" size="20" @click="router.push({ name: 'AppealForm' })" />
      </template>
    </van-nav-bar>

    <!-- 加载中 -->
    <van-loading v-if="loading" class="page-loading" type="spinner" size="32" vertical>
      加载中...
    </van-loading>

    <template v-else>
      <!-- 统计卡片 -->
      <div class="stat-card stats-panel">
        <div class="stats-row">
          <div class="stat-item">
            <span class="stat-value">{{ profile.todayOrderCount }}</span>
            <span class="stat-label">今日接单</span>
          </div>
          <div class="stat-divider" />
          <div class="stat-item">
            <span class="stat-value">¥{{ profile.totalEarnings }}</span>
            <span class="stat-label">累计收益</span>
          </div>
          <div class="stat-divider" />
          <div class="stat-item">
            <span class="stat-value">
              <van-tag :type="statusTagType" size="medium">{{ statusLabel }}</van-tag>
            </span>
            <span class="stat-label">当前状态</span>
          </div>
        </div>
      </div>

      <!-- 状态切换开关 -->
      <div class="status-toggle-card" :class="{ 'is-online': isOnline }">
        <div class="toggle-content">
          <div class="toggle-icon">{{ isOnline ? '🟢' : '🔴' }}</div>
          <div class="toggle-info">
            <span class="toggle-title">{{ isOnline ? '在线接单中' : '已离线' }}</span>
            <span class="toggle-desc">{{ isOnline ? '您可以接收新订单' : '切换在线以接收新订单' }}</span>
          </div>
          <van-switch
            v-model="isOnline"
            :loading="switchingStatus"
            active-color="#27ae60"
            inactive-color="#bdc3c7"
            size="28px"
            @change="handleStatusToggle"
          />
        </div>
      </div>

      <!-- 订单列表 Tab -->
      <van-tabs
        v-model:active="activeTab"
        sticky
        offset-top="auto"
        color="#e74c3c"
        title-active-color="#e74c3c"
        @change="handleTabChange"
      >
        <!-- 待接单 -->
        <van-tab title="待接单" :badge="pendingOrders.length || ''" name="pending">
          <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
            <div v-if="pendingOrders.length === 0" class="empty-wrap">
              <van-empty description="暂无待接订单" />
            </div>
            <div v-else class="order-list">
              <div
                v-for="order in pendingOrders"
                :key="order.orderId"
                class="order-card"
                @click="handleAcceptOrder(order)"
              >
                <div class="card-header">
                  <span class="customer-name">{{ order.customerName }}</span>
                  <span class="status-tag status-pending">待接单</span>
                </div>
                <div class="card-body">
                  <div class="service-row">
                    <span class="service-name">{{ order.serviceName }}</span>
                    <span class="service-price">¥{{ order.price }}</span>
                  </div>
                  <div class="info-row">
                    <van-icon name="location-o" size="14" />
                    <span class="store-addr">{{ order.storeAddress || order.storeName }}</span>
                  </div>
                  <div class="info-row">
                    <van-icon name="clock-o" size="14" />
                    <span>{{ formatRelativeTime(order.orderTime) }}</span>
                    <span v-if="order.scheduledTime" class="scheduled">
                      · 预约 {{ formatTime(order.scheduledTime) }}
                    </span>
                  </div>
                </div>
                <div class="card-footer">
                  <van-button
                    type="primary"
                    size="small"
                    round
                    :disabled="!isOnline"
                    @click.stop="handleAcceptOrder(order)"
                  >
                    {{ isOnline ? '立即接单' : '请先上线' }}
                  </van-button>
                </div>
              </div>
            </div>
          </van-pull-refresh>
        </van-tab>

        <!-- 进行中 -->
        <van-tab title="进行中" :badge="activeOrders.length || ''" name="active">
          <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
            <div v-if="activeOrders.length === 0" class="empty-wrap">
              <van-empty description="暂无进行中订单" />
            </div>
            <div v-else class="order-list">
              <div
                v-for="order in activeOrders"
                :key="order.orderId"
                class="order-card active-order"
                @click="goToOrder(order)"
              >
                <div class="card-header">
                  <span class="customer-name">{{ order.customerName }}</span>
                  <span :class="['status-tag', getActiveStatusClass(order.status)]">
                    {{ getActiveStatusLabel(order.status) }}
                  </span>
                </div>
                <div class="card-body">
                  <div class="service-row">
                    <span class="service-name">{{ order.serviceName }}</span>
                    <span class="service-price">¥{{ order.price }}</span>
                  </div>
                  <div class="info-row">
                    <van-icon name="location-o" size="14" />
                    <span>{{ order.storeAddress || order.storeName }}</span>
                  </div>
                  <div class="info-row">
                    <van-icon name="underway-o" size="14" />
                    <span class="pulse-anim" v-if="order.status === 'IN_SERVICE'">服务中...</span>
                    <span v-else>已接单 · 待到达</span>
                  </div>
                </div>
                <div class="card-footer">
                  <van-icon name="arrow" size="16" color="#999" />
                  <span class="action-hint">点击查看详情</span>
                </div>
              </div>
            </div>
          </van-pull-refresh>
        </van-tab>
      </van-tabs>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, onActivated } from 'vue'
import { useRouter } from 'vue-router'
import { showToast, showConfirmDialog } from 'vant'
import request from '@/utils/request'

const router = useRouter()

// ==================== 数据状态 ====================

const loading = ref(true)
const refreshing = ref(false)
const switchingStatus = ref(false)
const activeTab = ref('pending')

const profile = ref({
  technicianId: 1,
  name: '',
  avatar: '',
  rating: 0,
  status: 'ONLINE',
  todayOrderCount: 0,
  totalEarnings: '0.00'
})

const pendingOrders = ref([])
const activeOrders = ref([])
const prevPendingCount = ref(0)
let refreshTimer = null
let newOrderTimer = null

// ==================== 计算属性 ====================

const isOnline = computed({
  get: () => profile.value.status === 'ONLINE',
  set: (val) => {
    // 由 handleStatusToggle 处理
  }
})

const statusLabel = computed(() => {
  const map = { ONLINE: '在线', BUSY: '忙碌', OFFLINE: '离线' }
  return map[profile.value.status] || profile.value.status
})

const statusTagType = computed(() => {
  const map = { ONLINE: 'success', BUSY: 'warning', OFFLINE: 'default' }
  return map[profile.value.status] || 'default'
})

// ==================== 数据加载 ====================

async function loadProfile() {
  try {
    const res = await request.get('/profile')
    if (res.data && res.data.data) {
      profile.value = res.data.data
    }
  } catch (e) {
    // 错误已在拦截器中处理
    console.error('加载个人资料失败:', e)
  }
}

async function loadPendingOrders() {
  try {
    const res = await request.get('/order/pending')
    if (res.data && res.data.data) {
      const newList = res.data.data
      const newCount = newList.length
      // 检测新单：数量增加且之前已加载过
      if (prevPendingCount.value > 0 && newCount > prevPendingCount.value) {
        const delta = newCount - prevPendingCount.value
        const newOrder = newList[0]
        showToast({
          message: `🔔 有新订单！${newOrder.customerName} · ${newOrder.serviceName} ¥${newOrder.price}`,
          icon: 'success',
          duration: 4000
        })
      }
      pendingOrders.value = newList
      prevPendingCount.value = newCount
    }
  } catch (e) {
    console.error('加载待接单列表失败:', e)
  }
}

async function loadActiveOrders() {
  try {
    const res = await request.get('/order/my')
    if (res.data && res.data.data) {
      activeOrders.value = res.data.data
    }
  } catch (e) {
    console.error('加载进行中订单失败:', e)
  }
}

async function loadAllData() {
  await Promise.all([
    loadProfile(),
    loadPendingOrders(),
    loadActiveOrders()
  ])
}

async function onRefresh() {
  refreshing.value = true
  try {
    await loadAllData()
  } finally {
    refreshing.value = false
  }
}

function handleTabChange(name) {
  activeTab.value = name
}

// ==================== 业务操作 ====================

async function handleStatusToggle(newValue) {
  switchingStatus.value = true
  try {
    const targetStatus = newValue ? 'ONLINE' : 'OFFLINE'
    const res = await request.post('/profile/status', { status: targetStatus })
    if (res.data && res.data.data) {
      profile.value = res.data.data
      showToast(newValue ? '已上线，开始接收订单' : '已离线')
    }
  } catch (e) {
    // 失败时恢复开关状态
    profile.value.status = newValue ? 'OFFLINE' : 'ONLINE'
    console.error('状态切换失败:', e)
  } finally {
    switchingStatus.value = false
  }
}

async function handleAcceptOrder(order) {
  if (!isOnline.value) {
    showToast('请先切换到在线状态')
    return
  }

  try {
    await showConfirmDialog({
      title: '确认接单',
      message: `确认接受「${order.customerName}」的「${order.serviceName}」订单吗？\n金额：¥${order.price}`,
      confirmButtonText: '确认接单',
      cancelButtonText: '再看看',
      confirmButtonColor: '#e74c3c'
    })

    const res = await request.post(`/order/accept/${order.orderId}`)
    if (res.data && res.data.code === 0) {
      showToast('接单成功！')
      await loadAllData()
    }
  } catch (e) {
    if (e !== 'cancel') {
      console.error('接单失败:', e)
    }
  }
}

function goToOrder(order) {
  router.push({ name: 'OrderAction', params: { orderId: order.orderId } })
}

// ==================== 工具函数 ====================

function getActiveStatusClass(status) {
  const map = { ACCEPTED: 'status-accepted', IN_SERVICE: 'status-in-service' }
  return map[status] || ''
}

function getActiveStatusLabel(status) {
  const map = { ACCEPTED: '已接单', IN_SERVICE: '服务中' }
  return map[status] || status
}

function formatTime(dateStr) {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`
}

function formatRelativeTime(dateStr) {
  if (!dateStr) return ''
  const now = Date.now()
  const past = new Date(dateStr).getTime()
  const diffMs = now - past
  const diffMin = Math.floor(diffMs / 60000)

  if (diffMin < 1) return '刚刚'
  if (diffMin < 60) return `${diffMin}分钟前`
  const diffHour = Math.floor(diffMin / 60)
  if (diffHour < 24) return `${diffHour}小时前`
  const diffDay = Math.floor(diffHour / 24)
  return `${diffDay}天前`
}

// ==================== 生命周期 ====================

onMounted(async () => {
  await loadAllData()
  prevPendingCount.value = pendingOrders.value.length
  loading.value = false

  // 每 30 秒刷新全量
  refreshTimer = setInterval(() => {
    loadPendingOrders()
    loadActiveOrders()
  }, 30000)

  // 每 10 秒轮询新单通知
  newOrderTimer = setInterval(() => {
    loadPendingOrders()
  }, 10000)
})

// keep-alive 激活时重新拉数据（从其他页面返回时确保状态最新）
onActivated(() => {
  loadAllData()
})

onUnmounted(() => {
  if (refreshTimer) clearInterval(refreshTimer)
  if (newOrderTimer) clearInterval(newOrderTimer)
})
</script>

<style scoped>
/* 页面加载 */
.page-loading {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 60vh;
}

/* 统计面板 */
.stats-panel {
  background: linear-gradient(135deg, #e74c3c, #c0392b);
  color: #fff;
}

.stats-row {
  display: flex;
  align-items: center;
  justify-content: space-around;
}

.stat-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}

.stat-value {
  font-size: 22px;
  font-weight: 700;
}

.stat-label {
  font-size: 12px;
  opacity: 0.85;
}

.stat-divider {
  width: 1px;
  height: 36px;
  background: rgba(255, 255, 255, 0.3);
}

/* 状态切换卡片 */
.status-toggle-card {
  margin: 12px 16px;
  padding: 16px 20px;
  background: #fff;
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-card);
  border: 2px solid transparent;
  transition: border-color 0.3s, box-shadow 0.3s;
}

.status-toggle-card.is-online {
  border-color: #27ae60;
  box-shadow: 0 2px 16px rgba(39, 174, 96, 0.15);
}

.toggle-content {
  display: flex;
  align-items: center;
  gap: 14px;
}

.toggle-icon {
  font-size: 36px;
  line-height: 1;
}

.toggle-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.toggle-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text);
}

.toggle-desc {
  font-size: 12px;
  color: var(--color-text-secondary);
}

/* 订单列表 */
.empty-wrap {
  padding: 60px 0;
}

.order-list {
  padding: 8px 16px 20px;
}

.order-card {
  background: #fff;
  border-radius: var(--radius-md);
  padding: 14px 16px;
  margin-bottom: 12px;
  box-shadow: var(--shadow-card);
  cursor: pointer;
  transition: transform 0.15s;
}

.order-card:active {
  transform: scale(0.98);
}

.order-card.active-order {
  border-left: 3px solid var(--color-primary);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.customer-name {
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text);
}

.card-body {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin-bottom: 10px;
}

.service-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.service-name {
  font-size: 14px;
  color: var(--color-text);
}

.service-price {
  font-size: 16px;
  font-weight: 700;
  color: var(--color-primary);
}

.info-row {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: var(--color-text-secondary);
}

.store-addr {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 260px;
}

.scheduled {
  color: var(--color-info);
}

.card-footer {
  display: flex;
  justify-content: flex-end;
  align-items: center;
  gap: 6px;
  padding-top: 8px;
  border-top: 1px solid var(--color-divider);
}

.action-hint {
  font-size: 12px;
  color: var(--color-text-light);
}
</style>
