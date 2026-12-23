<template>
  <div class="storage-manage-page">
    <el-card class="stats-card">
      <template #header>
        <span>存储空间申请统计</span>
      </template>

      <div class="stats-overview">
        <div class="stat-item">
          <div class="stat-value">{{ stats.totalRequests || 0 }}</div>
          <div class="stat-label">总申请数</div>
        </div>
        <div class="stat-item pending">
          <div class="stat-value">{{ stats.pendingRequests || 0 }}</div>
          <div class="stat-label">待处理</div>
        </div>
        <div class="stat-item approved">
          <div class="stat-value">{{ stats.approvedRequests || 0 }}</div>
          <div class="stat-label">已通过</div>
        </div>
        <div class="stat-item rejected">
          <div class="stat-value">{{ stats.rejectedRequests || 0 }}</div>
          <div class="stat-label">已拒绝</div>
        </div>
      </div>
    </el-card>

    <el-card class="requests-card">
      <template #header>
        <div class="card-header">
          <span>申请列表</span>
          <el-radio-group v-model="filterStatus" size="small" @change="loadRequests">
            <el-radio-button label="">全部</el-radio-button>
            <el-radio-button label="pending">待处理</el-radio-button>
            <el-radio-button label="approved">已通过</el-radio-button>
            <el-radio-button label="rejected">已拒绝</el-radio-button>
          </el-radio-group>
        </div>
      </template>

      <el-table :data="requests" v-loading="loading" stripe>
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column label="用户ID" width="100">
          <template #default="{ row }">
            <el-link type="primary" @click="viewUser(row.userId)">{{ row.userId }}</el-link>
          </template>
        </el-table-column>
        <el-table-column label="当前容量" width="120">
          <template #default="{ row }">
            {{ formatSize(row.currentCapacity * 1024 * 1024) }}
          </template>
        </el-table-column>
        <el-table-column label="目标容量" width="120">
          <template #default="{ row }">
            <span style="color: #409eff; font-weight: 500;">
              {{ formatSize(row.targetCapacity * 1024 * 1024) }}
            </span>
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
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status === 'pending'">
              <el-button type="success" link @click="approveRequest(row)">通过</el-button>
              <el-button type="danger" link @click="rejectRequest(row)">拒绝</el-button>
            </template>
            <el-button type="danger" link @click="deleteRequest(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div v-if="requests.length === 0 && !loading" class="empty-tip">
        <el-empty :description="filterStatus ? '该状态下暂无申请' : '暂无存储空间申请'" />
      </div>
    </el-card>

    <!-- 拒绝申请对话框 -->
    <el-dialog v-model="rejectDialog.visible" title="拒绝申请" width="500px">
      <p>正在拒绝用户 {{ rejectDialog.request?.userId }} 的申请</p>
      <p>目标容量：{{ formatSize((rejectDialog.request?.targetCapacity || 0) * 1024 * 1024) }}</p>
      <el-form label-width="80px" style="margin-top: 20px;">
        <el-form-item label="拒绝原因">
          <el-input 
            v-model="rejectDialog.reason" 
            type="textarea" 
            :rows="3"
            placeholder="请输入拒绝原因..."
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="rejectDialog.visible = false">取消</el-button>
        <el-button type="danger" @click="confirmReject" :loading="rejectDialog.loading">确认拒绝</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { 
  getAllStorageRequests, 
  getStorageRequestsByStatus, 
  getStorageStats,
  approveStorageRequest,
  rejectStorageRequest,
  deleteStorageRequest
} from '@/api/storage'

const router = useRouter()
const loading = ref(false)
const requests = ref<any[]>([])
const stats = ref<any>({})
const filterStatus = ref('')

const rejectDialog = ref({
  visible: false,
  loading: false,
  request: null as any,
  reason: ''
})

const loadStats = async () => {
  try {
    const res = await getStorageStats()
    stats.value = res || {}
  } catch (error) {
    console.error('加载统计失败:', error)
  }
}

const loadRequests = async () => {
  loading.value = true
  try {
    let res: any
    if (filterStatus.value) {
      res = await getStorageRequestsByStatus(filterStatus.value)
    } else {
      res = await getAllStorageRequests()
    }
    requests.value = res.data || res || []
  } catch (error) {
    console.error('加载申请列表失败:', error)
    ElMessage.error('加载申请列表失败')
  } finally {
    loading.value = false
  }
}

const viewUser = (userId: number) => {
  router.push(`/admin/users/${userId}`)
}

const approveRequest = async (request: any) => {
  try {
    await ElMessageBox.confirm(
      `确定要通过用户 ${request.userId} 的存储空间申请吗？目标容量：${formatSize(request.targetCapacity * 1024 * 1024)}`,
      '确认通过',
      {
        confirmButtonText: '通过',
        cancelButtonText: '取消',
        type: 'success'
      }
    )
    
    await approveStorageRequest(request.id)
    ElMessage.success('申请已通过')
    loadRequests()
    loadStats()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('通过申请失败:', error)
      ElMessage.error('通过申请失败')
    }
  }
}

const rejectRequest = (request: any) => {
  rejectDialog.value.request = request
  rejectDialog.value.reason = ''
  rejectDialog.value.visible = true
}

const confirmReject = async () => {
  if (!rejectDialog.value.reason.trim()) {
    ElMessage.warning('请输入拒绝原因')
    return
  }
  
  rejectDialog.value.loading = true
  try {
    await rejectStorageRequest(rejectDialog.value.request.id, rejectDialog.value.reason)
    ElMessage.success('申请已拒绝')
    rejectDialog.value.visible = false
    loadRequests()
    loadStats()
  } catch (error) {
    console.error('拒绝申请失败:', error)
    ElMessage.error('拒绝申请失败')
  } finally {
    rejectDialog.value.loading = false
  }
}

const deleteRequest = async (request: any) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除这条申请记录吗？此操作不可恢复。`,
      '确认删除',
      {
        confirmButtonText: '删除',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    await deleteStorageRequest(request.id)
    ElMessage.success('申请已删除')
    loadRequests()
    loadStats()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除申请失败:', error)
      ElMessage.error('删除申请失败')
    }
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
  loadStats()
})
</script>

<style scoped>
.storage-manage-page {
  padding: 20px;
}

.stats-card {
  margin-bottom: 20px;
}

.stats-overview {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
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

.stat-item.pending {
  background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
}

.stat-item.approved {
  background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%);
}

.stat-item.rejected {
  background: linear-gradient(135deg, #fa709a 0%, #fee140 100%);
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

.requests-card {
  min-height: 400px;
}

.empty-tip {
  padding: 40px;
}

@media (max-width: 768px) {
  .stats-overview {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
