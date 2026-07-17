<template>
  <div class="app-root">
    <router-view v-slot="{ Component }">
      <transition name="fade" mode="out-in">
        <component :is="Component" />
      </transition>
    </router-view>
  </div>
</template>

<script setup>
</script>

<style>
.fade-enter-active, .fade-leave-active { transition: opacity 0.2s ease; }
.fade-enter-from, .fade-leave-to { opacity: 0; }

.app-root {
  position: relative;
  min-height: 100vh;
  background: linear-gradient(135deg, #0B1832 0%, #122340 50%, #1A365D 100%);
  background-attachment: fixed;
}
.app-root::before {
  content: '';
  position: fixed; inset: 0; z-index: 0; pointer-events: none;
  background-image:
    radial-gradient(circle at 30% 20%, rgba(0, 212, 255, 0.04) 0%, transparent 40%),
    radial-gradient(circle at 70% 60%, rgba(255, 51, 102, 0.03) 0%, transparent 40%),
    repeating-linear-gradient(0deg, transparent, transparent 1px, rgba(0,212,255,0.015) 1px, rgba(0,212,255,0.015) 2px),
    repeating-linear-gradient(90deg, transparent, transparent 1px, rgba(0,212,255,0.01) 1px, rgba(0,212,255,0.01) 2px);
  background-size: 100% 100%, 100% 100%, 100% 40px, 40px 100%;
}
</style>
