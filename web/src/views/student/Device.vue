<template>
  <div class="device-page">
    <el-card class="stats-card">
      <template #header>
        <div class="card-header">
          <span>设备管理</span>
          <el-button type="danger" @click="confirmRemoveAll" :disabled="devices.length <= 1">
            移除所有其他设备
          </el-button>
        </div>
      </template>

      <div class="device-stats">
        <div class="stat-item">
          <div class="stat-value">{{ stats.totalDevices || 0 }}</div>
          <div class="stat-label">总设备数</div>
        </div>
        <div class="stat-item">
          <div class="stat-value">{{ stats.onlineDevices || 0 }}</div>
          <div class="stat-label">在线设备</div>
        </div>
        <div class="stat-item">
          <div class="stat-value">{{ stats.currentDevices || 0 }}</div>
          <div class="stat-label">当前设备</div>
        </div>
      </div>
    </el-card>

    <el-card class="devices-card">
      <template #header>
        <span>已登录设备</span>
      </template>

      <el-table :data="devices" v-loading="loading" stripe>
        <el-table-column label="设备名称" min-width="150">
          <template #default="{ row }">
            <div class="device-name-cell">
              <el-icon class="device-icon"><Monitor /></el-icon>
              <span>{{ row.deviceName || '未知设备' }}</span>
              <el-tag v-if="row.isCurrent" type="success" size="small">当前</el-tag>
              <el-tag v-if="isOnline(row)" type="primary" size="small" effect="plain">在线</el-tag>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="设备Token" min-width="200">
          <template #default="{ row }">
            <el-tooltip :content="row.deviceToken" placement="top">
              <span class="token-text">{{ truncateToken(row.deviceToken) }}</span>
            </el-tooltip>
          </template>
        </el-table-column>
        <el-table-column label="最后活跃" width="180">
          <template #default="{ row }">
            {{ formatTime(row.lastActive) }}
          </template>
        </el-table-column>
        <el-table-column label="登录时间" width="180">
          <template #default="{ row }">
            {{ formatTime(row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button 
              v-if="!row.isCurrent" 
              type="danger" 
              link 
              @click="removeDevice(row)"
            >
              移除
            </el-button>
            <span v-else class="current-label">当前设备</span>
          </template>
        </el-table-column>
      </el-table>

      <div v-if="devices.length === 0 && !loading" class="empty-tip">
        <el-empty description="暂无设备信息" />
      </div>
    </el-card>

    <!-- 安全提示 -->
    <el-alert
      title="安全提示"
      type="info"
      :closable="false"
      show-icon
      class="security-tip"
    >
      <template #default>
        <p>1. 当前设备无法移除</p>
        <p>2. 如果发现有陌生设备登录，请立即移除并修改密码</p>
        <p>3. 系统最多保存5个最近登录的设备</p>
      </template>
    </el-alert>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import { Monitor } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getMyDevices, getMyDeviceStats, removeDevice, removeAllDevices } from '@/api/device'

const loading = ref(false)
const devices = ref<any[]>([])
const stats = ref<any>({})
let heartbeatTimer: ReturnType<typeof setInterval> | null = null

const loadDevices = async () => {
  loading.value = true
  try {
    const [devicesRes, statsRes] = await Promise.all([
      getMyDevices(),
      getMyDeviceStats()
    ])
    devices.value = devicesRes || []
    stats.value = statsRes || {}
  } catch (error) {
    console.error('加载设备列表失败:', error)
    ElMessage.error('加载设备列表失败')
  } finally {
    loading.value = false
  }
}

const isOnline = (device: any) => {
  if (!device.lastActive) return false
  const lastActive = new Date(device.lastActive).getTime()
  const now = new Date().getTime()
  // 30分钟内活跃认为在线
  return now - lastActive < 30 * 60 * 1000
}

const truncateToken = (token: string) => {
  if (!token) return ''
  if (token.length <= 20) return token
  return token.substring(0, 10) + '...' + token.substring(token.length - 10)
}

const formatTime = (time: string) => {
  if (!time) return '从未'
  const date = new Date(time)
  const now = new Date()
  const diff = now.getTime() - date.getTime()
  
  // 小于1分钟
  if (diff < 60000) return '刚刚'
  // 小于1小时
  if (diff < 3600000) return `${Math.floor(diff / 60000)}分钟前`
  // 小于24小时
  if (diff < 86400000) return `${Math.floor(diff / 3600000)}小时前`
  // 小于7天
  if (diff < 604800000) return `${Math.floor(diff / 86400000)}天前`
  
  return date.toLocaleString('zh-CN')
}

const removeDevice = async (device: any) => {
  try {
    await ElMessageBox.confirm(
      `确定要移除设备 "${device.deviceName || '未知设备'}" 吗？`,
      '确认移除',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    await removeDevice(device.id)
    ElMessage.success('设备已移除')
    loadDevices()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('移除设备失败:', error)
      ElMessage.error('移除设备失败')
    }
  }
}

const confirmRemoveAll = async () => {
  try {
    await ElMessageBox.confirm(
      '确定要移除所有其他设备吗？这将强制其他设备退出登录。',
      '确认移除所有',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    await removeAllDevices()
    ElMessage.success('所有其他设备已移除')
    loadDevices()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('移除设备失败:', error)
      ElMessage.error('移除设备失败')
    }
  }
}

// 定时更新设备状态
const startHeartbeat = () => {
  heartbeatTimer = setInterval(() => {
    loadDevices()
  }, 60000) // 每分钟刷新一次
}

const stopHeartbeat = () => {
  if (heartbeatTimer) {
    clearInterval(heartbeatTimer)
    heartbeatTimer = null
  }
}

onMounted(() => {
  loadDevices()
  startHeartbeat()
})

onUnmounted(() => {
  stopHeartbeat()
})
</script>

<style scoped>
.device-page {
  padding: 20px;
  max-width: 1200px;
  margin: 0 auto;
}

.stats-card {
  margin-bottom: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.device-stats {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 20px;
  padding: 20px;
}

.stat-item {
  text-align: center;
  padding: 20px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 12px;
  color: white;
}

.stat-value {
  font-size: 36px;
  font-weight: bold;
  margin-bottom: 8px;
}

.stat-label {
  font-size: 14px;
  opacity: 0.9;
}

.devices-card {
  margin-bottom: 20px;
}

.device-name-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.device-icon {
  font-size: 20px;
  color: #409eff;
}

.token-text {
  font-family: monospace;
  color: #606266;
}

.current-label {
  color: #909399;
  font-size: 13px;
}

.empty-tip {
  padding: 40px;
}

.security-tip {
  margin-top: 20px;
}

.security-tip p {
  margin: 5px 0;
  color: #606266;
}

@media (max-width: 768px) {
  .device-stats {
    grid-template-columns: 1fr;
  }
}
</style>
