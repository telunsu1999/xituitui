<template>
  <div class="page">
    <van-nav-bar title="全部技师" left-text="返回" left-arrow @click-left="$router.back()" fixed placeholder />

    <van-loading v-if="loading" class="page-loading" type="spinner" size="28" color="#00D4FF" vertical>加载中...</van-loading>

    <template v-else>
      <div class="summary-bar">共 {{ techs.length }} 位技师在线</div>

      <div class="tech-list">
        <div v-for="tech in techs" :key="tech.id" class="glass-card tech-card" @click="goDetail(tech)">
          <div class="tc-av-wrap">
            <img :src="tech.avatar || avatarUrl(tech.name)" class="tc-av" alt="" />
            <span :class="['tc-dot', tech.status === 'ONLINE' ? 'dot-on' : 'dot-off']"></span>
          </div>
          <div class="tc-body">
            <div class="tc-row">
              <span class="tc-name">{{ tech.name }}</span>
              <span class="neon-gold">⭐{{ tech.rating }}</span>
            </div>
            <div class="tc-svc">
              <span v-for="(s, i) in tech.serviceNames" :key="i" class="svc-tag">{{ s }}</span>
              <span v-if="!tech.serviceNames || tech.serviceNames.length === 0" style="color:#556677">暂无服务</span>
            </div>
            <div class="tc-meta">
              <span v-if="tech.experience">{{ tech.experience }}年经验</span>
              <span class="tc-div" v-if="tech.experience && tech.totalOrders">·</span>
              <span v-if="tech.totalOrders">{{ fmt(tech.totalOrders) }}单</span>
            </div>
          </div>
          <van-icon name="arrow" size="14" color="#556677" />
        </div>
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import request from '@/utils/request'
import { avatarUrl } from '@/utils/images'

const router = useRouter()
const loading = ref(true)
const techs = ref([])

function fmt(n) {
  if (!n) return '0'
  if (n >= 10000) return (n / 10000).toFixed(1) + '万'
  if (n >= 1000) return (n / 1000).toFixed(1) + 'k'
  return String(n)
}

function goDetail(tech) {
  router.push({ path: `/technician-page/${tech.id}` })
}

onMounted(async () => {
  try {
    const res = await request.get('/api/user/technician/all')
    if (res.data?.data) techs.value = res.data.data
  } catch {
    showToast('加载失败')
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.page { min-height: 100vh; padding-bottom: 40px; }
.page-loading { display: flex; justify-content: center; padding-top: 150px; }

.summary-bar { padding: 12px 16px; font-size: 13px; color: #8899aa; }

.tech-list { padding: 0 14px; display: flex; flex-direction: column; gap: 10px; }

.tech-card { display: flex; align-items: center; gap: 12px; padding: 14px; cursor: pointer; }
.tech-card:active { transform: scale(0.98); background: rgba(255,255,255,0.08); }

.tc-av-wrap { position: relative; flex-shrink: 0; }
.tc-av { width: 56px; height: 56px; border-radius: 14px; object-fit: cover; }
.tc-dot { position: absolute; top: -3px; right: -3px; width: 10px; height: 10px; border-radius: 50%; border: 2px solid #0B1832; }
.dot-on { background: #07C160; box-shadow: 0 0 8px rgba(7,193,96,0.6); }
.dot-off { background: #556677; }

.tc-body { flex: 1; min-width: 0; }
.tc-row { display: flex; justify-content: space-between; align-items: center; }
.tc-name { font-size: 16px; font-weight: 600; color: #fff; }

.tc-svc { margin: 4px 0; }
.svc-tag { display: inline-block; font-size: 10px; color: var(--color-cyan); background: rgba(0,212,255,0.1); border: 1px solid rgba(0,212,255,0.2); border-radius: 6px; padding: 1px 6px; margin-right: 4px; }

.tc-meta { font-size: 11px; color: #556677; }
.tc-div { margin: 0 6px; color: #334455; }
</style>
