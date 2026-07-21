<template>
  <div class="page">
    <van-nav-bar title="个人中心" left-text="返回" left-arrow @click-left="$router.back()" fixed placeholder />

    <div class="profile-area">
      <div class="avatar-wrap">
        <img :src="avatarUrl(userName)" class="avatar" alt="" />
      </div>
      <div class="user-name">{{ userName || '用户' }}</div>
    </div>

    <div class="menu-section">
      <van-cell title="📋 我的订单" is-link to="/orders" />
      <van-cell title="🔒 修改密码" is-link @click="goChangePwd" />
      <van-cell title="🚪 退出登录" @click="handleLogout" class="logout-cell" />
    </div>

    <van-action-sheet v-model:show="showConfirm" :actions="['确认退出']" cancel-text="取消" @select="doLogout" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import axios from 'axios'
import { avatarUrl } from '@/utils/images'

const router = useRouter()
const userName = ref('')
const showConfirm = ref(false)

onMounted(() => {
  userName.value = localStorage.getItem('userName') || localStorage.getItem('nickname') || '用户'
})

function goChangePwd() {
  router.push({ name: 'ChangePassword' })
}

function handleLogout() {
  showConfirm.value = true
}

async function doLogout() {
  try { const t = localStorage.getItem('token'); if (t) await axios.post('/api/auth/logout', {}, { headers: { Authorization: `Bearer ${t}` } }) } catch {}
  localStorage.clear()
  router.replace('/login')
  showToast('已退出登录')
}
</script>

<style scoped>
.page { min-height: 100vh; padding-bottom: 40px; }

.profile-area { display: flex; flex-direction: column; align-items: center; padding: 30px 0 20px; }
.avatar-wrap { margin-bottom: 10px; }
.avatar { width: 72px; height: 72px; border-radius: 50%; border: 2px solid var(--color-cyan); }
.user-name { font-size: 18px; font-weight: 600; color: #fff; }

.menu-section { margin: 0 14px; }
.menu-section :deep(.van-cell) { background: rgba(255,255,255,0.05); border-radius: 10px; margin-bottom: 8px; color: #fff; }
.menu-section :deep(.van-cell__title) { color: #fff; }
.logout-cell { --van-cell-color: #e74c3c; }
.menu-section :deep(.logout-cell .van-cell__title) { color: #e74c3c; }
</style>
