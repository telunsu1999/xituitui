<template>
  <div class="page" v-if="tech">
    <van-nav-bar title="技师详情" left-arrow @click-left="router.back()" fixed placeholder />

    <div class="glass-card hero-card">
      <img :src="tech.avatar||avatarUrl(tech.name)" class="hero-av" alt="" />
      <div class="hero-info">
        <div class="hero-name">{{ tech.name }}</div>
        <div class="hero-rate">
          <van-rate v-model="starValue" readonly :size="14" color="#FFD700" void-color="#334455" />
          <span class="neon-gold">{{ tech.rating||'—' }}</span>
        </div>
        <van-tag :type="tech.status==='ONLINE'?'success':'warning'" size="small">{{ tech.status==='ONLINE'?'可预约':'忙碌' }}</van-tag>
      </div>
    </div>

    <div class="glass-card card-b">
      <div class="card-title">📊 服务概况</div>
      <div class="stat-row">
        <div class="stat"><span class="sn neon-cyan">{{ tech.yearsOfExperience||tech.experience||'—' }}</span><span class="sl">从业年限</span></div>
        <div class="stat"><span class="sn neon-cyan">{{ fmt(tech.totalOrders||tech.serviceCount) }}</span><span class="sl">服务单数</span></div>
        <div class="stat"><span class="sn neon-cyan">{{ tech.satisfactionRate||'—' }}%</span><span class="sl">好评率</span></div>
      </div>
    </div>

    <div class="glass-card card-b" v-if="tech.description||tech.intro">
      <div class="card-title">📝 个人简介</div>
      <p class="desc">{{ tech.description||tech.intro }}</p>
    </div>

    <div class="glass-card card-b" v-if="tagList.length">
      <div class="card-title">🏷️ 服务标签</div>
      <div class="tags"><span v-for="t in tagList" :key="t" class="tp">{{ t }}</span></div>
    </div>

    <div class="glass-card card-b">
      <div class="card-title">💆 选择服务项目</div>
      <van-loading v-if="svcLoading" size="20" color="#00D4FF" style="margin:12px auto;display:block" />
      <van-empty v-else-if="serviceList.length===0" description="暂无服务" />
      <div v-else class="svc-list">
        <div v-for="s in serviceList" :key="s.id" :class="['svc-item',{on:sel.id===s.id}]" @click="sel=s">
          <div class="svc-left">
            <span class="svc-name">{{ s.name }}</span>
            <span class="svc-meta">⏱{{ s.duration||60 }}分钟</span>
          </div>
          <div class="svc-right"><span class="svc-p neon-cyan">¥{{ s.price }}</span><van-icon v-if="sel.id===s.id" name="success" size="18" color="#00D4FF" /></div>
        </div>
      </div>
    </div>

    <div class="bottom-placeholder"></div>

    <div class="bottom-bar">
      <div class="bb-info"><span class="bb-svc">{{ sel.name||'请选择服务' }}</span><span class="bb-price neon-pink">{{ sel.price?'¥'+sel.price:'' }}</span></div>
      <button class="btn-book" :disabled="!sel.id" @click="handleBook">📅 预约 {{ tech.name }}</button>
    </div>
  </div>
  <van-loading v-else class="loading" type="spinner" size="28" color="#00D4FF" vertical>加载中...</van-loading>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import request from '@/utils/request'
import { avatarUrl } from '@/utils/images'

const router = useRouter()
const route = useRoute()
const tech = ref(null)
const serviceList = ref([])
const svcLoading = ref(false)
const sel = ref({ id:0, name:'', price:0, duration:60 })

const starValue = computed(()=>tech.value?.rating?Math.round(Number(tech.value.rating)):0)
const tagList = computed(()=>{if(!tech.value?.tags)return[];try{return JSON.parse(tech.value.tags)}catch{return[]}})
function fmt(n){if(!n)return'0';if(n>=10000)return(n/10000).toFixed(1)+'万';return n.toString()}

async function load(){
  const id=route.params.id; if(!id)return
  try{const r=await request.get(`/api/technician/detail/${id}`);if(r.data?.data)tech.value=r.data.data}catch(e){}
  svcLoading.value=true
  try{const r=await request.get('/api/service/list');const all=r.data?.data||[];const pre=Number(route.query.serviceId)||0;if(pre>0){const f=all.find(s=>s.id===pre);sel.value=f||all[0]}else if(all.length>0)sel.value=all[0];serviceList.value=all}catch(e){}
  finally{svcLoading.value=false}
}

function handleBook(){
  if(!tech.value||!sel.value.id)return
  router.push({name:'OrderConfirm',query:{serviceId:sel.value.id,serviceName:sel.value.name,price:sel.value.price,duration:sel.value.duration||60,techId:tech.value.id,techName:tech.value.name}})
}

onMounted(load)
</script>

<style scoped>
.page { min-height: 100vh; }
.loading { display: flex; justify-content: center; padding-top: 180px; }

.hero-card { margin: 14px; padding: 20px; display: flex; align-items: center; gap: 14px; }
.hero-av { width: 68px; height: 68px; border-radius: 50%; object-fit: cover; border: 2px solid rgba(0,212,255,0.3); }
.hero-name { font-size: 20px; font-weight: 800; color: #fff; }
.hero-rate { display: flex; align-items: center; gap: 6px; margin: 4px 0 6px; }

.glass-card { margin: 0 14px 12px; padding: 16px; background: rgba(255,255,255,0.05); backdrop-filter: blur(12px); -webkit-backdrop-filter: blur(12px); border-radius: 16px; border: 1px solid rgba(255,255,255,0.1); box-shadow: 0 4px 24px rgba(0,0,0,0.2); }
.card-b { margin: 0 14px 12px; padding: 16px; }
.card-title { font-size: 15px; font-weight: 600; color: #fff; margin-bottom: 10px; }

.stat-row { display: flex; justify-content: space-around; }
.stat { text-align: center; }
.sn { font-size: 24px; font-weight: 900; display: block; }
.sl { font-size: 11px; color: #556677; margin-top: 2px; }
.desc { font-size: 14px; color: #aabbcc; line-height: 1.8; }
.tags { display: flex; flex-wrap: wrap; gap: 6px; }
.tp { font-size: 11px; padding: 3px 10px; border-radius: 12px; background: rgba(0,212,255,0.1); color: #00D4FF; border: 1px solid rgba(0,212,255,0.2); }

.svc-list { display: flex; flex-direction: column; gap: 8px; }
.svc-item { display: flex; justify-content: space-between; align-items: center; padding: 12px; border-radius: 12px; border: 1px solid rgba(255,255,255,0.06); cursor: pointer; transition: all 0.15s; }
.svc-item.on { border-color: rgba(0,212,255,0.3); background: rgba(0,212,255,0.06); }
.svc-name { font-size: 15px; font-weight: 600; color: #fff; }
.svc-meta { font-size: 11px; color: #556677; }
.svc-right { display: flex; align-items: center; gap: 8px; }
.svc-p { font-size: 18px; font-weight: 800; }

.bottom-placeholder { height: 100px; }
.bottom-bar { position: fixed; bottom: 0; left: 50%; transform: translateX(-50%); width: 100%; max-width: 480px; padding: 12px 16px; padding-bottom: calc(12px + env(safe-area-inset-bottom,0px)); background: rgba(10,25,47,0.95); backdrop-filter: blur(20px); border-top: 1px solid rgba(0,212,255,0.1); z-index: 100; display: flex; flex-direction: column; gap: 8px; }
.bb-info { display: flex; justify-content: space-between; }
.bb-svc { font-size: 14px; color: #8899aa; }
.bb-price { font-size: 22px; font-weight: 900; }
.btn-book { width: 100%; height: 44px; border: none; border-radius: 22px; background: linear-gradient(135deg, #0088cc, #00D4FF); color: #0B1832; font-size: 15px; font-weight: 700; cursor: pointer; letter-spacing: 1px; box-shadow: 0 0 20px rgba(0,212,255,0.25); transition: all 0.2s; }
.btn-book:disabled { opacity: 0.35; cursor: not-allowed; }
.btn-book:active { transform: scale(0.96); }
</style>
