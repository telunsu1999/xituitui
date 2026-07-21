<template>
  <div class="dashboard">
    <!-- 顶部栏 -->
    <van-nav-bar title="📊 经营数据大盘" fixed placeholder>
      <template #right>
        <van-icon name="setting-o" size="20" @click="showLogoutSheet = true" />
      </template>
    </van-nav-bar>

    <div class="page-container">
      <!-- 加载中 -->
      <van-loading v-if="loading" class="page-loading" type="spinner" size="32" vertical>
        加载中...
      </van-loading>

      <template v-else>
        <!-- KPI 卡片 -->
        <div class="kpi-grid">
          <div class="kpi-card kpi-revenue">
            <div class="kpi-icon">💰</div>
            <div class="kpi-body">
              <span class="kpi-value">¥{{ formatMoney(stats.todayRevenue) }}</span>
              <span class="kpi-label">今日营收</span>
            </div>
          </div>
          <div class="kpi-card kpi-orders">
            <div class="kpi-icon">📋</div>
            <div class="kpi-body">
              <span class="kpi-value">{{ stats.todayOrderCount }}</span>
              <span class="kpi-label">有效订单</span>
            </div>
          </div>
          <div class="kpi-card kpi-tech">
            <div class="kpi-icon">👨‍🔧</div>
            <div class="kpi-body">
              <span class="kpi-value">{{ stats.onlineTechnicianCount }}<span class="unit"> 人</span></span>
              <span class="kpi-label">在线技师</span>
            </div>
          </div>
          <div class="kpi-card kpi-rating">
            <div class="kpi-icon">⭐</div>
            <div class="kpi-body">
              <span class="kpi-value">{{ stats.goodRatingRate }}</span>
              <span class="kpi-label">好评率</span>
            </div>
          </div>
        </div>

        <!-- 近7天订单数表格（为后期图表埋点） -->
        <div class="section">
          <div class="section-header">
            <span class="section-title">📅 近 7 天订单统计</span>
            <span class="section-hint">为图表组件埋点，当前以表格呈现</span>
          </div>
          <div class="chart-placeholder">
            <table class="week-table">
              <thead>
                <tr>
                  <th>日期</th>
                  <th>订单数</th>
                  <th>完成率</th>
                  <th>营收</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="row in weekData" :key="row.date">
                  <td>{{ row.date }}</td>
                  <td>{{ row.count }}</td>
                  <td>
                    <span class="rate-bar" :style="{ width: row.completionRate }"></span>
                    {{ row.completionRate }}
                  </td>
                  <td>¥{{ row.revenue.toFixed(2) }}</td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>

        <!-- 今日订单状态分布 -->
        <div class="section">
          <div class="section-header">
            <span class="section-title">📌 今日订单状态分布</span>
          </div>
          <div class="status-dist-grid">
            <div class="status-card status-pending-dispatch" @click="goToOrders('PAID')">
              <span class="status-count">{{ stats.pendingDispatchCount }}</span>
              <span class="status-name">待派单</span>
              <van-icon name="arrow" size="14" />
            </div>
            <div class="status-card status-servicing" @click="goToOrders('IN_SERVICE')">
              <span class="status-count">{{ stats.inServiceCount }}</span>
              <span class="status-name">服务中</span>
              <van-icon name="arrow" size="14" />
            </div>
            <div class="status-card status-done" @click="goToOrders('COMPLETED')">
              <span class="status-count">{{ stats.completedCount }}</span>
              <span class="status-name">已完成</span>
              <van-icon name="arrow" size="14" />
            </div>
          </div>
        </div>
      </template>
    </div>

    <!-- 退出菜单 -->
    <van-action-sheet v-model:show="showLogoutSheet" :actions="logoutActions" cancel-text="取消" @select="onLogoutSelect" />
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { showConfirmDialog, showToast } from 'vant'
import axios from 'axios'
import request from '@/utils/request'

const router = useRouter()

// ==================== 数据状态 ====================

const loading = ref(true)

const stats = reactive({
  todayRevenue: '0.00',
  todayOrderCount: 0,
  onlineTechnicianCount: 0,
  goodRatingRate: '100%',
  pendingDispatchCount: 0,
  inServiceCount: 0,
  completedCount: 0
})

const weekData = ref([])

// ==================== 数据加载 ====================

async function loadDashboard() {
  try {
    const res = await request.get('/dashboard/stats')
    if (res.data && res.data.code === 0) {
      const data = res.data.data
      Object.assign(stats, data)
    }
  } catch (e) {
    console.error('加载仪表盘数据失败:', e)
  }
}

function generateWeekData() {
  // 生成近 7 天模拟数据（为后期图表组件埋点）
  const today = new Date()
  const data = []
  for (let i = 6; i >= 0; i--) {
    const d = new Date(today)
    d.setDate(d.getDate() - i)
    const dateStr = `${d.getMonth() + 1}/${d.getDate()}`
    // 模拟数据，实际应通过后端 API 获取
    const count = Math.floor(Math.random() * 20) + 5
    const completedCount = Math.floor(count * (0.6 + Math.random() * 0.4))
    data.push({
      date: dateStr,
      count,
      completionRate: Math.round((completedCount / count) * 100) + '%',
      revenue: count * (128 + Math.floor(Math.random() * 70))
    })
  }
  weekData.value = data
}

// ==================== 导航 ====================

function goToOrders(status) {
  router.push({ path: '/orders', query: { status } })
}

// ==================== 工具函数 ====================

function formatMoney(value) {
  if (value === null || value === undefined) return '0.00'
  return Number(value).toFixed(2)
}

// ==================== 生命周期 ====================

onMounted(async () => {
  await loadDashboard()
  generateWeekData()
  loading.value = false
})

// ==================== 退出登录 ====================

const showLogoutSheet = ref(false)
const logoutActions = [{ name: '修改密码' }, { name: '退出登录', color: '#e74c3c' }]

function onLogoutSelect(action) {
  if (action.name === '退出登录') {
    showConfirmDialog({
      title: '确认退出',
      message: '确定要退出登录吗？'
    }).then(() => doLogout()).catch(() => {})
  } else if (action.name === '修改密码') {
    router.push({ name: 'ChangePassword' })
  }
}

async function doLogout() {
  try {
    const token = localStorage.getItem('token')
    if (token) {
      await axios.post('/api/auth/logout', {}, { headers: { Authorization: `Bearer ${token}` } })
    }
  } catch {}
  localStorage.clear()
  router.replace('/login')
  showToast('已退出登录')
}
</script>

<style scoped>
.page-loading {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 50vh;
}

/* KPI 卡片网格 */
.kpi-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
  margin-bottom: 16px;
}

@media (min-width: 600px) {
  .kpi-grid {
    grid-template-columns: repeat(4, 1fr);
  }
}

.kpi-card {
  background: #fff;
  border-radius: var(--radius-md);
  padding: 14px;
  box-shadow: var(--shadow-card);
  display: flex;
  align-items: center;
  gap: 10px;
  position: relative;
  overflow: hidden;
}

.kpi-card::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  width: 3px;
  height: 100%;
  border-radius: 3px 0 0 3px;
}

.kpi-revenue::before { background: #e74c3c; }
.kpi-orders::before { background: #3498db; }
.kpi-tech::before { background: #27ae60; }
.kpi-rating::before { background: #f39c12; }

.kpi-icon {
  font-size: 28px;
  line-height: 1;
}

.kpi-body {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.kpi-value {
  font-size: 20px;
  font-weight: 700;
  color: var(--color-text);
  line-height: 1.2;
}

.kpi-value .unit {
  font-size: 12px;
  font-weight: 400;
  color: var(--color-text-secondary);
}

.kpi-label {
  font-size: 12px;
  color: var(--color-text-secondary);
}

/* 区块 */
.section {
  background: #fff;
  border-radius: var(--radius-md);
  margin-bottom: 14px;
  box-shadow: var(--shadow-card);
  overflow: hidden;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 14px 16px;
  border-bottom: 1px solid var(--color-divider);
}

.section-title {
  font-size: 15px;
  font-weight: 600;
}

.section-hint {
  font-size: 11px;
  color: var(--color-text-light);
}

.chart-placeholder {
  padding: 8px 0;
}

/* 近7天表格 */
.week-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 13px;
}

.week-table th {
  background: #fafbfc;
  color: var(--color-text-secondary);
  font-weight: 500;
  padding: 10px 16px;
  text-align: left;
  font-size: 12px;
}

.week-table td {
  padding: 10px 16px;
  border-bottom: 1px solid var(--color-divider);
  color: var(--color-text);
}

.rate-bar {
  display: inline-block;
  height: 4px;
  background: var(--color-success);
  border-radius: 2px;
  margin-right: 6px;
  vertical-align: middle;
  min-width: 20px;
}

/* 状态分布卡片 */
.status-dist-grid {
  display: flex;
  padding: 12px 16px 16px;
  gap: 10px;
}

@media (min-width: 600px) {
  .status-dist-grid {
    justify-content: space-around;
  }
}

.status-card {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  padding: 14px 8px;
  border-radius: var(--radius-sm);
  cursor: pointer;
  position: relative;
  transition: transform 0.15s;
}

.status-card:active {
  transform: scale(0.96);
}

.status-card .van-icon {
  position: absolute;
  top: 8px;
  right: 8px;
  color: rgba(255, 255, 255, 0.6);
}

.status-pending-dispatch { background: linear-gradient(135deg, #fff3e0, #ffe0b2); }
.status-servicing { background: linear-gradient(135deg, #e8f5e9, #c8e6c9); }
.status-done { background: linear-gradient(135deg, #f3e5f5, #e1bee7); }

.status-count {
  font-size: 28px;
  font-weight: 700;
}

.status-pending-dispatch .status-count { color: #e67e22; }
.status-servicing .status-count { color: #388e3c; }
.status-done .status-count { color: #7b1fa2; }

.status-name {
  font-size: 13px;
  font-weight: 500;
  color: var(--color-text-secondary);
}
</style>
