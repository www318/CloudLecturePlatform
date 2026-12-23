<template>
  <div class="device-admin-page">
    <el-card class="stats-card">
      <template #header>
        <span>设备统计</span>
      </template>

      <div class="stats-grid">
        <div class="stat-item">
          <div class="stat-value">{{ stats.totalDevices || 0 }}</div>
          <div class="stat-label">总设备数</div>
        </div>
        <div class="stat-item">
          <div class="stat-value">{{ stats.onlineDevices || 0 }}</div>
          <div class="stat-label">在线设备</div>
        </div>
        <div class="stat-item">
          <div class="stat-value">{{ stats.totalUsers || 0 }}</div>
          <div class="stat-label">用户数</div>
        </div>
      </div>
    </el-card>

    <el-card>
      <template #header>
        <div class="card-header">
          <span>设备管理</span>
          <div class="header-actions">
            <el-input
              v-model="searchQuery"
              placeholder="搜索用户名/设备名"
              style="width: 200px"
              clearable
            >
              <template #prefix>
                <el-icon><Search /></el-icon>
              </template>
            </el-input>
          </div>
        </div>
      </template>

      <el-table :data="filteredDevices" stripe v-loading="loading">
        <el-table-column type="index" label="序号" width="60" />
        <el-table-column prop="userId" label="用户ID" width="100" />
        <el-table-column prop="userName" label="用户名" width="120" />
        <el-table-column label="设备名称" min-width="150">
          <template #default="{ row }">
            <div class="device-name">
              <el-icon><Monitor /></el-icon>
              <span>{{ row.deviceName || '未知设备' }}</span>
              <el-tag v-if="row.isCurrent" type="success" size="small">当前</el-tag>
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
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="isOnline(row) ? 'success' : 'info'">
              {{ isOnline(row) ? '在线' : '离线' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="最后活跃" width="180">
          <template #default="{ row }">
            {{ formatTime(row.lastActive) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button type="danger" link @click="deleteDeviceHandler(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-empty v-if="filteredDevices.length === 0 && !loading" description="暂无设备数据" />
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { Search, Monitor } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getAllDevices, deleteDevice } from '@/api/device'

const loading = ref(false)
const devices = ref<any[]>([])
const searchQuery = ref('')

const stats = ref({
  totalDevices: 0,
  onlineDevices: 0,
  totalUsers: 0
})

const filteredDevices = computed(() => {
  if (!searchQuery.value) return devices.value
  const query = searchQuery.value.toLowerCase()
  return devices.value.filter(d => 
    d.deviceName?.toLowerCase().includes(query) ||
    d.userName?.toLowerCase().includes(query) ||
    String(d.userId).includes(query)
  )
})

const loadDevices = async () => {
  loading.value = true
  try {
    const res: any = await getAllDevices()
    devices.value = res.data || res || []
    
    // 计算统计
    stats.value.totalDevices = devices.value.length
    stats.value.onlineDevices = devices.value.filter(d => isOnline(d)).length
    const uniqueUsers = new Set(devices.value.map(d => d.userId))
    stats.value.totalUsers = uniqueUsers.size
  } catch (error) {
    console.error('加载设备失败:', error)
    ElMessage.error('加载设备失败')
  } finally {
    loading.value = false
  }
}

const isOnline = (device: any) => {
  if (!device.lastActive) return false
  const lastActive = new Date(device.lastActive).getTime()
  const now = new Date().getTime()
  return now - lastActive < 30 * 60 * 1000
}

const truncateToken = (token: string) => {
  if (!token) return ''
  if (token.length <= 20) return token
  return token.substring(0, 10) + '...' + token.substring(token.length - 10)
}

const deleteDeviceHandler = async (row: any) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除用户 ${row.userName} 的设备 "${row.deviceName || '未知设备'}" 吗？`,
      '确认删除',
      {
        confirmButtonText: '删除',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    await deleteDevice(row.id)
    ElMessage.success('设备已删除')
    loadDevices()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除设备失败:', error)
      ElMessage.error('删除设备失败')
    }
  }
}

const formatTime = (time: string) => {
  if (!time) return '从未'
  const date = new Date(time)
  const now = new Date()
  const diff = now.getTime() - date.getTime()
  
  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return `${Math.floor(diff / 60000)}分钟前`
  if (diff < 86400000) return `${Math.floor(diff / 3600000)}小时前`
  if (diff < 604800000) return `${Math.floor(diff / 86400000)}天前`
  
  return date.toLocaleString('zh-CN')
}

onMounted(() => {
  loadDevices()
})
</script>

<style scoped>
.device-admin-page {
  padding: 20px;
}

.stats-card {
  margin-bottom: 20px;
}

.stats-grid {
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

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header-actions {
  display: flex;
  gap: 10px;
  align-items: center;
}

.device-name {
  display: flex;
  align-items: center;
  gap: 8px;
}

.token-text {
  font-family: monospace;
  color: #606266;
}

@media (max-width: 768px) {
  .stats-grid {
    grid-template-columns: 1fr;
  }
}
</style>
