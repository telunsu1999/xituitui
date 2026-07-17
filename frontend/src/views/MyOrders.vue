<template>
  <div class="page">
    <van-nav-bar title="我的订单" left-text="返回" left-arrow @click-left="router.back" fixed placeholder />

    <van-tabs v-model:active="activeTab" sticky color="#00D4FF" title-active-color="#00D4FF" @change="applyFilter" background="transparent">
      <van-tab title="全部" name="" />
      <van-tab :title="'待接单'+badge(counts.PAID)" name="PAID" />
      <van-tab :title="'进行中'+badge(counts.ACTIVE)" name="ACTIVE" />
      <van-tab :title="'已完成'+badge(counts.COMPLETED)" name="COMPLETED" />
    </van-tabs>

    <van-loading v-if="loading" class="loading" type="spinner" size="28" color="#00D4FF" vertical>加载中...</van-loading>
    <van-empty v-else-if="orders.length===0" description="暂无订单" />

    <div v-else class="list">
      <div v-for="o in orders" :key="o.orderId" class="glass-card o-card" @click="router.push({name:'OrderTracking',params:{orderId:o.orderId}})">
        <div class="o-head">
          <span :class="['o-st','st-'+o.status]">{{ st(o.status) }}</span>
          <span class="o-no mono">{{ o.orderNo?.slice(-8) }}</span>
        </div>
        <div class="o-body">
          <div class="o-left">
            <div class="o-svc">{{ o.serviceItemName }}</div>
            <div class="o-tech" v-if="o.technicianName"><van-icon name="manager-o" size="12" color="#8899aa" />{{ o.technicianName }}</div>
            <div class="o-time"><van-icon name="clock-o" size="12" color="#556677" />{{ o.orderTime }}</div>
          </div>
          <span class="o-price neon-pink">¥{{ o.totalAmount }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import request from '@/utils/request'

const router = useRouter()
const loading = ref(true)
const activeTab = ref('')
const orders = ref([])
const allOrders = ref([])
const counts = reactive({ PAID:0, ACTIVE:0, COMPLETED:0 })

async function loadAll(){
  loading.value=true
  try{
    const r=await request.get('/api/user/order/list')
    if(r.data?.code===0){allOrders.value=r.data.data||[];counts.PAID=allOrders.value.filter(o=>o.status==='PAID').length;counts.ACTIVE=allOrders.value.filter(o=>['ACCEPTED','IN_SERVICE','PAID'].includes(o.status)).length;counts.COMPLETED=allOrders.value.filter(o=>o.status==='COMPLETED').length;applyFilter()}
  }catch(e){}
  finally{loading.value=false}
}

function applyFilter(){
  const t=activeTab.value
  if(!t) orders.value=allOrders.value
  else if(t==='ACTIVE') orders.value=allOrders.value.filter(o=>['ACCEPTED','IN_SERVICE','PAID'].includes(o.status))
  else orders.value=allOrders.value.filter(o=>o.status===t)
}

const stMap={PENDING_PAYMENT:'待支付',PAID:'待接单',ACCEPTED:'已接单',IN_SERVICE:'服务中',COMPLETED:'已完成',CANCELLED:'已取消'}
function st(s){return stMap[s]||s}
function badge(n){return n>0?` (${n})`:''}

onMounted(loadAll)
</script>

<style scoped>
.page { min-height: 100vh; }
.loading { display: flex; justify-content: center; padding-top: 120px; }

.list { padding: 12px 14px; display: flex; flex-direction: column; gap: 10px; }
.o-card { padding: 14px; cursor: pointer; transition: transform 0.12s, background 0.2s; }
.o-card:active { transform: scale(0.98); background: rgba(255,255,255,0.08); }

.o-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px; }
.o-st { font-size: 11px; padding: 2px 10px; border-radius: 10px; font-weight: 600; }
.st-PAID { background: rgba(255,215,0,0.12); color: #FFD700; border: 1px solid rgba(255,215,0,0.2); }
.st-ACCEPTED { background: rgba(0,212,255,0.12); color: #00D4FF; border: 1px solid rgba(0,212,255,0.2); }
.st-IN_SERVICE { background: rgba(7,193,96,0.12); color: #07C160; border: 1px solid rgba(7,193,96,0.2); }
.st-COMPLETED { background: rgba(124,58,237,0.12); color: #a78bfa; border: 1px solid rgba(124,58,237,0.2); }
.st-CANCELLED { background: rgba(239,68,68,0.12); color: #f87171; border: 1px solid rgba(239,68,68,0.2); }
.st-PENDING_PAYMENT { background: rgba(148,163,184,0.12); color: #94a3b8; border: 1px solid rgba(148,163,184,0.2); }
.o-no { font-size: 11px; color: #556677; }

.o-body { display: flex; justify-content: space-between; align-items: flex-start; }
.o-left { flex: 1; display: flex; flex-direction: column; gap: 3px; }
.o-svc { font-size: 16px; font-weight: 700; color: #fff; }
.o-tech { font-size: 12px; color: #8899aa; display: flex; align-items: center; gap: 4px; }
.o-time { font-size: 11px; color: #556677; display: flex; align-items: center; gap: 4px; }
.o-price { font-size: 20px; font-weight: 900; flex-shrink: 0; }
.mono { font-family: 'SF Mono', Menlo, monospace; }

.glass-card { background: rgba(255,255,255,0.05); backdrop-filter: blur(12px); -webkit-backdrop-filter: blur(12px); border-radius: 16px; border: 1px solid rgba(255,255,255,0.1); box-shadow: 0 4px 24px rgba(0,0,0,0.2); }
</style>
