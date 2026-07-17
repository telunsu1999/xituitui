<template>
  <div class="appeal-page">
    <van-nav-bar title="📋 申诉中心" fixed placeholder />

    <div class="page-container">
      <van-tabs v-model:active="activeTab" color="#e74c3c" title-active-color="#e74c3c" @change="loadList">
        <van-tab title="待处理" :badge="counts.pending || ''" name="PENDING" />
        <van-tab title="已同意" :badge="counts.approved || ''" name="APPROVED" />
        <van-tab title="已驳回" :badge="counts.rejected || ''" name="REJECTED" />
      </van-tabs>

      <van-loading v-if="loading" class="page-loading" type="spinner" size="32" vertical>加载中...</van-loading>

      <van-empty v-else-if="list.length === 0" description="暂无申诉记录" />

      <div v-else class="appeal-list">
        <div v-for="a in list" :key="a.appealId" class="apl-item">
          <div class="apl-head">
            <span :class="['apl-type', a.appealType === 'USER' ? 'type-user' : 'type-tech']">
              {{ a.appealType === 'USER' ? '用户投诉' : '技师申诉' }}
            </span>
            <span :class="['apl-status', 'sts-' + a.status]">{{ labelStatus(a.status) }}</span>
          </div>
          <div class="apl-body">
            <div class="apl-row">
              <span class="apl-label">原因</span>
              <span>{{ a.reasonType }}</span>
            </div>
            <div class="apl-row" v-if="a.detail">
              <span class="apl-label">详情</span>
              <span>{{ a.detail }}</span>
            </div>
            <div class="apl-row" v-if="a.orderNo">
              <span class="apl-label">订单</span>
              <span class="mono">{{ a.orderNo }}</span>
            </div>
            <div class="apl-row" v-if="a.arbitrationResult">
              <span class="apl-label">结果</span>
              <span :class="a.arbitrationResult === 'AGREE' ? 'color-green' : 'color-red'">
                {{ a.arbitrationResult === 'AGREE' ? '同意申诉' : '驳回申诉' }}
              </span>
            </div>
            <div class="apl-row" v-if="a.arbitrationNote">
              <span class="apl-label">备注</span>
              <span class="color-gray">{{ a.arbitrationNote }}</span>
            </div>
          </div>
          <div class="apl-foot">
            <span class="apl-time">{{ fmtTs(a.createdAt) }}</span>
            <van-button v-if="a.status === 'PENDING'" type="primary" size="small" round @click="openArbitrate(a)">门店仲裁</van-button>
          </div>
        </div>
      </div>

      <!-- 分页 -->
      <div class="pagination" v-if="totalPages > 1">
        <van-button size="small" plain :disabled="page <= 1" @click="page--; loadList()">上一页</van-button>
        <span class="page-info">{{ page }} / {{ totalPages }}</span>
        <van-button size="small" plain :disabled="page >= totalPages" @click="page++; loadList()">下一页</van-button>
      </div>
    </div>

    <!-- 仲裁弹窗 -->
    <van-dialog v-model:show="showArb" title="门店仲裁" show-cancel-button confirm-button-text="同意申诉" confirm-button-color="#27ae60" cancel-button-text="驳回申诉" cancel-button-color="#e74c3c" :before-close="handleArbitrate">
      <div class="arb-body">
        <p class="arb-info">申诉人: {{ arbTarget?.appealType === 'USER' ? '用户' : '技师' }} | 原因: {{ arbTarget?.reasonType }}</p>
        <van-field v-model="arbNote" label="处理意见" type="textarea" rows="3" placeholder="请输入您的仲裁意见..." />
      </div>
    </van-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { showToast } from 'vant'
import request from '@/utils/request'

const loading = ref(true)
const activeTab = ref('PENDING')
const list = ref([])
const page = ref(1)
const totalPages = ref(1)
const counts = reactive({ pending: 0, approved: 0, rejected: 0 })

// 仲裁弹窗
const showArb = ref(false)
const arbTarget = ref(null)
const arbNote = ref('')

function labelStatus(s) {
  return { PENDING: '待处理', APPROVED: '已同意', REJECTED: '已驳回' }[s] || s
}
function fmtTs(ts) { return ts ? String(ts).slice(0, 19).replace('T', ' ') : '' }

async function loadList() {
  loading.value = true
  try {
    const res = await request.get('/appeal/list', { params: { status: activeTab.value, page: page.value, size: 20 } })
    if (res.data?.data) {
      const d = res.data.data
      list.value = d.list || []
      totalPages.value = d.totalPages || 1
      counts.pending = d.pendingCount || 0
      counts.approved = d.approvedCount || 0
      counts.rejected = d.rejectedCount || 0
    }
  } catch (e) {
    console.error('加载申诉列表失败:', e)
  } finally {
    loading.value = false
  }
}

function openArbitrate(appeal) {
  arbTarget.value = appeal
  arbNote.value = ''
  showArb.value = true
}

async function handleArbitrate(action) {
  // action === 'confirm' → 同意, action === 'cancel' → 驳回
  const result = action === 'confirm' ? 'AGREE' : 'REJECT'
  const note = arbNote.value || (result === 'AGREE' ? '门店同意该申诉' : '门店驳回该申诉')

  try {
    const res = await request.post(`/appeal/arbitrate/${arbTarget.value.appealId}`, {
      result,
      adminNote: note
    })
    if (res.data?.code === 0) {
      showToast(result === 'AGREE' ? '已同意申诉' : '已驳回申诉')
      showArb.value = false
      loadList()
    }
  } catch (e) {
    console.error('仲裁失败:', e)
    return false  // 阻止弹窗关闭
  }
  return true
}

onMounted(loadList)
</script>

<style scoped>
.appeal-page { min-height: 100vh; background: #f5f6fa; }
.page-loading { display: flex; justify-content: center; padding-top: 120px; }

.appeal-list { padding: 12px 16px; display: flex; flex-direction: column; gap: 10px; }

.apl-item {
  background: #fff; border-radius: 10px; padding: 14px;
  box-shadow: 0 1px 8px rgba(0,0,0,0.04);
}
.apl-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px; }
.apl-type { font-size: 12px; padding: 2px 8px; border-radius: 10px; font-weight: 500; }
.type-tech { background: #e3f2fd; color: #1976d2; }
.type-user { background: #fce4ec; color: #c62828; }

.apl-status { font-size: 12px; padding: 2px 8px; border-radius: 10px; }
.sts-PENDING { background: #fff3e0; color: #e67e22; }
.sts-APPROVED { background: #e8f5e9; color: #27ae60; }
.sts-REJECTED { background: #fce4ec; color: #e74c3c; }

.apl-body { display: flex; flex-direction: column; gap: 4px; margin-bottom: 8px; }
.apl-row { font-size: 13px; display: flex; gap: 8px; }
.apl-label { color: #969799; flex-shrink: 0; }
.color-green { color: #27ae60; font-weight: 600; }
.color-red { color: #e74c3c; font-weight: 600; }
.color-gray { color: #969799; }
.mono { font-family: monospace; font-size: 11px; }

.apl-foot { display: flex; justify-content: space-between; align-items: center; }
.apl-time { font-size: 12px; color: #c8c9cc; }

.pagination { display: flex; justify-content: center; align-items: center; gap: 12px; padding: 16px; }
.page-info { font-size: 13px; color: #969799; }

.arb-body { padding: 16px; }
.arb-info { font-size: 13px; color: #646566; margin-bottom: 12px; }
</style>
