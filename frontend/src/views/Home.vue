<template>
  <div class="home">
    <!-- 顶部 -->
    <div class="hero">
      <div class="hero-row">
        <span class="hero-logo">⚡喜推推</span>
        <div class="hero-orders" @click="router.push({ name: 'MyOrders' })">
          <van-icon name="records-o" size="20" color="var(--color-cyan)" />
          <span class="ho-text">订单</span>
        </div>
      </div>
      <van-search v-model="searchText" shape="round" placeholder="搜索服务、技师或门店" background="transparent" disabled @click="onSearchClick" />
    </div>

    <van-notice-bar left-icon="volume-o" :text="currentNotice" mode="closeable" scrollable />

    <!-- 轮播 -->
    <van-swipe class="banner-swipe" :autoplay="3000" indicator-color="#00D4FF" lazy-render :height="150">
      <van-swipe-item v-for="banner in banners" :key="banner.id">
        <img :src="banner.image" :alt="banner.title" class="banner-img" />
      </van-swipe-item>
    </van-swipe>

    <!-- 服务分类 -->
    <div class="section">
      <div class="section-head">
        <span class="section-title">📦 服务分类</span>
        <span class="section-more" @click="onMoreCategory">全部 ›</span>
      </div>
      <van-loading v-if="categoriesLoading" size="24" style="margin:24px auto;display:block" />
      <van-grid v-else :column-num="4" :border="false" :gutter="8">
        <van-grid-item v-for="cat in serviceCategories" :key="cat.id" :icon="cat.icon || categoryIconUrl(cat.name)" :text="cat.name" @click="onCategoryClick(cat)" />
      </van-grid>
    </div>

    <!-- 热门技师 -->
    <div class="section">
      <div class="section-head">
        <span class="section-title">🔥 热门技师</span>
        <span class="section-more" @click="onMoreTechnician">更多 ›</span>
      </div>
      <van-loading v-if="techLoading" size="24" style="margin:20px auto;display:block" />
      <div class="tech-list" v-else>
        <div v-for="tech in hotTechnicians" :key="tech.id" class="glass-card tech-card" @click="onTechnicianClick(tech)">
          <div class="tc-av-wrap">
            <img :src="tech.avatar || avatarUrl(tech.name)" class="tc-av" alt="" />
            <span :class="['tc-dot', tech.status==='ONLINE'?'dot-on':'dot-off']"></span>
          </div>
          <div class="tc-body">
            <div class="tc-row">
              <span class="tc-name">{{ tech.name }}</span>
              <span class="neon-gold">⭐{{ tech.rating }}</span>
            </div>
            <div class="tc-skill">{{ tech.skillNames || '暂无' }}</div>
            <div class="tc-meta">
              <span v-if="tech.experience">{{ tech.experience }}年经验</span>
              <span class="tc-div" v-if="tech.experience && tech.serviceCount">·</span>
              <span v-if="tech.serviceCount">{{ (tech.serviceCount/1000).toFixed(1) }}k单</span>
              <span class="tc-div">·</span>
              <span :class="tech.status==='ONLINE'?'tc-on':'tc-off'">{{ tech.status==='ONLINE'?'可预约':'忙碌' }}</span>
            </div>
          </div>
          <van-icon name="arrow" size="14" color="#556677" />
        </div>
      </div>
    </div>

    <div class="bottom-placeholder"></div>

    <div class="sos-float" @click="onSOS">🆘</div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import request from '@/utils/request'
import { banners, serviceCategories as mockCategories, notices } from '@/mock/home'
import { avatarUrl, categoryIconUrl } from '@/utils/images'

const router = useRouter()
const searchText = ref('')
const currentNotice = computed(() => notices.map(n => n.text).join('    '))

const categoriesLoading = ref(false)
const serviceCategories = ref([])
const fetchCategories = async () => {
  categoriesLoading.value = true
  try { const res = await request.get('/api/service/list'); serviceCategories.value = (res.data.data||[]).map(item=>({id:item.id,name:item.name,icon:item.image||categoryIconUrl(item.name)})) }
  catch { serviceCategories.value = mockCategories }
  finally { categoriesLoading.value = false }
}

const techLoading = ref(false)
const hotTechnicians = ref([])
const fetchTechnicians = async () => {
  techLoading.value = true
  try { const res = await request.get('/api/technician/list'); hotTechnicians.value = res.data.data||[] }
  catch { hotTechnicians.value = [] }
  finally { techLoading.value = false }
}

onMounted(() => { fetchCategories(); fetchTechnicians() })
const onSearchClick = () => showToast('搜索功能开发中')
const onCategoryClick = (cat) => router.push({ name: 'ServiceDetail', params: { id: cat.id } })
const onTechnicianClick = (tech) => router.push({ name: 'TechnicianDetail', params: { id: tech.id } })
const onMoreCategory = () => showToast('更多分类开发中')
const onMoreTechnician = () => showToast('更多技师开发中')
const onSOS = () => { if (confirm('确认发送SOS紧急求助？')) showToast('SOS已发送，门店将立即响应') }
</script>

<style scoped>
.home { min-height: 100vh; }

.hero {
  padding: 16px 14px 20px;
  background: linear-gradient(180deg, rgba(0,212,255,0.08) 0%, transparent 100%);
  border-bottom: 1px solid rgba(0,212,255,0.08);
}
.hero-row { display: flex; align-items: center; justify-content: space-between; margin-bottom: 6px; }
.hero-logo { font-size: 22px; font-weight: 800; color: #fff; letter-spacing: 2px; }
.hero-orders { display: flex; flex-direction: column; align-items: center; cursor: pointer; gap: 1px; }
.ho-text { font-size: 10px; color: #8899aa; }
.hero :deep(.van-search) { flex: 1; padding: 0; }
.hero :deep(.van-search__content) { background: rgba(255,255,255,0.06); border-radius: 20px; }
.hero :deep(.van-search__field) { color: #fff; }
.hero :deep(.van-search__field::placeholder) { color: #556677; }

.banner-swipe { margin: 14px; border-radius: 14px; overflow: hidden; box-shadow: 0 0 24px rgba(0,212,255,0.15), 0 0 48px rgba(0,212,255,0.05); }
.banner-img { width: 100%; height: 150px; object-fit: cover; }

.section { padding: 0 14px; margin-top: 16px; }
.section-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
.section-title { font-size: 16px; font-weight: 700; color: #fff; }
.section-more { font-size: 13px; color: var(--color-cyan); cursor: pointer; }
.section :deep(.van-grid-item__text) { color: #aabbcc !important; font-size: 12px; }

.tech-list { display: flex; flex-direction: column; gap: 10px; }
.tech-card { display: flex; align-items: center; gap: 12px; padding: 14px; cursor: pointer; transition: transform 0.15s, background 0.2s; }
.tech-card:active { transform: scale(0.98); background: rgba(255,255,255,0.08); }
.tc-av-wrap { position: relative; flex-shrink: 0; }
.tc-av { width: 56px; height: 56px; border-radius: 14px; object-fit: cover; }
.tc-dot { position: absolute; top: -3px; right: -3px; width: 10px; height: 10px; border-radius: 50%; border: 2px solid #0B1832; }
.dot-on { background: #07C160; box-shadow: 0 0 8px rgba(7,193,96,0.6); }
.dot-off { background: #556677; }
.tc-body { flex: 1; min-width: 0; }
.tc-row { display: flex; justify-content: space-between; align-items: center; }
.tc-name { font-size: 15px; font-weight: 600; color: #fff; }
.tc-skill { font-size: 12px; color: var(--color-cyan); margin: 2px 0; }
.tc-meta { font-size: 11px; color: #556677; }
.tc-div { margin: 0 6px; color: #334455; }
.tc-on { color: #07C160; }
.tc-off { color: #8899aa; }

.bottom-placeholder { height: 80px; }

.sos-float {
  position: fixed; right: 20px; bottom: 90px; z-index: 999;
  width: 48px; height: 48px; border-radius: 50%;
  background: linear-gradient(135deg, #FF3366, #cc0033);
  box-shadow: 0 0 20px rgba(255,51,102,0.4);
  display: flex; align-items: center; justify-content: center; cursor: pointer;
  font-size: 22px; animation: glow-pulse 2s ease-in-out infinite;
}
</style>
