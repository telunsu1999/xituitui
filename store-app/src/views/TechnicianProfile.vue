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

        <!-- Tab 切换 -->
        <van-tabs v-model:active="activeTab" color="#e74c3c" title-active-color="#e74c3c">
          <!-- Tab 1: 档案编辑 -->
          <van-tab title="档案编辑">
            <div class="card">
              <div class="card-title">📊 本月数据</div>
              <div class="stats-grid">
                <div class="stat"><span class="s-val">{{ tech.totalOrders || 0 }}</span><span class="s-label">总订单</span></div>
                <div class="stat"><span class="s-val">{{ tech.yearsOfExperience || tech.experience || '—' }}</span><span class="s-label">从业年限</span></div>
                <div class="stat"><span class="s-val">{{ tech.satisfactionRate || '—' }}%</span><span class="s-label">好评率</span></div>
              </div>
            </div>

            <div class="card">
              <div class="card-title">✏️ 编辑档案</div>
              <van-field v-model="editDesc" label="个人简介" type="textarea" rows="3" placeholder="输入技师简介..." />
              <van-field v-model="editTags" label="服务标签" placeholder="如 #手法轻柔,#准时" />
              <van-button type="primary" size="large" round block :loading="saving" @click="handleSave" style="margin-top:16px">
                💾 保存设置
              </van-button>
              <p class="save-hint" v-if="saved">✅ {{ saved }}</p>
            </div>
          </van-tab>

          <!-- Tab 2: 服务开通与计件 -->
          <van-tab title="服务开通">
            <div class="card">
              <div class="card-title">💼 服务开通与计件</div>
              <p class="card-desc">开启下列服务，技师才可接相应订单。关闭的服务将不对该技师开放。</p>

              <van-loading v-if="svcLoading" size="20" style="margin:12px auto;display:block" />

              <div v-else class="svc-config-list">
                <div v-for="item in allServices" :key="item.id"
                     :class="['svc-config-item', { active: getLink(item.id)?.isActive }]">
                  <div class="sci-left">
                    <span class="sci-name">{{ item.name }}</span>
                    <span class="sci-price">¥{{ item.price }} · {{ item.duration }}分钟</span>
                  </div>

                  <div class="sci-mid">
                    <van-switch
                      :model-value="!!getLink(item.id)?.isActive"
                      active-color="#27ae60"
                      size="22px"
                      @update:model-value="(val) => toggleService(item, val)"
                    />
                  </div>

                  <div class="sci-rate" v-if="!!getLink(item.id)?.isActive">
                    <input
                      type="number"
                      class="rate-input"
                      :value="linkRate(item.id)"
                      @change="(e) => updateRate(item, e.target.value)"
                      min="1" max="100"
                      placeholder="70"
                    />
                    <span class="rate-unit">%</span>
                  </div>

                  <van-button
                    v-if="!!getLink(item.id)?.isActive"
                    size="mini" type="primary" round
                    :loading="savingId === item.id"
                    @click="saveBind(item)"
                  >
                    保存
                  </van-button>
                </div>
              </div>
            </div>
          </van-tab>
        </van-tabs>
      </template>

      <van-empty v-else description="技师不存在" />
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { showToast } from 'vant'
import request from '@/utils/request'

const router = useRouter()
const route = useRoute()

const techId = computed(() => Number(route.params.id) || Number(route.query.techId) || 0)

const loading = ref(true)
const saving = ref(false)
const saved = ref('')
const activeTab = ref(0)
const tech = ref(null)
const editDesc = ref('')
const editTags = ref('')

// 服务配置
const svcLoading = ref(false)
const allServices = ref([])
const techLinks = ref([])
const pendingRates = ref({})
const savingId = ref(null)

const avatarFallback = 'data:image/svg+xml,' + encodeURIComponent('<svg xmlns="http://www.w3.org/2000/svg" width="200" height="200"><rect width="200" height="200" fill="#e74c3c"/><text x="100" y="115" text-anchor="middle" fill="#fff" font-size="90" font-family="sans-serif" font-weight="bold">技</text></svg>')

function statusLabel(s) { return { ONLINE:'在线', BUSY:'忙碌', OFFLINE:'离线', OFF_DUTY:'休息', RESIGNED:'离职' }[s] || s }
function statusTag(s) { return { ONLINE:'success', BUSY:'warning' }[s] || 'default' }

function getLink(svcId) { return techLinks.value.find(l => l.serviceItemId === svcId) }
function linkRate(svcId) {
  const l = getLink(svcId)
  if (pendingRates.value[svcId] !== undefined) return pendingRates.value[svcId]
  return l?.commissionRate ? Math.round(Number(l.commissionRate) * 100) : 70
}

async function load() {
  if (!techId.value) { loading.value = false; return }
  try {
    const res = await request.get(`/technician/profile/${techId.value}`)
    if (res.data?.data) {
      tech.value = res.data.data
      editDesc.value = tech.value.description || tech.value.intro || ''
      editTags.value = tech.value.tags || ''
    }
  } catch (e) { console.error(e) }
  finally { loading.value = false }

  // 加载服务配置
  svcLoading.value = true
  try {
    const [svcRes, linkRes] = await Promise.all([
      request.get('/service-items'),
      request.get(`/technician/services/${techId.value}`)
    ])
    if (svcRes.data?.data) allServices.value = svcRes.data.data
    if (linkRes.data?.data) techLinks.value = linkRes.data.data
  } catch (e) { console.error(e) }
  finally { svcLoading.value = false }
}

async function handleSave() {
  saving.value = true
  try {
    const res = await request.post('/technician/update-profile', {
      technicianId: String(techId.value),
      description: editDesc.value,
      tags: editTags.value
    })
    if (res.data?.code === 0) {
      saved.value = '保存成功'
      showToast('档案已更新')
      setTimeout(() => saved.value = '', 3000)
    }
  } catch (e) { console.error(e) }
  finally { saving.value = false }
}

function toggleService(item, active) {
  if (active) {
    // 打开服务：默认比例70
    pendingRates.value[item.id] = 70
    // 如果已有link则更新active
    const l = getLink(item.id)
    if (l) {
      l.isActive = true
      l.commissionRate = 0.7
    } else {
      // 虚拟添加
      techLinks.value.push({
        serviceItemId: item.id, isActive: true, commissionRate: 0.7
      })
    }
    saveBind(item)
  } else {
    // 关闭
    unbindService(item)
  }
}

function updateRate(item, val) {
  const n = parseInt(val) || 0
  pendingRates.value[item.id] = Math.max(0, Math.min(100, n))
}

async function saveBind(item) {
  const rate = pendingRates.value[item.id] !== undefined
    ? pendingRates.value[item.id] : linkRate(item.id)
  savingId.value = item.id
  try {
    const res = await request.post('/technician/service/bind', {
      technicianId: techId.value,
      serviceItemId: item.id,
      commissionRate: String(rate / 100)
    })
    if (res.data?.code === 0) {
      // 更新本地 link 列表
      const l = getLink(item.id)
      if (l) {
        l.isActive = true
        l.commissionRate = res.data.data.commissionRate
      } else {
        techLinks.value.push({
          serviceItemId: item.id,
          isActive: true,
          commissionRate: res.data.data.commissionRate
        })
      }
      delete pendingRates.value[item.id]
      showToast('配置生效')
    }
  } catch (e) { console.error(e) }
  finally { savingId.value = null }
}

async function unbindService(item) {
  try {
    const res = await request.post('/technician/service/unbind', {
      technicianId: techId.value,
      serviceItemId: item.id
    })
    if (res.data?.code === 0) {
      const l = getLink(item.id)
      if (l) l.isActive = false
      showToast('已关闭此服务')
    }
  } catch (e) { console.error(e) }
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
.card-desc { font-size: 13px; color: #969799; margin-bottom: 12px; line-height: 1.6; }
.stats-grid { display: flex; justify-content: space-around; }
.stat { text-align: center; }
.s-val { font-size: 20px; font-weight: 700; color: #e74c3c; display: block; }
.s-label { font-size: 12px; color: #969799; margin-top: 2px; }
.save-hint { text-align: center; margin-top: 10px; font-size: 13px; color: #27ae60; }

/* 服务配置列表 */
.svc-config-list { display: flex; flex-direction: column; gap: 8px; }
.svc-config-item {
  display: flex; align-items: center; gap: 8px;
  padding: 12px; border-radius: 10px;
  background: #f9fafb; border: 1px solid #f0f0f0;
  transition: border-color 0.2s;
}
.svc-config-item.active { border-color: #27ae60; background: #f6fff6; }
.sci-left { flex: 1; min-width: 0; }
.sci-name { font-size: 14px; font-weight: 600; color: #323233; display: block; }
.sci-price { font-size: 12px; color: #969799; }
.sci-mid { flex-shrink: 0; }
.sci-rate { display: flex; align-items: center; gap: 2px; flex-shrink: 0; }
.rate-input { width: 48px; text-align: center; border: 1px solid #e2e8f0; border-radius: 6px; padding: 4px 6px; font-size: 14px; color: #323233; outline: none; }
.rate-input:focus { border-color: #e74c3c; }
.rate-unit { font-size: 13px; color: #969799; font-weight: 600; }
</style>
