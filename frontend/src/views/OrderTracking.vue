<template>
  <div class="page">
    <van-nav-bar title="订单追踪" left-text="返回" left-arrow @click-left="router.back" fixed placeholder />

    <van-loading v-if="loading" class="loading" type="spinner" size="28" color="#00D4FF" vertical>加载中...</van-loading>

    <template v-else-if="order">
      <!-- 状态横幅 -->
      <div :class="['banner', bnClass]">
        <div class="bn-icon">{{ stIcon }}</div>
        <div class="bn-body"><span class="bn-title">{{ stTitle }}</span><span class="bn-sub">{{ stSub }}</span></div>
      </div>

      <!-- 发光 Steps -->
      <div class="glass-card steps-card">
        <van-steps :active="stepActive" active-color="#00D4FF" inactive-icon="arrow" active-icon="success">
          <van-step>
            <template #active-icon><span class="step-dot active"></span></template>
            <template #inactive-icon><span class="step-dot"></span></template>
            已下单
          </van-step>
          <van-step>
            <template #active-icon><span class="step-dot active"></span></template>
            <template #inactive-icon><span class="step-dot"></span></template>
            已支付
          </van-step>
          <van-step>
            <template #active-icon><span class="step-dot pulse"></span></template>
            <template #inactive-icon><span class="step-dot"></span></template>
            等待接单
          </van-step>
          <van-step>
            <template #active-icon><span class="step-dot active"></span></template>
            <template #inactive-icon><span class="step-dot"></span></template>
            技师接单
          </van-step>
          <van-step>
            <template #active-icon><span class="step-dot active"></span></template>
            <template #inactive-icon><span class="step-dot"></span></template>
            服务中
          </van-step>
          <van-step>
            <template #active-icon><span class="step-dot done"></span></template>
            <template #inactive-icon><span class="step-dot"></span></template>
            已完成
          </van-step>
        </van-steps>
      </div>

      <!-- 技师卡片 -->
      <div v-if="order.technicianName" class="glass-card tech-card">
        <div class="card-title">👨‍🔧 为您服务的技师</div>
        <div class="t-row">
          <img :src="order.technicianAvatar||avatarUrl(order.technicianName)" class="t-av" alt="" />
          <div class="t-info">
            <span class="t-name">{{ order.technicianName }}</span>
            <span class="t-sub neon-gold">⭐{{ order.technicianRating||'—' }} · {{ order.distance||'即将到达' }}</span>
          </div>
          <span v-if="order.status==='ACCEPTED'" class="tag-go pulse">赶往中</span>
          <span v-else-if="order.status==='IN_SERVICE'" class="tag-svc">服务中</span>
        </div>
      </div>

      <!-- 订单详情 -->
      <div class="glass-card detail-card">
        <div class="card-title">📋 订单信息</div>
        <div class="d-grid">
          <div class="di"><span class="dl">订单编号</span><span class="dv mono">{{ order.orderNo }}</span></div>
          <div class="di"><span class="dl">服务项目</span><span class="dv neon-cyan">{{ order.serviceItemName }}</span></div>
          <div class="di"><span class="dl">时长</span><span class="dv">{{ order.duration }}分钟</span></div>
          <div class="di"><span class="dl">金额</span><span class="dv price neon-pink">¥{{ order.totalAmount }}</span></div>
          <div class="di full"><span class="dl">门店</span><span class="dv">{{ order.storeName }} {{ order.storeAddress }}</span></div>
          <div class="di"><span class="dl">下单</span><span class="dv">{{ order.orderTime }}</span></div>
          <div class="di"><span class="dl">预约</span><span class="dv">{{ order.scheduledTime||'即时' }}</span></div>
        </div>
      </div>

      <!-- 已完成 -->
      <div v-if="order.status==='COMPLETED'" class="glass-card done-card">
        <van-icon name="checked" size="48" color="#07C160" />
        <p class="done-t">{{ hasRated?'感谢您的评价！':'服务已结束' }}</p>
        <p class="done-s">感谢您的光临，欢迎再次预约</p>
        <div class="done-btns">
          <van-button type="primary" size="small" round @click="router.push({name:'Home'})">返回首页</van-button>
          <van-button v-if="!hasRated" type="warning" size="small" round @click="showRating=true">⭐ 去评价</van-button>
          <span v-else class="rated-ok neon-gold">⭐ 已评价</span>
        </div>
      </div>

      <div v-if="order.status!=='COMPLETED'&&order.status!=='CANCELLED'" class="poll-hint">
        <van-loading size="12" color="#00D4FF" /><span>实时追踪中...</span>
      </div>

      <!-- 评价弹窗 -->
      <van-popup v-model:show="showRating" position="bottom" round :style="{ padding:'24px 20px 30px' }">
        <h3 class="rt-title">评价服务</h3>
        <p class="rt-sub">技师: {{ order?.technicianName||'—' }}</p>
        <div class="rt-stars">
          <van-icon v-for="n in 5" :key="n" :name="n<=ratingScore?'star':'star-o'" :color="n<=ratingScore?'#FFD700':'#334455'" size="32" @click="ratingScore=n" />
        </div>
        <van-field v-model="ratingComment" label="评价" type="textarea" rows="2" placeholder="说说您的感受（选填）" />
        <van-button type="primary" size="large" round block :loading="ratingLoading" style="margin-top:16px" @click="submitRating">提交评价</van-button>
      </van-popup>
    </template>

    <div v-else class="empty"><van-empty description="订单不存在" /><van-button type="primary" size="small" round @click="router.push({name:'Home'})">返回首页</van-button></div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { showToast } from 'vant'
import request from '@/utils/request'
import { avatarUrl } from '@/utils/images'

const router = useRouter()
const route = useRoute()
const loading = ref(true)
const order = ref(null)
const orderId = ref(null)
let pollTimer = null
let prevStatus = null

const bnClass = computed(()=>({PAID:'bn-wait',ACCEPTED:'bn-accept',IN_SERVICE:'bn-svc',COMPLETED:'bn-done',CANCELLED:'bn-cancel'}[order.value?.status]||'bn-wait'))
const stIcon = computed(()=>({PAID:'⏳',ACCEPTED:'🤝',IN_SERVICE:'🔧',COMPLETED:'✅',CANCELLED:'❌'}[order.value?.status]||'📋'))
const stTitle = computed(()=>({PAID:'已支付·等待接单',ACCEPTED:'技师已接单',IN_SERVICE:'服务进行中',COMPLETED:'服务已完成',CANCELLED:'已取消'}[order.value?.status]||''))
const stSub = computed(()=>({PAID:'等待技师接单中...',ACCEPTED:'技师正赶往门店',IN_SERVICE:'正在为您服务',COMPLETED:'感谢您的光临',CANCELLED:'该订单已取消'}[order.value?.status]||''))
const stepActive = computed(()=>{if(!order.value)return 0;const s=order.value.status;return s==='PAID'?2:s==='ACCEPTED'?3:s==='IN_SERVICE'?4:s==='COMPLETED'?5:2})

const showRating = ref(false)
const ratingScore = ref(5)
const ratingComment = ref('')
const ratingLoading = ref(false)
const hasRated = ref(false)

async function load() {
  if(!orderId.value) return
  try {
    const res = await request.get(`/api/user/order/detail/${orderId.value}`)
    if(res.data?.code===0){
      const no=res.data.data; const ns=no.status
      if(order.value && prevStatus && ns!==prevStatus){
        if(ns==='ACCEPTED') showToast({message:`🎉 ${no.technicianName||'技师'}已接单`,icon:'success',duration:3000})
        else if(ns==='IN_SERVICE') showToast({message:'🔧 技师已到店',duration:2500})
        else if(ns==='COMPLETED') showToast({message:'✅ 服务已结束',icon:'success',duration:3000})
      }
      order.value=no; prevStatus=ns
      if(ns==='COMPLETED'||ns==='CANCELLED') stopPolling()
    }
  }catch(e){console.error(e)}
  finally{loading.value=false}
}

function startPolling(){stopPolling();pollTimer=setInterval(load,5000)}
function stopPolling(){if(pollTimer){clearInterval(pollTimer);pollTimer=null}}

async function submitRating(){
  ratingLoading.value=true
  try{
    const res=await request.post(`/api/user/order/rate/${orderId.value}`,{score:ratingScore.value,comment:ratingComment.value})
    if(res.data?.code===0){hasRated.value=true;showRating.value=false;showToast({message:`感谢您的${ratingScore.value}星评价！`,icon:'success'})}
  }catch(e){console.error(e)}
  finally{ratingLoading.value=false}
}

onMounted(()=>{
  orderId.value=route.params.orderId||route.query.orderId
  if(orderId.value){load().then(()=>{if(order.value&&order.value.status!=='COMPLETED'&&order.value.status!=='CANCELLED')startPolling()})}
  else loading.value=false
})
onUnmounted(stopPolling)
</script>

<style scoped>
.page { min-height: 100vh; }
.loading { display: flex; justify-content: center; padding-top: 180px; }
.empty { padding: 80px 20px; text-align: center; }

.banner { margin: 14px; padding: 20px; border-radius: 16px; display: flex; align-items: center; gap: 14px; color: #fff; }
.bn-wait { background: linear-gradient(135deg, rgba(255,215,0,0.15), rgba(255,151,106,0.1)); border: 1px solid rgba(255,215,0,0.2); }
.bn-accept { background: linear-gradient(135deg, rgba(0,212,255,0.2), rgba(0,136,204,0.1)); border: 1px solid rgba(0,212,255,0.2); }
.bn-svc { background: linear-gradient(135deg, rgba(7,193,96,0.2), rgba(5,150,105,0.1)); border: 1px solid rgba(7,193,96,0.2); }
.bn-done { background: linear-gradient(135deg, rgba(124,58,237,0.2), rgba(109,40,217,0.1)); border: 1px solid rgba(124,58,237,0.2); }
.bn-cancel { background: linear-gradient(135deg, rgba(100,116,139,0.2), rgba(71,85,105,0.1)); border: 1px solid rgba(100,116,139,0.2); }
.bn-icon { font-size: 36px; line-height: 1; }
.bn-title { font-size: 18px; font-weight: 800; display: block; }
.bn-sub { font-size: 12px; opacity: 0.8; }

.steps-card { margin: 0 14px 14px; padding: 20px 18px; }
/* 发光步骤指示器 */
.step-dot { display: inline-block; width: 12px; height: 12px; border-radius: 50%; background: #334455; border: 2px solid #444466; transition: all 0.3s; }
.step-dot.active { background: #00D4FF; border-color: #00D4FF; box-shadow: 0 0 12px rgba(0,212,255,0.6); }
.step-dot.done { background: #07C160; border-color: #07C160; box-shadow: 0 0 12px rgba(7,193,96,0.6); }
.step-dot.pulse { animation: glow-pulse 1.5s ease-in-out infinite; }

.glass-card { margin: 0 14px 14px; padding: 16px; background: rgba(255,255,255,0.05); backdrop-filter: blur(12px); -webkit-backdrop-filter: blur(12px); border-radius: 16px; border: 1px solid rgba(255,255,255,0.1); box-shadow: 0 4px 24px rgba(0,0,0,0.2); }
.card-title { font-size: 15px; font-weight: 600; color: #fff; margin-bottom: 12px; }

.tech-card .t-row { display: flex; align-items: center; gap: 12px; }
.t-av { width: 48px; height: 48px; border-radius: 50%; object-fit: cover; border: 2px solid rgba(0,212,255,0.3); }
.t-name { font-size: 16px; font-weight: 700; color: #fff; }
.t-sub { font-size: 12px; display: block; }
.tag-go { font-size: 11px; padding: 3px 10px; border-radius: 12px; background: rgba(0,212,255,0.15); color: #00D4FF; border: 1px solid rgba(0,212,255,0.3); font-weight: 600; }
.tag-svc { font-size: 11px; padding: 3px 10px; border-radius: 12px; background: rgba(7,193,96,0.15); color: #07C160; border: 1px solid rgba(7,193,96,0.3); font-weight: 600; }

.d-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 10px 14px; }
.di { display: flex; flex-direction: column; gap: 2px; }
.di.full { grid-column: 1/-1; }
.dl { font-size: 11px; color: #556677; }
.dv { font-size: 14px; color: #aabbcc; font-weight: 500; }
.dv.mono { font-family: monospace; font-size: 11px; }
.dv.price { font-size: 20px; font-weight: 900; }

.done-card { text-align: center; padding: 24px; }
.done-t { font-size: 17px; font-weight: 700; color: #fff; margin-top: 8px; }
.done-s { font-size: 13px; color: #8899aa; margin: 4px 0 16px; }
.done-btns { display: flex; gap: 10px; justify-content: center; }
.rated-ok { font-size: 13px; font-weight: 600; align-self: center; }

.poll-hint { display: flex; align-items: center; justify-content: center; gap: 6px; padding: 10px; font-size: 12px; color: #556677; }

.rt-title { font-size: 18px; font-weight: 700; color: #fff; text-align: center; margin-bottom: 4px; }
.rt-sub { font-size: 13px; color: #8899aa; text-align: center; margin-bottom: 14px; }
.rt-stars { display: flex; justify-content: center; gap: 8px; margin-bottom: 14px; cursor: pointer; }

.pulse { animation: glow-pulse 1.5s ease-in-out infinite; }
@keyframes glow-pulse { 0%,100% { box-shadow: 0 0 12px rgba(0,212,255,0.6); } 50% { box-shadow: 0 0 24px rgba(0,212,255,1); } }
</style>
