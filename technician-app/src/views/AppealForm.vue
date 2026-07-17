<template>
  <div class="appeal-page">
    <van-nav-bar title="📝 申诉中心" left-text="返回" left-arrow @click-left="router.back()" fixed placeholder />

    <div class="page-container">
      <van-tabs v-model:active="tab" color="#e74c3c" title-active-color="#e74c3c">
        <!-- 提交申诉 -->
        <van-tab title="提交申诉">
          <div class="form-card">
            <van-field v-model="form.orderNo" label="订单编号" placeholder="选填（输入订单号）" clearable />

            <van-field
              v-model="form.reasonLabel"
              is-link
              readonly
              label="申诉原因"
              placeholder="请选择"
              @click="showReasonPicker = true"
            />

            <van-field
              v-model="form.detail"
              label="详细说明"
              type="textarea"
              rows="3"
              placeholder="请描述申诉原因..."
            />

            <van-button
              type="primary"
              size="large"
              round
              block
              :loading="submitting"
              @click="handleSubmit"
              style="margin-top:20px"
            >
              提交申诉
            </van-button>
          </div>
        </van-tab>

        <!-- 我的申诉 -->
        <van-tab title="我的申诉">
          <div v-if="appealLoading" class="tab-loading">
            <van-loading size="24" type="spinner" />
          </div>
          <van-empty v-else-if="appeals.length === 0" description="暂无申诉记录" />
          <div v-else class="appeal-list">
            <div v-for="a in appeals" :key="a.appealId" class="appeal-item">
              <div class="ai-head">
                <span :class="['ai-status', 'sts-' + a.status]">{{ statusLabel(a.status) }}</span>
                <span class="ai-time">{{ fmtTs(a.createdAt) }}</span>
              </div>
              <div class="ai-body">
                <span>原因: {{ a.reasonType }}</span>
                <span v-if="a.orderNo" class="ai-order">订单: {{ a.orderNo }}</span>
              </div>
              <div class="ai-detail" v-if="a.detail">{{ a.detail }}</div>
            </div>
          </div>
        </van-tab>
      </van-tabs>
    </div>

    <!-- 原因选择 Popup -->
    <van-popup v-model:show="showReasonPicker" position="bottom" round>
      <van-picker
        :columns="reasonOptions"
        @confirm="onReasonConfirm"
        @cancel="showReasonPicker = false"
      />
    </van-popup>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import request from '@/utils/request'

const router = useRouter()

const tab = ref(0)
const submitting = ref(false)
const appealLoading = ref(false)
const showReasonPicker = ref(false)
const appeals = ref([])

const form = reactive({
  orderNo: '',
  reasonLabel: '用户没在线',
  reasonType: '用户没在线',
  detail: ''
})

const reasonOptions = [
  '用户没在线',
  '用户无理取闹',
  '系统误判',
  '服务已正常完成',
  '差评与事实不符',
  '其他'
]

function onReasonConfirm({ selectedOptions }) {
  if (selectedOptions && selectedOptions.length > 0) {
    const opt = selectedOptions[0]
    // Vant 4 返回 { text, value } 或直接是字符串
    const label = typeof opt === 'string' ? opt : (opt.text || opt.value || '')
    form.reasonLabel = label
    form.reasonType = label
  }
  showReasonPicker.value = false
}

async function handleSubmit() {
  if (!form.reasonType) {
    showToast('请选择申诉原因')
    return
  }
  submitting.value = true
  try {
    // 构建请求体：仅当 orderNo 非空时才传 orderId
    const body = {
      reasonType: form.reasonType,
      detail: form.detail,
      evidenceImages: '[]'
    }
    const trimmedNo = (form.orderNo || '').trim()
    if (trimmedNo) {
      body.orderNo = trimmedNo
    }
    const res = await request.post('/appeal/submit', body)
    if (res.data && res.data.code === 0) {
      showToast('申诉已提交，等待审核')
      // 重置表单
      form.detail = ''
      form.orderNo = ''
      form.reasonLabel = '用户没在线'
      form.reasonType = '用户没在线'
      // 切换到"我的申诉" tab
      tab.value = 1
      loadAppeals()
    }
  } catch (e) {
    console.error('提交申诉失败:', e)
  } finally {
    submitting.value = false
  }
}

async function loadAppeals() {
  appealLoading.value = true
  try {
    const res = await request.get('/appeal/list')
    if (res.data && res.data.data) {
      appeals.value = res.data.data
    }
  } catch (e) {
    console.error('加载申诉列表失败:', e)
  } finally {
    appealLoading.value = false
  }
}

function statusLabel(s) {
  return { PENDING: '审核中', APPROVED: '已通过', REJECTED: '已驳回' }[s] || s
}

function fmtTs(ts) {
  if (!ts) return ''
  return ts.slice(0, 19).replace('T', ' ')
}

onMounted(() => {
  loadAppeals()
})
</script>

<style scoped>
.appeal-page {
  min-height: 100vh;
  background: #f5f6fa;
}

.page-container {
  padding: 0;
}

.form-card {
  padding: 16px;
}

.tab-loading {
  display: flex;
  justify-content: center;
  padding: 60px 0;
}

.appeal-list {
  padding: 12px 16px;
}

.appeal-item {
  background: #fff;
  border-radius: 10px;
  padding: 14px;
  margin-bottom: 10px;
  box-shadow: 0 1px 6px rgba(0,0,0,0.04);
}

.ai-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}

.ai-status {
  font-size: 12px;
  padding: 2px 8px;
  border-radius: 10px;
}

.sts-PENDING {
  background: #fff3e0;
  color: #e67e22;
}

.sts-APPROVED {
  background: #e8f5e9;
  color: #27ae60;
}

.sts-REJECTED {
  background: #fce4ec;
  color: #e74c3c;
}

.ai-time {
  font-size: 12px;
  color: #c8c9cc;
}

.ai-body {
  font-size: 13px;
  color: #646566;
  display: flex;
  gap: 16px;
}

.ai-order {
  color: #3498db;
  font-family: monospace;
  font-size: 11px;
}

.ai-detail {
  font-size: 13px;
  color: #969799;
  margin-top: 4px;
}
</style>
