<template>
  <div class="settlement-page">
    <van-nav-bar title="💰 资金结算" fixed placeholder />

    <div class="page-container">
      <van-loading v-if="loading" class="page-loading" type="spinner" size="32" vertical>
        加载中...
      </van-loading>

      <template v-else>
        <!-- KPI 卡片 -->
        <div class="kpi-row">
          <div class="kpi-card">
            <span class="kpi-value red">¥{{ fmt(overview.totalRevenue) }}</span>
            <span class="kpi-label">总流水</span>
          </div>
          <div class="kpi-card">
            <span class="kpi-value orange">¥{{ fmt(overview.platformShare) }}</span>
            <span class="kpi-label">平台抽佣 (30%)</span>
          </div>
          <div class="kpi-card">
            <span class="kpi-value green">¥{{ fmt(overview.technicianShare) }}</span>
            <span class="kpi-label">技师所得 (70%)</span>
          </div>
        </div>

        <!-- 结算明细 -->
        <div class="section">
          <div class="section-title">📋 结算明细 (已完成订单)</div>
          <van-empty v-if="list.length === 0" description="暂无结算记录" />
          <div v-else class="settle-list">
            <div v-for="item in list" :key="item.orderId" class="settle-item">
              <div class="si-head">
                <span class="si-no mono">{{ item.orderNo }}</span>
                <span class="si-user">{{ item.userNickname }}</span>
                <span class="si-amount">¥{{ fmt(item.totalAmount) }}</span>
              </div>
              <div class="si-body">
                <span>{{ item.serviceItemName }}</span>
                <span class="si-tech">技师: {{ item.technicianName }}</span>
              </div>
              <div class="si-split">
                <span class="split-tech">技师 ¥{{ fmt(item.technicianShare) }}</span>
                <span class="split-platform">平台 ¥{{ fmt(item.platformShare) }}</span>
              </div>
            </div>
          </div>

          <!-- 分页 -->
          <div class="pagination" v-if="totalPages > 1">
            <van-button size="small" plain :disabled="page <= 1" @click="page--; loadData()">上一页</van-button>
            <span class="page-info">{{ page }} / {{ totalPages }}</span>
            <van-button size="small" plain :disabled="page >= totalPages" @click="page++; loadData()">下一页</van-button>
          </div>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import request from '@/utils/request'

const loading = ref(true)
const page = ref(1)
const totalPages = ref(1)
const list = ref([])
const overview = reactive({
  totalRevenue: '0', platformShare: '0', technicianShare: '0'
})

function fmt(v) { return v ? Number(v).toFixed(2) : '0.00' }

async function loadData() {
  loading.value = true
  try {
    const [ovRes, dtRes] = await Promise.all([
      request.get('/settlement/overview'),
      request.get('/settlement/detail', { params: { page: page.value, size: 20 } })
    ])
    if (ovRes.data?.data) Object.assign(overview, ovRes.data.data)
    if (dtRes.data?.data) {
      const d = dtRes.data.data
      list.value = d.list || []
      totalPages.value = d.totalPages || 1
    }
  } catch (e) {
    console.error('加载结算数据失败:', e)
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
.settlement-page { min-height: 100vh; background: #f5f6fa; }
.page-loading { display: flex; justify-content: center; padding-top: 120px; }

.kpi-row {
  display: flex; gap: 10px; margin-bottom: 14px;
}
@media (min-width: 600px) { .kpi-row { gap: 16px; } }

.kpi-card {
  flex: 1; background: #fff; border-radius: 10px;
  padding: 14px; text-align: center; box-shadow: 0 1px 8px rgba(0,0,0,0.04);
}
.kpi-value { font-size: 20px; font-weight: 700; display: block; }
.kpi-value.red { color: #e74c3c; }
.kpi-value.orange { color: #f39c12; }
.kpi-value.green { color: #27ae60; }
.kpi-label { font-size: 11px; color: #969799; margin-top: 4px; display: block; }

.section {
  background: #fff; border-radius: 10px; padding: 16px;
  box-shadow: 0 1px 8px rgba(0,0,0,0.04);
}
.section-title { font-size: 15px; font-weight: 600; margin-bottom: 12px; }

.settle-list { display: flex; flex-direction: column; }
.settle-item {
  padding: 12px 0; border-bottom: 1px solid #f0f0f0;
}
.settle-item:last-child { border-bottom: none; }

.si-head {
  display: flex; align-items: center; gap: 10px; margin-bottom: 4px;
}
.si-no { font-size: 11px; color: #969799; font-family: monospace; }
.si-user { font-size: 13px; color: #323233; flex: 1; }
.si-amount { font-size: 16px; font-weight: 700; color: #e74c3c; }

.si-body {
  font-size: 13px; color: #969799; margin-bottom: 4px;
}
.si-tech { margin-left: 12px; color: #3498db; }

.si-split {
  display: flex; gap: 16px; font-size: 12px;
}
.split-tech { color: #27ae60; }
.split-platform { color: #e67e22; }

.pagination {
  display: flex; justify-content: center; align-items: center;
  gap: 12px; padding-top: 14px;
}
.page-info { font-size: 13px; color: #969799; }
.mono { font-family: 'SF Mono', Menlo, Monaco, monospace; }
</style>
