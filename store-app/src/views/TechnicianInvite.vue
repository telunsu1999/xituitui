<template>
  <div class="invite-page">
    <van-nav-bar title="添加/邀请技师" left-text="返回" left-arrow @click-left="$router.back()" fixed placeholder />

    <div class="page-container">
      <!-- 说明卡片 -->
      <div class="hint-card">
        <van-icon name="info-o" size="16" color="#1989fa" />
        <span>输入技师手机号，系统将自动创建账号并绑定到本门店</span>
      </div>

      <!-- 表单 -->
      <div class="form-card">
        <van-cell-group inset>
          <van-field
            v-model="form.phone"
            label="手机号"
            placeholder="请输入技师手机号"
            type="tel"
            maxlength="11"
            :rules="[{ required: true, message: '请输入手机号' }, { pattern: /^1\d{10}$/, message: '请输入正确的11位手机号' }]"
            clearable
          >
            <template #left-icon>
              <van-icon name="phone-o" size="18" color="#969799" />
            </template>
          </van-field>

          <van-field
            v-model="form.realName"
            label="真实姓名"
            placeholder="请输入技师真实姓名"
            :rules="[{ required: true, message: '请输入真实姓名' }]"
            clearable
          >
            <template #left-icon>
              <van-icon name="user-o" size="18" color="#969799" />
            </template>
          </van-field>

          <van-field
            v-model="form.password"
            label="初始密码"
            placeholder="不填则默认为 123456"
            type="password"
            clearable
          >
            <template #left-icon>
              <van-icon name="lock" size="18" color="#969799" />
            </template>
          </van-field>
        </van-cell-group>

        <div class="btn-area">
          <van-button
            type="danger"
            round
            block
            :loading="submitting"
            loading-text="提交中..."
            @click="handleSubmit"
          >
            立即邀请开通
          </van-button>
        </div>
      </div>

      <!-- 邀请记录提示 -->
      <div class="tips-card">
        <p class="tips-title">📌 说明</p>
        <ul>
          <li>若手机号尚未注册，系统将自动创建技师账号并绑定本门店</li>
          <li>若手机号已被注册，系统将自动将其绑定为本门店技师</li>
          <li>默认密码为 <strong>123456</strong>，技师可使用手机号+密码登录</li>
          <li>开通后，技师即可登录技师端接单</li>
        </ul>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { showToast, showSuccessToast } from 'vant'
import request from '@/utils/request'

const submitting = ref(false)

const form = reactive({
  phone: '',
  realName: '',
  password: ''
})

function validate() {
  if (!form.phone) {
    showToast('请输入手机号')
    return false
  }
  if (!/^1\d{10}$/.test(form.phone)) {
    showToast('请输入正确的11位手机号')
    return false
  }
  if (!form.realName || !form.realName.trim()) {
    showToast('请输入技师真实姓名')
    return false
  }
  return true
}

async function handleSubmit() {
  if (!validate()) return

  submitting.value = true
  try {
    const storeId = localStorage.getItem('storeId') || '1'
    const payload = {
      phone: form.phone,
      realName: form.realName.trim(),
      storeId: Number(storeId)
    }
    // 如果填写了密码，也传给后端
    if (form.password) {
      payload.password = form.password
    }

    const res = await request.post('/technician/invite', payload)

    if (res.data?.code === 0) {
      const msg = res.data.message || '技师邀请成功，账号已开通'
      showSuccessToast(msg)

      // 如果是已存在的技师，给出额外提示
      if (res.data.data?.newAccount === false) {
        setTimeout(() => {
          showToast({ message: '该手机号已被注册，已自动绑定为您的技师', duration: 2500 })
        }, 1500)
      }

      // 清空表单
      form.phone = ''
      form.realName = ''
      form.password = ''
    }
  } catch (e) {
    // 错误已在 request 拦截器中处理
    console.error('邀请技师失败:', e)
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.invite-page {
  min-height: 100vh;
  background: #f5f6fa;
}

.page-container {
  padding: 16px;
}

.hint-card {
  display: flex;
  align-items: center;
  gap: 8px;
  background: #ecf5ff;
  border-radius: 10px;
  padding: 12px 16px;
  margin-bottom: 16px;
  font-size: 13px;
  color: #1989fa;
  line-height: 1.5;
}

.form-card {
  background: #fff;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 1px 8px rgba(0,0,0,0.04);
}

.btn-area {
  padding: 20px 16px 24px;
}

.tips-card {
  margin-top: 20px;
  background: #fffbe6;
  border-radius: 10px;
  padding: 16px;
  font-size: 13px;
  color: #7d6e2e;
  line-height: 1.6;
}

.tips-title {
  font-weight: 600;
  margin-bottom: 6px;
  font-size: 14px;
}

.tips-card ul {
  padding-left: 16px;
  margin: 0;
}

.tips-card li {
  margin-bottom: 4px;
}

.tips-card strong {
  color: #323233;
}
</style>
