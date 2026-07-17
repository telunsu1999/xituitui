<template>
  <div class="app-container">
    <router-view v-slot="{ Component }">
      <keep-alive>
        <component :is="Component" />
      </keep-alive>
    </router-view>
  </div>
</template>

<script setup>
// 技师端根组件
</script>

<style scoped>
.app-container {
  min-height: 100vh;
  background: #f5f6fa;
  max-width: 480px;
  margin: 0 auto;
  position: relative;
}
</style>
