<template>
  <div class="pending-lectures">
    <div class="page-header">
      <h2 class="page-title">讲义审核</h2>
      <div class="header-right">
        <el-badge :value="pendingCount" :hidden="pendingCount === 0" type="danger">
          <el-button :icon="Bell" @click="refreshList">刷新</el-button>
        </el-badge>
      </div>
    </div>

    <el-card shadow="never" class="table-card" v-loading="loading">
      <div v-if="lectures.length === 0 && !loading" class="empty-state">
        <el-icon :size="64" color="#909399"><CircleCheck /></el-icon>
        <p>暂无待审核讲义</p>
      </div>

      <div v-else class="lecture-list">
        <div v-for="lecture in lectures" :key="lecture.id" class="lecture-item">
          <div class="lecture-main">
            <div class="lecture-cover">
              <el-image :src="getCover(lecture)" fit="cover" style="width: 80px; height: 60px; border-radius: 8px;" />
              <div class="format-badge">{{ lecture.type?.toUpperCase() }}</div>
            </div>
            
            <div class="lecture-info">
              <div class="lecture-title">{{ lecture.title }}</div>
              <div class="lecture-meta">
                <el-tag size="small" type="info">{{ lecture.courseName || '未分类' }}</el-tag>
                <span class="teacher">教师: {{ lecture.teacherName || '未知' }}</span>
                <span class="time">上传时间: {{ formatTime(lecture.createdAt) }}</span>
              </div>
              <div class="filename" v-if="lecture.originalFilename">
                <el-icon><Document /></el-icon>
                {{ lecture.originalFilename }}
              </div>
            </div>
          </div>

          <div class="lecture-actions">
            <el-button type="primary" size="small" @click="handlePreview(lecture)">
              <el-icon><View /></el-icon> 预览
            </el-button>
            <el-button type="success" size="small" @click="handleApprove(lecture)">
              <el-icon><Check /></el-icon> 通过
            </el-button>
            <el-button type="danger" size="small" @click="showRejectDialog(lecture)">
              <el-icon><Close /></el-icon> 拒绝
            </el-button>
          </div>
        </div>
      </div>
    </el-card>

    <!-- 拒绝对话框 -->
    <el-dialog v-model="rejectDialogVisible" title="拒绝讲义" width="400px">
      <el-form :model="rejectForm" label-width="80px">
        <el-form-item label="拒绝原因">
          <el-input
            v-model="rejectForm.reason"
            type="textarea"
            :rows="3"
            placeholder="请输入拒绝原因（必填）"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="rejectDialogVisible = false">取消</el-button>
        <el-button type="danger" @click="handleReject" :loading="submitting">确认拒绝</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { Bell, CircleCheck, Document, View, Check, Close } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import * as AdminAPI from '@/api/admin'

interface PendingLecture {
  id: number
  title: string
  courseName: string
  teacherName: string
  originalFilename: string
  type: string
  status: string
  createdAt: string
}

const loading = ref(false)
const lectures = ref<PendingLecture[]>([])
const rejectDialogVisible = ref(false)
const submitting = ref(false)
const selectedLecture = ref<PendingLecture | null>(null)
const rejectForm = ref({ reason: '' })

const pendingCount = computed(() => lectures.value.length)

const getCover = (lecture: PendingLecture) => {
  const covers: Record<string, string> = {
    pdf: 'data:image/svg+xml;base64,PHN2ZyB3aWR0aD0iNjQiIGhlaWdodD0iODQiIHZpZXdCb3g9IjAgMCA2NCA4NCIgZmlsbD0iI2ZmZiIgeG1sbnM9Imh0dHA6Ly93d3cudzMub3JnLzIwMDAvc3ZnIj48cmVjdCB3aWR0aD0iNjQiIGhlaWdodD0iODQiIGZpbGw9IiNmZmYiLz48dGV4dCB4PSIzMiIgeT0iNDYiIGZvbnQtZmFtaWx5PSJzYW5zLXNlcmlmIiBmb250LXNpemU9IjE0IiB0ZXh0LWFuY2hvcj0ibWlkZGxlIiBmaWxsPSIjOTk5Ij7msLzmlr9MZWZ0PC90ZXh0Pjwvc3ZnPg==',
    ppt: 'data:image/svg+xml;base64,PHN2ZyB3aWR0aD0iNjQiIGhlaWdodD0iODQiIHZpZXdCb3g9IjAgMCA2NCA4NCIgZmlsbD0iI2ZmZiIgeG1sbnM9Imh0dHA6Ly93d3cudzMub3JnLzIwMDAvc3ZnIj48cmVjdCB3aWR0aD0iNjQiIGhlaWdodD0iODQiIGZpbGw9IiNmZmYiLz48dGV4dCB4PSIzMiIgeT0iNDYiIGZvbnQtZmFtaWx5PSJzYW5zLXNlcmlmIiBmb250LXNpemU9IjE0IiB0ZXh0LWFuY2hvcj0ibWlkZGxlIiBmaWxsPSIjOTk5Ij7msLzmlr9QTFQ8L3RleHQ+PC9zdmc+',
    doc: 'data:image/svg+xml;base64,PHN2ZyB3aWR0aD0iNjQiIGhlaWdodD0iODQiIHZpZXdCb3g9IjAgMCA2NCA4NCIgZmlsbD0iI2ZmZiIgeG1sbnM9Imh0dHA6Ly93d3cudzMub3JnLzIwMDAvc3ZnIj48cmVjdCB3aWR0aD0iNjQiIGhlaWdodD0iODQiIGZpbGw9IiNmZmYiLz48dGV4dCB4PSIzMiIgeT0iNDYiIGZvbnQtZmFtaWx5PSJzYW5zLXNlcmlmIiBmb250LXNpemU9IjE0IiB0ZXh0LWFuY2hvcj0ibWlkZGxlIiBmaWxsPSIjOTk5Ij7msLzmlr9Xb3JkPC90ZXh0Pjwvc3ZnPg==',
  }
  return covers[lecture.type?.toLowerCase()] || covers.pdf
}

const formatTime = (time: string) => {
  if (!time) return '-'
  return new Date(time).toLocaleString('zh-CN')
}

const refreshList = async () => {
  loading.value = true
  try {
    const res = await AdminAPI.getPendingLectures() as any
    lectures.value = res || []
  } catch (error) {
    console.error('获取待审核列表失败:', error)
    ElMessage.error('获取待审核列表失败')
  } finally {
    loading.value = false
  }
}

const handlePreview = (lecture: PendingLecture) => {
  window.open(`/admin/lectures/preview/${lecture.id}`, '_blank')
}

const handleApprove = async (lecture: PendingLecture) => {
  try {
    await AdminAPI.approveLecture(lecture.id)
    ElMessage.success(`讲义 "${lecture.title}" 已通过审核`)
    refreshList()
  } catch (error) {
    console.error('审核失败:', error)
    ElMessage.error('审核失败')
  }
}

const showRejectDialog = (lecture: PendingLecture) => {
  selectedLecture.value = lecture
  rejectForm.value.reason = ''
  rejectDialogVisible.value = true
}

const handleReject = async () => {
  if (!selectedLecture.value) return

  if (!rejectForm.value.reason.trim()) {
    ElMessage.warning('请输入拒绝原因')
    return
  }

  submitting.value = true
  try {
    await AdminAPI.rejectLecture(selectedLecture.value.id, rejectForm.value.reason)
    ElMessage.success(`讲义 "${selectedLecture.value.title}" 已拒绝`)
    rejectDialogVisible.value = false
    refreshList()
  } catch (error) {
    console.error('拒绝失败:', error)
    ElMessage.error('拒绝失败')
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  refreshList()
})
</script>

<style scoped>
.pending-lectures {
  padding: 20px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.page-title {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 10px;
}

.table-card {
  border-radius: 12px;
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 60px 20px;
  color: #909399;
}

.empty-state p {
  margin-top: 16px;
}

.lecture-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.lecture-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  transition: all 0.3s;
}

.lecture-item:hover {
  border-color: #409EFF;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.lecture-main {
  display: flex;
  align-items: center;
  gap: 16px;
  flex: 1;
}

.lecture-cover {
  position: relative;
}

.format-badge {
  position: absolute;
  bottom: 4px;
  right: 4px;
  background: rgba(0, 0, 0, 0.6);
  color: #fff;
  font-size: 10px;
  padding: 2px 6px;
  border-radius: 4px;
}

.lecture-info {
  flex: 1;
}

.lecture-title {
  font-size: 16px;
  font-weight: 500;
  color: #303133;
  margin-bottom: 8px;
}

.lecture-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 4px;
}

.lecture-meta .teacher,
.lecture-meta .time {
  font-size: 12px;
  color: #909399;
}

.filename {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: #606266;
}

.lecture-actions {
  display: flex;
  gap: 8px;
}
</style>
