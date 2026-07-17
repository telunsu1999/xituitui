<template>
  <div class="wallet-page">
    <van-nav-bar title="💰 我的钱包" left-text="返回" left-arrow @click-left="router.back()" fixed placeholder />

    <div class="page-container">
      <van-loading v-if="loading" class="page-loading" type="spinner" size="32" vertical>加载中...</van-loading>

      <template v-else>
        <!-- 余额卡片 -->
        <div class="balance-card">
          <div class="balance-label">账户余额（元）</div>
          <div class="balance-value">¥{{ wallet.balance }}</div>
          <div class="balance-hint">技师分成比例 70%，平台抽佣 30%</div>
        </div>

        <!-- 提现按钮 (占位) -->
        <div class="withdraw-bar">
          <van-button type="primary" size="large" round block @click="handleWithdraw">
            💸 申请提现
          </van-button>
        </div>

        <!-- 流水 -->
        <div class="section">
          <div class="section-title">📋 最近流水</div>
          <van-empty v-if="transactions.length === 0" description="暂无流水记录" />
          <div v-else class="tx-list">
            <div v-for="(tx, idx) in transactions" :key="idx" class="tx-item">
              <div class="tx-left">
                <span :class="['tx-badge', tx.type === 'INCOME' ? 'badge-in' : 'badge-out']">
                  {{ tx.type === 'INCOME' ? '收入' : '提现' }}
                </span>
                <div class="tx-info">
                  <span class="tx-desc">{{ tx.desc }}</span>
                  <span class="tx-no" v-if="tx.orderNo">{{ tx.orderNo }}</span>
                </div>
              </div>
              <div class="tx-right">
                <span :class="['tx-amount', tx.type === 'INCOME' ? 'color-in' : 'color-out']">
                  {{ tx.type === 'INCOME' ? tx.amount : tx.amount.replace('+', '-') }}
                </span>
                <span class="tx-time">{{ formatTxTime(tx.time) }}</span>
              </div>
            </div>
          </div>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import request from '@/utils/request'

const router = useRouter()
const loading = ref(true)
const wallet = reactive({ balance: '0.00', totalIncome: '0.00' })
const transactions = ref([])

async function loadData() {
  try {
    const [bRes, tRes] = await Promise.all([
      request.get('/wallet/balance'),
      request.get('/wallet/transactions')
    ])
    if (bRes.data?.data) Object.assign(wallet, bRes.data.data)
    if (tRes.data?.data) transactions.value = tRes.data.data
  } catch (e) {
    console.error('加载钱包失败:', e)
  } finally {
    loading.value = false
  }
}

function handleWithdraw() {
  showToast('提现申请已提交，等待财务审核')
}

function formatTxTime(t) {
  if (!t) return ''
  return t.slice(5, 16).replace('T', ' ')
}

onMounted(loadData)
</script>

<style scoped>
.wallet-page { min-height: 100vh; background: #f5f6fa; }
.page-loading { display: flex; justify-content: center; padding-top: 150px; }
.page-container { padding: 16px; }

.balance-card {
  background: linear-gradient(135deg, #e74c3c, #c0392b);
  border-radius: 14px; padding: 28px 24px; color: #fff; text-align: center;
  margin-bottom: 16px;
}
.balance-label { font-size: 13px; opacity: 0.85; }
.balance-value { font-size: 42px; font-weight: 700; margin: 8px 0 4px; }
.balance-hint { font-size: 11px; opacity: 0.65; }

.withdraw-bar { margin-bottom: 20px; }

.section { background: #fff; border-radius: 10px; padding: 16px; box-shadow: 0 1px 8px rgba(0,0,0,0.04); }
.section-title { font-size: 15px; font-weight: 600; margin-bottom: 12px; }

.tx-list { display: flex; flex-direction: column; }
.tx-item { display: flex; justify-content: space-between; align-items: center; padding: 12px 0; border-bottom: 1px solid #f0f0f0; }
.tx-item:last-child { border-bottom: none; }
.tx-left { display: flex; align-items: center; gap: 10px; }
.tx-badge { font-size: 11px; padding: 2px 8px; border-radius: 10px; font-weight: 500; }
.badge-in { background: #e8f5e9; color: #27ae60; }
.badge-out { background: #fce4ec; color: #e74c3c; }
.tx-info { display: flex; flex-direction: column; gap: 2px; }
.tx-desc { font-size: 14px; color: #323233; }
.tx-no { font-size: 11px; color: #c8c9cc; font-family: monospace; }
.tx-right { text-align: right; display: flex; flex-direction: column; gap: 2px; }
.tx-amount { font-size: 16px; font-weight: 700; }
.color-in { color: #27ae60; }
.color-out { color: #e74c3c; }
.tx-time { font-size: 11px; color: #c8c9cc; }
</style>
