<template>
  <div class="profile-page">
    <van-nav-bar title="👨‍🔧 技师档案" left-text="返回" left-arrow @click-left="router.back()" fixed placeholder />

    <div class="page-container">
      <van-loading v-if="loading" class="page-loading" type="spinner" size="32" vertical>加载中...</van-loading>

      <template v-if="tech">
        <!-- 顶部卡片 -->
        <div class="hero-card">
          <img :src="tech.avatar || avatarFallback" class="hero-avatar" alt="" />
          <div class="hero-info">
            <div class="hero-name">{{ tech.name }}</div>
            <div class="hero-meta">
              <van-tag :type="statusTag(tech.status)" size="small">{{ statusLabel(tech.status) }}</van-tag>
              <span>⭐ {{ tech.rating }}</span>
            </div>
            <div class="hero-meta">📞 {{ tech.phone || '—' }}</div>
          </div>
        </div>

        <!-- 数据模块 -->
        <div class="card">
          <div class="card-title">📊 本月数据</div>
          <div class="stats-grid">
            <div class="stat"><span class="s-val">{{ tech.totalOrders || 0 }}</span><span class="s-label">总订单</span></div>
            <div class="stat"><span class="s-val">{{ tech.yearsOfExperience || tech.experience || '—' }}</span><span class="s-label">从业年限</span></div>
            <div class="stat"><span class="s-val">{{ tech.satisfactionRate || '—' }}%</span><span class="s-label">好评率</span></div>
          </div>
        </div>

        <!-- 编辑区域 -->
        <div class="card">
          <div class="card-title">✏️ 编辑档案</div>
          <van-field v-model="editDesc" label="个人简介" type="textarea" rows="3" placeholder="输入技师简介..." />
          <van-field v-model="editTags" label="服务标签" placeholder="如 #手法轻柔,#准时" />
          <van-button type="primary" size="large" round block :loading="saving" @click="handleSave" style="margin-top:16px">
            💾 保存设置
          </van-button>
          <p class="save-hint" v-if="saved">✅ {{ saved }}</p>
        </div>
      </template>

      <van-empty v-else description="技师不存在" />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { showToast } from 'vant'
import request from '@/utils/request'

const router = useRouter()
const route = useRoute()

const loading = ref(true)
const saving = ref(false)
const saved = ref('')
const tech = ref(null)
const editDesc = ref('')
const editTags = ref('')
const avatarFallback = 'data:image/svg+xml,' + encodeURIComponent('<svg xmlns="http://www.w3.org/2000/svg" width="200" height="200"><rect width="200" height="200" fill="#e74c3c"/><text x="100" y="115" text-anchor="middle" fill="#fff" font-size="90" font-family="sans-serif" font-weight="bold">技</text></svg>')

function statusLabel(s) { return { ONLINE:'在线', BUSY:'忙碌', OFFLINE:'离线', OFF_DUTY:'休息', RESIGNED:'离职' }[s] || s }
function statusTag(s) { return { ONLINE:'success', BUSY:'warning' }[s] || 'default' }

async function load() {
  const id = route.params.id || route.query.techId
  if (!id) { loading.value = false; return }
  try {
    const res = await request.get(`/technician/profile/${id}`)
    if (res.data?.data) {
      tech.value = res.data.data
      editDesc.value = tech.value.description || tech.value.intro || ''
      editTags.value = tech.value.tags || ''
    }
  } catch (e) { console.error('加载技师档案失败:', e) }
  finally { loading.value = false }
}

async function handleSave() {
  saving.value = true
  try {
    const res = await request.post('/technician/update-profile', {
      technicianId: (route.params.id || route.query.techId).toString(),
      description: editDesc.value,
      tags: editTags.value
    })
    if (res.data?.code === 0) {
      saved.value = '保存成功'
      showToast('档案已更新')
      setTimeout(() => saved.value = '', 3000)
    }
  } catch (e) { console.error('保存失败:', e) }
  finally { saving.value = false }
}

onMounted(load)
</script>

<style scoped>
.profile-page { min-height: 100vh; background: #f5f6fa; }
.page-loading { display: flex; justify-content: center; padding-top: 150px; }
.page-container { padding: 16px; }

.hero-card { display: flex; align-items: center; gap: 14px; background: #fff; border-radius: 12px; padding: 20px; box-shadow: 0 2px 12px rgba(0,0,0,0.06); margin-bottom: 12px; }
.hero-avatar { width: 64px; height: 64px; border-radius: 50%; object-fit: cover; }
.hero-name { font-size: 18px; font-weight: 700; }
.hero-meta { font-size: 13px; color: #969799; display: flex; align-items: center; gap: 8px; margin-top: 3px; }

.card { background: #fff; border-radius: 10px; padding: 16px; margin-bottom: 12px; box-shadow: 0 1px 8px rgba(0,0,0,0.04); }
.card-title { font-size: 15px; font-weight: 600; margin-bottom: 12px; }
.stats-grid { display: flex; justify-content: space-around; }
.stat { text-align: center; }
.s-val { font-size: 20px; font-weight: 700; color: #e74c3c; display: block; }
.s-label { font-size: 12px; color: #969799; margin-top: 2px; }
.save-hint { text-align: center; margin-top: 10px; font-size: 13px; color: #27ae60; }
</style>
