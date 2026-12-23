<template>
  <div class="storage-page">
    <el-card class="current-storage-card">
      <template #header>
        <div class="card-header">
          <span>存储空间管理</span>
          <el-button type="primary" @click="showApplyDialog">
            <el-icon><Plus /></el-icon>
            申请扩容
          </el-button>
        </div>
      </template>

      <div class="storage-info">
        <div class="storage-progress">
          <el-progress 
            :percentage="storagePercentage" 
            :status="storageStatus"
            :stroke-width="20"
            :text-inside="true"
          />
          <div class="storage-text">
            已使用 {{ formatSize(usedStorage) }} / {{ formatSize(totalStorage) }}
          </div>
        </div>
        
        <div class="storage-details">
          <div class="detail-item">
            <span class="label">图片存储：</span>
            <span class="value">{{ formatSize(imageStorage) }}</span>
          </div>
          <div class="detail-item">
            <span class="label">文档存储：</span>
            <span class="value">{{ formatSize(documentStorage) }}</span>
          </div>
          <div class="detail-item">
            <span class="label">视频存储：</span>
            <span class="value">{{ formatSize(videoStorage) }}</span>
          </div>
        </div>
      </div>
    </el-card>

    <el-card class="requests-card">
      <template #header>
        <span>申请记录</span>
      </template>

      <el-table :data="requests" v-loading="loading" stripe>
        <el-table-column prop="id" label="申请ID" width="100" />
        <el-table-column label="当前容量" width="120">
          <template #default="{ row }">
            {{ formatSize(row.currentCapacity * 1024 * 1024) }}
          </template>
        </el-table-column>
        <el-table-column label="目标容量" width="120">
          <template #default="{ row }">
            {{ formatSize(row.targetCapacity * 1024 * 1024) }}
          </template>
        </el-table-column>
        <el-table-column prop="reason" label="申请理由" min-width="200" show-overflow-tooltip />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)">
              {{ getStatusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="申请时间" width="180">
          <template #default="{ row }">
            {{ formatTime(row.createdAt) }}
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 申请扩容对话框 -->
    <el-dialog v-model="applyDialog.visible" title="申请存储空间扩容" width="500px">
      <el-form :model="applyDialog.form" label-width="100px">
        <el-form-item label="当前容量">
          <el-input v-model="applyDialog.form.currentCapacity" disabled>
            <template #append>MB</template>
          </el-input>
        </el-form-item>
        <el-form-item label="目标容量" required>
          <el-input-number 
            v-model="applyDialog.form.targetCapacity" 
            :min="applyDialog.form.currentCapacity + 100"
            :step="100"
            style="width: 200px"
          />
          <span class="unit">MB</span>
        </el-form-item>
        <el-form-item label="申请理由" required>
          <el-input 
            v-model="applyDialog.form.reason" 
            type="textarea" 
            :rows="4"
            placeholder="请说明申请扩容的理由..."
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="applyDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="submitApply" :loading="applyDialog.loading">提交申请</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { getMyStorageRequests, createStorageRequest } from '@/api/storage'

const loading = ref(false)
const requests = ref<any[]>([])

// 模拟存储数据（实际应从后端获取）
const usedStorage = ref(750 * 1024 * 1024) // 750MB
const totalStorage = ref(1024 * 1024 * 1024) // 1GB
const imageStorage = ref(300 * 1024 * 1024)
const documentStorage = ref(200 * 1024 * 1024)
const videoStorage = ref(250 * 1024 * 1024)

const storagePercentage = computed(() => {
  return Math.round((usedStorage.value / totalStorage.value) * 100)
})

const storageStatus = computed(() => {
  const percentage = storagePercentage.value
  if (percentage >= 90) return 'exception'
  if (percentage >= 70) return 'warning'
  return 'success'
})

const applyDialog = ref({
  visible: false,
  loading: false,
  form: {
    currentCapacity: 1024,
    targetCapacity: 2048,
    reason: ''
  }
})

const loadRequests = async () => {
  loading.value = true
  try {
    const res = await getMyStorageRequests()
    requests.value = res || []
  } catch (error) {
    console.error('加载申请记录失败:', error)
    ElMessage.error('加载申请记录失败')
  } finally {
    loading.value = false
  }
}

const showApplyDialog = () => {
  // 检查是否有待处理的申请
  const pendingRequest = requests.value.find(r => r.status === 'pending')
  if (pendingRequest) {
    ElMessage.warning('您有未处理的申请，请等待审批')
    return
  }
  
  applyDialog.value.form.currentCapacity = Math.floor(totalStorage.value / (1024 * 1024))
  applyDialog.value.form.targetCapacity = applyDialog.value.form.currentCapacity + 1024
  applyDialog.value.form.reason = ''
  applyDialog.value.visible = true
}

const submitApply = async () => {
  if (!applyDialog.value.form.reason.trim()) {
    ElMessage.warning('请填写申请理由')
    return
  }
  
  applyDialog.value.loading = true
  try {
    await createStorageRequest({
      currentCapacity: applyDialog.value.form.currentCapacity,
      targetCapacity: applyDialog.value.form.targetCapacity,
      reason: applyDialog.value.form.reason
    })
    
    ElMessage.success('申请已提交，请等待审批')
    applyDialog.value.visible = false
    loadRequests()
  } catch (error) {
    console.error('提交申请失败:', error)
    ElMessage.error('提交申请失败')
  } finally {
    applyDialog.value.loading = false
  }
}

const formatSize = (bytes: number) => {
  if (bytes === 0) return '0 B'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB', 'TB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + ' ' + sizes[i]
}

const formatTime = (time: string) => {
  if (!time) return ''
  const date = new Date(time)
  return date.toLocaleString('zh-CN')
}

const getStatusType = (status: string) => {
  const types: Record<string, any> = {
    'pending': 'warning',
    'approved': 'success',
    'rejected': 'danger'
  }
  return types[status] || 'info'
}

const getStatusLabel = (status: string) => {
  const labels: Record<string, string> = {
    'pending': '待处理',
    'approved': '已通过',
    'rejected': '已拒绝'
  }
  return labels[status] || status
}

onMounted(() => {
  loadRequests()
})
</script>

<style scoped>
.storage-page {
  padding: 20px;
  max-width: 1200px;
  margin: 0 auto;
}

.current-storage-card {
  margin-bottom: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.storage-info {
  padding: 20px;
}

.storage-progress {
  margin-bottom: 30px;
}

.storage-text {
  text-align: center;
  margin-top: 10px;
  color: #606266;
  font-size: 14px;
}

.storage-details {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 20px;
}

.detail-item {
  text-align: center;
  padding: 15px;
  background: #f5f7fa;
  border-radius: 8px;
}

.detail-item .label {
  color: #909399;
  font-size: 13px;
}

.detail-item .value {
  display: block;
  margin-top: 5px;
  font-size: 18px;
  font-weight: 500;
  color: #303133;
}

.unit {
  margin-left: 10px;
  color: #606266;
}

.requests-card {
  min-height: 300px;
}

@media (max-width: 768px) {
  .storage-details {
    grid-template-columns: 1fr;
  }
}
</style>
