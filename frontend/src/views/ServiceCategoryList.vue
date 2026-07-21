<template>
  <div class="page">
    <van-nav-bar :title="categoryName || '服务列表'" left-text="返回" left-arrow @click-left="$router.back()" fixed placeholder />

    <!-- 加载中 -->
    <van-loading v-if="loading" class="page-loading" type="spinner" size="28" color="#00D4FF" vertical>加载中...</van-loading>

    <!-- 空状态 -->
    <van-empty v-else-if="services.length === 0" description="该分类暂无服务" />

    <!-- 服务列表 -->
    <template v-else>
      <div class="summary-bar">共 {{ services.length }} 个服务</div>

      <div class="svc-list">
        <div v-for="svc in services" :key="svc.serviceItemId" class="glass-card svc-card" @click="goDetail(svc)">
          <div class="svc-cover">
            <img :src="coverImg(svc)" class="cover-img" alt="" />
          </div>
          <div class="svc-body">
            <div class="svc-name">{{ svc.name }}</div>
            <div class="svc-desc">{{ svc.description || '暂无描述' }}</div>
            <div class="svc-meta">
              <span class="svc-duration"><van-icon name="clock-o" size="13" /> {{ svc.duration || 0 }}分钟</span>
              <span class="svc-price neon-pink">¥{{ svc.price }}</span>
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
import { useRoute, useRouter } from 'vue-router'
import { showToast } from 'vant'
import request from '@/utils/request'
import { categoryIconUrl } from '@/utils/images'

const route = useRoute()
const router = useRouter()

const loading = ref(true)
const categoryName = ref(route.query.name || route.query.categoryName || '')
const services = ref([])

function coverImg(svc) {
  return categoryIconUrl(svc.name, 120)
}

async function loadServices() {
  const category = route.query.category || ''
  if (!category) {
    showToast('未指定分类')
    loading.value = false
    return
  }
  categoryName.value = route.query.name || category

  try {
    const res = await request.get('/api/user/service/list-by-category', { params: { category } })
    if (res.data?.data) services.value = res.data.data
  } catch {
    showToast('加载失败')
  } finally {
    loading.value = false
  }
}

function goDetail(svc) {
  router.push({ name: 'ServiceDetail', params: { id: svc.serviceItemId } })
}

onMounted(loadServices)
</script>

<style scoped>
.page { min-height: 100vh; }
.page-loading { display: flex; justify-content: center; padding-top: 150px; }

.summary-bar { padding: 12px 16px; font-size: 13px; color: #8899aa; }

.svc-list { padding: 0 14px 40px; display: flex; flex-direction: column; gap: 10px; }

.svc-card { display: flex; align-items: center; gap: 12px; padding: 12px; cursor: pointer; }
.svc-card:active { transform: scale(0.98); background: rgba(255,255,255,0.08); }

.svc-cover { flex-shrink: 0; width: 80px; height: 80px; border-radius: 12px; overflow: hidden; background: rgba(255,255,255,0.05); }
.cover-img { width: 100%; height: 100%; object-fit: cover; }

.svc-body { flex: 1; min-width: 0; }
.svc-name { font-size: 15px; font-weight: 600; color: #fff; }
.svc-desc { font-size: 12px; color: #8899aa; margin: 4px 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.svc-meta { display: flex; justify-content: space-between; align-items: center; }
.svc-duration { font-size: 12px; color: #556677; display: flex; align-items: center; gap: 3px; }
.svc-price { font-size: 18px; font-weight: 700; }
</style>
