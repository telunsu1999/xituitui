<template>
  <div class="order-list-page">
    <!-- 顶部栏 -->
    <van-nav-bar title="📋 订单管理" fixed placeholder />

    <div class="page-container">
      <!-- 筛选栏 -->
      <div class="filter-bar">
        <div class="filter-row">
          <van-search
            v-model="filterStatus"
            shape="round"
            placeholder="按状态筛选（如 PAID）"
            @search="handleSearch"
            @clear="handleClearFilter"
            clearable
          >
            <template #left-icon>
              <van-icon name="filter-o" color="#e74c3c" />
            </template>
          </van-search>
        </div>
        <div class="filter-chips">
          <span
            v-for="chip in statusChips"
            :key="chip.value"
            :class="['chip', { active: filterStatus === chip.value }]"
            @click="handleChipClick(chip.value)"
          >
            {{ chip.label }}
          </span>
        </div>
      </div>

      <!-- 加载中 -->
      <van-loading v-if="loading" class="page-loading" type="spinner" size="32" vertical>
        加载中...
      </van-loading>

      <!-- 空状态 -->
      <van-empty v-else-if="orders.length === 0" description="暂无订单数据" />

      <!-- 订单表格（平板/PC 端显示表格） -->
      <div v-else class="table-wrapper">
        <table class="data-table order-table">
          <thead>
            <tr>
              <th>订单号</th>
              <th>服务项目</th>
              <th>用户</th>
              <th>金额</th>
              <th class="col-time">下单时间</th>
              <th>状态</th>
              <th>技师</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="order in orders" :key="order.orderId">
              <td class="mono">{{ order.orderNo?.slice(-8) }}</td>
              <td>{{ order.serviceItemName }}</td>
              <td>{{ order.userNickname }}</td>
              <td class="price">¥{{ order.totalAmount }}</td>
              <td class="col-time">{{ formatTime(order.orderTime) }}</td>
              <td>
                <span :class="['status-tag', 'status-' + order.status]">
                  {{ statusLabel(order.status) }}
                </span>
              </td>
              <td>{{ order.technicianName || '—' }}</td>
              <td>
                <van-button
                  v-if="order.status === 'PAID'"
                  type="primary"
                  size="small"
                  round
                  @click="openDispatchSheet(order)"
                >
                  指派
                </van-button>
                <van-button
                  v-else-if="canCancel(order.status)"
                  type="danger"
                  size="small"
                  round
                  plain
                  @click="openCancelDialog(order)"
                >
                  取消
                </van-button>
                <span v-else class="no-action">—</span>
              </td>
            </tr>
          </tbody>
        </table>

        <!-- 分页 -->
        <div class="pagination" v-if="totalPages > 1">
          <van-button
            size="small"
            plain
            :disabled="currentPage <= 1"
            @click="goToPage(currentPage - 1)"
          >
            上一页
          </van-button>
          <span class="page-info">{{ currentPage }} / {{ totalPages }}（共 {{ total }} 条）</span>
          <van-button
            size="small"
            plain
            :disabled="currentPage >= totalPages"
            @click="goToPage(currentPage + 1)"
          >
            下一页
          </van-button>
        </div>
      </div>
    </div>

    <!-- 派单弹窗 -->
    <van-action-sheet
      v-model:show="showDispatchSheet"
      title="选择技师派单"
      :actions="techActions"
      cancel-text="取消"
      close-on-click-action
      @select="handleDispatchSelect"
    />

    <!-- 取消订单弹窗 -->
    <van-dialog
      v-model:show="showCancelDialog"
      title="确认取消订单"
      show-cancel-button
      confirm-button-text="确认取消"
      confirm-button-color="#e74c3c"
      cancel-button-text="再想想"
      @confirm="handleCancelConfirm"
    >
      <div class="cancel-dialog-body">
        <p>确定要取消订单 <b>{{ cancelTarget?.orderNo }}</b> 吗？</p>
        <van-field
          v-model="cancelReason"
          label="取消原因"
          placeholder="请输入取消原因"
          :border="true"
        />
      </div>
    </van-dialog>
  </div>
</template>

<script setup>
import { ref, computed, reactive, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { showToast, showConfirmDialog } from 'vant'
import request from '@/utils/request'

const route = useRoute()

// ==================== 数据状态 ====================

const loading = ref(true)
const orders = ref([])
const total = ref(0)
const currentPage = ref(1)
const totalPages = ref(1)
const filterStatus = ref('')

// 派单弹窗
const showDispatchSheet = ref(false)
const dispatchingOrder = ref(null)
const onlineTechnicians = ref([])

// 取消订单
const showCancelDialog = ref(false)
const cancelTarget = ref(null)
const cancelReason = ref('')

// ==================== 状态筛选标签 ====================

const statusChips = [
  { label: '全部', value: '' },
  { label: '待支付', value: 'PENDING_PAYMENT' },
  { label: '待派单', value: 'PAID' },
  { label: '已接单', value: 'ACCEPTED' },
  { label: '服务中', value: 'IN_SERVICE' },
  { label: '已完成', value: 'COMPLETED' },
  { label: '已取消', value: 'CANCELLED' }
]

// ==================== 派单选项 ====================

const techActions = computed(() => {
  return onlineTechnicians.value.map(t => ({
    name: `${t.name}  ⭐${t.rating || '—'}`,
    value: t.technicianId,
    technician: t
  }))
})

// ==================== 数据加载 ====================

async function loadOrders() {
  loading.value = true
  try {
    const params = {
      page: currentPage.value,
      size: 20
    }
    if (filterStatus.value) {
      params.status = filterStatus.value
    }

    const res = await request.get('/orders', { params })
    if (res.data && res.data.code === 0) {
      const data = res.data.data
      orders.value = data.list || []
      total.value = data.total || 0
      totalPages.value = data.totalPages || 1
    }
  } catch (e) {
    console.error('加载订单列表失败:', e)
  } finally {
    loading.value = false
  }
}

async function loadOnlineTechnicians() {
  try {
    const res = await request.get('/technicians/online')
    if (res.data && res.data.data) {
      onlineTechnicians.value = res.data.data
    }
  } catch (e) {
    console.error('加载在线技师失败:', e)
  }
}

// ==================== 筛选 ====================

function handleSearch() {
  currentPage.value = 1
  loadOrders()
}

function handleClearFilter() {
  filterStatus.value = ''
  currentPage.value = 1
  loadOrders()
}

function handleChipClick(value) {
  filterStatus.value = value
  currentPage.value = 1
  loadOrders()
}

function goToPage(page) {
  currentPage.value = page
  loadOrders()
  // 滚动到顶部
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

// ==================== 派单 ====================

async function openDispatchSheet(order) {
  dispatchingOrder.value = order
  await loadOnlineTechnicians()

  if (onlineTechnicians.value.length === 0) {
    showToast('暂无可派单的在线技师')
    return
  }

  showDispatchSheet.value = true
}

async function handleDispatchSelect(action) {
  if (!dispatchingOrder.value || !action.value) return

  const orderId = dispatchingOrder.value.orderId
  const techId = action.value
  const techName = action.technician?.name || ''

  try {
    await showConfirmDialog({
      title: '确认派单',
      message: `将订单「${dispatchingOrder.value.serviceItemName}」指派给技师「${techName}」？`,
      confirmButtonText: '确认指派',
      cancelButtonText: '取消',
      confirmButtonColor: '#e74c3c'
    })

    const res = await request.post(`/order/dispatch/${orderId}/${techId}`)
    if (res.data && res.data.code === 0) {
      showToast('派单成功！')
      await loadOrders()
    }
  } catch (e) {
    if (e !== 'cancel') {
      console.error('派单失败:', e)
    }
  }
}

// ==================== 取消订单 ====================

function canCancel(status) {
  return status === 'PAID' || status === 'ACCEPTED' || status === 'IN_SERVICE' || status === 'PENDING_PAYMENT'
}

function openCancelDialog(order) {
  cancelTarget.value = order
  cancelReason.value = ''
  showCancelDialog.value = true
}

async function handleCancelConfirm() {
  const order = cancelTarget.value
  const reason = cancelReason.value.trim() || '门店管理员手动取消'
  if (!order) return

  try {
    const res = await request.post(`/order/cancel/${order.orderId}`, { reason })
    if (res.data?.code === 0) {
      showToast('订单已取消')
      showCancelDialog.value = false
      await loadOrders()
    }
  } catch (e) {
    console.error('取消订单失败:', e)
  }
}

// ==================== 工具函数 ====================

const statusLabelMap = {
  PENDING_PAYMENT: '待支付',
  PAID: '待派单',
  ACCEPTED: '已接单',
  IN_SERVICE: '服务中',
  COMPLETED: '已完成',
  CANCELLED: '已取消',
  REFUNDING: '退款中',
  REFUNDED: '已退款'
}

function statusLabel(status) {
  return statusLabelMap[status] || status
}

function formatTime(dateStr) {
  if (!dateStr) return '—'
  const d = new Date(dateStr)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')} `
    + `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`
}

// ==================== 生命周期 ====================

onMounted(async () => {
  // 如果从 Dashboard 跳转过来，预填状态筛选
  if (route.query.status) {
    filterStatus.value = route.query.status
  }
  await loadOrders()
})
</script>

<style scoped>
.page-loading {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 50vh;
}

/* 筛选栏 */
.filter-bar {
  margin-bottom: 12px;
}

.filter-row {
  margin-bottom: 8px;
}

.filter-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding: 0 4px;
}

.chip {
  display: inline-block;
  padding: 4px 12px;
  border-radius: 20px;
  font-size: 12px;
  color: var(--color-text-secondary);
  background: #fff;
  border: 1px solid var(--color-border);
  cursor: pointer;
  transition: all 0.2s;
}

.chip.active {
  background: var(--color-primary);
  color: #fff;
  border-color: var(--color-primary);
}

/* 表格容器 */
.table-wrapper {
  background: #fff;
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-card);
  overflow: hidden;
}

.order-table {
  width: 100%;
}

.order-table th {
  font-size: 12px;
  white-space: nowrap;
}

.order-table td {
  font-size: 13px;
}

.order-table .mono {
  font-family: 'SF Mono', 'Menlo', 'Monaco', monospace;
  font-size: 11px;
  color: var(--color-text-secondary);
}

.order-table .price {
  font-weight: 600;
  color: var(--color-primary);
  white-space: nowrap;
}

.order-table .col-time {
  white-space: nowrap;
  font-size: 11px;
  color: var(--color-text-secondary);
}

.no-action {
  color: var(--color-text-light);
  font-size: 12px;
}

/* 移动端小屏下表格水平滚动 */
@media (max-width: 600px) {
  .table-wrapper {
    overflow-x: auto;
    -webkit-overflow-scrolling: touch;
  }
  .order-table {
    min-width: 600px;
  }
}

/* 分页 */
.pagination {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 12px;
  padding: 16px;
  border-top: 1px solid var(--color-divider);
}

.page-info {
  font-size: 13px;
  color: var(--color-text-secondary);
}

/* 取消订单弹窗 */
.cancel-dialog-body {
  padding: 16px;
}
.cancel-dialog-body p {
  margin-bottom: 12px; font-size: 14px; color: #323233;
}
</style>
