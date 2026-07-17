<template>
  <div class="page" v-if="service">
    <van-swipe :autoplay="4000" indicator-color="#00D4FF" class="img-swipe">
      <van-swipe-item v-for="(img, idx) in (service.images?.length ? service.images : [service.image])" :key="idx">
        <img :src="img" class="swipe-img" @error="onImgError" alt="" />
      </van-swipe-item>
    </van-swipe>
    <van-icon name="arrow-left" class="back-fab" size="20" color="#fff" @click="router.back()" />

    <div class="glass-card info-card">
      <h1 class="svc-name">{{ service.name }}</h1>
      <div class="tag-row"><span v-for="t in (service.tags||[])" :key="t" class="tag-pill">{{ t }}</span></div>
      <div class="price-row"><span class="price-sym">¥</span><span class="price-big neon-cyan">{{ priceInt }}</span><span class="price-dec">.{{ priceDecimal }}</span></div>
      <div class="meta-row">
        <div class="mi"><van-icon name="clock-o" size="15" color="#00D4FF" /><span>{{ service.duration||0 }}分钟</span></div>
        <div class="mi"><van-icon name="fire-o" size="15" color="#FFD700" /><span>已售 {{ salesText }}</span></div>
        <div class="mi"><van-icon name="shield-o" size="15" color="#07C160" /><span class="safe">平台保障</span></div>
      </div>
    </div>

    <div class="glass-card desc-card">
      <div class="card-title">📋 服务详情</div>
      <p class="desc-text">{{ service.description || '暂无描述信息' }}</p>
    </div>

    <div class="bottom-placeholder"></div>

    <div class="bottom-bar">
      <div class="bar-home" @click="router.push({ name: 'Home' })"><van-icon name="home-o" size="20" /><span>首页</span></div>
      <button class="btn-book" @click="onBook">立即预约</button>
    </div>
  </div>
  <van-loading v-else class="loading" type="spinner" size="28" color="#00D4FF" />
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import request from '@/utils/request'
import { serviceItems as mockItems } from '@/mock/order'
import { detailImageUrl } from '@/utils/images'

const router = useRouter()
const route = useRoute()
const service = ref(null)

onMounted(async () => {
  const id = Number(route.params.id)
  try {
    const res = await request.get(`/api/service/${id}`)
    const s = res.data.data
    if (s) { if(!s.image) s.image=detailImageUrl(s.name||'service'); if(!s.images?.length) s.images=[s.image] }
    service.value = s
  } catch { service.value = mockItems.find(i=>i.id===id)||mockItems[0] }
})

const priceInt = computed(() => service.value?.price ? Math.floor(service.value.price).toString() : '0')
const priceDecimal = computed(() => { if(!service.value?.price) return '00'; const d=service.value.price%1; return d===0?'00':Math.round(d*100).toString().padStart(2,'0') })
const salesText = computed(() => { if(!service.value) return '0'; const c=service.value.salesCount||0; return c>=10000?(c/10000).toFixed(1)+'万':c.toString() })
const onImgError = (e) => { e.target.src = detailImageUrl('service','fallback') }
const onBook = () => { router.push({ name: 'OrderConfirm', query: { serviceId: service.value.id, serviceName: service.value.name, price: service.value.price, duration: service.value.duration } }) }
</script>

<style scoped>
.page { min-height: 100vh; }
.loading { display: flex; justify-content: center; padding-top: 200px; }
.img-swipe { height: 280px; }
.swipe-img { width: 100%; height: 280px; object-fit: cover; }
.back-fab { position: absolute; top: 14px; left: 14px; z-index: 10; background: rgba(0,0,0,0.45); border-radius: 50%; padding: 8px; cursor: pointer; }

.info-card { margin: -14px 14px 0; padding: 20px; position: relative; z-index: 2; }
.svc-name { font-size: 21px; font-weight: 700; color: #fff; margin-bottom: 8px; }
.tag-row { display: flex; gap: 6px; flex-wrap: wrap; margin-bottom: 10px; }
.tag-pill { font-size: 11px; padding: 3px 10px; border-radius: 12px; background: rgba(0,212,255,0.1); color: var(--color-cyan); border: 1px solid rgba(0,212,255,0.2); }

.price-row { display: flex; align-items: baseline; margin-bottom: 12px; }
.price-sym { font-size: 16px; font-weight: 700; color: var(--color-cyan); }
.price-big { font-size: 38px; font-weight: 900; line-height: 1; }
.price-dec { font-size: 16px; color: var(--color-cyan); }

.meta-row { display: flex; gap: 20px; padding-top: 12px; border-top: 1px solid rgba(255,255,255,0.06); }
.mi { display: flex; align-items: center; gap: 4px; font-size: 13px; color: #8899aa; }
.safe { color: #07C160; }

.desc-card { margin: 12px 14px; padding: 16px; }
.card-title { font-size: 15px; font-weight: 600; color: #fff; margin-bottom: 10px; }
.desc-text { font-size: 14px; line-height: 1.9; color: #aabbcc; }

.bottom-placeholder { height: 70px; }
.bottom-bar { position: fixed; bottom: 0; left: 50%; transform: translateX(-50%); width: 100%; max-width: 480px; display: flex; align-items: center; justify-content: space-between; background: rgba(10,25,47,0.95); backdrop-filter: blur(20px); padding: 10px 18px; padding-bottom: calc(10px + env(safe-area-inset-bottom,0px)); border-top: 1px solid rgba(0,212,255,0.1); z-index: 100; }
.bar-home { display: flex; flex-direction: column; align-items: center; font-size: 11px; color: #8899aa; cursor: pointer; }
.btn-book { width: 220px; height: 46px; border: none; border-radius: 23px; background: linear-gradient(135deg, #0088cc, #00D4FF); color: #0B1832; font-size: 16px; font-weight: 700; cursor: pointer; letter-spacing: 2px; box-shadow: 0 0 20px rgba(0,212,255,0.3); transition: all 0.2s; }
.btn-book:active { transform: scale(0.96); }
</style>
