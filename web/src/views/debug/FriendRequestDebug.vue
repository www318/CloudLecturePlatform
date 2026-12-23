<template>
  <div class="debug-container">
    <h2>好友申请调试页面</h2>
    
    <div class="debug-section">
      <h3>当前用户信息</h3>
      <div class="info-item">
        <span class="label">用户ID：</span>
        <span class="value">{{ currentUser?.userId }}</span>
      </div>
      <div class="info-item">
        <span class="label">用户名：</span>
        <span class="value">{{ currentUser?.username }}</span>
      </div>
      <div class="info-item">
        <span class="label">角色：</span>
        <span class="value">{{ currentUser?.role }}</span>
      </div>
    </div>

    <div class="debug-section">
      <h3>API 测试</h3>
      <el-button type="primary" @click="testGetPendingRequests" :loading="loading">
        测试获取待处理申请
      </el-button>
      <el-button type="success" @click="testGetSentRequests" :loading="loading">
        测试获取已发送申请
      </el-button>
    </div>

    <div class="debug-section" v-if="apiResponse">
      <h3>API 响应</h3>
      <pre class="json-display">{{ JSON.stringify(apiResponse, null, 2) }}</pre>
    </div>

    <div class="debug-section" v-if="error">
      <h3>错误信息</h3>
      <pre class="error-display">{{ error }}</pre>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import * as FriendshipAPI from '@/api/friendship'
import { getToken } from '@/utils/request'

const currentUser = ref<any>(null)
const apiResponse = ref<any>(null)
const error = ref<string>('')
const loading = ref(false)

function getCurrentUser() {
  const token = getToken()
  if (token) {
    try {
      const payload = JSON.parse(atob(token.split('.')[1]))
      currentUser.value = {
        userId: payload.userId,
        username: payload.username,
        role: payload.role
      }
    } catch (e) {
      console.error('Failed to parse token:', e)
    }
  }
}

async function testGetPendingRequests() {
  loading.value = true
  error.value = ''
  apiResponse.value = null
  
  try {
    console.log('[Debug] Testing getPendingRequests...')
    const response = await FriendshipAPI.getPendingRequests()
    console.log('[Debug] Response:', response)
    apiResponse.value = response
  } catch (err: any) {
    console.error('[Debug] Error:', err)
    error.value = (err.message || err.toString()) as string
  } finally {
    loading.value = false
  }
}

async function testGetSentRequests() {
  loading.value = true
  error.value = ''
  apiResponse.value = null
  
  try {
    console.log('[Debug] Testing getSentRequests...')
    const response = await FriendshipAPI.getSentRequests()
    console.log('[Debug] Response:', response)
    apiResponse.value = response
  } catch (err: any) {
    console.error('[Debug] Error:', err)
    error.value = err.message ||
 err.toString()
  } finally {
    loading.value = false
  }
}

getCurrentUser()
</script>

<style scoped>
.debug-container {
  padding: 20px;
  max-width: 800px;
  margin: 0 auto;
}

.debug-section {
  margin-bottom: 30px;
  padding: 20px;
  background: #f5f5f5;
  border-radius: 8px;
}

.debug-section h3 {
  margin-top: 0;
  margin-bottom: 15px;
  color: #333;
}

.info-item {
  margin-bottom: 10px;
}

.info-item .label {
  font-weight: bold;
  margin-right: 10px;
}

.json-display {
  background: #fff;
  padding: 15px;
  border-radius: 4px;
  overflow-x: auto;
  max-height: 400px;
  overflow-y: auto;
}

.error-display {
  background: #fff;
  padding: 15px;
  border-radius: 4px;
  color: #f56c6c;
  border: 1px solid #f56c6c;
}
</style>
