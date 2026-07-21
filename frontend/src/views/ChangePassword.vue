<template>
  <div class="page">
    <van-nav-bar title="修改密码" left-text="返回" left-arrow @click-left="$router.back()" fixed placeholder />

    <div class="form-wrap">
      <van-cell-group inset>
        <van-field v-model="oldPassword" type="password" label="旧密码" placeholder="请输入原密码" />
        <van-field v-model="newPassword" type="password" label="新密码" placeholder="至少6位" />
        <van-field v-model="confirmPassword" type="password" label="确认密码" placeholder="请再次输入新密码" />
      </van-cell-group>

      <div class="btn-wrap">
        <van-button type="danger" round block :loading="submitting" @click="handleSubmit">确认修改</van-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import axios from 'axios'

const router = useRouter()
const oldPassword = ref('')
const newPassword = ref('')
const confirmPassword = ref('')
const submitting = ref(false)

async function handleSubmit() {
  if (!oldPassword.value) { showToast('请输入旧密码'); return }
  if (!newPassword.value) { showToast('请输入新密码'); return }
  if (newPassword.value.length < 6) { showToast('新密码至少6位'); return }
  if (newPassword.value !== confirmPassword.value) { showToast('两次输入的密码不一致'); return }
  if (oldPassword.value === newPassword.value) { showToast('新密码不能与旧密码相同'); return }

  submitting.value = true
  try {
    const token = localStorage.getItem('token')
    const res = await axios.post('/api/auth/change-password', {
      oldPassword: oldPassword.value,
      newPassword: newPassword.value,
      confirmPassword: confirmPassword.value
    }, { headers: { Authorization: `Bearer ${token}` } })

    if (res.data.code === 0) {
      showToast({ message: '密码修改成功，请重新登录', icon: 'success', duration: 2000 })
      setTimeout(() => {
        localStorage.clear()
        router.replace('/login')
      }, 2000)
    }
  } catch (e) {
    const msg = e.response?.data?.message || '修改失败'
    showToast(msg)
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.page { min-height: 100vh; }
.form-wrap { padding: 20px 0; }
.form-wrap :deep(.van-cell-group) { background: rgba(255,255,255,0.05); }
.form-wrap :deep(.van-cell) { background: transparent; }
.form-wrap :deep(.van-field__label) { color: #aabbcc; width: 5em; }
.form-wrap :deep(.van-field__control) { color: #fff; }
.form-wrap :deep(.van-field__control::placeholder) { color: #556677; }
.btn-wrap { padding: 24px 16px; }
</style>
