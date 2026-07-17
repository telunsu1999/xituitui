<template>
  <div class="page">
    <van-nav-bar title="确认订单" left-arrow @click-left="router.back" fixed placeholder />

    <van-loading v-if="loadingTech" class="loading" type="spinner" size="28" color="#00D4FF" vertical>加载中...</van-loading>

    <template v-else>
      <div class="glass-card card-b">
        <div class="card-head">
          <img :src="serviceImage" class="svc-thumb" alt="" />
          <div class="svc-info">
            <div class="svc-name">{{ serviceName }}</div>
            <div class="svc-price neon-cyan">¥{{ price }}</div>
          </div>
        </div>
      </div>

      <div class="glass-card card-b">
        <div class="card-title">💆 服务技师</div>
        <div v-if="techList.length===0" class="empty">暂无可选技师</div>
        <div v-else class="tech-row" @click="showTechPicker=true">
          <img :src="selectedTech.avatar || avatarUrl(selectedTech.name)" class="t-av" alt="" />
          <div class="t-info">
            <div class="t-name">{{ selectedTech.name }} <van-tag :type="selectedTech.status==='ONLINE'?'success':'warning'" size="mini">{{ selectedTech.status==='ONLINE'?'可约':'忙碌' }}</van-tag></div>
            <div class="t-sub neon-gold">⭐{{ selectedTech.rating||'—' }}</div>
          </div>
          <van-icon name="arrow" color="#556677" />
        </div>
      </div>

      <div class="glass-card card-b">
        <div class="card-title">📅 预约时间</div>
        <div class="time-show">{{ scheduleText }}</div>
        <p class="time-hint">今天上午为您服务</p>
      </div>

      <div class="glass-card card-b">
        <div class="card-title">💰 费用明细</div>
        <div class="fee-row"><span>服务费</span><span>¥{{ price }}</span></div>
        <div class="fee-row"><span>优惠券</span><span class="fee-green">-¥{{ couponAmount }}（新人券）</span></div>
        <div class="fee-div"></div>
        <div class="fee-row fee-total"><span>合计</span><span class="fee-big neon-cyan">¥{{ totalPrice }}</span></div>
      </div>

      <div class="bottom-placeholder"></div>

      <div class="bottom-bar">
        <div class="bar-price"><span class="bp-label">合计</span><span class="bp-num neon-cyan">¥{{ totalPrice }}</span></div>
        <button class="btn-pay" :disabled="submitting" @click="onConfirmPay">{{ submitting?'处理中...':'立即支付' }}</button>
      </div>
    </template>

    <!-- 技师弹窗 -->
    <van-popup v-model:show="showTechPicker" position="bottom" round :style="{ maxHeight:'50%' }">
      <div class="pop-title">选择技师</div>
      <div v-for="tech in techList" :key="tech.id" class="pop-item" :class="{on:selectedTech.id===tech.id}" @click="onSelectTech(tech)">
        <img :src="tech.avatar||avatarUrl(tech.name)" class="pop-av" alt="" />
        <div class="pop-info">
          <span class="pop-name">{{ tech.name }}</span>
          <van-tag :type="tech.status==='ONLINE'?'success':'warning'" size="mini">{{ tech.status==='ONLINE'?'在线':'忙碌' }}</van-tag>
          <span class="pop-star neon-gold">⭐{{ tech.rating||'—' }}</span>
        </div>
        <van-icon v-if="selectedTech.id===tech.id" name="success" size="18" color="#00D4FF" />
      </div>
    </van-popup>

    <van-dialog v-model:show="showResult" :title="resultTitle" :message="resultMessage" show-cancel-button cancel-button-text="返回首页" confirm-button-text="查看订单" confirm-button-color="#00D4FF" @confirm="goTracking" @cancel="router.push({name:'Home'})" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { showDialog, showToast } from 'vant'
import request from '@/utils/request'
import { avatarUrl, serviceImageUrl } from '@/utils/images'

const router = useRouter()
const route = useRoute()
const serviceId = Number(route.query.serviceId)||1
const serviceName = route.query.serviceName||'全身推拿'
const price = Number(route.query.price)||198
const serviceImage = computed(() => serviceImageUrl(serviceName))
const loadingTech = ref(true)
const techList = ref([])
const selectedTech = ref({ id:0, name:'加载中', avatar:'', rating:0, status:'OFFLINE' })
const showTechPicker = ref(false)

const fetchTechnicians = async () => {
  try {
    const res = await request.get('/api/technician/list')
    const all = (res.data?.data)||[]
    all.sort((a,b)=>(a.status==='ONLINE'&&b.status!=='ONLINE')?-1:1)
    techList.value = all
    const pre = Number(route.query.techId)
    if(pre>0){ const f=all.find(t=>t.id===pre); selectedTech.value=f||all[0] }
    else if(all.length>0) selectedTech.value=all[0]
  } catch { techList.value=[] }
  finally { loadingTech.value=false }
}

const onSelectTech = (t) => { selectedTech.value=t; showTechPicker.value=false }

const now = new Date()
const scheduleText = computed(()=>`${now.getFullYear()}年${now.getMonth()+1}月${now.getDate()}日 10:00`)
const buildScheduledTime = ()=>`${now.getFullYear()}-${String(now.getMonth()+1).padStart(2,'0')}-${String(now.getDate()).padStart(2,'0')} 10:00:00`
const couponAmount = ref(20)
const totalPrice = computed(()=>Math.max(0,price-couponAmount.value))
const showResult = ref(false)
const resultTitle = ref('')
const resultMessage = ref('')
let savedOrderId = null
const submitting = ref(false)

const goTracking = () => { if(savedOrderId) router.push({ name:'OrderTracking', params:{ orderId:savedOrderId } }) }

const onConfirmPay = () => {
  if(submitting.value) return
  showDialog({ title:'确认预约', message:`服务：${serviceName}\n技师：${selectedTech.value.name}\n时间：${buildScheduledTime()}\n金额：¥${totalPrice.value.toFixed(2)}`, showCancelButton:true, confirmButtonText:'立即支付', confirmButtonColor:'#00D4FF', cancelButtonText:'再想想' })
  .then(()=>doPay()).catch(()=>{})
}

const doPay = async () => {
  submitting.value=true
  try {
    const cRes = await request.post('/api/order/create', { userId:1, serviceItemId:serviceId, technicianId:selectedTech.value.id, scheduledTime:buildScheduledTime() })
    savedOrderId = cRes.data.data.orderId
    await request.post(`/api/order/pay/success/${savedOrderId}`)
    showToast({ message:'支付成功！', icon:'success', duration:1500 })
    setTimeout(()=>{ router.push({ name:'OrderTracking', params:{ orderId:savedOrderId } }) }, 600)
  } catch(e) { showToast({ message:(e?.message)||'操作失败', icon:'fail', duration:2500 }) }
  finally { submitting.value=false }
}

onMounted(fetchTechnicians)
</script>

<style scoped>
.page { min-height: 100vh; }
.loading { display: flex; justify-content: center; padding-top: 140px; }
.card-b { margin: 12px 14px; padding: 16px; }
.card-head { display: flex; gap: 12px; align-items: center; }
.svc-thumb { width: 72px; height: 72px; border-radius: 12px; object-fit: cover; flex-shrink: 0; }
.svc-name { font-size: 16px; font-weight: 700; color: #fff; }
.svc-price { font-size: 24px; font-weight: 900; margin-top: 4px; }
.card-title { font-size: 15px; font-weight: 600; color: #fff; margin-bottom: 12px; }
.empty { text-align: center; color: #556677; padding: 12px 0; }

.tech-row { display: flex; align-items: center; gap: 12px; cursor: pointer; }
.t-av { width: 44px; height: 44px; border-radius: 50%; object-fit: cover; }
.t-info { flex: 1; }
.t-name { font-size: 15px; font-weight: 600; color: #fff; display: flex; align-items: center; gap: 6px; }
.t-sub { font-size: 12px; margin-top: 2px; }

.time-show { font-size: 20px; font-weight: 800; color: #fff; }
.time-hint { font-size: 12px; color: #556677; margin-top: 4px; }

.fee-row { display: flex; justify-content: space-between; align-items: center; padding: 6px 0; font-size: 14px; color: #aabbcc; }
.fee-green { color: #07C160; }
.fee-div { height: 1px; background: rgba(255,255,255,0.06); margin: 6px 0; }
.fee-total { font-size: 16px; font-weight: 700; }
.fee-big { font-size: 24px; font-weight: 900; }

.bottom-placeholder { height: 80px; }
.bottom-bar { position: fixed; bottom: 0; left: 50%; transform: translateX(-50%); width: 100%; max-width: 480px; display: flex; align-items: center; justify-content: space-between; background: rgba(10,25,47,0.95); backdrop-filter: blur(20px); padding: 12px 18px; padding-bottom: calc(12px + env(safe-area-inset-bottom,0px)); border-top: 1px solid rgba(0,212,255,0.1); z-index: 100; }
.bar-price { display: flex; flex-direction: column; }
.bp-label { font-size: 11px; color: #556677; }
.bp-num { font-size: 26px; font-weight: 900; }
.btn-pay { width: 200px; height: 46px; border: none; border-radius: 23px; background: linear-gradient(135deg, #0088cc, #00D4FF); color: #0B1832; font-size: 16px; font-weight: 700; cursor: pointer; letter-spacing: 2px; box-shadow: 0 0 20px rgba(0,212,255,0.3); transition: all 0.2s; }
.btn-pay:disabled { opacity: 0.4; cursor: not-allowed; }
.btn-pay:active { transform: scale(0.96); }

.pop-title { text-align: center; font-size: 16px; font-weight: 700; color: #fff; padding: 16px 0; border-bottom: 1px solid rgba(255,255,255,0.06); }
.pop-item { display: flex; align-items: center; gap: 12px; padding: 14px 16px; cursor: pointer; }
.pop-item.on { background: rgba(0,212,255,0.08); }
.pop-av { width: 40px; height: 40px; border-radius: 50%; object-fit: cover; }
.pop-info { flex: 1; display: flex; align-items: center; gap: 8px; }
.pop-name { font-size: 15px; font-weight: 600; color: #fff; }
.pop-star { font-size: 12px; margin-left: auto; }
</style>
