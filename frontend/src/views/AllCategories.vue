<template>
  <div class="page">
    <van-nav-bar title="全部分类" left-text="返回" left-arrow @click-left="$router.back()" fixed placeholder />

    <van-loading v-if="loading" class="page-loading" type="spinner" size="28" color="#00D4FF" vertical>加载中...</van-loading>

    <template v-else>
      <div class="summary-bar">共 {{ categories.length }} 个分类</div>

      <div class="cat-grid">
        <div v-for="cat in categories" :key="cat.name" class="glass-card cat-card" @click="goCategory(cat)">
          <div class="cat-icon-wrap">
            <img :src="catIcon(cat.name)" class="cat-icon" alt="" />
          </div>
          <div class="cat-name">{{ cat.name }}</div>
          <div class="cat-count">{{ cat.count }} 个服务</div>
          <van-icon name="arrow" size="14" color="#556677" class="cat-arrow" />
        </div>
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import request from '@/utils/request'
import { categoryIconUrl } from '@/utils/images'

const router = useRouter()
const loading = ref(true)
const categories = ref([])

function catIcon(name) {
  return categoryIconUrl(name, 56)
}

async function loadCategories() {
  try {
    const res = await request.get('/api/user/service/categories-all')
    if (res.data?.data) categories.value = res.data.data
  } catch {
    showToast('加载失败')
  } finally {
    loading.value = false
  }
}

function goCategory(cat) {
  router.push({ path: '/service-list', query: { category: cat.name, name: cat.name } })
}

onMounted(loadCategories)
</script>

<style scoped>
.page { min-height: 100vh; padding-bottom: 40px; }
.page-loading { display: flex; justify-content: center; padding-top: 150px; }

.summary-bar { padding: 12px 16px; font-size: 13px; color: #8899aa; }

.cat-grid { padding: 0 14px; display: grid; grid-template-columns: 1fr 1fr; gap: 10px; }

.cat-card { padding: 16px 12px; text-align: center; cursor: pointer; position: relative; }
.cat-card:active { transform: scale(0.97); background: rgba(255,255,255,0.08); }

.cat-icon-wrap { margin-bottom: 8px; }
.cat-icon { width: 48px; height: 48px; border-radius: 12px; }

.cat-name { font-size: 15px; font-weight: 600; color: #fff; margin-bottom: 4px; }
.cat-count { font-size: 12px; color: #8899aa; }

.cat-arrow { position: absolute; top: 10px; right: 10px; }
</style>
