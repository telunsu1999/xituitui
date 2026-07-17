<template>
  <div class="page-container">
    <!-- 顶部导航 -->
    <van-nav-bar
      title="订单操作"
      left-text="返回"
      left-arrow
      @click-left="router.back()"
      fixed
      placeholder
    />

    <!-- 加载中 -->
    <van-loading v-if="loading" class="page-loading" type="spinner" size="32" vertical>
      加载中...
    </van-loading>

    <template v-else-if="order">
      <!-- 订单状态横幅 -->
      <div class="status-banner" :class="bannerClass">
        <div class="banner-icon">{{ statusIcon }}</div>
        <div class="banner-text">
          <span class="banner-title">{{ statusTitle }}</span>
          <span class="banner-sub">{{ statusSubtitle }}</span>
        </div>
      </div>

      <!-- 订单信息卡片 -->
      <div class="detail-card">
        <div class="detail-title">📋 订单信息</div>
        <div class="detail-grid">
          <div class="detail-item">
            <span class="detail-label">订单编号</span>
            <span class="detail-value mono">{{ order.orderNo }}</span>
          </div>
          <div class="detail-item">
            <span class="detail-label">客户姓名</span>
            <span class="detail-value">{{ order.customerName }}</span>
          </div>
          <div class="detail-item">
            <span class="detail-label">服务项目</span>
            <span class="detail-value highlight">{{ order.serviceName }}</span>
          </div>
          <div class="detail-item">
            <span class="detail-label">服务金额</span>
            <span class="detail-value price">¥{{ order.price }}</span>
          </div>
          <div class="detail-item">
            <span class="detail-label">服务时长</span>
            <span class="detail-value">{{ order.duration }} 分钟</span>
          </div>
          <div class="detail-item">
            <span class="detail-label">服务门店</span>
            <span class="detail-value">{{ order.storeName }}</span>
          </div>
          <div class="detail-item full-width">
            <span class="detail-label">门店地址</span>
            <span class="detail-value">{{ order.storeAddress || '暂无' }}</span>
          </div>
          <div class="detail-item">
            <span class="detail-label">下单时间</span>
            <span class="detail-value">{{ order.orderTime }}</span>
          </div>
          <div v-if="order.scheduledTime" class="detail-item">
            <span class="detail-label">预约时间</span>
            <span class="detail-value">{{ order.scheduledTime }}</span>
          </div>
        </div>
      </div>

      <!-- 操作按钮区域 -->
      <div class="action-area">
        <!-- 已接单：显示打卡按钮 -->
        <van-button
          v-if="order.status === 'ACCEPTED'"
          type="primary"
          size="large"
          round
          block
          :loading="submitting"
          loading-text="打卡中..."
          @click="handleArrive"
        >
          📍 打卡到店
        </van-button>

        <!-- 服务中：显示完成按钮 -->
        <van-button
          v-if="order.status === 'IN_SERVICE'"
          type="success"
          size="large"
          round
          block
          :loading="submitting"
          loading-text="提交中..."
          @click="handleComplete"
        >
          ✅ 完成服务
        </van-button>

        <!-- 已完成 -->
        <div v-if="order.status === 'COMPLETED'" class="completed-notice">
          <van-icon name="checked" size="48" color="#27ae60" />
          <p>订单已完成</p>
          <van-button plain type="primary" size="small" round @click="router.back()">
            返回工作台
          </van-button>
        </div>

        <!-- 其他状态提示 -->
        <van-notice-bar
          v-if="!canOperate && order.status !== 'COMPLETED'"
          left-icon="info-o"
          mode="closeable"
        >
          当前订单状态为「{{ order.status }}」，暂无可执行的操作
        </van-notice-bar>
      </div>

      <!-- 操作提示 -->
      <div class="tips-card" v-if="canOperate">
        <div class="tips-title">💡 温馨提示</div>
        <div class="tips-content">
          <p v-if="order.status === 'ACCEPTED'">
            请在到达门店后点击"打卡到店"，系统将记录您的到店时间。
          </p>
          <p v-if="order.status === 'IN_SERVICE'">
            服务完成后请点击"完成服务"，订单状态将更新并为您恢复在线接单状态。
          </p>
        </div>
      </div>
    </template>

    <!-- 订单不存在 -->
    <div v-else class="empty-wrap">
      <van-empty description="订单不存在或已失效" />
      <div style="text-align: center; margin-top: 12px;">
        <van-button type="primary" size="small" round @click="router.back()">
          返回工作台
        </van-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { showToast, showConfirmDialog } from 'vant'
import request from '@/utils/request'

const router = useRouter()
const route = useRoute()

// ==================== 数据状态 ====================

const loading = ref(true)
const submitting = ref(false)
const order = ref(null)

// ==================== 计算属性 ====================

const canOperate = computed(() => {
  return order.value && (order.value.status === 'ACCEPTED' || order.value.status === 'IN_SERVICE')
})

const bannerClass = computed(() => {
  const map = {
    ACCEPTED: 'banner-accepted',
    IN_SERVICE: 'banner-in-service',
    COMPLETED: 'banner-completed'
  }
  return map[order.value?.status] || ''
})

const statusIcon = computed(() => {
  const map = {
    ACCEPTED: '🕐',
    IN_SERVICE: '🔧',
    COMPLETED: '✅',
    PAID: '⏳',
    PENDING_PAYMENT: '📝'
  }
  return map[order.value?.status] || '📋'
})

const statusTitle = computed(() => {
  const map = {
    ACCEPTED: '已接单 · 待到达',
    IN_SERVICE: '服务进行中',
    COMPLETED: '服务已完成',
    PAID: '待接单',
    PENDING_PAYMENT: '待支付'
  }
  return map[order.value?.status] || order.value?.status || ''
})

const statusSubtitle = computed(() => {
  const map = {
    ACCEPTED: '请尽快到达门店并打卡',
    IN_SERVICE: '正在为客户提供服务',
    COMPLETED: '感谢您的服务',
    PAID: '等待技师接单'
  }
  return map[order.value?.status] || ''
})

// ==================== 数据加载 ====================

async function loadOrderDetail() {
  const orderId = route.params.orderId
  if (!orderId) {
    loading.value = false
    return
  }

  try {
    const res = await request.get(`/order/${orderId}`)
    if (res.data && res.data.data) {
      order.value = res.data.data
    }
  } catch (e) {
    console.error('加载订单详情失败:', e)
  } finally {
    loading.value = false
  }
}

// ==================== 业务操作 ====================

async function getCurrentPosition() {
  return new Promise((resolve, reject) => {
    if (!navigator.geolocation) {
      reject(new Error('浏览器不支持定位'))
      return
    }
    navigator.geolocation.getCurrentPosition(
      (pos) => resolve({ latitude: pos.coords.latitude, longitude: pos.coords.longitude }),
      (err) => {
        if (err.code === 1) reject(new Error('请允许定位权限才能打卡'))
        else reject(new Error('获取位置失败: ' + err.message))
      },
      { enableHighAccuracy: true, timeout: 10000, maximumAge: 30000 }
    )
  })
}

async function handleArrive() {
  try {
    await showConfirmDialog({
      title: '确认打卡',
      message: '确认您已到达门店？',
      confirmButtonText: '确认打卡',
      cancelButtonText: '取消',
      confirmButtonColor: '#e74c3c'
    })

    submitting.value = true

    // 尝试获取 GPS 位置（定位失败也允许打卡，不阻塞流程）
    const body = {}
    try {
      const geo = await getCurrentPosition()
      body.latitude = geo.latitude
      body.longitude = geo.longitude
    } catch (geoErr) {
      // 定位失败仅记录，不回传坐标，后端测试模式跳过校验
      console.warn('定位失败，降级打卡:', geoErr.message)
    }

    const res = await request.post(`/order/arrive/${order.value.orderId}`, body)
    if (res.data && res.data.code === 0) {
      order.value = res.data.data
      showToast('打卡成功！开始服务')
    }
  } catch (e) {
    if (e !== 'cancel') {
      console.error('打卡失败:', e)
    }
  } finally {
    submitting.value = false
  }
}

async function handleComplete() {
  try {
    await showConfirmDialog({
      title: '确认完成',
      message: '确认服务已完成？完成后您将恢复在线状态，可以继续接单。',
      confirmButtonText: '确认完成',
      cancelButtonText: '取消',
      confirmButtonColor: '#27ae60'
    })

    submitting.value = true
    const res = await request.post(`/order/complete/${order.value.orderId}`)
    if (res.data && res.data.code === 0) {
      order.value = res.data.data
      showToast('服务完成！已恢复在线状态')
      setTimeout(() => { router.back() }, 800)
    }
  } catch (e) {
    if (e !== 'cancel') {
      console.error('完成服务失败:', e)
    }
  } finally {
    submitting.value = false
  }
}

// ==================== 生命周期 ====================

onMounted(() => {
  loadOrderDetail()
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

.empty-wrap {
  padding: 80px 20px;
}

/* 状态横幅 */
.status-banner {
  margin: 16px;
  padding: 20px;
  border-radius: var(--radius-lg);
  display: flex;
  align-items: center;
  gap: 14px;
  color: #fff;
}

.banner-accepted {
  background: linear-gradient(135deg, #3498db, #2980b9);
}

.banner-in-service {
  background: linear-gradient(135deg, #27ae60, #229954);
}

.banner-completed {
  background: linear-gradient(135deg, #8e44ad, #7d3c98);
}

.banner-icon {
  font-size: 40px;
  line-height: 1;
}

.banner-text {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.banner-title {
  font-size: 18px;
  font-weight: 700;
}

.banner-sub {
  font-size: 13px;
  opacity: 0.9;
}

/* 订单详情卡片 */
.detail-card {
  margin: 0 16px 16px;
  background: #fff;
  border-radius: var(--radius-md);
  padding: 16px;
  box-shadow: var(--shadow-card);
}

.detail-title {
  font-size: 15px;
  font-weight: 600;
  margin-bottom: 14px;
  color: var(--color-text);
}

.detail-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px 16px;
}

.detail-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.detail-item.full-width {
  grid-column: 1 / -1;
}

.detail-label {
  font-size: 12px;
  color: var(--color-text-secondary);
}

.detail-value {
  font-size: 14px;
  color: var(--color-text);
  font-weight: 500;
  word-break: break-all;
}

.detail-value.mono {
  font-family: 'SF Mono', 'Menlo', 'Monaco', monospace;
  font-size: 12px;
}

.detail-value.highlight {
  color: var(--color-primary);
  font-weight: 600;
}

.detail-value.price {
  font-size: 18px;
  font-weight: 700;
  color: var(--color-primary);
}

/* 操作按钮区域 */
.action-area {
  margin: 24px 16px;
}

.action-area .van-button {
  height: 50px;
  font-size: 16px;
  font-weight: 600;
}

.completed-notice {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  padding: 24px 0;
}

.completed-notice p {
  font-size: 16px;
  color: var(--color-text-secondary);
}

/* 温馨提示 */
.tips-card {
  margin: 0 16px 24px;
  padding: 14px 16px;
  background: #fff8e1;
  border-radius: var(--radius-md);
  border-left: 3px solid var(--color-warning);
}

.tips-title {
  font-size: 14px;
  font-weight: 600;
  color: #e67e22;
  margin-bottom: 6px;
}

.tips-content {
  font-size: 13px;
  color: #8d6e00;
  line-height: 1.6;
}
</style>
