<template>
  <div class="tech-page">
    <van-nav-bar title="👨‍🔧 技师管理" fixed placeholder />

    <div class="page-container">
      <!-- 搜索 + 添加技师 -->
      <div class="search-row">
        <div class="search-box">
          <van-search v-model="keyword" shape="round" placeholder="搜索技师姓名" show-action @search="loadList" @clear="loadList">
            <template #action><div @click="loadList">搜索</div></template>
          </van-search>
        </div>
        <van-button class="add-tech-btn" type="danger" round size="small" icon="plus" @click="goInvite">
          添加技师
        </van-button>
      </div>

      <van-loading v-if="loading" class="page-loading" type="spinner" size="32" vertical>加载中...</van-loading>

      <template v-else>
        <div class="stats-bar">
          <span>共 {{ list.length }} 人</span>
          <span>在线 {{ countBy('ONLINE') }} · 忙碌 {{ countBy('BUSY') }} · 休息 {{ countBy('OFF_DUTY') + countBy('OFFLINE') }}</span>
        </div>

        <van-empty v-if="list.length === 0" description="暂无技师" />

        <div v-else class="tech-list">
          <div v-for="t in list" :key="t.technicianId" :class="['tech-item', colorClass(t.status)]">
            <img :src="t.avatar || 'https://picsum.photos/seed/tech/100/100'" class="t-avatar" alt="" />
            <div class="t-body">
              <div class="t-name">
                {{ t.name }}
                <span :class="['dot', 'dot-' + t.status]"></span>
                <van-tag :type="tagType(t.status)" size="mini">{{ labelStatus(t.status) }}</van-tag>
              </div>
              <div class="t-meta">
                <span>{{ t.phone }}</span>
                <span class="t-divider">|</span>
                <span>本月 {{ t.monthlyOrderCount || 0 }} 单 · ¥{{ formatMoney(t.monthlyIncome) }}</span>
              </div>
              <div class="t-meta">
                <span>⭐ {{ t.rating }}</span>
                <span class="t-divider">|</span>
                <span>入店 {{ t.joinDate }}</span>
              </div>
            </div>
            <div class="t-actions">
              <van-button size="mini" type="primary" plain round @click="openStatusSheet(t)">编辑状态</van-button>
              <van-button size="mini" plain round @click="goDetail(t)" style="margin-top:6px">查看详情</van-button>
              <van-button size="mini" type="warning" plain round @click="handleSettle(t)" style="margin-top:6px">薪资结算</van-button>
            </div>
          </div>
        </div>
      </template>
    </div>

    <!-- 状态编辑 ActionSheet -->
    <van-action-sheet v-model:show="showSheet" title="调整技师状态" :actions="statusActions" cancel-text="取消" @select="onStatusSelect" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { showToast, showConfirmDialog } from 'vant'
import request from '@/utils/request'

const router = useRouter()

const loading = ref(true)
const list = ref([])
const keyword = ref('')
const showSheet = ref(false)
const editTarget = ref(null)

const statusActions = [
  { name: '🟢 设为在线', value: 'ONLINE' },
  { name: '🔴 设为休息', value: 'OFF_DUTY' },
  { name: '⚫ 设为离职', value: 'RESIGNED' },
  { name: '⚪ 设为离线', value: 'OFFLINE' }
]

function countBy(s) { return list.value.filter(t => t.status === s).length }

function labelStatus(s) {
  return { ONLINE: '在线', BUSY: '忙碌', OFFLINE: '离线', OFF_DUTY: '休息', RESIGNED: '离职' }[s] || s
}
function tagType(s) {
  return { ONLINE: 'success', BUSY: 'warning', OFF_DUTY: 'danger', RESIGNED: 'default', OFFLINE: 'default' }[s] || 'default'
}
function colorClass(s) {
  return 'card-' + (s || 'OFFLINE')
}

function formatMoney(v) { return v ? Number(v).toFixed(2) : '0.00' }

async function loadList() {
  loading.value = true
  try {
    const params = keyword.value ? { keyword: keyword.value } : {}
    const res = await request.get('/technician/list', { params })
    if (res.data?.data) list.value = res.data.data
  } catch (e) {
    console.error('加载失败:', e)
  } finally {
    loading.value = false
  }
}

function goDetail(tech) {
  router.push({ name: 'TechnicianProfile', params: { id: tech.technicianId } })
}

function openStatusSheet(tech) {
  editTarget.value = tech
  showSheet.value = true
}

async function onStatusSelect(action) {
  const tech = editTarget.value
  if (!tech || !action.value) return

  try {
    await showConfirmDialog({
      title: '确认',
      message: `将「${tech.name}」状态改为「${action.name.slice(2)}」？`,
      confirmButtonText: '确认',
      confirmButtonColor: '#e74c3c'
    })
    const res = await request.post('/technician/status', {
      technicianId: tech.technicianId,
      status: action.value
    })
    if (res.data?.code === 0) {
      showToast('状态已更新')
      loadList()
    }
  } catch (e) {
    if (e !== 'cancel') console.error('切换失败:', e)
  }
  showSheet.value = false
}

async function handleSettle(tech) {
  try {
    await showConfirmDialog({
      title: '月度薪资结算',
      message: `确认结算「${tech.name}」本月薪资？\n本月完成 ${tech.monthlyOrderCount || 0} 单\n应发: ¥${formatMoney(tech.monthlyIncome)}`,
      confirmButtonText: '确认结算',
      confirmButtonColor: '#e74c3c'
    })
    const res = await request.post('/technician/salary/settle', { technicianId: tech.technicianId })
    if (res.data?.code === 0) {
      showToast({ message: res.data.message || '薪资已结算，等待财务打款', duration: 3000 })
    }
  } catch (e) {
    if (e !== 'cancel') console.error('结算失败:', e)
  }
}

function goInvite() {
  router.push({ name: 'TechnicianInvite' })
}

onMounted(loadList)
</script>

<style scoped>
.tech-page { min-height: 100vh; background: #f5f6fa; }
.page-loading { display: flex; justify-content: center; padding-top: 120px; }

.search-row {
  display: flex;
  align-items: center;
  gap: 8px;
  padding-right: 16px;
}

.search-box {
  flex: 1;
  min-width: 0;
}

.add-tech-btn {
  flex-shrink: 0;
  white-space: nowrap;
}

.stats-bar {
  display: flex; justify-content: space-between;
  padding: 10px 0; font-size: 13px; color: #969799;
}

.tech-list { display: flex; flex-direction: column; gap: 10px; }

.tech-item {
  display: flex; align-items: center; gap: 12px;
  background: #fff; border-radius: 10px; padding: 14px 16px;
  box-shadow: 0 1px 8px rgba(0,0,0,0.04);
  border-left: 4px solid transparent;
}
.card-ONLINE   { border-left-color: #27ae60; }
.card-BUSY     { border-left-color: #f39c12; }
.card-OFF_DUTY { border-left-color: #e74c3c; }
.card-RESIGNED { border-left-color: #bdc3c7; }
.card-OFFLINE  { border-left-color: #bdc3c7; }

.t-avatar { width: 48px; height: 48px; border-radius: 50%; object-fit: cover; flex-shrink: 0; }
.t-body { flex: 1; min-width: 0; }
.t-name { font-size: 16px; font-weight: 600; display: flex; align-items: center; gap: 6px; }

.dot {
  width: 8px; height: 8px; border-radius: 50%; display: inline-block; flex-shrink: 0;
}
.dot-ONLINE   { background: #27ae60; }
.dot-BUSY     { background: #f39c12; }
.dot-OFF_DUTY { background: #e74c3c; }
.dot-RESIGNED { background: #95a5a6; }
.dot-OFFLINE  { background: #bdc3c7; }

.t-meta { font-size: 12px; color: #969799; margin-top: 2px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.t-divider { margin: 0 6px; color: #e0e0e0; }

.t-actions {
  flex-shrink: 0; display: flex; flex-direction: column; align-items: center; gap: 0;
}
</style>
