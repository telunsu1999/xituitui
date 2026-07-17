<template>
  <div class="app-container">
    <!-- 底部导航栏（门店管理专用） -->
    <div class="app-content">
      <router-view />
    </div>
    <van-tabbar v-model="activeTab" route active-color="#e74c3c" inactive-color="#999" placeholder safe-area-inset-bottom>
      <van-tabbar-item icon="chart-trending-o" to="/" replace>
        数据大盘
      </van-tabbar-item>
      <van-tabbar-item icon="orders-o" to="/orders" replace>
        订单管理
      </van-tabbar-item>
      <van-tabbar-item icon="manager-o" to="/technicians" replace>
        技师管理
      </van-tabbar-item>
      <van-tabbar-item icon="balance-o" to="/settlement" replace>
        资金结算
      </van-tabbar-item>
      <van-tabbar-item icon="records-o" to="/appeals" replace>
        申诉中心
      </van-tabbar-item>
    </van-tabbar>
  </div>
</template>

<script setup>
import { ref } from 'vue'

const activeTab = ref(0)
</script>

<style scoped>
.app-container {
  min-height: 100vh;
  background: #f5f6fa;
  display: flex;
  flex-direction: column;
}

.app-content {
  flex: 1;
  padding-bottom: 50px;
}
</style>
