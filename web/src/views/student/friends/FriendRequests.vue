<template>
  <div class="friend-requests-container">
    <div class="requests-header">
      <h2>好友申请</h2>
      <el-badge :value="pendingCount" :hidden="pendingCount === 0" class="request-badge">
        <span class="badge-text">待处理</span>
      </el-badge>
    </div>

    <el-tabs v-model="activeTab" class="requests-tabs">
      <!-- 收到的申请 -->
      <el-tab-pane label="收到的申请" name="received">
        <div class="requests-list" v-loading="loading">
          <div v-if="receivedRequests.length === 0" class="empty-state">
            <el-empty description="暂无收到的申请" />
          </div>

          <div v-else>
            <div v-for="req in receivedRequests" :key="req.id" class="request-card received">
              <div class="request-avatar">
                <el-avatar :size="56" :src="req.avatar">
                  {{ req.name?.charAt(0) || '?' }}
                </el-avatar>
              </div>
              <div class="request-info">
                <h3 class="requester-name">{{ req.name }}</h3>
                <span class="requester-role" :class="req.role">{{ req.role }}</span>
                <p v-if="req.remark" class="request-remark">
                  <span class="label">验证消息：</span>{{ req.remark }}
                </p>
                <span class="request-time">{{ formatTime(req.createdAt) }}</span>
              </div>
              <div class="request-actions">
                <el-button type="primary" @click="acceptRequest(req.id)">接受</el-button>
                <el-button @click="rejectRequest(req.id)">拒绝</el-button>
              </div>
            </div>
          </div>
        </div>
      </el-tab-pane>

      <!-- 发出的申请 -->
      <el-tab-pane label="发出的申请" name="sent">
        <div class="requests-list" v-loading="loading">
          <div v-if="sentRequests.length === 0" class="empty-state">
            <el-empty description="暂无发出的申请" />
          </div>

          <div v-else>
            <div v-for="req in sentRequests" :key="req.id" class="request-card sent">
              <div class="request-avatar">
                <el-avatar :size="56" :src="req.avatar">
                  {{ req.name?.charAt(0) || '?' }}
                </el-avatar>
              </div>
              <div class="request-info">
                <h3 class="requester-name">{{ req.name }}</h3>
                <span class="requester-role" :class="req.role">{{ req.role }}</span>
                <p v-if="req.remark" class="request-remark">
                  <span class="label">验证消息：</span>{{ req.remark }}
                </p>
                <span class="request-time">{{ formatTime(req.createdAt) }}</span>
              </div>
              <div class="request-status">
                <el-tag :type="getStatusType(req.status)">
                  {{ getStatusText(req.status) }}
                </el-tag>
              </div>
            </div>
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import * as FriendAPI from '@/api/friends'

interface RequestItem {
  id: number
  userId: number
  friendId: number
  name: string
  role: string
  avatar?: string
  remark?: string
  status: string
  createdAt: string
}

const activeTab = ref('received')
const loading = ref(false)
const receivedRequests = ref<RequestItem[]>([])
const sentRequests = ref<RequestItem[]>([])

onMounted(() => {
  fetchRequests()
})

async function fetchRequests() {
  loading.value = true
  try {
    // 获取收到的申请
    const pendingRes = await FriendAPI.getPendingRequests()
    const pendingData = (pendingRes as any).data || pendingRes
    receivedRequests.value = pendingData.list || []

    // 获取发出的申请
    const sentRes = await FriendAPI.getSentRequests()
    const sentData = (sentRes as any).data || sentRes
    sentRequests.value = sentData.list || []
  } catch (error) {
    console.error('获取好友申请失败:', error)
    ElMessage.error('获取好友申请失败')
  } finally {
    loading.value = false
  }
}

const pendingCount = computed(() => receivedRequests.value.length)

async function acceptRequest(requestId: number) {
  try {
    await FriendAPI.acceptRequest(requestId)
    ElMessage.success('已接受好友申请')
    fetchRequests()
  } catch (error) {
    console.error('接受申请失败:', error)
    ElMessage.error('接受申请失败')
  }
}

async function rejectRequest(requestId: number) {
  try {
    await FriendAPI.rejectRequest(requestId)
    ElMessage.success('已拒绝好友申请')
    fetchRequests()
  } catch (error) {
    console.error('拒绝申请失败:', error)
    ElMessage.error('拒绝申请失败')
  }
}

function formatTime(timeStr: string) {
  if (!timeStr) return ''
  const date = new Date(timeStr)
  const now = new Date()
  const diff = now.getTime() - date.getTime()

  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return `${Math.floor(diff / 60000)}分钟前`
  if (diff < 86400000) return `${Math.floor(diff / 3600000)}小时前`
  if (diff < 604800000) return `${Math.floor(diff / 86400000)}天前`

  return date.toLocaleDateString()
}

function getStatusType(status: string) {
  switch (status) {
    case 'pending': return 'warning'
    case 'accepted': return 'success'
    case 'rejected': return 'danger'
    default: return 'info'
  }
}

function getStatusText(status: string) {
  switch (status) {
    case 'pending': return '待验证'
    case 'accepted': return '已同意'
    case 'rejected': return '已拒绝'
    default: return status
  }
}
</script>

<style scoped>
.friend-requests-container {
  padding: 20px;
}

.requests-header {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 24px;
}

.requests-header h2 {
  margin: 0;
  font-size: 24px;
  color: #303133;
}

.badge-text {
  font-size: 14px;
  color: #909399;
}

.requests-tabs {
  background: #fff;
  border-radius: 12px;
  padding: 20px;
}

.requests-list {
  min-height: 300px;
}

.empty-state {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 200px;
}

.request-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px;
  border-radius: 12px;
  margin-bottom: 12px;
  background: #fafafa;
  transition: all 0.3s;
}

.request-card:hover {
  background: #f5f5f5;
}

.request-card.received {
  border-left: 4px solid #409eff;
}

.request-card.sent {
  border-left: 4px solid #e6a23c;
}

.request-avatar {
  flex-shrink: 0;
}

.request-info {
  flex: 1;
  min-width: 0;
}

.requester-name {
  margin: 0 0 4px;
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.requester-role {
  display: inline-block;
  padding: 2px 10px;
  border-radius: 20px;
  font-size: 12px;
  margin-bottom: 8px;
}

.requester-role.学生 {
  background: #e8f5e9;
  color: #4caf50;
}

.requester-role.教师 {
  background: #e3f2fd;
  color: #2196f3;
}

.requester-role.管理员 {
  background: #fff3e0;
  color: #ff9800;
}

.request-remark {
  margin: 8px 0;
  font-size: 13px;
  color: #606266;
}

.request-remark .label {
  color: #909399;
}

.request-time {
  font-size: 12px;
  color: #909399;
}

.request-actions {
  display: flex;
  gap: 8px;
  flex-shrink: 0;
}

.request-status {
  flex-shrink: 0;
}
</style>
