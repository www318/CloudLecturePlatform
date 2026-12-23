<script setup lang="ts">
import { RouterView } from 'vue-router'
import { loadingState } from '@/utils/loading'
</script>

<template>
  <div v-if="loadingState.isLoading" class="global-progress-bar" :style="{ width: loadingState.progress + '%' }"></div>
  <RouterView />
</template>

<style>
.global-progress-bar {
  position: fixed;
  top: 0;
  left: 0;
  height: 3px;
  background: linear-gradient(to right, #FF6A88, #764ba2);
  z-index: 9999;
  transition: width 0.3s ease, opacity 0.5s ease;
  box-shadow: 0 0 10px rgba(255, 106, 136, 0.5);
}

body {
  margin: 0;
  padding: 0;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
  -webkit-font-smoothing: antialiased;
  -moz-osx-font-smoothing: grayscale;
}

#app {
  height: 100vh;
}
</style>
