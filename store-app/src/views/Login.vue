<template>
  <div class="login-page">
    <div class="login-card">
      <div class="logo-area">
        <span class="logo-icon">🏪</span>
        <h1 class="logo-text">门店管理后台</h1>
        <p class="logo-sub">喜推推 · 门店端</p>
      </div>

      <div class="input-group">
        <van-icon name="manager-o" size="18" color="#969799" />
        <input v-model="phone" placeholder="管理员账号" class="login-input" />
      </div>

      <div class="input-group">
        <van-icon name="lock" size="18" color="#969799" />
        <input v-model="password" type="password" placeholder="密码" class="login-input" />
      </div>

      <button class="btn-login" :disabled="loading" @click="handleLogin">
        {{ loading ? '登录中...' : '登录' }}
      </button>

      <p class="hint">管理员账号：admin / 密码：123456</p>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import axios from 'axios'

const router = useRouter()
const phone = ref('admin')
const password = ref('')
const loading = ref(false)

async function handleLogin() {
  if (!phone.value) { showToast('请输入账号'); return }
  loading.value = true
  try {
    const res = await axios.post('/api/auth/login-by-password', {
      phone: phone.value, password: password.value || '123456', role: 'STORE_ADMIN'
    })
    const data = res.data.data
    localStorage.setItem('token', data.token)
    localStorage.setItem('storeId', data.storeId || '1')
    localStorage.setItem('role', data.role)
    localStorage.setItem('userName', data.userName)

    showToast({ message: '登录成功', icon: 'success', duration: 1200 })
    setTimeout(() => router.push({ name: 'Dashboard' }), 600)
  } catch (e) {
    showToast(e.response?.data?.message || '登录失败')
  } finally { loading.value = false }
}
</script>

<style scoped>
.login-page { min-height: 100vh; display: flex; align-items: center; justify-content: center; background: #f5f6fa; padding: 20px; }
.login-card { width: 100%; max-width: 360px; background: #fff; border-radius: 16px; padding: 32px 24px; box-shadow: 0 4px 24px rgba(0,0,0,0.06); }
.logo-area { text-align: center; margin-bottom: 24px; }
.logo-icon { font-size: 36px; }
.logo-text { font-size: 24px; font-weight: 700; color: #323233; }
.logo-sub { font-size: 13px; color: #969799; margin-top: 2px; }
.input-group { display: flex; align-items: center; gap: 10px; background: #f7f8fa; border-radius: 10px; padding: 10px 14px; margin-bottom: 12px; }
.login-input { flex: 1; background: none; border: none; font-size: 15px; outline: none; color: #323233; }
.login-input::placeholder { color: #c8c9cc; }
.btn-login { width: 100%; height: 46px; border: none; border-radius: 23px; background: linear-gradient(135deg, #e74c3c, #c0392b); color: #fff; font-size: 16px; font-weight: 600; cursor: pointer; margin-top: 6px; }
.btn-login:disabled { opacity: 0.4; cursor: not-allowed; }
.btn-login:active { transform: scale(0.96); }
.hint { text-align: center; font-size: 12px; color: #c8c9cc; margin-top: 12px; }
</style>
