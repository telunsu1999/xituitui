<template>
  <div class="my-profile-page">
    <van-nav-bar title="👤 个人中心" left-text="返回" left-arrow @click-left="router.back()" fixed placeholder />

    <div class="page-container">
      <van-loading v-if="loading" class="page-loading" type="spinner" size="32" vertical>加载中...</van-loading>

      <template v-if="tech">
        <!-- 头像 + 姓名 -->
        <div class="hero-card">
          <img :src="tech.avatar || avatarUrl" class="hero-avatar" alt="" @click="openAvatarPicker" />
          <div class="hero-info">
            <div class="hero-name">{{ tech.name }}</div>
            <div class="hero-meta">
              <van-tag :type="statusTag(tech.status)" size="small">{{ statusLabel(tech.status) }}</van-tag>
              <span>⭐ {{ tech.rating }}</span>
            </div>
            <p class="avatar-hint">点击头像修改</p>
          </div>
        </div>

        <!-- 隐藏的文件选择器 -->
        <input ref="fileInput" type="file" accept="image/*" style="display:none" @change="onFileChange" />

        <!-- 数据 -->
        <div class="card">
          <div class="card-title">📊 我的数据</div>
          <div class="stats-grid">
            <div class="stat"><span class="sv">{{ tech.yearsOfExperience || tech.experience || '—' }}</span><span class="sl">从业年限</span></div>
            <div class="stat"><span class="sv">{{ tech.totalOrders || tech.serviceCount || 0 }}</span><span class="sl">总订单</span></div>
            <div class="stat"><span class="sv">{{ tech.satisfactionRate || '—' }}%</span><span class="sl">好评率</span></div>
          </div>
        </div>

        <!-- 编辑简介 -->
        <div class="card">
          <div class="card-title">✏️ 个人简介</div>
          <van-field v-model="editDesc" type="textarea" rows="3" placeholder="介绍一下自己..." />
          <van-button type="primary" size="large" round block :loading="saving" @click="handleSave" style="margin-top:14px">
            📤 提交审核
          </van-button>
          <p class="save-ok" v-if="okMsg">{{ okMsg }}</p>
        </div>

        <!-- 钱包入口 -->
        <div class="menu-card" @click="router.push({ name: 'Wallet' })">
          <span>💰 我的钱包</span>
          <van-icon name="arrow" />
        </div>
      </template>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import request from '@/utils/request'

const router = useRouter()

const loading = ref(true)
const saving = ref(false)
const okMsg = ref('')
const tech = ref(null)
const editDesc = ref('')
const fileInput = ref(null)

const avatarUrl = 'data:image/svg+xml,' + encodeURIComponent('<svg xmlns="http://www.w3.org/2000/svg" width="200" height="200"><rect width="200" height="200" fill="#e74c3c"/><text x="100" y="115" text-anchor="middle" fill="#fff" font-size="90" font-family="sans-serif" font-weight="bold">我</text></svg>')

function statusLabel(s) { return { ONLINE:'在线', BUSY:'忙碌', OFFLINE:'离线', OFF_DUTY:'休息', RESIGNED:'离职' }[s] || s }
function statusTag(s) { return { ONLINE:'success', BUSY:'warning' }[s] || 'default' }

function openAvatarPicker() { fileInput.value?.click() }

function onFileChange(e) {
  const f = e.target.files?.[0]
  if (!f) return
  const reader = new FileReader()
  reader.onload = (ev) => {
    const dataUri = ev.target.result
    tech.value.avatar = dataUri
    handleSave(dataUri)
  }
  reader.readAsDataURL(f)
}

async function load() {
  try {
    const res = await request.get('/profile/detail')
    if (res.data?.data) {
      tech.value = res.data.data
      editDesc.value = tech.value.description || tech.value.intro || ''
    }
  } catch (e) { console.error('加载失败:', e) }
  finally { loading.value = false }
}

async function handleSave(newAvatar) {
  saving.value = true
  try {
    const body = { description: editDesc.value }
    if (newAvatar) body.avatar = newAvatar
    const res = await request.post('/profile/update', body)
    if (res.data?.code === 0) {
      okMsg.value = '✅ 资料已更新'
      showToast('保存成功')
      setTimeout(() => okMsg.value = '', 3000)
    }
  } catch (e) { console.error('保存失败:', e) }
  finally { saving.value = false }
}

onMounted(load)
</script>

<style scoped>
.my-profile-page { min-height: 100vh; background: #f5f6fa; }
.page-loading { display: flex; justify-content: center; padding-top: 150px; }
.page-container { padding: 16px; }

.hero-card { display: flex; align-items: center; gap: 14px; background: #fff; border-radius: 12px; padding: 20px; box-shadow: 0 2px 12px rgba(0,0,0,0.06); margin-bottom: 12px; position: relative; }
.hero-avatar { width: 64px; height: 64px; border-radius: 50%; object-fit: cover; cursor: pointer; border: 2px solid #e74c3c; }
.hero-name { font-size: 18px; font-weight: 700; }
.hero-meta { font-size: 13px; color: #969799; display: flex; align-items: center; gap: 8px; margin-top: 3px; }
.avatar-hint { font-size: 11px; color: #c8c9cc; margin-top: 4px; }

.card { background: #fff; border-radius: 10px; padding: 16px; margin-bottom: 12px; box-shadow: 0 1px 8px rgba(0,0,0,0.04); }
.card-title { font-size: 15px; font-weight: 600; margin-bottom: 12px; }
.stats-grid { display: flex; justify-content: space-around; }
.stat { text-align: center; }
.sv { font-size: 20px; font-weight: 700; color: #e74c3c; display: block; }
.sl { font-size: 12px; color: #969799; margin-top: 2px; }
.save-ok { text-align: center; margin-top: 10px; font-size: 14px; color: #27ae60; }

.menu-card { display: flex; justify-content: space-between; align-items: center; background: #fff; border-radius: 10px; padding: 16px; font-size: 15px; font-weight: 600; box-shadow: 0 1px 8px rgba(0,0,0,0.04); cursor: pointer; }
</style>
