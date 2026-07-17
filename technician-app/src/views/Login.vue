<template>
  <div class="login-page">
    <div class="login-card">
      <div class="logo-area">
        <span class="logo-icon">🔧</span>
        <h1 class="logo-text">技师工作台</h1>
        <p class="logo-sub">喜推推 · 技师端</p>
      </div>

      <div class="input-group">
        <van-icon name="phone-o" size="18" />
        <input v-model="phone" type="tel" maxlength="11" placeholder="请输入手机号" class="login-input" />
      </div>

      <div class="login-tabs">
        <span :class="{ on: mode === 'sms' }" @click="mode = 'sms'">验证码登录</span>
        <span :class="{ on: mode === 'password' }" @click="mode = 'password'">密码登录</span>
      </div>

      <template v-if="mode === 'sms'">
        <div class="input-group">
          <van-icon name="shield-o" size="18" />
          <input v-model="code" type="text" maxlength="6" placeholder="验证码" class="login-input" />
          <button class="sms-btn" :disabled="smsCountdown > 0" @click="sendSms">
            {{ smsCountdown > 0 ? `${smsCountdown}s` : '获取验证码' }}
          </button>
        </div>
      </template>

      <template v-else>
        <div class="input-group">
          <van-icon name="lock" size="18" />
          <input v-model="password" type="password" placeholder="密码（默认 123456）" class="login-input" />
        </div>
      </template>

      <button class="btn-login" :disabled="loading" @click="handleLogin">
        {{ loading ? '登录中...' : (mode === 'sms' ? '登录' : '登录') }}
      </button>
      <p class="hint" v-if="mode === 'password'">默认密码：123456</p>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import axios from 'axios'

const router = useRouter()
const phone = ref('')
const code = ref('')
const password = ref('')
const mode = ref('password')
const loading = ref(false)
const smsCountdown = ref(0)

const http = axios.create()

async function sendSms() {
  try {
    await axios.post('/api/auth/send-sms', { phone: phone.value })
    showToast('验证码已发送，请查看后端控制台')
    smsCountdown.value = 60
    const t = setInterval(() => { smsCountdown.value--; if (smsCountdown.value <= 0) clearInterval(t) }, 1000)
  } catch (e) { showToast('发送失败') }
}

async function handleLogin() {
  if (!phone.value) { showToast('请输入手机号'); return }
  loading.value = true
  try {
    let res
    if (mode.value === 'sms') {
      if (!code.value) { showToast('请输入验证码'); loading.value = false; return }
      res = await axios.post('/api/auth/login-by-sms', { phone: phone.value, code: code.value, role: 'TECHNICIAN' })
    } else {
      res = await axios.post('/api/auth/login-by-password', { phone: phone.value, password: password.value || '123456', role: 'TECHNICIAN' })
    }

    const data = res.data.data
    localStorage.setItem('token', data.token)
    localStorage.setItem('techId', data.userId)
    localStorage.setItem('techName', data.userName)
    localStorage.setItem('role', data.role)
    if (data.storeId) localStorage.setItem('storeId', data.storeId)

    showToast({ message: `欢迎，${data.userName}！`, icon: 'success', duration: 1500 })
    setTimeout(() => router.push({ name: 'Home' }), 800)
  } catch (e) {
    const msg = e.response?.data?.message || '登录失败'
    showToast(msg)
    // 若提示未绑定门店，不清除已输入的手机号
  } finally { loading.value = false }
}
</script>

<style scoped>
.login-page { min-height: 100vh; display: flex; align-items: center; justify-content: center; background: #f5f6fa; padding: 20px; }
.login-card { width: 100%; max-width: 360px; background: #fff; border-radius: 16px; padding: 32px 24px; box-shadow: 0 4px 24px rgba(0,0,0,0.06); }
.logo-area { text-align: center; margin-bottom: 24px; }
.logo-icon { font-size: 36px; }
.logo-text { font-size: 24px; font-weight: 700; color: #323233; margin-top: 6px; }
.logo-sub { font-size: 13px; color: #969799; margin-top: 2px; }

.login-tabs { display: flex; gap: 16px; margin-bottom: 12px; }
.login-tabs span { font-size: 13px; color: #969799; cursor: pointer; padding-bottom: 4px; border-bottom: 2px solid transparent; }
.login-tabs span.on { color: #e74c3c; border-bottom-color: #e74c3c; }

.input-group { display: flex; align-items: center; gap: 10px; background: #f7f8fa; border-radius: 10px; padding: 10px 14px; margin-bottom: 12px; }
.login-input { flex: 1; background: none; border: none; font-size: 15px; outline: none; color: #323233; }
.login-input::placeholder { color: #c8c9cc; }

.sms-btn { flex-shrink: 0; background: #e74c3c; color: #fff; border: none; font-size: 12px; padding: 6px 12px; border-radius: 8px; cursor: pointer; white-space: nowrap; }
.sms-btn:disabled { opacity: 0.4; cursor: not-allowed; }

.btn-login { width: 100%; height: 46px; border: none; border-radius: 23px; background: linear-gradient(135deg, #e74c3c, #c0392b); color: #fff; font-size: 16px; font-weight: 600; cursor: pointer; margin-top: 6px; }
.btn-login:disabled { opacity: 0.4; cursor: not-allowed; }
.btn-login:active { transform: scale(0.96); }
.hint { text-align: center; font-size: 12px; color: #c8c9cc; margin-top: 12px; }
</style>
