<template>
  <div class="login-page">
    <div class="login-bg"></div>
    <div class="login-card">
      <div class="logo-area">
        <span class="logo-icon">⚡</span>
        <h1 class="logo-text">喜推推</h1>
        <p class="logo-sub">本地生活服务平台</p>
      </div>

      <!-- 角色选择 -->
      <div class="role-tabs">
        <span :class="['role-tab', { on: role === 'USER' }]" @click="role = 'USER'">用户登录</span>
        <span :class="['role-tab', { on: role === 'TECHNICIAN' }]" @click="role = 'TECHNICIAN'">技师登录</span>
      </div>

      <!-- 手机号 -->
      <div class="input-group">
        <van-icon name="phone-o" size="18" color="#8899aa" />
        <input v-model="phone" type="tel" maxlength="11" placeholder="请输入手机号" class="login-input" />
      </div>

      <!-- Tab: 验证码 / 密码 -->
      <div class="login-tabs">
        <span :class="{ on: mode === 'sms' }" @click="mode = 'sms'">验证码登录</span>
        <span :class="{ on: mode === 'password' }" @click="mode = 'password'">密码登录</span>
      </div>

      <!-- 验证码 -->
      <template v-if="mode === 'sms'">
        <div class="input-group">
          <van-icon name="shield-o" size="18" color="#8899aa" />
          <input v-model="code" type="text" maxlength="6" placeholder="请输入验证码" class="login-input" />
          <button class="sms-btn" :disabled="smsCountdown > 0" @click="sendSms">
            {{ smsCountdown > 0 ? `${smsCountdown}s` : '获取验证码' }}
          </button>
        </div>
      </template>

      <!-- 密码 -->
      <template v-else>
        <div class="input-group">
          <van-icon name="lock" size="18" color="#8899aa" />
          <input v-model="password" type="password" placeholder="请输入密码（默认 123456）" class="login-input" />
        </div>
      </template>

      <button class="btn-login" :disabled="loading" @click="handleLogin">
        {{ loading ? '登录中...' : (mode === 'sms' ? '登录/注册' : '登录') }}
      </button>

      <p class="hint-text" v-if="mode === 'password'">默认密码：123456</p>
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
const role = ref('USER')
const mode = ref('sms')
const loading = ref(false)
const smsCountdown = ref(0)

const api = axios.create({ baseURL: '/api' })

async function sendSms() {
  if (!/^1[3-9]\d{9}$/.test(phone.value)) { showToast('请输入正确的手机号'); return }
  try {
    await api.post('/auth/send-sms', { phone: phone.value })
    showToast('验证码已发送，请查看控制台日志')
    smsCountdown.value = 60
    const t = setInterval(() => { smsCountdown.value--; if (smsCountdown.value <= 0) clearInterval(t) }, 1000)
  } catch (e) { showToast(e.response?.data?.message || '发送失败') }
}

async function handleLogin() {
  if (!phone.value) { showToast('请输入手机号'); return }
  loading.value = true
  try {
    let res
    if (mode.value === 'sms') {
      if (!code.value) { showToast('请输入验证码'); loading.value = false; return }
      res = await api.post('/auth/login-by-sms', { phone: phone.value, code: code.value, role: role.value })
    } else {
      res = await api.post('/auth/login-by-password', { phone: phone.value, password: password.value || '123456', role: role.value })
    }

    const data = res.data.data
    // 存 Token
    localStorage.setItem('token', data.token)
    localStorage.setItem('userId', data.userId)
    localStorage.setItem('userName', data.userName)
    localStorage.setItem('role', data.role)
    if (data.storeId) localStorage.setItem('storeId', data.storeId)

    showToast({ message: `欢迎回来，${data.userName}！`, icon: 'success', duration: 1500 })
    setTimeout(() => router.push({ name: 'Home' }), 800)
  } catch (e) {
    const msg = e.response?.data?.message || '登录失败'
    showToast(msg)
  } finally { loading.value = false }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh; display: flex; align-items: center; justify-content: center;
  background: linear-gradient(135deg, #0B1832 0%, #122340 50%, #1A365D 100%);
  position: relative; padding: 20px;
}
.login-bg {
  position: fixed; inset: 0; pointer-events: none;
  background-image: radial-gradient(circle at 30% 20%, rgba(0,212,255,0.04) 0%, transparent 40%),
                    radial-gradient(circle at 70% 60%, rgba(255,51,102,0.03) 0%, transparent 40%);
}
.login-card {
  position: relative; z-index: 1; width: 100%; max-width: 380px;
  background: rgba(255,255,255,0.05); backdrop-filter: blur(16px);
  border: 1px solid rgba(255,255,255,0.1); border-radius: 20px; padding: 32px 24px;
}
.logo-area { text-align: center; margin-bottom: 24px; }
.logo-icon { font-size: 40px; }
.logo-text { font-size: 28px; font-weight: 800; color: #fff; letter-spacing: 3px; margin: 8px 0 4px; }
.logo-sub { font-size: 13px; color: #556677; }

.role-tabs { display: flex; margin-bottom: 16px; border-radius: 12px; overflow: hidden; border: 1px solid rgba(255,255,255,0.1); }
.role-tab { flex: 1; text-align: center; padding: 8px 0; font-size: 13px; color: #556677; cursor: pointer; transition: all 0.2s; }
.role-tab.on { background: rgba(0,212,255,0.12); color: #00D4FF; font-weight: 600; }

.login-tabs { display: flex; gap: 16px; margin-bottom: 12px; }
.login-tabs span { font-size: 13px; color: #556677; cursor: pointer; padding-bottom: 4px; border-bottom: 2px solid transparent; }
.login-tabs span.on { color: #00D4FF; border-bottom-color: #00D4FF; }

.input-group { display: flex; align-items: center; gap: 10px; background: rgba(255,255,255,0.06); border: 1px solid rgba(255,255,255,0.08); border-radius: 12px; padding: 10px 14px; margin-bottom: 12px; }
.login-input { flex: 1; background: none; border: none; color: #fff; font-size: 15px; outline: none; }
.login-input::placeholder { color: #556677; }

.sms-btn { flex-shrink: 0; background: rgba(0,212,255,0.12); border: 1px solid rgba(0,212,255,0.2); color: #00D4FF; font-size: 12px; padding: 6px 12px; border-radius: 8px; cursor: pointer; white-space: nowrap; }
.sms-btn:disabled { opacity: 0.4; cursor: not-allowed; }

.btn-login { width: 100%; height: 46px; border: none; border-radius: 23px; background: linear-gradient(135deg, #0088cc, #00D4FF); color: #0B1832; font-size: 16px; font-weight: 700; cursor: pointer; margin-top: 6px; box-shadow: 0 0 20px rgba(0,212,255,0.25); transition: all 0.2s; }
.btn-login:disabled { opacity: 0.4; cursor: not-allowed; }
.btn-login:active { transform: scale(0.96); }

.hint-text { text-align: center; font-size: 12px; color: #334455; margin-top: 12px; }
</style>
