<template>
  <div class="page">
    <van-nav-bar title="技师主页" left-text="返回" left-arrow @click-left="$router.back()" fixed placeholder />

    <van-loading v-if="loading" class="page-loading" type="spinner" size="28" color="#00D4FF" vertical>加载中...</van-loading>

    <template v-else-if="profile">
      <!-- 技师档案卡片 -->
      <div class="profile-card glass-card">
        <div class="p-av-wrap">
          <img :src="profile.avatar || avatarUrl(profile.name)" class="p-avatar" alt="" />
          <span :class="['p-dot', profile.status==='ONLINE'?'dot-on':'dot-off']"></span>
        </div>
        <div class="p-body">
          <div class="p-name">{{ profile.name }}</div>
          <div class="p-rating">
            <van-icon name="star" size="14" color="#FFD700" />
            <span class="neon-gold">{{ profile.rating }}</span>
          </div>
          <div class="p-meta">
            <span v-if="profile.yearsOfExperience">{{ profile.yearsOfExperience }}年经验</span>
            <span class="p-div" v-if="profile.yearsOfExperience && profile.totalOrders">·</span>
            <span v-if="profile.totalOrders">{{ fmtCount(profile.totalOrders) }}单</span>
          </div>
        </div>
      </div>

      <!-- 个人简介 -->
      <div class="intro-card glass-card" v-if="profile.description">
        <div class="card-title">📝 个人简介</div>
        <p class="intro-text">{{ profile.description }}</p>
      </div>

      <!-- 技能标签 -->
      <div class="tags-wrap" v-if="tagList.length">
        <span v-for="(t, i) in tagList" :key="i" class="pro-tag">{{ t }}</span>
      </div>

      <!-- 可预约服务 -->
      <div class="section">
        <div class="section-head">
          <span class="section-title">🛎️ 该技师可提供服务</span>
          <span class="section-sub">共 {{ services.length }} 项</span>
        </div>

        <van-empty v-if="services.length === 0" description="该技师暂无可预约服务" />

        <div v-else class="svc-list">
          <div v-for="svc in services" :key="svc.serviceItemId" class="glass-card svc-item" @click="goBook(svc)">
            <div class="svc-name">{{ svc.name }}</div>
            <div class="svc-detail">
              <span class="svc-duration"><van-icon name="clock-o" size="13" /> {{ svc.duration || 0 }}分钟</span>
              <span class="svc-price neon-pink">¥{{ svc.price }}</span>
            </div>
            <div class="svc-desc" v-if="svc.description">{{ svc.description }}</div>
          </div>
        </div>
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showToast } from 'vant'
import request from '@/utils/request'
import { avatarUrl } from '@/utils/images'

const route = useRoute()
const router = useRouter()

const loading = ref(true)
const techId = ref(route.params.technicianId)
const profile = ref(null)
const services = ref([])

const tagList = computed(() => {
  if (!profile.value?.tags) return []
  try {
    const parsed = JSON.parse(profile.value.tags)
    return Array.isArray(parsed) ? parsed : []
  } catch {
    // tags 可能是逗号分隔的字符串
    const s = profile.value.tags.replace(/[\[\]"]/g, '')
    return s.split(',').filter(Boolean).map(t => t.trim())
  }
})

function fmtCount(n) {
  if (!n) return '0'
  if (n >= 10000) return (n / 10000).toFixed(1) + '万'
  if (n >= 1000) return (n / 1000).toFixed(1) + 'k'
  return String(n)
}

async function loadProfile() {
  try {
    const res = await request.get(`/api/user/technician/profile-page/${techId.value}`)
    if (res.data?.data) {
      profile.value = res.data.data.profile
      services.value = res.data.data.services || []
    }
  } catch {
    showToast('加载技师信息失败')
  } finally {
    loading.value = false
  }
}

function goBook(svc) {
  // 跳转服务详情页，携带技师 ID 实现"锁单"
  router.push({ name: 'ServiceDetail', params: { id: svc.serviceItemId }, query: { techId: techId.value } })
}

onMounted(loadProfile)
</script>

<style scoped>
.page { min-height: 100vh; padding-bottom: 40px; }
.page-loading { display: flex; justify-content: center; padding-top: 150px; }

/* 技师档案 */
.profile-card { display: flex; align-items: center; gap: 14px; margin: 16px 14px; padding: 16px; }
.p-av-wrap { position: relative; flex-shrink: 0; }
.p-avatar { width: 72px; height: 72px; border-radius: 50%; object-fit: cover; border: 2px solid var(--color-cyan); }
.p-dot { position: absolute; top: 0; right: 0; width: 12px; height: 12px; border-radius: 50%; border: 2px solid #0B1832; }
.dot-on { background: #07C160; box-shadow: 0 0 8px rgba(7,193,96,0.6); }
.dot-off { background: #556677; }
.p-body { flex: 1; }
.p-name { font-size: 18px; font-weight: 700; color: #fff; }
.p-rating { display: flex; align-items: center; gap: 4px; margin-top: 3px; font-size: 16px; }
.p-meta { font-size: 12px; color: #8899aa; margin-top: 3px; }
.p-div { margin: 0 6px; color: #334455; }

/* 简介 */
.intro-card { margin: 0 14px 10px; padding: 14px 16px; }
.card-title { font-size: 14px; font-weight: 600; color: #fff; margin-bottom: 6px; }
.intro-text { font-size: 13px; color: #aabbcc; line-height: 1.6; }

/* 标签 */
.tags-wrap { margin: 10px 14px; display: flex; flex-wrap: wrap; gap: 6px; }
.pro-tag { display: inline-block; font-size: 11px; color: var(--color-cyan); background: rgba(0,212,255,0.08); border: 1px solid rgba(0,212,255,0.2); border-radius: 10px; padding: 2px 10px; }

/* 服务列表 */
.section { margin: 16px 14px 0; }
.section-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px; }
.section-title { font-size: 15px; font-weight: 600; color: #fff; }
.section-sub { font-size: 12px; color: #8899aa; }

.svc-list { display: flex; flex-direction: column; gap: 8px; }
.svc-item { padding: 14px 16px; cursor: pointer; }
.svc-item:active { transform: scale(0.98); background: rgba(255,255,255,0.08); }
.svc-item .svc-name { font-size: 15px; font-weight: 600; color: #fff; }
.svc-detail { display: flex; justify-content: space-between; align-items: center; margin-top: 6px; }
.svc-duration { font-size: 12px; color: #556677; display: flex; align-items: center; gap: 3px; }
.svc-price { font-size: 18px; font-weight: 700; }
.svc-desc { font-size: 11px; color: #8899aa; margin-top: 4px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
</style>
